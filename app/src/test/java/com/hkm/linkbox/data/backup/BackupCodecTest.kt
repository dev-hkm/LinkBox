package com.hkm.linkbox.data.backup

import com.google.common.truth.Truth.assertThat
import com.hkm.linkbox.data.model.BackupData
import com.hkm.linkbox.data.model.BackupLink
import org.junit.Test
import java.io.ByteArrayInputStream

class BackupCodecTest {
    @Test
    fun versionTwoRoundTripPreservesDurableFields() {
        val source = BackupData(
            version = BackupCodec.CURRENT_VERSION,
            exportDate = 1234,
            appVersion = "2.0.0",
            links = listOf(
                BackupLink(
                    title = "Compose",
                    url = "https://developer.android.com/compose/",
                    canonicalUrl = "https://developer.android.com/compose",
                    tags = listOf("Android", "UI,UX"),
                    isFavorite = true,
                    isArchived = true,
                    createdAt = 10,
                    updatedAt = 20,
                ),
            ),
            categories = listOf("Study"),
            tags = listOf("Android", "UI,UX"),
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(source))

        assertThat(decoded).isEqualTo(BackupDecodeResult.Success(source))
    }

    @Test
    fun futureBackupVersionIsRejected() {
        val json = """{"version":999,"exportDate":1,"links":[]}"""

        assertThat(BackupCodec.decode(json))
            .isEqualTo(BackupDecodeResult.Failure(BackupError.UnsupportedVersion))
    }

    @Test
    fun malformedAndOversizedBackupsAreRejected() {
        assertThat(BackupCodec.decode("not json"))
            .isEqualTo(BackupDecodeResult.Failure(BackupError.Malformed))

        val oversized = "x".repeat(BackupCodec.MAX_BACKUP_CHARS + 1)
        assertThat(BackupCodec.decode(oversized))
            .isEqualTo(BackupDecodeResult.Failure(BackupError.TooLarge))
    }

    @Test
    fun inputStreamDecodeUsesTheSameValidationWithoutLoadingPastTheLimit() {
        val valid = BackupData(
            version = BackupCodec.CURRENT_VERSION,
            exportDate = 42,
            links = listOf(backupLink("Stream", "https://example.com/stream")),
        )

        val decoded = BackupCodec.decode(
            ByteArrayInputStream(BackupCodec.encode(valid).toByteArray(Charsets.UTF_8)),
        )
        val oversized = BackupCodec.decode(
            ByteArrayInputStream(
                ByteArray(BackupCodec.MAX_BACKUP_CHARS + 1) { 'x'.code.toByte() },
            ),
        )

        assertThat(decoded).isEqualTo(BackupDecodeResult.Success(valid))
        assertThat(oversized)
            .isEqualTo(BackupDecodeResult.Failure(BackupError.TooLarge))
    }

    @Test
    fun previewSeparatesValidDuplicateAndRejectedRecords() {
        val data = BackupData(
            version = BackupCodec.CURRENT_VERSION,
            exportDate = 1,
            links = listOf(
                backupLink("New", "example.com/new"),
                backupLink("Duplicate", "https://example.com/existing/"),
                backupLink("Broken", "javascript:alert(1)"),
                backupLink("Duplicate inside file", "https://example.com/new/"),
            ),
        )

        val preview = BackupCodec.preview(
            data = data,
            existingCanonicalUrls = setOf("https://example.com/existing"),
        )

        assertThat(preview.valid.map { it.title }).containsExactly("New")
        assertThat(preview.duplicates.map { it.title })
            .containsExactly("Duplicate", "Duplicate inside file")
        assertThat(preview.rejected.map { it.title }).containsExactly("Broken")
    }

    @Test
    fun previewRejectsOversizedOrganizationFields() {
        val data = BackupData(
            version = BackupCodec.CURRENT_VERSION,
            links = listOf(
                backupLink("Huge category", "https://example.com/category").copy(
                    category = "x".repeat(81),
                ),
                backupLink("Too many tags", "https://example.com/tags").copy(
                    tags = List(65) { "tag-$it" },
                ),
            ),
        )

        val preview = BackupCodec.preview(data, emptySet())

        assertThat(preview.valid).isEmpty()
        assertThat(preview.rejected.map { it.title })
            .containsExactly("Huge category", "Too many tags")
    }

    @Test
    fun previewClearsUnsafeArtworkWithoutDiscardingTheSavedLink() {
        val data = BackupData(
            version = BackupCodec.CURRENT_VERSION,
            links = listOf(
                backupLink("Safe link", "https://example.com/article").copy(
                    faviconUrl = "javascript:alert(1)",
                    thumbnailUrl = "http://127.0.0.1/private.png",
                    colorLabel = "Blue",
                ),
            ),
        )

        val preview = BackupCodec.preview(data, emptySet())

        assertThat(preview.valid).hasSize(1)
        assertThat(preview.valid.single().faviconUrl).isEmpty()
        assertThat(preview.valid.single().thumbnailUrl).isEmpty()
        assertThat(preview.valid.single().colorLabel).isEqualTo("BLUE")
    }

    private fun backupLink(title: String, url: String) = BackupLink(
        title = title,
        url = url,
        createdAt = 1,
        updatedAt = 1,
    )
}
