package com.hkm.linkbox.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hkm.linkbox.BuildConfig
import com.hkm.linkbox.data.backup.BackupCodec
import com.hkm.linkbox.data.backup.BackupDecodeResult
import com.hkm.linkbox.data.backup.ImportPreview
import com.hkm.linkbox.data.entity.CategoryEntity
import com.hkm.linkbox.data.entity.TagEntity
import com.hkm.linkbox.data.model.BackupData
import com.hkm.linkbox.data.model.FilterOption
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.data.model.SortOption
import com.hkm.linkbox.data.model.ViewMode
import com.hkm.linkbox.data.model.toBackupLink
import com.hkm.linkbox.data.repository.ImportCommitResult
import com.hkm.linkbox.data.repository.LinkRepository
import com.hkm.linkbox.data.repository.PreferencesRepository
import com.hkm.linkbox.data.repository.SaveLinkResult
import com.hkm.linkbox.di.ServiceLocator
import com.hkm.linkbox.ui.state.LibraryQueryEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data class LinkArchived(val link: Link) : UiEvent
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val linkRepository: LinkRepository = ServiceLocator.provideLinkRepository(application)
    private val preferencesRepository: PreferencesRepository =
        ServiceLocator.providePreferencesRepository(application)

    private val _uiState = MutableStateFlow(LinkBoxUiState(isLoading = true))
    val uiState: StateFlow<LinkBoxUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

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

    private val _searchFocusRequest = MutableStateFlow(0L)
    val searchFocusRequest: StateFlow<Long> = _searchFocusRequest.asStateFlow()

    val dynamicColor = preferencesRepository.dynamicColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val darkMode = preferencesRepository.darkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "system")
    val defaultView = preferencesRepository.defaultView
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ViewMode.GRID)
    val defaultSort = preferencesRepository.defaultSort
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SortOption.NEWEST)
    val reducedMotion = preferencesRepository.reducedMotion
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val hapticsEnabled = preferencesRepository.hapticsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val fetchMetadata = preferencesRepository.fetchMetadata
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val totalLinks = linkRepository.getTotalLinkCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val favoriteCount = linkRepository.getFavoriteCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val pinnedCount = linkRepository.getPinnedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val categoryCount = linkRepository.getCategoryCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val categories = linkRepository.getAllCategoriesFlow()
        .map { entities -> entities.map(CategoryEntity::name) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allTags = linkRepository.getAllTags()
        .map { entities -> entities.map(TagEntity::name).sortedBy(String::lowercase) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val everyLink = linkRepository.getEveryLink()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val searchResults: Flow<List<Link>> = _searchQuery
        .debounce(250)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            if (query.isBlank()) linkRepository.getAllLinks() else linkRepository.searchLinks(query)
        }

    private val filterState = combine(
        _currentFilter,
        _currentSort,
        _selectedCategory,
        _selectedTag,
    ) { filter, sort, category, tag -> FilterState(filter, sort, category, tag) }

    val filteredLinks = combine(searchResults, filterState) { links, state ->
        _uiState.value = LinkBoxUiState(isLoading = false)
        LibraryQueryEngine.apply(
            links = links,
            filter = state.filter,
            sort = state.sort,
            category = state.category,
            tag = state.tag,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedLinks = linkRepository.getArchivedLinks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteLinks = linkRepository.getFavoriteLinks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { defaultView.collect { _viewMode.value = it } }
        viewModelScope.launch { defaultSort.collect { _currentSort.value = it } }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query.take(200)
    }

    fun requestSearchFocus() {
        _searchFocusRequest.value = System.nanoTime()
    }

    fun setSort(sort: SortOption) {
        _currentSort.value = sort
        viewModelScope.launch { preferencesRepository.setDefaultSort(sort) }
    }

    fun setFilter(filter: FilterOption) {
        _currentFilter.value = filter
        _selectedCategory.value = null
        _selectedTag.value = null
    }

    fun setCategory(category: String?) {
        _selectedCategory.value = category
        _selectedTag.value = null
        _currentFilter.value = FilterOption.ALL
    }

    fun setTag(tag: String?) {
        _selectedTag.value = tag
        _selectedCategory.value = null
        _currentFilter.value = FilterOption.ALL
    }

    fun setViewMode(mode: ViewMode) {
        _viewMode.value = mode
        viewModelScope.launch { preferencesRepository.setDefaultView(mode) }
    }

    fun toggleViewMode() = setViewMode(
        if (_viewMode.value == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID,
    )

    fun addLink(link: Link, onComplete: (SaveLinkResult) -> Unit = {}) {
        viewModelScope.launch {
            val result = linkRepository.saveLink(link)
            onComplete(result)
            emitSaveResult(result, created = true)
        }
    }

    fun updateLink(link: Link, onComplete: (SaveLinkResult) -> Unit = {}) {
        viewModelScope.launch {
            val result = linkRepository.saveLink(link.copy(updatedAt = System.currentTimeMillis()))
            onComplete(result)
            emitSaveResult(result, created = false)
        }
    }

    fun deleteLink(link: Link) {
        viewModelScope.launch {
            val archived = linkRepository.archiveLink(link.id)
            if (archived != null) _events.emit(UiEvent.LinkArchived(archived))
        }
    }

    fun restoreArchivedLink(link: Link) {
        viewModelScope.launch {
            linkRepository.restoreArchivedLink(link.id)
            _events.emit(UiEvent.Message("Restored ${link.title}"))
        }
    }

    fun permanentlyDelete(link: Link) {
        viewModelScope.launch {
            linkRepository.deleteLinkById(link.id)
            _events.emit(UiEvent.Message("Deleted permanently"))
        }
    }

    fun showMessage(message: String) {
        _events.tryEmit(UiEvent.Message(message))
    }

    fun duplicateLink(link: Link) {
        _events.tryEmit(UiEvent.Message("Edit the existing link instead of creating a duplicate"))
    }

    fun toggleFavorite(link: Link) {
        viewModelScope.launch { linkRepository.updateFavorite(link.id, !link.isFavorite) }
    }

    fun togglePinned(link: Link) {
        viewModelScope.launch { linkRepository.updatePinned(link.id, !link.isPinned) }
    }

    fun openLink(link: Link) {
        viewModelScope.launch { linkRepository.incrementOpenCount(link.id) }
    }

    suspend fun getLinkById(id: Long): Link? = linkRepository.getLinkById(id)
    suspend fun getLastOpenedLink(): Link? = linkRepository.getLastOpenedLink()
    suspend fun getRandomLink(): Link? = linkRepository.getRandomLink()

    fun addCategory(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            if (linkRepository.getCategoryByName(clean) == null) {
                linkRepository.insertCategory(CategoryEntity(name = clean))
            }
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch { linkRepository.deleteCategory(id) }
    }

    fun addTag(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            if (linkRepository.getTagByName(clean) == null) {
                linkRepository.insertTag(TagEntity(name = clean))
            }
        }
    }

    fun deleteTag(id: Long) {
        viewModelScope.launch { linkRepository.deleteTag(id) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    }

    fun setDarkMode(mode: String) {
        if (mode !in setOf("system", "light", "dark")) return
        viewModelScope.launch { preferencesRepository.setDarkMode(mode) }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setReducedMotion(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(enabled) }
    }

    fun setFetchMetadata(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setFetchMetadata(enabled) }
    }

    fun createBackup(): BackupData = BackupData(
        version = BackupCodec.CURRENT_VERSION,
        exportDate = System.currentTimeMillis(),
        appVersion = BuildConfig.VERSION_NAME,
        links = everyLink.value.map(Link::toBackupLink),
        categories = categories.value,
        tags = allTags.value,
    )

    fun decodeBackup(raw: String): BackupDecodeResult = BackupCodec.decode(raw)

    fun previewImport(data: BackupData): ImportPreview = BackupCodec.preview(
        data = data,
        existingCanonicalUrls = everyLink.value.map(Link::canonicalUrl).filter(String::isNotBlank).toSet(),
    )

    fun importLinks(links: List<Link>, overwrite: Boolean) {
        viewModelScope.launch {
            val result = if (overwrite) {
                linkRepository.replaceAllLinks(links)
            } else {
                linkRepository.mergeLinks(links)
            }
            val message = when (result) {
                is ImportCommitResult.Applied -> if (result.duplicates > 0) {
                    "Imported ${result.count}; skipped ${result.duplicates} duplicates"
                } else {
                    "Imported ${result.count} links"
                }
                ImportCommitResult.Rejected -> "Import rejected; your library was not changed"
            }
            _events.emit(UiEvent.Message(message))
        }
    }

    fun getAllLinksForExport(): List<Link> = everyLink.value

    private suspend fun emitSaveResult(result: SaveLinkResult, created: Boolean) {
        val message = when (result) {
            is SaveLinkResult.Created -> if (created) "Link saved" else "Link updated"
            is SaveLinkResult.Updated -> "Link updated"
            is SaveLinkResult.Duplicate -> "This link is already saved"
            is SaveLinkResult.Invalid -> "Enter a valid http or https address"
        }
        _events.emit(UiEvent.Message(message))
    }

    private data class FilterState(
        val filter: FilterOption,
        val sort: SortOption,
        val category: String?,
        val tag: String?,
    )
}

data class LinkBoxUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
)
