package com.hkm.linkbox.ui.foundation

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf

data class LinkBoxMotion(
    val reduced: Boolean,
) {
    val quickMillis: Int get() = if (reduced) 0 else 120
    val standardMillis: Int get() = if (reduced) 0 else 220
    val emphasizedMillis: Int get() = if (reduced) 0 else 280

    fun <T> quick(): FiniteAnimationSpec<T> = tween(quickMillis)
    fun <T> standard(): FiniteAnimationSpec<T> = tween(standardMillis)
    fun <T> placement(): FiniteAnimationSpec<T> = if (reduced) {
        tween(0)
    } else {
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )
    }
}

val LocalLinkBoxMotion = staticCompositionLocalOf { LinkBoxMotion(reduced = false) }
