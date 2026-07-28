package com.hkm.linkbox.data.dao

import androidx.room.*
import com.hkm.linkbox.data.entity.LinkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LinkDao {
    @Query("SELECT * FROM links ORDER BY isPinned DESC, updatedAt DESC")
    fun getAllLinks(): Flow<List<LinkEntity>>

    @Query("SELECT * FROM links WHERE id = :id")
    suspend fun getLinkById(id: Long): LinkEntity?

    @Query("SELECT * FROM links WHERE isFavorite = 1 ORDER BY isPinned DESC, updatedAt DESC")
    fun getFavoriteLinks(): Flow<List<LinkEntity>>

    @Query("SELECT * FROM links WHERE isPinned = 1 ORDER BY updatedAt DESC")
    fun getPinnedLinks(): Flow<List<LinkEntity>>

    @Query("SELECT * FROM links WHERE category = :category ORDER BY isPinned DESC, updatedAt DESC")
    fun getLinksByCategory(category: String): Flow<List<LinkEntity>>

    @Query("SELECT * FROM links ORDER BY lastOpenedAt DESC LIMIT :limit")
    fun getRecentlyOpenedLinks(limit: Int = 10): Flow<List<LinkEntity>>

    @Query("SELECT * FROM links ORDER BY openCount DESC LIMIT :limit")
    fun getMostOpenedLinks(limit: Int = 10): Flow<List<LinkEntity>>

    @Query("""
        SELECT * FROM links
        WHERE title LIKE '%' || :query || '%'
        OR description LIKE '%' || :query || '%'
        OR url LIKE '%' || :query || '%'
        OR category LIKE '%' || :query || '%'
        OR tags LIKE '%' || :query || '%'
        OR notes LIKE '%' || :query || '%'
        ORDER BY isPinned DESC, updatedAt DESC
    """)
    fun searchLinks(query: String): Flow<List<LinkEntity>>

    @Query("SELECT * FROM links ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLastCreatedLink(): LinkEntity?

    @Query("SELECT * FROM links ORDER BY lastOpenedAt DESC LIMIT 1")
    suspend fun getLastOpenedLink(): LinkEntity?

    @Query("SELECT COUNT(*) FROM links")
    fun getTotalLinkCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM links WHERE isFavorite = 1")
    fun getFavoriteCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM links WHERE isPinned = 1")
    fun getPinnedCount(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT category) FROM links")
    fun getCategoryCount(): Flow<Int>

    @Query("SELECT DISTINCT category FROM links")
    fun getAllCategories(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLink(link: LinkEntity): Long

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

    @Query("SELECT * FROM links ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomLink(): LinkEntity?
}