package com.hkm.linkbox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hkm.linkbox.ui.LinkBoxApp
import com.hkm.linkbox.ui.MainViewModel
import com.hkm.linkbox.ui.navigation.AppEntryAction
import com.hkm.linkbox.ui.navigation.IntentParser
import com.hkm.linkbox.ui.theme.LinkBoxTheme

data class EntryEnvelope(
    val id: Long,
    val action: AppEntryAction,
)

class MainActivity : ComponentActivity() {
    private var nextEntryId = 0L
    private var pendingEntry by mutableStateOf<EntryEnvelope?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        acceptIntent(intent)

        setContent {
            val viewModel: MainViewModel = viewModel()
            val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
            val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()
            val reducedMotion by viewModel.reducedMotion.collectAsStateWithLifecycle()
            val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
            val darkTheme = when (darkMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            LinkBoxTheme(
                darkTheme = darkTheme,
                dynamicColor = dynamicColor,
                reducedMotion = reducedMotion,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    LinkBoxApp(
                        viewModel = viewModel,
                        entryEnvelope = pendingEntry,
                        hapticsEnabled = hapticsEnabled,
                        onEntryConsumed = { consumedId ->
                            if (pendingEntry?.id == consumedId) pendingEntry = null
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        acceptIntent(intent)
    }

    private fun acceptIntent(intent: Intent?) {
        val action = IntentParser.parse(intent) ?: return
        intent?.putExtra(IntentParser.EXTRA_CONSUMED, true)
        pendingEntry = EntryEnvelope(id = ++nextEntryId, action = action)
    }
}
