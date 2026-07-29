package com.hkm.linkbox.data.backup

import com.hkm.linkbox.data.model.BackupData
import com.hkm.linkbox.data.model.BackupLink
import com.hkm.linkbox.data.model.ColorLabel
import com.hkm.linkbox.data.metadata.NetworkAddressPolicy
import com.hkm.linkbox.domain.url.UrlNormalizer
import com.hkm.linkbox.domain.url.UrlValidation
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.URI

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

    fun decode(input: InputStream): BackupDecodeResult = try {
        val output = ByteArrayOutputStream(DEFAULT_BUFFER_SIZE)
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var remaining = MAX_BACKUP_CHARS + 1

        while (remaining > 0) {
            val bytesRead = input.read(buffer, 0, minOf(buffer.size, remaining))
            if (bytesRead == -1) break
            if (bytesRead == 0) continue
            output.write(buffer, 0, bytesRead)
            remaining -= bytesRead
        }

        if (output.size() > MAX_BACKUP_CHARS) {
            BackupDecodeResult.Failure(BackupError.TooLarge)
        } else {
            decode(output.toByteArray().toString(Charsets.UTF_8))
        }
    } catch (_: IOException) {
        BackupDecodeResult.Failure(BackupError.Malformed)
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
                link.category.trim().length > UrlNormalizer.MAX_CATEGORY_LENGTH ||
                link.tags.size > UrlNormalizer.MAX_TAGS_PER_LINK ||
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
                colorLabel = ColorLabel.fromStored(link.colorLabel).name,
                faviconUrl = safeArtworkUrl(link.faviconUrl),
                thumbnailUrl = safeArtworkUrl(link.thumbnailUrl),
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

    private fun safeArtworkUrl(url: String): String {
        if (url.isBlank()) return ""
        val validation = UrlNormalizer.normalize(url)
        if (validation !is UrlValidation.Valid) return ""
        val host = runCatching { URI(validation.displayUrl).host }.getOrNull() ?: return ""
        return validation.displayUrl.takeIf {
            NetworkAddressPolicy.isPotentiallyPublicHost(host)
        }.orEmpty()
    }
}
