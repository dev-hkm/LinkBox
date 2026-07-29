package com.hkm.linkbox.ui.navigation

import android.content.Intent
import android.net.Uri
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class IntentParserTest {
    @Test
    fun sharedSentenceExtractsTheFirstHttpUrlWithoutTrailingPunctuation() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Read this: https://example.com/article?q=1, it is useful")
        }

        assertThat(IntentParser.parse(intent))
            .isEqualTo(AppEntryAction.AddUrl("https://example.com/article?q=1"))
    }

    @Test
    fun encodedLinkBoxDeepLinkIsDecodedExactlyOnce() {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("linkbox://add?url=https%3A%2F%2Fexample.com%2Fa%3Fx%3D1%26y%3D2"),
        )

        assertThat(IntentParser.parse(intent))
            .isEqualTo(AppEntryAction.AddUrl("https://example.com/a?x=1&y=2"))
    }

    @Test
    fun launcherShortcutMapsToAStableTopLevelAction() {
        val intent = Intent(Intent.ACTION_MAIN).putExtra("shortcut_action", "favorites")

        assertThat(IntentParser.parse(intent)).isEqualTo(AppEntryAction.OpenFavorites)
    }

    @Test
    fun shortcutDeepLinksMapWithoutRelyingOnIntentExtras() {
        val expected = mapOf(
            "linkbox://add" to AppEntryAction.AddBlank,
            "linkbox://search" to AppEntryAction.OpenSearch,
            "linkbox://favorites" to AppEntryAction.OpenFavorites,
            "linkbox://recent" to AppEntryAction.OpenRecent,
        )

        expected.forEach { (uri, action) ->
            assertThat(IntentParser.parse(Intent(Intent.ACTION_VIEW, Uri.parse(uri))))
                .isEqualTo(action)
        }
    }

    @Test
    fun invalidOrAlreadyConsumedIntentDoesNothing() {
        assertThat(IntentParser.parse(Intent(Intent.ACTION_SEND).apply { type = "image/png" })).isNull()
        assertThat(
            IntentParser.parse(
                Intent(Intent.ACTION_MAIN).putExtra(IntentParser.EXTRA_CONSUMED, true),
            ),
        ).isNull()
    }
}
