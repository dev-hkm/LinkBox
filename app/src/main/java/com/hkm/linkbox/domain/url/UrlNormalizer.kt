package com.hkm.linkbox.domain.url

import java.net.IDN
import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

sealed interface UrlValidation {
    data class Valid(
        val displayUrl: String,
        val canonicalUrl: String,
        val host: String,
    ) : UrlValidation

    data class Invalid(val error: UrlError) : UrlValidation
}

enum class UrlError {
    Empty,
    TooLong,
    UnsupportedScheme,
    MissingHost,
    Malformed,
}

object UrlNormalizer {
    const val MAX_URL_LENGTH = 4_096
    const val MAX_TITLE_LENGTH = 300
    const val MAX_DESCRIPTION_LENGTH = 2_000
    const val MAX_NOTES_LENGTH = 10_000
    const val MAX_TAG_LENGTH = 64
    const val MAX_CATEGORY_LENGTH = 80
    const val MAX_TAGS_PER_LINK = 64

    private val schemePattern = Regex("^([A-Za-z][A-Za-z0-9+.-]*):")

    fun normalize(input: String): UrlValidation {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return UrlValidation.Invalid(UrlError.Empty)
        if (trimmed.length > MAX_URL_LENGTH) return UrlValidation.Invalid(UrlError.TooLong)

        val declaredScheme = schemePattern.find(trimmed)?.groupValues?.getOrNull(1)
        if (declaredScheme != null &&
            declaredScheme.lowercase(Locale.ROOT) !in setOf("http", "https")
        ) {
            return UrlValidation.Invalid(UrlError.UnsupportedScheme)
        }

        val candidate = if (declaredScheme == null) "https://$trimmed" else trimmed
        val parsed = try {
            URI(candidate).normalize()
        } catch (_: URISyntaxException) {
            return UrlValidation.Invalid(UrlError.Malformed)
        }

        val scheme = parsed.scheme?.lowercase(Locale.ROOT)
            ?: return UrlValidation.Invalid(UrlError.UnsupportedScheme)
        if (scheme != "http" && scheme != "https") {
            return UrlValidation.Invalid(UrlError.UnsupportedScheme)
        }
        if (parsed.rawUserInfo != null) {
            return UrlValidation.Invalid(UrlError.Malformed)
        }

        val parsedHost = parsed.host?.takeIf { it.isNotBlank() }
            ?: return UrlValidation.Invalid(UrlError.MissingHost)
        val host = try {
            IDN.toASCII(parsedHost.lowercase(Locale.ROOT), IDN.USE_STD3_ASCII_RULES)
        } catch (_: IllegalArgumentException) {
            return UrlValidation.Invalid(UrlError.Malformed)
        }

        val port = when {
            scheme == "https" && parsed.port == 443 -> -1
            scheme == "http" && parsed.port == 80 -> -1
            else -> parsed.port
        }
        val displayPath = parsed.path.orEmpty().ifEmpty { "/" }
        val canonicalPath = displayPath.trimEnd('/').takeUnless { it.isNullOrEmpty() }.orEmpty()

        return try {
            val display = URI(
                scheme,
                parsed.userInfo,
                host,
                port,
                displayPath,
                parsed.query,
                null,
            ).toASCIIString()
            val canonical = URI(
                scheme,
                parsed.userInfo,
                host,
                port,
                canonicalPath,
                parsed.query,
                null,
            ).toASCIIString()

            UrlValidation.Valid(
                displayUrl = display,
                canonicalUrl = canonical,
                host = host.removePrefix("www."),
            )
        } catch (_: URISyntaxException) {
            UrlValidation.Invalid(UrlError.Malformed)
        }
    }
}
