package com.hkm.linkbox.ui.screens.editlink

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hkm.linkbox.data.model.ColorLabel
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.util.UrlMetadataFetcher
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditLinkScreen(
    link: Link,
    onNavigateBack: () -> Unit,
    onSave: (Link) -> Unit,
    onDelete: () -> Unit
) {
    var url by remember { mutableStateOf(link.url) }
    var title by remember { mutableStateOf(link.title) }
    var description by remember { mutableStateOf(link.description) }
    var category by remember { mutableStateOf(link.category) }
    var tags by remember { mutableStateOf(link.tags.toMutableList()) }
    var notes by remember { mutableStateOf(link.notes) }
    var colorLabel by remember { mutableStateOf(link.colorLabel) }
    var faviconUrl by remember { mutableStateOf(link.faviconUrl) }

    var isLoadingMetadata by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showColorMenu by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val categories = listOf("Work", "Study", "AI", "Development", "Social", "Entertainment", "Finance", "Shopping", "Other")

    val isValid = url.isNotBlank() && (url.startsWith("http://") || url.startsWith("https://"))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Link") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                },
                actions = {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    TextButton(
                        onClick = {
                            val updatedLink = link.copy(
                                title = title.ifBlank { url },
                                description = description,
                                url = url,
                                category = category,
                                tags = tags,
                                colorLabel = colorLabel,
                                faviconUrl = faviconUrl,
                                notes = notes,
                                updatedAt = System.currentTimeMillis()
                            )
                            onSave(updatedLink)
                            onNavigateBack()
                        },
                        enabled = isValid
                    ) {
                        Text("Save")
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // URL Field
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("URL *") },
                placeholder = { Text("https://example.com") },
                leadingIcon = {
                    if (isLoadingMetadata) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Outlined.Link, contentDescription = null)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Title Field
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            // Description Field
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            // Category
            ExposedDropdownMenuBox(
                expanded = showCategoryMenu,
                onExpandedChange = { showCategoryMenu = it }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCategoryMenu) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = showCategoryMenu,
                    onDismissRequest = { showCategoryMenu = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                showCategoryMenu = false
                            }
                        )
                    }
                }
            }

            // Tags
            OutlinedTextField(
                value = tagInput,
                onValueChange = { tagInput = it },
                label = { Text("Tags") },
                placeholder = { Text("Add tag and press Enter") },
                trailingIcon = {
                    if (tagInput.isNotBlank()) {
                        IconButton(onClick = {
                            if (tagInput.isNotBlank() && !tags.contains(tagInput.trim())) {
                                tags.add(tagInput.trim())
                                tagInput = ""
                            }
                        }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add tag")
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onDone = {
                        if (tagInput.isNotBlank() && !tags.contains(tagInput.trim())) {
                            tags.add(tagInput.trim())
                            tagInput = ""
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Tag chips
            if (tags.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tags) { tag ->
                        InputChip(
                            selected = false,
                            onClick = { tags.remove(tag) },
                            label = { Text(tag) },
                            trailingIcon = {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Remove",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            // Color Label
            ExposedDropdownMenuBox(
                expanded = showColorMenu,
                onExpandedChange = { showColorMenu = it }
            ) {
                OutlinedTextField(
                    value = ColorLabel.entries.find { it.name == colorLabel }?.displayName ?: "Default",
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Color Label") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showColorMenu) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = showColorMenu,
                    onDismissRequest = { showColorMenu = false }
                ) {
                    ColorLabel.entries.forEach { color ->
                        DropdownMenuItem(
                            text = { Text(color.displayName) },
                            onClick = {
                                colorLabel = color.name
                                showColorMenu = false
                            },
                            leadingIcon = {
                                if (colorLabel == color.name) {
                                    Icon(Icons.Filled.Check, contentDescription = null)
                                }
                            }
                        )
                    }
                }
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            // Stats
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        "Statistics",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Open Count", style = MaterialTheme.typography.labelSmall)
                            Text("${link.openCount}", style = MaterialTheme.typography.titleMedium)
                        }
                        Column {
                            Text("Created", style = MaterialTheme.typography.labelSmall)
                            Text(
                                java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                                    .format(java.util.Date(link.createdAt)),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Column {
                            Text("Updated", style = MaterialTheme.typography.labelSmall)
                            Text(
                                java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                                    .format(java.util.Date(link.updatedAt)),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    // Delete Dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Link?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        onNavigateBack()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}