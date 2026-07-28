package com.hkm.linkbox.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hkm.linkbox.data.entity.CategoryEntity
import com.hkm.linkbox.data.entity.TagEntity
import com.hkm.linkbox.data.model.FilterOption
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.data.model.SortOption
import com.hkm.linkbox.data.model.ViewMode
import com.hkm.linkbox.data.repository.LinkRepository
import com.hkm.linkbox.data.repository.PreferencesRepository
import com.hkm.linkbox.di.ServiceLocator
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val linkRepository: LinkRepository = ServiceLocator.provideLinkRepository(application)
    private val preferencesRepository: PreferencesRepository = ServiceLocator.providePreferencesRepository(application)

    // UI State
    private val _uiState = MutableStateFlow(LinkBoxUiState())
    val uiState: StateFlow<LinkBoxUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _currentSort = MutableStateFlow(SortOption.NEWEST)
    val currentSort: StateFlow<SortOption> = _currentSort.asStateFlow()

    private val _currentFilter = MutableStateFlow(FilterOption.ALL)
    val currentFilter: StateFlow<FilterOption> = _currentFilter.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _selectedTag = MutableStateFlow<String?>(null)
    val selectedTag: StateFlow<String?> = _selectedTag.asStateFlow()

    private val _viewMode = MutableStateFlow(ViewMode.GRID)
    val viewMode: StateFlow<ViewMode> = _viewMode.asStateFlow()

    // Settings
    val dynamicColor: StateFlow<Boolean> = preferencesRepository.dynamicColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val darkMode: StateFlow<String> = preferencesRepository.darkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")
    val defaultView: StateFlow<ViewMode> = preferencesRepository.defaultView
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ViewMode.GRID)
    val defaultSort: StateFlow<SortOption> = preferencesRepository.defaultSort
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SortOption.NEWEST)

    // Stats
    val totalLinks: StateFlow<Int> = linkRepository.getTotalLinkCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val favoriteCount: StateFlow<Int> = linkRepository.getFavoriteCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val pinnedCount: StateFlow<Int> = linkRepository.getPinnedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val categoryCount: StateFlow<Int> = linkRepository.getCategoryCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val categories: StateFlow<List<String>> = linkRepository.getAllCategoriesFlow()
        .map { list -> list.map { it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTags: StateFlow<List<String>> = linkRepository.getAllTags()
        .map { list -> list.map { it.name }.sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All links from database
    private val allLinks: StateFlow<List<Link>> = linkRepository.getAllLinks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Combined state for filtering
    private val filterState = combine(
        _searchQuery,
        _currentFilter,
        _currentSort,
        _selectedCategory,
        _selectedTag
    ) { query, filter, sort, category, tag ->
        FilterState(query, filter, sort, category, tag)
    }

    // Filtered links
    val filteredLinks: StateFlow<List<Link>> = combine(
        allLinks,
        filterState
    ) { links, filter ->
        var result = links

        // Search
        if (filter.query.isNotBlank()) {
            result = result.filter { link ->
                link.title.contains(filter.query, ignoreCase = true) ||
                        link.description.contains(filter.query, ignoreCase = true) ||
                        link.url.contains(filter.query, ignoreCase = true) ||
                        link.category.contains(filter.query, ignoreCase = true) ||
                        link.tags.any { it.contains(filter.query, ignoreCase = true) } ||
                        link.notes.contains(filter.query, ignoreCase = true)
            }
        }

        // Filter
        result = when (filter.filter) {
            FilterOption.ALL -> result
            FilterOption.FAVORITE -> result.filter { it.isFavorite }
            FilterOption.PINNED -> result.filter { it.isPinned }
            FilterOption.RECENTLY_ADDED -> result.sortedByDescending { it.createdAt }.take(20)
            FilterOption.RECENTLY_OPENED -> result.filter { it.lastOpenedAt != null }.sortedByDescending { it.lastOpenedAt }.take(20)
        }

        // Category filter
        if (filter.category != null) {
            result = result.filter { it.category == filter.category }
        }

        // Tag filter
        if (filter.tag != null) {
            result = result.filter { it.tags.contains(filter.tag) }
        }

        // Sort
        result = when (filter.sort) {
            SortOption.NEWEST -> result.sortedByDescending { it.createdAt }
            SortOption.OLDEST -> result.sortedBy { it.createdAt }
            SortOption.A_Z -> result.sortedBy { it.title.lowercase() }
            SortOption.MOST_OPENED -> result.sortedByDescending { it.openCount }
            SortOption.RECENTLY_OPENED -> result.sortedByDescending { it.lastOpenedAt ?: 0 }
            SortOption.FAVORITE -> result.sortedByDescending { it.isFavorite }
            SortOption.PINNED -> result.sortedByDescending { it.isPinned }
        }

        // Always pinned first
        val pinned = result.filter { it.isPinned }
        val unpinned = result.filter { !it.isPinned }
        pinned + unpinned
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private data class FilterState(
        val query: String,
        val filter: FilterOption,
        val sort: SortOption,
        val category: String?,
        val tag: String?
    )

    init {
        viewModelScope.launch {
            defaultView.collect { _viewMode.value = it }
        }
        viewModelScope.launch {
            defaultSort.collect { _currentSort.value = it }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSort(sort: SortOption) {
        _currentSort.value = sort
        viewModelScope.launch {
            preferencesRepository.setDefaultSort(sort)
        }
    }

    fun setFilter(filter: FilterOption) {
        _currentFilter.value = filter
        _selectedCategory.value = null
        _selectedTag.value = null
    }

    fun setCategory(category: String?) {
        _selectedCategory.value = category
        _currentFilter.value = FilterOption.ALL
    }

    fun setTag(tag: String?) {
        _selectedTag.value = tag
    }

    fun setViewMode(mode: ViewMode) {
        _viewMode.value = mode
        viewModelScope.launch {
            preferencesRepository.setDefaultView(mode)
        }
    }

    fun toggleViewMode() {
        val newMode = if (_viewMode.value == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID
        setViewMode(newMode)
    }

    // Link operations
    fun addLink(link: Link) {
        viewModelScope.launch {
            linkRepository.insertLink(link)
        }
    }

    fun updateLink(link: Link) {
        viewModelScope.launch {
            linkRepository.updateLink(link.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteLink(link: Link) {
        viewModelScope.launch {
            linkRepository.deleteLink(link)
        }
    }

    fun duplicateLink(link: Link) {
        viewModelScope.launch {
            val newLink = link.copy(
                id = 0,
                title = "${link.title} (Copy)",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                openCount = 0,
                lastOpenedAt = null,
                isFavorite = false,
                isPinned = false
            )
            linkRepository.insertLink(newLink)
        }
    }

    fun toggleFavorite(link: Link) {
        viewModelScope.launch {
            linkRepository.updateFavorite(link.id, !link.isFavorite)
        }
    }

    fun togglePinned(link: Link) {
        viewModelScope.launch {
            linkRepository.updatePinned(link.id, !link.isPinned)
        }
    }

    fun openLink(link: Link) {
        viewModelScope.launch {
            linkRepository.incrementOpenCount(link.id)
        }
    }

    // Category operations
    fun addCategory(name: String) {
        viewModelScope.launch {
            val existing = linkRepository.getCategoryByName(name)
            if (existing == null) {
                linkRepository.insertCategory(CategoryEntity(name = name))
            }
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch {
            linkRepository.deleteCategory(id)
        }
    }

    // Tag operations
    fun addTag(name: String) {
        viewModelScope.launch {
            val existing = linkRepository.getTagByName(name)
            if (existing == null) {
                linkRepository.insertTag(TagEntity(name = name))
            }
        }
    }

    fun deleteTag(id: Long) {
        viewModelScope.launch {
            linkRepository.deleteTag(id)
        }
    }

    // Quick actions
    suspend fun getLastOpenedLink(): Link? = linkRepository.getLastOpenedLink()
    suspend fun getRandomLink(): Link? = linkRepository.getRandomLink()

    // Settings
    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDynamicColor(enabled)
        }
    }

    fun setDarkMode(mode: String) {
        viewModelScope.launch {
            preferencesRepository.setDarkMode(mode)
        }
    }

    // Import
    fun importLinks(links: List<Link>, overwrite: Boolean) {
        viewModelScope.launch {
            if (overwrite) {
                linkRepository.getAllLinks().first().forEach {
                    linkRepository.deleteLink(it)
                }
            }
            links.forEach { linkRepository.insertLink(it) }
        }
    }

    // Export: get ALL links (not filtered)
    fun getAllLinksForExport(): List<Link> {
        return allLinks.value
    }
}

data class LinkBoxUiState(
    val isLoading: Boolean = false,
    val error: String? = null
)