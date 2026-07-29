package com.hkm.linkbox.ui.screens.addlink

import androidx.compose.runtime.Composable
import com.hkm.linkbox.data.model.Link
import com.hkm.linkbox.ui.components.LinkEditor

@Composable
fun AddLinkScreen(
    initialUrl: String = "",
    onNavigateBack: () -> Unit,
    onSave: (Link) -> Unit,
    categories: List<String> = emptyList(),
    fetchMetadata: Boolean = true,
    hapticsEnabled: Boolean = true,
) {
    LinkEditor(
        initialLink = Link(title = "", url = initialUrl),
        screenTitle = "Save link",
        categories = categories,
        fetchMetadata = fetchMetadata,
        hapticsEnabled = hapticsEnabled,
        onNavigateBack = onNavigateBack,
        onSave = onSave,
    )
}
