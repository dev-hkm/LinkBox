package com.hkm.linkbox.data.metadata

import com.hkm.linkbox.domain.url.UrlNormalizer
import com.hkm.linkbox.domain.url.UrlValidation
import com.hkm.linkbox.util.UrlMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

class MetadataClient {
    suspend fun fetch(inputUrl: String): UrlMetadata = withContext(Dispatchers.IO) {
        val validation = UrlNormalizer.normalize(inputUrl)
        if (validation !is UrlValidation.Valid) return@withContext UrlMetadata()

        runCatching { fetchFollowingRedirects(validation.displayUrl) }
            .getOrElse { UrlMetadata() }
    }

    private fun fetchFollowingRedirects(initialUrl: String): UrlMetadata {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS + 1) { redirectCount ->
            val destination = UrlNormalizer.normalize(currentUrl)
            if (destination !is UrlValidation.Valid) return UrlMetadata()
            val destinationHost = URI(destination.displayUrl).host ?: return UrlMetadata()
            if (!NetworkAddressPolicy.resolvesToPublicInternet(destinationHost)) {
                return UrlMetadata()
            }
            currentUrl = destination.displayUrl
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "text/html,application/xhtml+xml")
            }
            try {
                when (connection.responseCode) {
                    in 200..299 -> {
                        val contentType = connection.contentType.orEmpty().lowercase()
                        if (contentType.isNotBlank() &&
                            !contentType.startsWith("text/html") &&
                            !contentType.startsWith("application/xhtml+xml")
                        ) {
                            return fallback(currentUrl)
                        }
                        val html = connection.inputStream.use(::readBoundedUtf8)
                        return sanitizeAssets(HtmlMetadataParser.parse(currentUrl, html))
                    }
                    in 300..399 -> {
                        if (redirectCount >= MAX_REDIRECTS) return fallback(currentUrl)
                        val location = connection.getHeaderField("Location")
                            ?: return fallback(currentUrl)
                        val resolved = URI(currentUrl).resolve(location).toString()
                        val validation = UrlNormalizer.normalize(resolved)
                        if (validation !is UrlValidation.Valid) return fallback(currentUrl)
                        currentUrl = validation.displayUrl
                    }
                    else -> return fallback(currentUrl)
                }
            } finally {
                connection.disconnect()
            }
        }
        return fallback(currentUrl)
    }

    private fun readBoundedUtf8(input: java.io.InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            val accepted = minOf(read, MAX_HTML_BYTES - total)
            if (accepted > 0) output.write(buffer, 0, accepted)
            total += read
            if (total >= MAX_HTML_BYTES) break
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private fun fallback(url: String): UrlMetadata {
        val favicon = runCatching {
            val uri = URI(url)
            URI(uri.scheme, null, uri.host, uri.port, "/favicon.ico", null, null).toASCIIString()
        }.getOrDefault("")
        return UrlMetadata(faviconUrl = publicAssetUrlOrEmpty(favicon))
    }

    private fun sanitizeAssets(metadata: UrlMetadata): UrlMetadata = metadata.copy(
        faviconUrl = publicAssetUrlOrEmpty(metadata.faviconUrl),
        thumbnailUrl = publicAssetUrlOrEmpty(metadata.thumbnailUrl),
    )

    private fun publicAssetUrlOrEmpty(url: String): String {
        if (url.isBlank()) return ""
        val validation = UrlNormalizer.normalize(url)
        if (validation !is UrlValidation.Valid) return ""
        val host = runCatching { URI(validation.displayUrl).host }.getOrNull() ?: return ""
        return validation.displayUrl.takeIf {
            NetworkAddressPolicy.resolvesToPublicInternet(host)
        }.orEmpty()
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 5_000
        const val READ_TIMEOUT_MS = 5_000
        const val MAX_REDIRECTS = 3
        const val MAX_HTML_BYTES = 512 * 1024
        const val USER_AGENT = "LinkBox/2.0 (Android; metadata preview)"
    }
}
