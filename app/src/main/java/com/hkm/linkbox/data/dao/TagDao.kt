package com.hkm.linkbox.data.dao

import androidx.room.*
import com.hkm.linkbox.data.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun getTagById(id: Long): TagEntity?

    @Query("SELECT * FROM tags WHERE normalizedName = :normalizedName LIMIT 1")
    suspend fun getTagByName(normalizedName: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLinkTagCrossRefs(crossRefs: List<com.hkm.linkbox.data.entity.LinkTagCrossRef>)

    @Query("DELETE FROM link_tag_cross_ref WHERE linkId = :linkId")
    suspend fun deleteTagCrossRefsForLink(linkId: Long)

    @Query("""
        SELECT tags.name FROM tags
        INNER JOIN link_tag_cross_ref ON tags.id = link_tag_cross_ref.tagId
        WHERE link_tag_cross_ref.linkId = :linkId
        ORDER BY tags.name COLLATE NOCASE
    """)
    suspend fun getTagNamesForLink(linkId: Long): List<String>

    @Update
    suspend fun updateTag(tag: TagEntity)

    @Delete
    suspend fun deleteTag(tag: TagEntity)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteTagById(id: Long)
}
