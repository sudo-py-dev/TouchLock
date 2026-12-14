package com.touchlock.presentation.theme

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/** Shared haptic choices so confirm, key, and error actions feel the same on every screen. */
internal object Feedback {
    val key = HapticFeedbackType.TextHandleMove
    val confirm = HapticFeedbackType.LongPress
}

internal fun HapticFeedback.tick() = performHapticFeedback(Feedback.key)

internal fun HapticFeedback.confirm() = performHapticFeedback(Feedback.confirm)
