package com.hkm.linkbox.ui.foundation

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class LinkBoxWidthClass {
    Compact,
    Medium,
    Expanded,
}

fun widthClass(width: Dp): LinkBoxWidthClass = when {
    width < 600.dp -> LinkBoxWidthClass.Compact
    width < 840.dp -> LinkBoxWidthClass.Medium
    else -> LinkBoxWidthClass.Expanded
}

@Composable
fun LinkBoxWidthClass.isExpanded(): Boolean = this == LinkBoxWidthClass.Expanded
