package com.hkm.linkbox.data.model

import kotlinx.serialization.Serializable

@Serializable
data class BackupData(
    val version: Int = 1,
    val exportDate: Long = System.currentTimeMillis(),
    val links: List<BackupLink>,
    val categories: List<String> = emptyList(),
    val tags: List<String> = emptyList()
)

@Serializable
data class BackupLink(
    val title: String,
    val description: String = "",
    val url: String,
    val category: String = "Other",
    val tags: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    val openCount: Int = 0,
    val lastOpenedAt: Long? = null,
    val colorLabel: String = "Default",
    val faviconUrl: String = "",
    val thumbnailUrl: String = "",
    val notes: String = ""
)

fun Link.toBackupLink() = BackupLink(
    title = title,
    description = description,
    url = url,
    category = category,
    tags = tags,
    isFavorite = isFavorite,
    isPinned = isPinned,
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
    category = category,
    tags = tags,
    isFavorite = isFavorite,
    isPinned = isPinned,
    createdAt = createdAt,
    updatedAt = updatedAt,
    openCount = openCount,
    lastOpenedAt = lastOpenedAt,
    colorLabel = colorLabel,
    faviconUrl = faviconUrl,
    thumbnailUrl = thumbnailUrl,
    notes = notes
)