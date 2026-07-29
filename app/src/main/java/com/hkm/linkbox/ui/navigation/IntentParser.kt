package com.hkm.linkbox.ui.navigation

import android.content.Intent
import com.hkm.linkbox.domain.url.UrlNormalizer
import com.hkm.linkbox.domain.url.UrlValidation

sealed interface AppEntryAction {
    data class AddUrl(val url: String) : AppEntryAction
    data object AddBlank : AppEntryAction
    data object OpenSearch : AppEntryAction
    data object OpenFavorites : AppEntryAction
    data object OpenRecent : AppEntryAction
}

object IntentParser {
    const val EXTRA_CONSUMED = "com.hkm.linkbox.extra.INTENT_CONSUMED"
    private const val EXTRA_SHORTCUT_ACTION = "shortcut_action"
    private val httpUrlPattern = Regex("https?://[^\\s<>\"']+", RegexOption.IGNORE_CASE)

    fun parse(intent: Intent?): AppEntryAction? {
        if (intent == null || intent.getBooleanExtra(EXTRA_CONSUMED, false)) return null
        return when (intent.action) {
            Intent.ACTION_SEND -> parseSharedText(intent)
            Intent.ACTION_VIEW -> parseViewedUri(intent)
            Intent.ACTION_MAIN -> parseShortcut(intent.getStringExtra(EXTRA_SHORTCUT_ACTION))
            else -> null
        }
    }

    private fun parseSharedText(intent: Intent): AppEntryAction? {
        if (intent.type != "text/plain") return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        if (text.isBlank()) return null
        val extracted = httpUrlPattern.find(text)?.value
            ?.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}')
            ?: text
        return if (UrlNormalizer.normalize(extracted) is UrlValidation.Valid) {
            AppEntryAction.AddUrl(extracted)
        } else {
            null
        }
    }

    private fun parseViewedUri(intent: Intent): AppEntryAction? {
        val data = intent.data ?: return parseShortcut(intent.getStringExtra(EXTRA_SHORTCUT_ACTION))
        return when (data.scheme?.lowercase()) {
            "linkbox" -> when (data.host?.lowercase()) {
                "add" -> data.getQueryParameter("url")
                    ?.takeIf(String::isNotBlank)
                    ?.let(AppEntryAction::AddUrl)
                    ?: AppEntryAction.AddBlank
                "search" -> AppEntryAction.OpenSearch
                "favorites" -> AppEntryAction.OpenFavorites
                "recent" -> AppEntryAction.OpenRecent
                else -> null
            }
            "http", "https" -> AppEntryAction.AddUrl(data.toString())
            else -> parseShortcut(intent.getStringExtra(EXTRA_SHORTCUT_ACTION))
        }
    }

    private fun parseShortcut(shortcut: String?): AppEntryAction? = when (shortcut) {
        "add_link" -> AppEntryAction.AddBlank
        "search" -> AppEntryAction.OpenSearch
        "favorites" -> AppEntryAction.OpenFavorites
        "recent" -> AppEntryAction.OpenRecent
        else -> null
    }
}
