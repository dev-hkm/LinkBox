package com.hkm.linkbox.data.repository

import androidx.room.withTransaction
import com.hkm.linkbox.data.database.LinkBoxDatabase
import com.hkm.linkbox.data.entity.CategoryEntity
import com.hkm.linkbox.data.entity.LinkTagCrossRef
import com.hkm.linkbox.data.entity.LinkWithTags
import com.hkm.linkbox.data.entity.TagEntity
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.data.model.ColorLabel
import com.hkm.linkbox.domain.url.UrlError
import com.hkm.linkbox.domain.url.UrlNormalizer
import com.hkm.linkbox.domain.url.UrlValidation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.CancellationException

sealed interface SaveLinkResult {
    data class Created(val id: Long) : SaveLinkResult
    data class Updated(val id: Long) : SaveLinkResult
    data class Duplicate(val existing: Link) : SaveLinkResult
    data class Invalid(val error: UrlError) : SaveLinkResult
}

sealed interface ImportCommitResult {
    data class Applied(val count: Int, val duplicates: Int = 0) : ImportCommitResult
    data object Rejected : ImportCommitResult
}

class LinkRepository(private val database: LinkBoxDatabase) {
    private val linkDao = database.linkDao()
    private val categoryDao = database.categoryDao()
    private val tagDao = database.tagDao()

    fun getAllLinks(): Flow<List<Link>> = linkDao.getAllLinks().map(::toModels)

    fun getEveryLink(): Flow<List<Link>> = linkDao.getEveryLink().map(::toModels)

    fun getArchivedLinks(): Flow<List<Link>> = linkDao.getArchivedLinks().map(::toModels)

    fun getFavoriteLinks(): Flow<List<Link>> = linkDao.getFavoriteLinks().map(::toModels)

    fun getPinnedLinks(): Flow<List<Link>> = linkDao.getPinnedLinks().map(::toModels)

    fun getLinksByCategory(category: String): Flow<List<Link>> =
        linkDao.getLinksByCategory(category).map(::toModels)

    fun getRecentlyOpenedLinks(limit: Int = 10): Flow<List<Link>> =
        linkDao.getRecentlyOpenedLinks(limit).map(::toModels)

    fun getMostOpenedLinks(limit: Int = 10): Flow<List<Link>> =
        linkDao.getMostOpenedLinks(limit).map(::toModels)

    fun searchLinks(query: String): Flow<List<Link>> {
        val ftsQuery = query
            .trim()
            .split(Regex("\\s+"))
            .map { token -> token.filter(Char::isLetterOrDigit) }
            .filter(String::isNotEmpty)
            .joinToString(" AND ") { "$it*" }
        return if (ftsQuery.isBlank()) {
            getAllLinks()
        } else {
            linkDao.searchLinks(ftsQuery).map(::toModels)
        }
    }

    fun getAllCategories(): Flow<List<String>> = linkDao.getAllCategories()

    fun getTotalLinkCount(): Flow<Int> = linkDao.getTotalLinkCount()
    fun getFavoriteCount(): Flow<Int> = linkDao.getFavoriteCount()
    fun getPinnedCount(): Flow<Int> = linkDao.getPinnedCount()
    fun getCategoryCount(): Flow<Int> = linkDao.getCategoryCount()

    suspend fun getLinkById(id: Long): Link? =
        linkDao.getLinkWithTagsById(id)?.toModel()

    suspend fun getLastCreatedLink(): Link? =
        linkDao.getLastCreatedLink()?.let(Link::fromEntity)

    suspend fun getLastOpenedLink(): Link? =
        linkDao.getLastOpenedLink()?.let(Link::fromEntity)

    suspend fun getRandomLink(): Link? =
        linkDao.getRandomLink()?.let(Link::fromEntity)

    suspend fun saveLink(link: Link): SaveLinkResult {
        val validation = UrlNormalizer.normalize(link.url)
        if (validation is UrlValidation.Invalid) return SaveLinkResult.Invalid(validation.error)
        validation as UrlValidation.Valid
        if (!hasValidFields(link)) {
            return SaveLinkResult.Invalid(UrlError.Malformed)
        }

        val normalizedTags = link.tags
            .map(String::trim)
            .filter(String::isNotEmpty)
            .filter { it.length <= UrlNormalizer.MAX_TAG_LENGTH }
            .distinctBy { it.lowercase() }
            .sortedBy(String::lowercase)
        val normalizedLink = link.copy(
            title = link.title.trim(),
            description = link.description.trim(),
            notes = link.notes.trim(),
            url = validation.displayUrl,
            canonicalUrl = validation.canonicalUrl,
            category = link.category.trim().ifBlank { "Other" },
            tags = normalizedTags,
            colorLabel = ColorLabel.fromStored(link.colorLabel).name,
        )

        return database.withTransaction {
            val duplicate = linkDao.getLinkWithTagsByCanonicalUrl(validation.canonicalUrl)
            if (duplicate != null && duplicate.id != normalizedLink.id) {
                return@withTransaction SaveLinkResult.Duplicate(duplicate.toModel())
            }

            ensureCategory(normalizedLink.category)
            val persistedId = if (normalizedLink.id == 0L) {
                linkDao.insertLink(normalizedLink.toEntity())
            } else {
                linkDao.updateLink(normalizedLink.toEntity())
                normalizedLink.id
            }
            synchronizeTags(persistedId, normalizedTags)

            if (normalizedLink.id == 0L) {
                SaveLinkResult.Created(persistedId)
            } else {
                SaveLinkResult.Updated(persistedId)
            }
        }
    }

    suspend fun insertLink(link: Link): Long = when (val result = saveLink(link)) {
        is SaveLinkResult.Created -> result.id
        is SaveLinkResult.Updated -> result.id
        is SaveLinkResult.Duplicate -> result.existing.id
        is SaveLinkResult.Invalid -> throw IllegalArgumentException("Invalid URL: ${result.error}")
    }

