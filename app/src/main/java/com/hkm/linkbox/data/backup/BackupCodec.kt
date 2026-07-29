package com.hkm.linkbox.data.backup

import com.hkm.linkbox.data.model.BackupData
import com.hkm.linkbox.data.model.BackupLink
import com.hkm.linkbox.domain.url.UrlNormalizer
import com.hkm.linkbox.domain.url.UrlValidation
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface BackupDecodeResult {
    data class Success(val data: BackupData) : BackupDecodeResult
    data class Failure(val error: BackupError) : BackupDecodeResult
}

enum class BackupError {
    TooLarge,
    Malformed,
    UnsupportedVersion,
    TooManyLinks,
}

data class ImportPreview(
    val valid: List<BackupLink>,
    val duplicates: List<BackupLink>,
    val rejected: List<BackupLink>,
) {
    val total: Int get() = valid.size + duplicates.size + rejected.size
}

object BackupCodec {
    const val CURRENT_VERSION = 2
    const val MAX_BACKUP_CHARS = 5 * 1024 * 1024
    const val MAX_LINKS = 20_000

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
        prettyPrint = true
    }

    fun encode(data: BackupData): String = json.encodeToString(data)

    fun decode(raw: String): BackupDecodeResult {
        if (raw.length > MAX_BACKUP_CHARS) {
            return BackupDecodeResult.Failure(BackupError.TooLarge)
        }
        val data = try {
            json.decodeFromString<BackupData>(raw)
        } catch (_: SerializationException) {
            return BackupDecodeResult.Failure(BackupError.Malformed)
        } catch (_: IllegalArgumentException) {
            return BackupDecodeResult.Failure(BackupError.Malformed)
        }
        if (data.version !in 1..CURRENT_VERSION) {
            return BackupDecodeResult.Failure(BackupError.UnsupportedVersion)
        }
        if (data.links.size > MAX_LINKS) {
            return BackupDecodeResult.Failure(BackupError.TooManyLinks)
        }
        return BackupDecodeResult.Success(data)
    }

    fun preview(
        data: BackupData,
        existingCanonicalUrls: Set<String>,
    ): ImportPreview {
        val existing = existingCanonicalUrls.toHashSet()
        val seenInFile = mutableSetOf<String>()
        val valid = mutableListOf<BackupLink>()
        val duplicates = mutableListOf<BackupLink>()
        val rejected = mutableListOf<BackupLink>()

        data.links.forEach { link ->
            val validation = UrlNormalizer.normalize(link.url)
            val hasInvalidFields = link.title.isBlank() ||
                link.title.length > UrlNormalizer.MAX_TITLE_LENGTH ||
                link.description.length > UrlNormalizer.MAX_DESCRIPTION_LENGTH ||
                link.notes.length > UrlNormalizer.MAX_NOTES_LENGTH ||
                link.tags.any { it.isBlank() || it.length > UrlNormalizer.MAX_TAG_LENGTH }

            if (validation !is UrlValidation.Valid || hasInvalidFields) {
                rejected += link
                return@forEach
            }

            val normalized = link.copy(
                title = link.title.trim(),
                url = validation.displayUrl,
                canonicalUrl = validation.canonicalUrl,
                category = link.category.trim().ifBlank { "Other" },
                tags = link.tags.map(String::trim).distinctBy { it.lowercase() },
            )
            if (validation.canonicalUrl in existing ||
                !seenInFile.add(validation.canonicalUrl)
            ) {
                duplicates += normalized
            } else {
                valid += normalized
            }
        }

        return ImportPreview(valid = valid, duplicates = duplicates, rejected = rejected)
    }
}
