package com.hkm.linkbox.ui.screens.addlink

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hkm.linkbox.data.model.ColorLabel
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.util.UrlMetadataFetcher
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLinkScreen(
    initialUrl: String = "",
    onNavigateBack: () -> Unit,
    onSave: (Link) -> Unit
) {
    var url by remember { mutableStateOf(initialUrl) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Other") }
    var tags by remember { mutableStateOf(listOf<String>()) }
    var notes by remember { mutableStateOf("") }
    var colorLabel by remember { mutableStateOf("Default") }
    var faviconUrl by remember { mutableStateOf("") }

    var isLoadingMetadata by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showColorMenu by remember { mutableStateOf(false) }
    var tagInput by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val categories = listOf("Work", "Study", "AI", "Development", "Social", "Entertainment", "Finance", "Shopping", "Other")

    val isValid = url.isNotBlank() && (url.startsWith("http://") || url.startsWith("https://"))

    // Auto-fetch metadata when URL changes
    LaunchedEffect(url) {
        if (isValid && url.isNotBlank() && title.isBlank()) {
            isLoadingMetadata = true
            try {
                val metadata = UrlMetadataFetcher.fetch(url)
                if (metadata.title.isNotBlank() && title.isBlank()) {
                    title = metadata.title
                }
                if (metadata.faviconUrl.isNotBlank()) {
                    faviconUrl = metadata.faviconUrl
                }
            } catch (_: Exception) {}
            isLoadingMetadata = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Link", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val link = Link(
                                title = title.ifBlank { url },
                                description = description,
                                url = url,
                                category = category,
                                tags = tags,
                                colorLabel = colorLabel,
                                faviconUrl = faviconUrl,
                                notes = notes
                            )
                            onSave(link)
                            onNavigateBack()
                        },
                        enabled = isValid
                    ) { Text("Save", fontWeight = FontWeight.Bold) }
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
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.Link, contentDescription = null)
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            // Title Field
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                placeholder = { Text("Auto-filled from URL") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            // Description Field
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                placeholder = { Text("Brief description (optional)") },
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            // Category Dropdown
            ExposedDropdownMenuBox(
                expanded = showCategoryMenu,
                onExpandedChange = { showCategoryMenu = it }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCategoryMenu) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    shape = RoundedCornerShape(14.dp)
                )
                ExposedDropdownMenu(
                    expanded = showCategoryMenu,
                    onDismissRequest = { showCategoryMenu = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = { category = cat; showCategoryMenu = false },
                            leadingIcon = { if (category == cat) Icon(Icons.Filled.Check, contentDescription = null) }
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
                                tags = tags + tagInput.trim()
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
                            tags = tags + tagInput.trim()
                            tagInput = ""
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            // Tag chips
            if (tags.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tags) { tag ->
                        InputChip(
                            selected = false,
                            onClick = { tags = tags - tag },
                            label = { Text(tag) },
                            trailingIcon = {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }

            // Color Label with preview dots
            Text("Color Label", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ColorLabel.entries.forEach { color ->
                    val isSelected = colorLabel == color.name
                    val dotColor = if (color == ColorLabel.MATERIAL_YOU) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color(color.colorHex)
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(dotColor.copy(alpha = if (isSelected) 1f else 0.3f))
                            .clickable { colorLabel = color.name },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                placeholder = { Text("Additional notes (optional)") },
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}
