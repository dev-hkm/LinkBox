package com.hkm.linkbox.util

import com.hkm.linkbox.data.metadata.MetadataClient
import java.net.URI

data class UrlMetadata(
    val title: String = "",
    val description: String = "",
    val faviconUrl: String = "",
    val thumbnailUrl: String = "",
)

object UrlMetadataFetcher {
    private val client = MetadataClient()

    suspend fun fetch(url: String): UrlMetadata = client.fetch(url)
}

fun String.extractDomain(): String = try {
    URI(this).host?.removePrefix("www.").orEmpty()
} catch (_: Exception) {
    ""
}

fun Long.toRelativeTime(): String {
    val diff = (System.currentTimeMillis() - this).coerceAtLeast(0)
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
