package com.hkm.linkbox.ui.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

@Stable
class LinkBoxHaptics internal constructor(
    private val enabled: Boolean,
    private val feedback: HapticFeedback,
) {
    fun selection() = perform(HapticFeedbackType.TextHandleMove)
    fun confirmation() = perform(HapticFeedbackType.LongPress)
    fun warning() = perform(HapticFeedbackType.LongPress)

    private fun perform(type: HapticFeedbackType) {
        if (enabled) feedback.performHapticFeedback(type)
    }
}

@Composable
fun rememberLinkBoxHaptics(enabled: Boolean): LinkBoxHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(enabled, feedback) { LinkBoxHaptics(enabled, feedback) }
}
