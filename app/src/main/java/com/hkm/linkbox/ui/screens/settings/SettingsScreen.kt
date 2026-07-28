package com.hkm.linkbox.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hkm.linkbox.data.model.BackupData
import com.hkm.linkbox.data.model.toBackupLink
import com.hkm.linkbox.data.model.toLink
import com.hkm.linkbox.ui.MainViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val dynamicColor by viewModel.dynamicColor.collectAsState()
    val darkMode by viewModel.darkMode.collectAsState()
    val defaultView by viewModel.defaultView.collectAsState()
    val defaultSort by viewModel.defaultSort.collectAsState()

    var expandedDarkMode by remember { mutableStateOf(false) }
    var expandedDefaultView by remember { mutableStateOf(false) }
    var expandedDefaultSort by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var pendingImportLinks by remember { mutableStateOf<List<com.hkm.linkbox.data.model.Link>>(emptyList()) }

    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            scope.launch {
                try {
                    val links = viewModel.getAllLinksForExport()
                    val backupData = BackupData(
                        version = 1,
                        exportDate = System.currentTimeMillis(),
                        links = links.map { it.toBackupLink() },
                        categories = viewModel.categories.value,
                        tags = viewModel.allTags.value
                    )
                    val json = Json { prettyPrint = true }.encodeToString(backupData)
                    context.contentResolver.openOutputStream(it)?.write(json.toByteArray())
                    snackbarHostState.showSnackbar("Exported ${links.size} links!")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Export failed: ${e.message}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                try {
                    val json = context.contentResolver.openInputStream(it)?.bufferedReader()?.readText()
                    if (json != null) {
                        val backupData = Json.decodeFromString<BackupData>(json)
                        val links = backupData.links.map { bl -> bl.toLink() }
                        pendingImportLinks = links
                        showImportDialog = true
                    }
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Import failed: ${e.message}")
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // ─── Appearance ───
            SettingsSection("Appearance") {
                ListItem(
                    headlineContent = { Text("Dynamic Color", fontWeight = FontWeight.Medium) },
                    supportingContent = { Text("Material You wallpaper colors") },
                    leadingContent = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                    trailingContent = {
                        Switch(checked = dynamicColor, onCheckedChange = { viewModel.setDynamicColor(it) })
                    }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                // Dark Mode
                Box {
                    ListItem(
                        headlineContent = { Text("Dark Mode", fontWeight = FontWeight.Medium) },
                        supportingContent = { Text(darkMode.replaceFirstChar { it.uppercase() }) },
                        leadingContent = { Icon(Icons.Outlined.DarkMode, contentDescription = null) },
                        trailingContent = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) }
                    )
                    Surface(onClick = { expandedDarkMode = true }, modifier = Modifier.matchParentSize()) {}
                    DropdownMenu(expanded = expandedDarkMode, onDismissRequest = { expandedDarkMode = false }) {
                        listOf("system", "light", "dark").forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode.replaceFirstChar { it.uppercase() }) },
                                onClick = { viewModel.setDarkMode(mode); expandedDarkMode = false },
                                leadingIcon = { if (darkMode == mode) Icon(Icons.Filled.Check, contentDescription = null) }
                            )
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                // Default View
                Box {
                    ListItem(
                        headlineContent = { Text("Default View", fontWeight = FontWeight.Medium) },
                        supportingContent = { Text(if (defaultView.name == "GRID") "Grid" else "List") },
                        leadingContent = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                        trailingContent = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) }
                    )
                    Surface(onClick = { expandedDefaultView = true }, modifier = Modifier.matchParentSize()) {}
                    DropdownMenu(expanded = expandedDefaultView, onDismissRequest = { expandedDefaultView = false }) {
                        com.hkm.linkbox.data.model.ViewMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(if (mode.name == "GRID") "Grid" else "List") },
                                onClick = { viewModel.setViewMode(mode); expandedDefaultView = false },
                                leadingIcon = { if (defaultView == mode) Icon(Icons.Filled.Check, contentDescription = null) }
                            )
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                // Default Sort
                Box {
                    ListItem(
                        headlineContent = { Text("Default Sort", fontWeight = FontWeight.Medium) },
                        supportingContent = { Text(defaultSort.label) },
                        leadingContent = { Icon(Icons.Outlined.Sort, contentDescription = null) },
                        trailingContent = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) }
                    )
                    Surface(onClick = { expandedDefaultSort = true }, modifier = Modifier.matchParentSize()) {}
                    DropdownMenu(expanded = expandedDefaultSort, onDismissRequest = { expandedDefaultSort = false }) {
                        com.hkm.linkbox.data.model.SortOption.entries.forEach { sort ->
                            DropdownMenuItem(
                                text = { Text(sort.label) },
                                onClick = { viewModel.setSort(sort); expandedDefaultSort = false },
                                leadingIcon = { if (defaultSort == sort) Icon(Icons.Filled.Check, contentDescription = null) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ─── Data ───
            SettingsSection("Backup & Restore") {
                Surface(
                    onClick = {
                        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                        exportLauncher.launch("linkbox_backup_$timestamp.json")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ListItem(
                        headlineContent = { Text("Export Backup", fontWeight = FontWeight.Medium) },
                        supportingContent = { Text("Save all links as JSON") },
                        leadingContent = { Icon(Icons.Outlined.Upload, contentDescription = null) }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Surface(
                    onClick = { importLauncher.launch(arrayOf("application/json")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ListItem(
                        headlineContent = { Text("Import Backup", fontWeight = FontWeight.Medium) },
                        supportingContent = { Text("Restore links from JSON (merge or overwrite)") },
                        leadingContent = { Icon(Icons.Outlined.Download, contentDescription = null) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // ─── About ───
            SettingsSection("About") {
                ListItem(
                    headlineContent = { Text("LinkBox", fontWeight = FontWeight.Medium) },
                    supportingContent = { Text("Version 1.0.0") },
                    leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) }
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                ListItem(
                    headlineContent = { Text("Save once. Open instantly.") },
                    supportingContent = { Text("100% offline · No login · No analytics") },
                    leadingContent = { Icon(Icons.Outlined.Bolt, contentDescription = null) }
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Import Dialog: Merge or Overwrite
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = {
                showImportDialog = false
                pendingImportLinks = emptyList()
            },
            title = { Text("Import ${pendingImportLinks.size} links?") },
            text = { Text("Choose how to import your backup:") },
            confirmButton = {
                val linkCount = pendingImportLinks.size
                TextButton(onClick = {
                    viewModel.importLinks(pendingImportLinks, overwrite = false)
                    showImportDialog = false
                    pendingImportLinks = emptyList()
                    scope.launch { snackbarHostState.showSnackbar("Merged $linkCount links!") }
                }) { Text("Merge") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showImportDialog = false
                        pendingImportLinks = emptyList()
                    }) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    val linkCount2 = pendingImportLinks.size
                    TextButton(onClick = {
                        viewModel.importLinks(pendingImportLinks, overwrite = true)
                        showImportDialog = false
                        pendingImportLinks = emptyList()
                        scope.launch { snackbarHostState.showSnackbar("Overwritten with $linkCount2 links!") }
                    }) { Text("Overwrite", color = MaterialTheme.colorScheme.error) }
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column { content() }
        }
    }
}