    suspend fun updateLink(link: Link) {
        when (val result = saveLink(link)) {
            is SaveLinkResult.Invalid -> throw IllegalArgumentException("Invalid URL: ${result.error}")
            else -> Unit
        }
    }

    suspend fun deleteLink(link: Link) = linkDao.deleteLinkById(link.id)
    suspend fun deleteLinkById(id: Long) = linkDao.deleteLinkById(id)

    suspend fun archiveLink(id: Long): Link? {
        val link = getLinkById(id) ?: return null
        linkDao.updateArchived(id, true)
        return link
    }

    suspend fun restoreArchivedLink(id: Long) = linkDao.updateArchived(id, false)

    suspend fun incrementOpenCount(id: Long) = linkDao.incrementOpenCount(id)
    suspend fun updateFavorite(id: Long, isFavorite: Boolean) =
        linkDao.updateFavorite(id, isFavorite)

    suspend fun updatePinned(id: Long, isPinned: Boolean) =
        linkDao.updatePinned(id, isPinned)

    fun getAllCategoriesFlow(): Flow<List<CategoryEntity>> = categoryDao.getAllCategories()

    suspend fun getCategoryByName(name: String): CategoryEntity? =
        categoryDao.getCategoryByName(name.trim().lowercase())

    suspend fun insertCategory(category: CategoryEntity): Long =
        categoryDao.insertCategory(category.copy(normalizedName = category.name.trim().lowercase()))

    suspend fun deleteCategory(id: Long) = categoryDao.deleteCategoryById(id)

    fun getAllTags(): Flow<List<TagEntity>> = tagDao.getAllTags()

    suspend fun getTagByName(name: String): TagEntity? =
        tagDao.getTagByName(name.trim().lowercase())

    suspend fun insertTag(tag: TagEntity): Long =
        tagDao.insertTag(tag.copy(normalizedName = tag.name.trim().lowercase()))

    suspend fun deleteTag(id: Long) = tagDao.deleteTagById(id)

    suspend fun insertAllLinks(links: List<Link>) {
        links.forEach { saveLink(it) }
    }

    suspend fun replaceAllLinks(links: List<Link>): ImportCommitResult {
        val prepared = prepareImport(links) ?: return ImportCommitResult.Rejected
        return try {
            database.withTransaction {
                linkDao.deleteAllLinks()
                prepared.forEach { link ->
                    check(saveLink(link.copy(id = 0)) is SaveLinkResult.Created)
                }
                ImportCommitResult.Applied(prepared.size)
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            ImportCommitResult.Rejected
        }
    }

    suspend fun mergeLinks(links: List<Link>): ImportCommitResult {
        val prepared = prepareImport(links) ?: return ImportCommitResult.Rejected
        var added = 0
        var duplicates = 0
        return try {
            database.withTransaction {
                prepared.forEach { link ->
                    when (saveLink(link.copy(id = 0))) {
                        is SaveLinkResult.Created -> added++
                        is SaveLinkResult.Duplicate -> duplicates++
                        else -> error("Prepared import record was rejected")
                    }
                }
            }
            ImportCommitResult.Applied(count = added, duplicates = duplicates)
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            ImportCommitResult.Rejected
        }
    }

    private fun prepareImport(links: List<Link>): List<Link>? {
        val canonicalUrls = mutableSetOf<String>()
        return links.map { link ->
            val normalized = UrlNormalizer.normalize(link.url)
            if (normalized !is UrlValidation.Valid ||
                !hasValidFields(link) ||
                !canonicalUrls.add(normalized.canonicalUrl)
            ) {
                return null
            }
            link.copy(url = normalized.displayUrl, canonicalUrl = normalized.canonicalUrl)
        }
    }

    private fun hasValidFields(link: Link): Boolean = link.title.isNotBlank() &&
        link.title.length <= UrlNormalizer.MAX_TITLE_LENGTH &&
        link.description.length <= UrlNormalizer.MAX_DESCRIPTION_LENGTH &&
        link.notes.length <= UrlNormalizer.MAX_NOTES_LENGTH &&
        link.category.trim().length <= UrlNormalizer.MAX_CATEGORY_LENGTH &&
        link.tags.size <= UrlNormalizer.MAX_TAGS_PER_LINK &&
        link.tags.all { it.isNotBlank() && it.length <= UrlNormalizer.MAX_TAG_LENGTH }

    private suspend fun ensureCategory(name: String) {
        val normalized = name.trim().lowercase()
        if (categoryDao.getCategoryByName(normalized) == null) {
            categoryDao.insertCategory(
                CategoryEntity(name = name.trim(), normalizedName = normalized),
            )
        }
    }

    private suspend fun synchronizeTags(linkId: Long, tags: List<String>) {
        tagDao.deleteTagCrossRefsForLink(linkId)
        val crossRefs = tags.mapNotNull { name ->
            val normalized = name.lowercase()
            val existing = tagDao.getTagByName(normalized)
            val tagId = existing?.id ?: tagDao.insertTag(
                TagEntity(name = name, normalizedName = normalized),
            ).takeIf { it > 0 } ?: tagDao.getTagByName(normalized)?.id
            tagId?.let { LinkTagCrossRef(linkId = linkId, tagId = it) }
        }
        tagDao.insertLinkTagCrossRefs(crossRefs)
    }

    private fun toModels(records: List<LinkWithTags>): List<Link> = records.map { it.toModel() }

    private fun LinkWithTags.toModel(): Link = Link.fromEntity(link).copy(
        tags = tagEntities.map(TagEntity::name).sortedBy(String::lowercase),
    )
}
