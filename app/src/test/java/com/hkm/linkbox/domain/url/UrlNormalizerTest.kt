package com.hkm.linkbox.domain.url

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class UrlNormalizerTest {
    @Test
    fun missingSchemeGetsHttps() {
        val result = UrlNormalizer.normalize("example.com/docs")

        assertThat(result).isEqualTo(
            UrlValidation.Valid(
                displayUrl = "https://example.com/docs",
                canonicalUrl = "https://example.com/docs",
                host = "example.com",
            ),
        )
    }

    @Test
    fun canonicalFormNormalizesHostPortFragmentAndDotSegments() {
        val result = UrlNormalizer.normalize(" HTTPS://WWW.Example.COM:443/a/../b/#section ")

        assertThat(result).isEqualTo(
            UrlValidation.Valid(
                displayUrl = "https://www.example.com/b/",
                canonicalUrl = "https://www.example.com/b",
                host = "example.com",
            ),
        )
    }

    @Test
    fun queryIsPreservedBecauseItCanIdentifyDifferentContent() {
        val result = UrlNormalizer.normalize("http://example.com:80/?page=2#top")

        assertThat(result).isEqualTo(
            UrlValidation.Valid(
                displayUrl = "http://example.com/?page=2",
                canonicalUrl = "http://example.com?page=2",
                host = "example.com",
            ),
        )
    }

    @Test
    fun blankInputIsRejected() {
        assertThat(UrlNormalizer.normalize("  "))
            .isEqualTo(UrlValidation.Invalid(UrlError.Empty))
    }

    @Test
    fun unsupportedSchemesAreRejected() {
        assertThat(UrlNormalizer.normalize("javascript:alert(1)"))
            .isEqualTo(UrlValidation.Invalid(UrlError.UnsupportedScheme))
        assertThat(UrlNormalizer.normalize("ftp://example.com/file"))
            .isEqualTo(UrlValidation.Invalid(UrlError.UnsupportedScheme))
    }

    @Test
    fun embeddedCredentialsAreRejected() {
        assertThat(UrlNormalizer.normalize("https://user:password@example.com/private"))
            .isEqualTo(UrlValidation.Invalid(UrlError.Malformed))
    }

    @Test
    fun malformedHostIsRejected() {
        assertThat(UrlNormalizer.normalize("https://exa mple.com"))
            .isEqualTo(UrlValidation.Invalid(UrlError.Malformed))
        assertThat(UrlNormalizer.normalize("https:///missing-host"))
            .isEqualTo(UrlValidation.Invalid(UrlError.MissingHost))
    }

    @Test
    fun overlongInputIsRejectedBeforeParsing() {
        val input = "https://example.com/" + "a".repeat(UrlNormalizer.MAX_URL_LENGTH)

        assertThat(UrlNormalizer.normalize(input))
            .isEqualTo(UrlValidation.Invalid(UrlError.TooLong))
    }
}
