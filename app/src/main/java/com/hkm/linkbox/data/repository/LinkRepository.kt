package com.hkm.linkbox.data.repository

import com.hkm.linkbox.data.dao.CategoryDao
import com.hkm.linkbox.data.dao.LinkDao
import com.hkm.linkbox.data.dao.TagDao
import com.hkm.linkbox.data.entity.CategoryEntity
import com.hkm.linkbox.data.entity.TagEntity
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.data.model.SortOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LinkRepository(
    private val linkDao: LinkDao,
    private val categoryDao: CategoryDao,
    private val tagDao: TagDao
) {
    // Link operations
    fun getAllLinks(): Flow<List<Link>> = linkDao.getAllLinks().map { list ->
        list.map { Link.fromEntity(it) }
    }

    fun getFavoriteLinks(): Flow<List<Link>> = linkDao.getFavoriteLinks().map { list ->
        list.map { Link.fromEntity(it) }
    }

    fun getPinnedLinks(): Flow<List<Link>> = linkDao.getPinnedLinks().map { list ->
        list.map { Link.fromEntity(it) }
    }

    fun getLinksByCategory(category: String): Flow<List<Link>> =
        linkDao.getLinksByCategory(category).map { list -> list.map { Link.fromEntity(it) } }

    fun getRecentlyOpenedLinks(limit: Int = 10): Flow<List<Link>> =
        linkDao.getRecentlyOpenedLinks(limit).map { list -> list.map { Link.fromEntity(it) } }

    fun getMostOpenedLinks(limit: Int = 10): Flow<List<Link>> =
        linkDao.getMostOpenedLinks(limit).map { list -> list.map { Link.fromEntity(it) } }

    fun searchLinks(query: String): Flow<List<Link>> =
        linkDao.searchLinks(query).map { list -> list.map { Link.fromEntity(it) } }

    fun getAllCategories(): Flow<List<String>> = linkDao.getAllCategories()

    fun getTotalLinkCount(): Flow<Int> = linkDao.getTotalLinkCount()
    fun getFavoriteCount(): Flow<Int> = linkDao.getFavoriteCount()
    fun getPinnedCount(): Flow<Int> = linkDao.getPinnedCount()
    fun getCategoryCount(): Flow<Int> = linkDao.getCategoryCount()

    suspend fun getLinkById(id: Long): Link? = linkDao.getLinkById(id)?.let { Link.fromEntity(it) }
    suspend fun getLastCreatedLink(): Link? = linkDao.getLastCreatedLink()?.let { Link.fromEntity(it) }
    suspend fun getLastOpenedLink(): Link? = linkDao.getLastOpenedLink()?.let { Link.fromEntity(it) }
    suspend fun getRandomLink(): Link? = linkDao.getRandomLink()?.let { Link.fromEntity(it) }

    suspend fun insertLink(link: Link): Long = linkDao.insertLink(link.toEntity())
    suspend fun updateLink(link: Link) = linkDao.updateLink(link.toEntity())
    suspend fun deleteLink(link: Link) = linkDao.deleteLink(link.toEntity())
    suspend fun deleteLinkById(id: Long) = linkDao.deleteLinkById(id)

    suspend fun incrementOpenCount(id: Long) = linkDao.incrementOpenCount(id)
    suspend fun updateFavorite(id: Long, isFavorite: Boolean) = linkDao.updateFavorite(id, isFavorite)
    suspend fun updatePinned(id: Long, isPinned: Boolean) = linkDao.updatePinned(id, isPinned)

    // Category operations
    fun getAllCategoriesFlow(): Flow<List<CategoryEntity>> = categoryDao.getAllCategories()

    suspend fun getCategoryByName(name: String): CategoryEntity? = categoryDao.getCategoryByName(name)
    suspend fun insertCategory(category: CategoryEntity): Long = categoryDao.insertCategory(category)
    suspend fun deleteCategory(id: Long) = categoryDao.deleteCategoryById(id)

    // Tag operations
    fun getAllTags(): Flow<List<TagEntity>> = tagDao.getAllTags()

    suspend fun getTagByName(name: String): TagEntity? = tagDao.getTagByName(name)
    suspend fun insertTag(tag: TagEntity): Long = tagDao.insertTag(tag)
    suspend fun deleteTag(id: Long) = tagDao.deleteTagById(id)

    // Bulk operations for import
    suspend fun insertAllLinks(links: List<Link>) {
        links.forEach { linkDao.insertLink(it.toEntity()) }
    }
}