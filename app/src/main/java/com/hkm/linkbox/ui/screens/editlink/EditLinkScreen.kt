package com.hkm.linkbox.ui.screens.editlink

import androidx.compose.runtime.Composable
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.ui.components.LinkEditor

@Composable
fun EditLinkScreen(
    link: Link,
    onNavigateBack: () -> Unit,
    onSave: (Link) -> Unit,
    onDelete: () -> Unit,
    categories: List<String> = emptyList(),
    fetchMetadata: Boolean = true,
    hapticsEnabled: Boolean = true,
) {
    LinkEditor(
        initialLink = link,
        screenTitle = "Edit link",
        categories = categories,
        fetchMetadata = fetchMetadata,
        hapticsEnabled = hapticsEnabled,
        onNavigateBack = onNavigateBack,
        onSave = onSave,
        onDelete = onDelete,
    )
}
