package com.hkm.linkbox.data.backup

import com.google.common.truth.Truth.assertThat
import com.hkm.linkbox.data.model.BackupData
import com.hkm.linkbox.data.model.BackupLink
import org.junit.Test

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

    private fun backupLink(title: String, url: String) = BackupLink(
        title = title,
        url = url,
        createdAt = 1,
        updatedAt = 1,
    )
}
