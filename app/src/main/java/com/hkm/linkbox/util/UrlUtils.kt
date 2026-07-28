package com.hkm.linkbox.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class UrlMetadata(
    val title: String = "",
    val description: String = "",
    val faviconUrl: String = "",
    val thumbnailUrl: String = ""
)

object UrlMetadataFetcher {
    private const val TIMEOUT = 5000

    suspend fun fetch(url: String): UrlMetadata = withContext(Dispatchers.IO) {
        try {
            val uri = URI(url)
            val domain = uri.host?.removePrefix("www.") ?: ""

            val faviconUrl = "https://www.google.com/s2/favicons?domain=$domain&sz=128"

            val metadata = try {
                fetchHtmlMetadata(url)
            } catch (_: Exception) {
                null
            }

            if (metadata != null) {
                UrlMetadata(
                    title = metadata.first,
                    description = metadata.second,
                    faviconUrl = metadata.third.ifBlank { faviconUrl },
                    thumbnailUrl = metadata.third
                )
            } else {
                UrlMetadata(faviconUrl = faviconUrl)
            }
        } catch (_: Exception) {
            try {
                val domain = URI(url).host?.removePrefix("www.")
                if (domain != null) {
                    UrlMetadata(faviconUrl = "https://www.google.com/s2/favicons?domain=$domain&sz=128")
                } else {
                    UrlMetadata()
                }
            } catch (_: Exception) {
                UrlMetadata()
            }
        }
    }

    private fun fetchHtmlMetadata(url: String): Triple<String, String, String>? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT
            readTimeout = TIMEOUT
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
            setRequestProperty("Accept", "text/html")
            instanceFollowRedirects = true
        }
        try {
            if (conn.responseCode !in 200..299) return null
            val html = conn.inputStream.bufferedReader().use { it.readText().take(100_000) }

            val title = extractPattern(html, """<title[^>]*>([^<]+)</title>""")
                ?: extractPattern(html, """<meta\s+property\s*=\s*"og:title"\s+content\s*=\s*"([^"]+)"""")
                ?: ""

            val description = extractPattern(html, """<meta\s+name\s*=\s*"description"\s+content\s*=\s*"([^"]+)"""")
                ?: extractPattern(html, """<meta\s+property\s*=\s*"og:description"\s+content\s*=\s*"([^"]+)"""")
                ?: ""

            var thumbnail = extractPattern(html, """<meta\s+property\s*=\s*"og:image"\s+content\s*=\s*"([^"]+)"""")
                ?: ""
            if (thumbnail.isNotBlank()) {
                thumbnail = resolveUrl(url, thumbnail)
            }

            return Triple(title, description, thumbnail)
        } finally {
            conn.disconnect()
        }
    }

    private fun extractPattern(html: String, pattern: String): String? {
        return Regex(pattern, RegexOption.IGNORE_CASE).find(html)?.groupValues?.getOrNull(1)?.trim()?.let {
            it.replace("&amp;", "&")
                .replace("&#39;", "'")
                .replace("&quot;", "\"")
                .replace("&nbsp;", " ")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
        }
    }

    private fun resolveUrl(baseUrl: String, relativeUrl: String): String {
        return try {
            URL(URL(baseUrl), relativeUrl).toString()
        } catch (_: Exception) {
            if (relativeUrl.startsWith("http://") || relativeUrl.startsWith("https://")) {
                relativeUrl
            } else {
                baseUrl.trimEnd('/') + "/" + relativeUrl.trimStart('/')
            }
        }
    }
}

fun String.extractDomain(): String {
    return try {
        val uri = URI(this)
        uri.host?.removePrefix("www.") ?: ""
    } catch (_: Exception) {
        ""
    }
}

fun Long.toRelativeTime(): String {
    val now = System.currentTimeMillis()
    val diff = now - this
    return when {
        diff < 60_000 -> "Just now"
        diff < 3_600_000 -> "${(diff / 60_000).toInt()}m ago"
        diff < 86_400_000 -> "${(diff / 3_600_000).toInt()}h ago"
        diff < 604_800_000 -> "${(diff / 86_400_000).toInt()}d ago"
        diff < 2_592_000_000 -> "${(diff / 604_800_000).toInt()}w ago"
        diff < 31_536_000_000 -> "${(diff / 2_592_000_000).toInt()}mo ago"
        else -> "${(diff / 31_536_000_000).toInt()}y ago"
    }
}
