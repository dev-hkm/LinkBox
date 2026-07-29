package com.hkm.linkbox.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Web
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hkm.linkbox.BuildConfig
import com.hkm.linkbox.data.backup.BackupCodec
import com.hkm.linkbox.data.backup.BackupDecodeResult
import com.hkm.linkbox.data.backup.ImportPreview
import com.hkm.linkbox.data.model.BackupData
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.data.model.SortOption
import com.hkm.linkbox.data.model.ViewMode
import com.hkm.linkbox.data.model.toLink
import com.hkm.linkbox.ui.MainViewModel
import com.hkm.linkbox.ui.foundation.rememberLinkBoxHaptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
) {
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val defaultView by viewModel.defaultView.collectAsStateWithLifecycle()
    val defaultSort by viewModel.defaultSort.collectAsStateWithLifecycle()
    val reducedMotion by viewModel.reducedMotion.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val fetchMetadata by viewModel.fetchMetadata.collectAsStateWithLifecycle()
    val archivedLinks by viewModel.archivedLinks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberLinkBoxHaptics(hapticsEnabled)
    var darkModeMenu by remember { mutableStateOf(false) }
    var viewMenu by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    var pendingBackup by remember { mutableStateOf<BackupData?>(null) }
    var importPreview by remember { mutableStateOf<ImportPreview?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    var showArchive by remember { mutableStateOf(false) }
    var pendingPermanentDelete by remember { mutableStateOf<Link?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val backup = viewModel.createBackup()
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val output = context.contentResolver.openOutputStream(uri, "wt")
                        ?: error("Unable to open the selected document")
                    output.use {
                        it.write(BackupCodec.encode(backup).toByteArray(Charsets.UTF_8))
                        it.flush()
                    }
                }
                .isSuccess
            }
            viewModel.showMessage(if (saved) "Backup exported" else "Backup could not be exported")
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BackupCodec.decode(input)
                }
            }
            when (decoded) {
                is BackupDecodeResult.Success -> {
                    pendingBackup = decoded.data
                    importPreview = viewModel.previewImport(decoded.data)
                }
                is BackupDecodeResult.Failure -> importError = when (decoded.error) {
                    com.hkm.linkbox.data.backup.BackupError.TooLarge -> "This backup is too large"
                    com.hkm.linkbox.data.backup.BackupError.Malformed -> "This is not a valid LinkBox backup"
                    com.hkm.linkbox.data.backup.BackupError.UnsupportedVersion -> "This backup was created by a newer LinkBox version"
                    com.hkm.linkbox.data.backup.BackupError.TooManyLinks -> "This backup contains too many links"
                }
                null -> importError = "The selected file could not be read"
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            SettingsSection("Appearance") {
                ToggleSetting(
                    icon = Icons.Outlined.Palette,
                    title = "Dynamic color",
                    subtitle = "Match your Android wallpaper palette",
                    checked = dynamicColor,
                    onCheckedChange = viewModel::setDynamicColor,
                )
                SettingDivider()
                MenuSetting(
                    icon = Icons.Outlined.DarkMode,
                    title = "Theme",
                    subtitle = darkMode.replaceFirstChar(Char::uppercase),
                    expanded = darkModeMenu,
                    onExpandedChange = { darkModeMenu = it },
                ) {
                    listOf("system", "light", "dark").forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(mode.replaceFirstChar(Char::uppercase)) },
                            onClick = {
                                viewModel.setDarkMode(mode)
                                darkModeMenu = false
                            },
                        )
                    }
                }
                SettingDivider()
                MenuSetting(
                    icon = Icons.Outlined.GridView,
                    title = "Default layout",
                    subtitle = defaultView.name.lowercase().replaceFirstChar(Char::uppercase),
                    expanded = viewMenu,
                    onExpandedChange = { viewMenu = it },
                ) {
                    ViewMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(mode.name.lowercase().replaceFirstChar(Char::uppercase)) },
                            onClick = {
                                viewModel.setViewMode(mode)
                                viewMenu = false
                            },
                        )
                    }
                }
                SettingDivider()
                MenuSetting(
                    icon = Icons.AutoMirrored.Outlined.Sort,
                    title = "Default sorting",
                    subtitle = defaultSort.label,
                    expanded = sortMenu,
                    onExpandedChange = { sortMenu = it },
                ) {
                    SortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                viewModel.setSort(option)
                                sortMenu = false
                            },
                        )
                    }
                }
            }

            SettingsSection("Interaction") {
                ToggleSetting(
                    icon = Icons.Outlined.TouchApp,
                    title = "Haptic feedback",
                    subtitle = "Subtle feedback for meaningful actions",
                    checked = hapticsEnabled,
                    onCheckedChange = viewModel::setHapticsEnabled,
                )
                SettingDivider()
                ToggleSetting(
                    icon = Icons.Outlined.Animation,
                    title = "Reduce motion",
                    subtitle = "Remove nonessential screen movement",
                    checked = reducedMotion,
                    onCheckedChange = viewModel::setReducedMotion,
                )
                SettingDivider()
                ToggleSetting(
                    icon = Icons.Outlined.Web,
                    title = "Fetch link previews",
                    subtitle = "Download title, description, and artwork while editing",
                    checked = fetchMetadata,
                    onCheckedChange = viewModel::setFetchMetadata,
                )
            }

            SettingsSection("Data") {
                ActionSetting(
                    icon = Icons.Outlined.Upload,
                    title = "Export backup",
                    subtitle = "Save a versioned JSON copy with Storage Access Framework",
                ) {
                    haptics.confirmation()
                    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    exportLauncher.launch("LinkBox_$timestamp.json")
                }
                SettingDivider()
                ActionSetting(
                    icon = Icons.Outlined.Download,
                    title = "Import backup",
                    subtitle = "Preview valid, duplicate, and rejected records first",
                ) {
                    haptics.confirmation()
                    importLauncher.launch(arrayOf("application/json", "text/json", "text/plain"))
                }
                SettingDivider()
                ActionSetting(
                    icon = Icons.Outlined.Archive,
                    title = "Archive",
                    subtitle = "${archivedLinks.size} restorable ${if (archivedLinks.size == 1) "link" else "links"}",
                ) {
                    haptics.selection()
                    showArchive = true
                }
            }

            SettingsSection("About") {
                ListItem(
                    headlineContent = { Text("LinkBox", fontWeight = FontWeight.SemiBold) },
                    supportingContent = {
                        Text("Version ${BuildConfig.VERSION_NAME} · Offline-first · No analytics")
                    },
                    leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                )
                SettingDivider()
                ListItem(
                    headlineContent = { Text("Privacy") },
                    supportingContent = {
                        Text("Your library stays on this device. Network access is used only for previews you enable and links you open.")
                    },
                    leadingContent = { Icon(Icons.Outlined.Backup, contentDescription = null) },
                )
            }
        }
    }

    val preview = importPreview
    val backup = pendingBackup
    if (preview != null && backup != null) {
        AlertDialog(
            onDismissRequest = {
                importPreview = null
                pendingBackup = null
            },
            title = { Text("Review backup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${preview.total} records found")
                    Text("Ready to import: ${preview.valid.size}")
                    Text("Duplicates: ${preview.duplicates.size}")
                    Text("Rejected: ${preview.rejected.size}")
                    if (preview.rejected.isNotEmpty()) {
                        Text(
                            "Rejected records are never written.",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.importLinks(preview.valid.map { it.toLink() }, overwrite = false)
                    importPreview = null
                    pendingBackup = null
                }) { Text("Merge valid") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        importPreview = null
                        pendingBackup = null
                    }) { Text("Cancel") }
                    TextButton(onClick = {
                        val replacement = BackupCodec.preview(backup, emptySet())
                        viewModel.importLinks(replacement.valid.map { it.toLink() }, overwrite = true)
                        importPreview = null
                        pendingBackup = null
                    }) {
                        Text("Replace", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
        )
    }

    importError?.let { message ->
        AlertDialog(
            onDismissRequest = { importError = null },
            title = { Text("Import unavailable") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { importError = null }) { Text("OK") }
            },
        )
    }

    if (showArchive) {
        ModalBottomSheet(onDismissRequest = { showArchive = false }) {
            Text(
                "Archive",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            if (archivedLinks.isEmpty()) {
                Text(
                    "Archived links will appear here.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(archivedLinks, key = { it.id }) { link ->
                        ListItem(
                            headlineContent = { Text(link.title, maxLines = 1) },
                            supportingContent = { Text(link.domain, maxLines = 1) },
                            trailingContent = {
                                Row {
                                    IconButton(onClick = {
                                        haptics.confirmation()
                                        viewModel.restoreArchivedLink(link)
                                    }) {
                                        Icon(Icons.Outlined.Restore, contentDescription = "Restore ${link.title}")
                                    }
                                    IconButton(onClick = {
                                        haptics.warning()
                                        pendingPermanentDelete = link
                                    }) {
                                        Icon(
                                            Icons.Outlined.DeleteForever,
                                            contentDescription = "Delete ${link.title} permanently",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            },
                        )
                        SettingDivider()
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    pendingPermanentDelete?.let { link ->
        AlertDialog(
            onDismissRequest = { pendingPermanentDelete = null },
            title = { Text("Delete permanently?") },
            text = {
                Text("${link.title} will be removed from this device and cannot be restored.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.warning()
                        viewModel.permanentlyDelete(link)
                        pendingPermanentDelete = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPermanentDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
            elevation = CardDefaults.cardElevation(0.dp),
        ) {
            Column(content = content)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ToggleSetting(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = { Text(subtitle) },
        leadingContent = { Icon(icon, contentDescription = null) },
        trailingContent = { Switch(checked, onCheckedChange) },
        modifier = Modifier.clickable { onCheckedChange(!checked) },
    )
}

@Composable
private fun ActionSetting(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = { Text(subtitle) },
        leadingContent = { Icon(icon, contentDescription = null) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun MenuSetting(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    menu: @Composable ColumnScope.() -> Unit,
) {
    Box {
        ListItem(
            headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
            supportingContent = { Text(subtitle) },
            leadingContent = { Icon(icon, contentDescription = null) },
            modifier = Modifier.clickable { onExpandedChange(true) },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            content = menu,
        )
    }
}

@Composable
private fun SettingDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
}
