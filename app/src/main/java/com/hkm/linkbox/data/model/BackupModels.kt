package com.hkm.linkbox.data.model

import kotlinx.serialization.Serializable

@Serializable
data class BackupData(
    val version: Int = 2,
    val exportDate: Long = System.currentTimeMillis(),
    val appVersion: String = "",
    val links: List<BackupLink>,
    val categories: List<String> = emptyList(),
    val tags: List<String> = emptyList()
)

@Serializable
data class BackupLink(
    val title: String,
    val description: String = "",
    val url: String,
    val canonicalUrl: String = "",
    val category: String = "Other",
    val tags: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val openCount: Int = 0,
    val lastOpenedAt: Long? = null,
    val colorLabel: String = ColorLabel.DEFAULT.name,
    val faviconUrl: String = "",
    val thumbnailUrl: String = "",
    val notes: String = ""
)

fun Link.toBackupLink() = BackupLink(
    title = title,
    description = description,
    url = url,
    canonicalUrl = canonicalUrl,
    category = category,
    tags = tags,
    isFavorite = isFavorite,
    isPinned = isPinned,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt,
    openCount = openCount,
    lastOpenedAt = lastOpenedAt,
    colorLabel = colorLabel,
    faviconUrl = faviconUrl,
    thumbnailUrl = thumbnailUrl,
    notes = notes
)

fun BackupLink.toLink() = Link(
    title = title,
    description = description,
    url = url,
    canonicalUrl = canonicalUrl,
    category = category,
    tags = tags,
    isFavorite = isFavorite,
    isPinned = isPinned,
    isArchived = isArchived,
    createdAt = createdAt,
    updatedAt = updatedAt,
    openCount = openCount,
    lastOpenedAt = lastOpenedAt,
    colorLabel = colorLabel,
    faviconUrl = faviconUrl,
    thumbnailUrl = thumbnailUrl,
    notes = notes
)
