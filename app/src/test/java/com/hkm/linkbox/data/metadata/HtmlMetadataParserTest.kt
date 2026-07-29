package com.hkm.linkbox.data.metadata

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HtmlMetadataParserTest {
    @Test
    fun openGraphFieldsAndRelativeAssetsAreMappedIndependently() {
        val html = """
            <html>
              <head>
                <title>Fallback &amp; title</title>
                <meta content="Open Graph title" property="og:title">
                <meta content="A useful &amp; safe description" property="og:description">
                <meta content="/images/cover.png" property="og:image">
                <link sizes="32x32" href="/favicon.png" rel="icon">
              </head>
            </html>
        """.trimIndent()

        val result = HtmlMetadataParser.parse("https://example.com/articles/one", html)

        assertThat(result.title).isEqualTo("Open Graph title")
        assertThat(result.description).isEqualTo("A useful & safe description")
        assertThat(result.thumbnailUrl).isEqualTo("https://example.com/images/cover.png")
        assertThat(result.faviconUrl).isEqualTo("https://example.com/favicon.png")
    }

    @Test
    fun documentTitleAndOriginFaviconAreSafeFallbacks() {
        val result = HtmlMetadataParser.parse(
            baseUrl = "https://www.example.com/path",
            html = "<html><head><title>  Plain title  </title></head></html>",
        )

        assertThat(result.title).isEqualTo("Plain title")
        assertThat(result.thumbnailUrl).isEmpty()
        assertThat(result.faviconUrl).isEqualTo("https://www.example.com/favicon.ico")
    }
}
