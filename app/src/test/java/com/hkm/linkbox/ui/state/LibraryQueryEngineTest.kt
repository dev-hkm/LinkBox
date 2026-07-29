package com.hkm.linkbox.ui.state

import com.google.common.truth.Truth.assertThat
import com.hkm.linkbox.data.model.FilterOption
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.data.model.SortOption
import org.junit.Test

class LibraryQueryEngineTest {
    @Test
    fun filtersCanBeCombinedAndPinnedItemsStayFirst() {
        val links = listOf(
            link(1, "Older", favorite = true, pinned = false, createdAt = 10, tags = listOf("Android")),
            link(2, "Pinned", favorite = true, pinned = true, createdAt = 5, tags = listOf("Android")),
            link(3, "Other", favorite = false, pinned = false, createdAt = 30, tags = listOf("Web")),
        )

        val result = LibraryQueryEngine.apply(
            links = links,
            filter = FilterOption.FAVORITE,
            sort = SortOption.NEWEST,
            category = "Study",
            tag = "android",
        )

        assertThat(result.map { it.id }).containsExactly(2L, 1L).inOrder()
    }

    @Test
    fun recentlyOpenedDropsNeverOpenedAndLimitsResults() {
        val links = (1L..30L).map { id ->
            link(
                id = id,
                title = "Link $id",
                favorite = false,
                pinned = false,
                createdAt = id,
                lastOpenedAt = if (id == 1L) null else id,
            )
        }

        val result = LibraryQueryEngine.apply(
            links = links,
            filter = FilterOption.RECENTLY_OPENED,
            sort = SortOption.RECENTLY_OPENED,
        )

        assertThat(result).hasSize(20)
        assertThat(result.first().id).isEqualTo(30L)
        assertThat(result.none { it.lastOpenedAt == null }).isTrue()
    }

    private fun link(
        id: Long,
        title: String,
        favorite: Boolean,
        pinned: Boolean,
        createdAt: Long,
        tags: List<String> = emptyList(),
        lastOpenedAt: Long? = null,
    ) = Link(
        id = id,
        title = title,
        url = "https://example.com/$id",
        category = "Study",
        tags = tags,
        isFavorite = favorite,
        isPinned = pinned,
        createdAt = createdAt,
        lastOpenedAt = lastOpenedAt,
    )
}
