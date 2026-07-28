package com.hkm.linkbox.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "links")
data class LinkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val url: String,
    val category: String = "Other",
    val tags: String = "", // comma-separated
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
)