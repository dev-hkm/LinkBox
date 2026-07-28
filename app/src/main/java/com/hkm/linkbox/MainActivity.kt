package com.hkm.linkbox

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hkm.linkbox.ui.LinkBoxNavHost
import com.hkm.linkbox.ui.MainViewModel
import com.hkm.linkbox.ui.theme.LinkBoxTheme

class MainActivity : ComponentActivity() {

    private var sharedUrlState = mutableStateOf<String?>(null)
    private var shortcutActionState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Process initial intent
        processIntent(intent)

        setContent {
            val viewModel: MainViewModel = viewModel()
            val darkMode by viewModel.darkMode.collectAsState()
            val dynamicColor by viewModel.dynamicColor.collectAsState()

            val darkTheme = when (darkMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            // Observe intent changes
            val sharedUrl by sharedUrlState
            val shortcutAction by shortcutActionState

            LinkBoxTheme(
                darkTheme = darkTheme,
                dynamicColor = dynamicColor
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(
                        viewModel = viewModel,
                        sharedUrl = sharedUrl,
                        shortcutAction = shortcutAction,
                        onShortcutConsumed = { shortcutActionState.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Clear existing shortcuts to avoid re-triggering on rotation
        shortcutActionState.value = null
        sharedUrlState.value = null
        processIntent(intent)
    }

    private fun processIntent(intent: Intent?) {
        if (intent == null) return

        when (intent.action) {
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    if (text != null) {
                        sharedUrlState.value = extractUrl(text)
                    }
                }
            }
            Intent.ACTION_VIEW -> {
                val data: Uri? = intent.data
                if (data != null && data.scheme == "linkbox") {
                    // Deep link: linkbox://add?url=<encoded_url>
                    val url = data.getQueryParameter("url")
                    if (url != null) {
                        sharedUrlState.value = url
                    } else {
                        // linkbox://add without url param — just open Add Link
                        shortcutActionState.value = "add_link"
                    }
                } else if (data != null && (data.scheme == "http" || data.scheme == "https")) {
                    // Direct URL deep link
                    sharedUrlState.value = data.toString()
                } else {
                    // Check for shortcut extra
                    val shortcut = intent.getStringExtra("shortcut_action")
                    if (shortcut != null) {
                        shortcutActionState.value = shortcut
                    }
                }
            }
            Intent.ACTION_MAIN -> {
                // Check for shortcut extra (launched from shortcut)
                val shortcut = intent.getStringExtra("shortcut_action")
                if (shortcut != null) {
                    shortcutActionState.value = shortcut
                }
            }
        }
    }

    /**
     * Extract URL from shared text. Handles cases where user shares
     * both a URL and some text — extracts just the URL.
     */
    private fun extractUrl(text: String): String {
        val urlRegex = Regex(
            """https?://[^\s]+""",
            RegexOption.IGNORE_CASE
        )
        val match = urlRegex.find(text)
        return match?.value ?: text
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    sharedUrl: String? = null,
    shortcutAction: String? = null,
    onShortcutConsumed: () -> Unit = {}
) {
    val navController = androidx.navigation.compose.rememberNavController()
    var selectedTab by remember { mutableStateOf(0) }

    // Handle shortcut actions — navigate to appropriate screen
    LaunchedEffect(shortcutAction) {
        when (shortcutAction) {
            "add_link" -> {
                navController.navigate(com.hkm.linkbox.ui.Screen.AddLink.route)
                onShortcutConsumed()
            }
            "search" -> {
                navController.navigate(com.hkm.linkbox.ui.Screen.Home.route)
                onShortcutConsumed()
            }
            "favorites" -> {
                viewModel.setFilter(com.hkm.linkbox.data.model.FilterOption.FAVORITE)
                navController.navigate(com.hkm.linkbox.ui.Screen.Home.route)
                onShortcutConsumed()
            }
            "recent" -> {
                viewModel.setFilter(com.hkm.linkbox.data.model.FilterOption.RECENTLY_OPENED)
                navController.navigate(com.hkm.linkbox.ui.Screen.Home.route)
                onShortcutConsumed()
            }
            else -> {}
        }
    }

    val tabs = listOf(
        TabItem("Home", Icons.Outlined.Home),
        TabItem("Statistics", Icons.Outlined.BarChart),
        TabItem("Settings", Icons.Outlined.Settings)
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            when (index) {
                                0 -> navController.navigate(com.hkm.linkbox.ui.Screen.Home.route) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                                1 -> navController.navigate(com.hkm.linkbox.ui.Screen.Statistics.route) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                                2 -> navController.navigate(com.hkm.linkbox.ui.Screen.Settings.route) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LinkBoxNavHost(
                navController = navController,
                viewModel = viewModel,
                sharedLinkUrl = sharedUrl
            )
        }
    }
}

data class TabItem(
    val label: String,
    val icon: ImageVector
)
