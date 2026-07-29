package com.hkm.linkbox.ui.foundation

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.IntOffset

data class LinkBoxMotion(
    val reduced: Boolean,
) {
    val routeMillis: Int get() = if (reduced) 0 else 180
    val itemMillis: Int get() = if (reduced) 0 else 160

    fun forwardOffset(fullWidth: Int): Int = if (reduced) 0 else fullWidth / ROUTE_OFFSET_DIVISOR

    fun backOffset(fullWidth: Int): Int = -forwardOffset(fullWidth)

    fun <T> routeSpec(): FiniteAnimationSpec<T> = if (reduced) {
        snap()
    } else {
        tween(routeMillis, easing = FastOutSlowInEasing)
    }

    fun placementSpec(): FiniteAnimationSpec<IntOffset>? = if (reduced) {
        null
    } else {
        tween(itemMillis, easing = LinearOutSlowInEasing)
    }

    private companion object {
        const val ROUTE_OFFSET_DIVISOR = 16
    }
}

val LocalLinkBoxMotion = staticCompositionLocalOf { LinkBoxMotion(reduced = false) }
