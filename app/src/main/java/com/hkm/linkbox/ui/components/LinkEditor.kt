package com.hkm.linkbox.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hkm.linkbox.data.model.ColorLabel
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.domain.url.UrlError
import com.hkm.linkbox.domain.url.UrlNormalizer
import com.hkm.linkbox.domain.url.UrlValidation
import com.hkm.linkbox.ui.foundation.rememberLinkBoxHaptics
import com.hkm.linkbox.util.UrlMetadataFetcher
import kotlinx.coroutines.delay

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun LinkEditor(
    initialLink: Link,
    screenTitle: String,
    categories: List<String>,
    fetchMetadata: Boolean,
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onSave: (Link) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var url by rememberSaveable(initialLink.id) { mutableStateOf(initialLink.url) }
    var title by rememberSaveable(initialLink.id) { mutableStateOf(initialLink.title) }
    var description by rememberSaveable(initialLink.id) { mutableStateOf(initialLink.description) }
    var category by rememberSaveable(initialLink.id) { mutableStateOf(initialLink.category) }
    var tags by rememberSaveable(initialLink.id) { mutableStateOf(initialLink.tags) }
    var notes by rememberSaveable(initialLink.id) { mutableStateOf(initialLink.notes) }
    var colorLabel by rememberSaveable(initialLink.id) { mutableStateOf(initialLink.colorLabel) }
    var faviconUrl by rememberSaveable(initialLink.id) { mutableStateOf(initialLink.faviconUrl) }
    var thumbnailUrl by rememberSaveable(initialLink.id) { mutableStateOf(initialLink.thumbnailUrl) }
    var tagInput by rememberSaveable { mutableStateOf("") }
    var titleEdited by rememberSaveable { mutableStateOf(initialLink.title.isNotBlank()) }
    var descriptionEdited by rememberSaveable { mutableStateOf(initialLink.description.isNotBlank()) }
    var metadataLoading by remember { mutableStateOf(false) }
    var metadataFailed by remember { mutableStateOf(false) }
    var metadataRequest by remember { mutableIntStateOf(0) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var attemptedSave by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val haptics = rememberLinkBoxHaptics(hapticsEnabled)
    val validation = remember(url) { UrlNormalizer.normalize(url) }
    val validUrl = validation as? UrlValidation.Valid

    LaunchedEffect(url, fetchMetadata, metadataRequest) {
        if (!fetchMetadata || validUrl == null) return@LaunchedEffect
        delay(650)
        metadataLoading = true
        metadataFailed = false
        val metadata = runCatching { UrlMetadataFetcher.fetch(validUrl.displayUrl) }
            .onFailure { metadataFailed = true }
            .getOrNull()
        if (metadata != null) {
            if (!titleEdited && metadata.title.isNotBlank()) title = metadata.title
            if (!descriptionEdited && metadata.description.isNotBlank()) {
                description = metadata.description
            }
            if (metadata.faviconUrl.isNotBlank()) faviconUrl = metadata.faviconUrl
            if (metadata.thumbnailUrl.isNotBlank()) thumbnailUrl = metadata.thumbnailUrl
            metadataFailed = metadata == com.hkm.linkbox.util.UrlMetadata()
        }
        metadataLoading = false
    }

    fun addTag() {
        val clean = tagInput.trim()
        if (clean.isNotBlank() &&
            clean.length <= UrlNormalizer.MAX_TAG_LENGTH &&
            tags.size < UrlNormalizer.MAX_TAGS_PER_LINK &&
            tags.none { it.equals(clean, ignoreCase = true) }
        ) {
            tags = (tags + clean).sortedBy(String::lowercase)
            tagInput = ""
            haptics.selection()
        }
    }

    fun submit() {
        attemptedSave = true
        val normalized = validUrl ?: run {
            haptics.warning()
            return
        }
        haptics.confirmation()
        onSave(
            initialLink.copy(
                title = title.trim().ifBlank { normalized.host },
                description = description.trim(),
                url = normalized.displayUrl,
                canonicalUrl = normalized.canonicalUrl,
                category = category.trim().ifBlank { "Other" },
                tags = tags,
                notes = notes.trim(),
                colorLabel = colorLabel,
                faviconUrl = faviconUrl,
                thumbnailUrl = thumbnailUrl,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(screenTitle, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close editor")
                    }
                },
                actions = {
                    TextButton(onClick = ::submit) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it.take(UrlNormalizer.MAX_URL_LENGTH) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Web address") },
                    placeholder = { Text("example.com/article") },
                    leadingIcon = {
                        if (metadataLoading) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.Link, contentDescription = null)
                        }
                    },
                    trailingIcon = if (metadataFailed && validUrl != null) {
                        {
                            IconButton(onClick = { metadataRequest++ }) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Retry preview")
                            }
                        }
                    } else null,
                    supportingText = when {
                        attemptedSave && validation is UrlValidation.Invalid -> {
                            { Text(urlErrorText(validation.error)) }
                        }
                        metadataFailed -> ({ Text("Preview unavailable; you can still save manually") })
                        else -> null
                    },
                    isError = attemptedSave && validation is UrlValidation.Invalid,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(16.dp),
                )
            }
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(UrlNormalizer.MAX_TITLE_LENGTH)
                        titleEdited = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Title") },
                    leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(16.dp),
                )
            }
            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it.take(UrlNormalizer.MAX_DESCRIPTION_LENGTH)
                        descriptionEdited = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Description") },
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(16.dp),
                )
            }
            item {
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it },
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {
                            category = it.take(UrlNormalizer.MAX_CATEGORY_LENGTH)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(
                                type = ExposedDropdownMenuAnchorType.PrimaryEditable,
                                enabled = true,
                            ),
                        label = { Text("Category") },
                        supportingText = { Text("Choose an existing category or type a new one") },
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(categoryExpanded)
                        },
                        shape = RoundedCornerShape(16.dp),
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false },
                    ) {
                        (categories + category + "Other")
                            .map(String::trim)
                            .filter(String::isNotEmpty)
                            .distinctBy(String::lowercase)
                            .sortedBy(String::lowercase)
                            .forEach { option ->
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        category = option
                                        categoryExpanded = false
                                        haptics.selection()
                                    },
                                    leadingIcon = if (category.equals(option, true)) {
                                        { Icon(Icons.Filled.Check, contentDescription = null) }
                                    } else null,
                                )
                            }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = { tagInput = it.take(UrlNormalizer.MAX_TAG_LENGTH) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Tags") },
                        placeholder = { Text("Type a tag, then press Done") },
                        trailingIcon = if (tagInput.isNotBlank()) {
                            {
                                IconButton(onClick = ::addTag) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Add tag")
                                }
                            }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { addTag() }),
                        shape = RoundedCornerShape(16.dp),
                        supportingText = if (tags.size >= UrlNormalizer.MAX_TAGS_PER_LINK) {
                            { Text("Maximum ${UrlNormalizer.MAX_TAGS_PER_LINK} tags") }
                        } else null,
                    )
                    if (tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            tags.forEach { tag ->
                                InputChip(
                                    selected = false,
                                    onClick = {
                                        tags = tags - tag
                                        haptics.selection()
                                    },
                                    label = { Text(tag) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = "Remove $tag",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Color label", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ColorLabel.entries.forEach { item ->
                            val selected = ColorLabel.fromStored(colorLabel) == item
                            val color = if (item == ColorLabel.MATERIAL_YOU) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color(item.colorHex)
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .semantics {
                                        role = Role.RadioButton
                                        this.selected = selected
                                    }
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = if (selected) 1f else 0.32f))
                                    .clickable {
                                        colorLabel = item.name
                                        haptics.selection()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = item.displayName,
                                        tint = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(UrlNormalizer.MAX_NOTES_LENGTH) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp),
                    label = { Text("Private notes") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Notes, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                    shape = RoundedCornerShape(16.dp),
                )
            }
            item {
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = ::submit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(if (initialLink.id == 0L) "Save link" else "Save changes")
                }
            }
            if (onDelete != null) {
                item {
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text("Archive link")
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showDeleteDialog && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Archive this link?") },
            text = { Text("It will disappear from the library but can be restored in Settings.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    haptics.warning()
                    onDelete()
                }) {
                    Text("Archive", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

private fun urlErrorText(error: UrlError): String = when (error) {
    UrlError.Empty -> "Enter a web address"
    UrlError.TooLong -> "This address is too long"
    UrlError.UnsupportedScheme -> "Only http and https links are supported"
    UrlError.MissingHost -> "This address has no website host"
    UrlError.Malformed -> "Enter a valid web address"
}
