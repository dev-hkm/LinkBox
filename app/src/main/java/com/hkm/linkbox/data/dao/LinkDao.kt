package com.hkm.linkbox.data.dao

import androidx.room.*
import com.hkm.linkbox.data.entity.LinkEntity
import com.hkm.linkbox.data.entity.LinkWithTags
import kotlinx.coroutines.flow.Flow

@Dao
interface LinkDao {
    @Transaction
    @Query("SELECT * FROM links WHERE isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getAllLinks(): Flow<List<LinkWithTags>>

    @Transaction
    @Query("SELECT * FROM links ORDER BY isArchived ASC, isPinned DESC, updatedAt DESC")
    fun getEveryLink(): Flow<List<LinkWithTags>>

    @Transaction
    @Query("SELECT * FROM links WHERE isArchived = 1 ORDER BY updatedAt DESC")
    fun getArchivedLinks(): Flow<List<LinkWithTags>>

    @Query("SELECT * FROM links WHERE id = :id")
    suspend fun getLinkById(id: Long): LinkEntity?

    @Transaction
    @Query("SELECT * FROM links WHERE id = :id")
    suspend fun getLinkWithTagsById(id: Long): LinkWithTags?

    @Query("SELECT * FROM links WHERE canonicalUrl = :canonicalUrl LIMIT 1")
    suspend fun getLinkByCanonicalUrl(canonicalUrl: String): LinkEntity?

    @Transaction
    @Query("SELECT * FROM links WHERE canonicalUrl = :canonicalUrl LIMIT 1")
    suspend fun getLinkWithTagsByCanonicalUrl(canonicalUrl: String): LinkWithTags?

    @Transaction
    @Query("SELECT * FROM links WHERE isFavorite = 1 AND isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getFavoriteLinks(): Flow<List<LinkWithTags>>

    @Transaction
    @Query("SELECT * FROM links WHERE isPinned = 1 AND isArchived = 0 ORDER BY updatedAt DESC")
    fun getPinnedLinks(): Flow<List<LinkWithTags>>

    @Transaction
    @Query("SELECT * FROM links WHERE category = :category AND isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getLinksByCategory(category: String): Flow<List<LinkWithTags>>

    @Transaction
    @Query("SELECT * FROM links WHERE isArchived = 0 ORDER BY lastOpenedAt DESC LIMIT :limit")
    fun getRecentlyOpenedLinks(limit: Int = 10): Flow<List<LinkWithTags>>

    @Transaction
    @Query("SELECT * FROM links WHERE isArchived = 0 ORDER BY openCount DESC LIMIT :limit")
    fun getMostOpenedLinks(limit: Int = 10): Flow<List<LinkWithTags>>

    @Transaction
    @Query("""
        SELECT links.* FROM links
        JOIN links_fts ON links.id = links_fts.rowid
        WHERE links_fts MATCH :query
        AND links.isArchived = 0
        ORDER BY isPinned DESC, updatedAt DESC
    """)
    fun searchLinks(query: String): Flow<List<LinkWithTags>>

    @Query("SELECT * FROM links WHERE isArchived = 0 ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLastCreatedLink(): LinkEntity?

    @Query("SELECT * FROM links WHERE isArchived = 0 AND lastOpenedAt IS NOT NULL ORDER BY lastOpenedAt DESC LIMIT 1")
    suspend fun getLastOpenedLink(): LinkEntity?

    @Query("SELECT COUNT(*) FROM links WHERE isArchived = 0")
    fun getTotalLinkCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM links WHERE isFavorite = 1 AND isArchived = 0")
    fun getFavoriteCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM links WHERE isPinned = 1 AND isArchived = 0")
    fun getPinnedCount(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT category) FROM links WHERE isArchived = 0")
    fun getCategoryCount(): Flow<Int>

    @Query("SELECT DISTINCT category FROM links WHERE isArchived = 0")
    fun getAllCategories(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLink(link: LinkEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLinks(links: List<LinkEntity>): List<Long>

    @Update
    suspend fun updateLink(link: LinkEntity)

    @Delete
    suspend fun deleteLink(link: LinkEntity)

    @Query("DELETE FROM links WHERE id = :id")
    suspend fun deleteLinkById(id: Long)

    @Query("UPDATE links SET openCount = openCount + 1, lastOpenedAt = :timestamp WHERE id = :id")
    suspend fun incrementOpenCount(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE links SET isFavorite = :isFavorite, updatedAt = :timestamp WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFavorite: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE links SET isPinned = :isPinned, updatedAt = :timestamp WHERE id = :id")
    suspend fun updatePinned(id: Long, isPinned: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE links SET isArchived = :isArchived, updatedAt = :timestamp WHERE id = :id")
    suspend fun updateArchived(
        id: Long,
        isArchived: Boolean,
        timestamp: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM links")
    suspend fun deleteAllLinks()

    @Query("SELECT * FROM links WHERE isArchived = 0 ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomLink(): LinkEntity?
}
