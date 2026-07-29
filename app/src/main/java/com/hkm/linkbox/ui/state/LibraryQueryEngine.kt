package com.hkm.linkbox.ui.state

import com.hkm.linkbox.data.model.FilterOption
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.data.model.SortOption

object LibraryQueryEngine {
    fun apply(
        links: List<Link>,
        filter: FilterOption,
        sort: SortOption,
        category: String? = null,
        tag: String? = null,
    ): List<Link> {
        var result = when (filter) {
            FilterOption.ALL -> links
            FilterOption.FAVORITE -> links.filter(Link::isFavorite)
            FilterOption.PINNED -> links.filter(Link::isPinned)
            FilterOption.RECENTLY_ADDED -> links.sortedByDescending(Link::createdAt).take(20)
            FilterOption.RECENTLY_OPENED -> links
                .filter { it.lastOpenedAt != null }
                .sortedByDescending { it.lastOpenedAt }
                .take(20)
        }

        category?.let { selected ->
            result = result.filter { it.category.equals(selected, ignoreCase = true) }
        }
        tag?.let { selected ->
            result = result.filter { link ->
                link.tags.any { it.equals(selected, ignoreCase = true) }
            }
        }

        result = when (sort) {
            SortOption.NEWEST -> result.sortedByDescending(Link::createdAt)
            SortOption.OLDEST -> result.sortedBy(Link::createdAt)
            SortOption.A_Z -> result.sortedBy { it.title.lowercase() }
            SortOption.MOST_OPENED -> result.sortedByDescending(Link::openCount)
            SortOption.RECENTLY_OPENED -> result.sortedByDescending { it.lastOpenedAt ?: 0 }
            SortOption.FAVORITE -> result.sortedByDescending(Link::isFavorite)
            SortOption.PINNED -> result.sortedByDescending(Link::isPinned)
        }

        return result.filter(Link::isPinned) + result.filterNot(Link::isPinned)
    }
}
