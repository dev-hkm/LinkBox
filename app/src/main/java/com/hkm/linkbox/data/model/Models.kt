package com.hkm.linkbox.data.model

import com.hkm.linkbox.data.entity.LinkEntity

data class Link(
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val url: String,
    val category: String = "Other",
    val tags: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val openCount: Int = 0,
    val lastOpenedAt: Long? = null,
    val colorLabel: String = "Default",
    val iconUrl: String = "",
    val faviconUrl: String = "",
    val thumbnailUrl: String = "",
    val notes: String = ""
) {
    fun toEntity() = LinkEntity(
        id = id,
        title = title,
        description = description,
        url = url,
        category = category,
        tags = tags.joinToString(","),
        isFavorite = isFavorite,
        isPinned = isPinned,
        createdAt = createdAt,
        updatedAt = updatedAt,
        openCount = openCount,
        lastOpenedAt = lastOpenedAt,
        colorLabel = colorLabel,
        iconUrl = iconUrl,
        faviconUrl = faviconUrl,
        thumbnailUrl = thumbnailUrl,
        notes = notes
    )

    companion object {
        fun fromEntity(entity: LinkEntity) = Link(
            id = entity.id,
            title = entity.title,
            description = entity.description,
            url = entity.url,
            category = entity.category,
            tags = entity.tags.split(",").filter { it.isNotBlank() },
            isFavorite = entity.isFavorite,
            isPinned = entity.isPinned,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            openCount = entity.openCount,
            lastOpenedAt = entity.lastOpenedAt,
            colorLabel = entity.colorLabel,
            iconUrl = entity.iconUrl,
            faviconUrl = entity.faviconUrl,
            thumbnailUrl = entity.thumbnailUrl,
            notes = entity.notes
        )
    }

    val domain: String
        get() = try {
            java.net.URI(url).host?.removePrefix("www.") ?: ""
        } catch (e: Exception) {
            ""
        }
}

enum class SortOption(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    A_Z("A-Z"),
    MOST_OPENED("Most Opened"),
    RECENTLY_OPENED("Recently Opened"),
    FAVORITE("Favorite"),
    PINNED("Pinned")
}

enum class FilterOption(val label: String) {
    ALL("All"),
    FAVORITE("Favorite"),
    PINNED("Pinned"),
    RECENTLY_ADDED("Recently Added"),
    RECENTLY_OPENED("Recently Opened")
}

enum class ViewMode {
    GRID, LIST
}

enum class ColorLabel(val displayName: String, val colorHex: Long) {
    DEFAULT("Default", 0xFF9E9E9E),
    RED("Red", 0xFFE53935),
    BLUE("Blue", 0xFF1E88E5),
    GREEN("Green", 0xFF43A047),
    PURPLE("Purple", 0xFF8E24AA),
    ORANGE("Orange", 0xFFFB8C00),
    TEAL("Teal", 0xFF00897B),
    PINK("Pink", 0xFFD81B60),
    MATERIAL_YOU("Material You", -1L)
}