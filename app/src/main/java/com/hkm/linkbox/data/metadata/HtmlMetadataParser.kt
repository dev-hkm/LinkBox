package com.hkm.linkbox.data.metadata

import com.hkm.linkbox.domain.url.UrlNormalizer
import com.hkm.linkbox.domain.url.UrlValidation
import com.hkm.linkbox.util.UrlMetadata
import org.jsoup.Jsoup
import java.net.URI

object HtmlMetadataParser {
    fun parse(baseUrl: String, html: String): UrlMetadata {
        val document = Jsoup.parse(html, baseUrl)
        val title = document.selectFirst("meta[property=og:title]")
            ?.attr("content")
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: document.title().trim()
        val description = document.selectFirst("meta[property=og:description]")
            ?.attr("content")
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: document.selectFirst("meta[name=description]")
                ?.attr("content")
                ?.trim()
                .orEmpty()
        val thumbnail = document.selectFirst("meta[property=og:image]")
            ?.absUrl("content")
            ?.takeIf(::isSafeHttpUrl)
            .orEmpty()
        val favicon = document.selectFirst("link[rel~=(?i)^(shortcut\\s+icon|icon)$]")
            ?.absUrl("href")
            ?.takeIf(::isSafeHttpUrl)
            ?: originFavicon(baseUrl)

        return UrlMetadata(
            title = title.take(UrlNormalizer.MAX_TITLE_LENGTH),
            description = description.take(UrlNormalizer.MAX_DESCRIPTION_LENGTH),
            faviconUrl = favicon,
            thumbnailUrl = thumbnail,
        )
    }

    private fun originFavicon(baseUrl: String): String = runCatching {
        val uri = URI(baseUrl)
        URI(uri.scheme, null, uri.host, uri.port, "/favicon.ico", null, null).toASCIIString()
    }.getOrDefault("")

    private fun isSafeHttpUrl(url: String): Boolean =
        UrlNormalizer.normalize(url) is UrlValidation.Valid
}
