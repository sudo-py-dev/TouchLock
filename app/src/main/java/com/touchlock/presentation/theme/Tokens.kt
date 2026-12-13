package com.touchlock.presentation.theme

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Shared spacing scale for Compose layouts. */
internal object Spacing {
    val small = 8.dp
    val medium = 12.dp
    val large = 16.dp
    val extraLarge = 24.dp
}

/** Size caps and exceptions that aren't supplied by a Material component. */
internal object LayoutSize {
    val settingsMaxWidth = 600.dp
    val dialogMaxWidth = 400.dp
    val patternSetupSize = 280.dp
    val patternUnlockSize = 260.dp
    val primaryActionMinHeight = 56.dp
    val statusIconContainer = 40.dp
    val methodIconContainer = 36.dp
    val smallIcon = 20.dp
    val checkIcon = 16.dp
    val feedbackIcon = 48.dp
    val volumeHintIcon = 64.dp
    val overlayControl = 56.dp
    val overlayControlIcon = 28.dp
    val key = 58.dp
    val pinIndicatorHeight = 48.dp
    val pinDotFilled = 14.dp
    val pinDotEmpty = 10.dp
}

internal object Elevation {
    val dialog = 6.dp
    val overlay = 8.dp
    val keypadAction = 4.dp
    val bottomBar = 3.dp
}

internal object Stroke {
    val hairline = 1.dp
}

/** Fill the available width on phones; don't stretch settings across a tablet. */
internal fun Modifier.settingsWidth(): Modifier =
    widthIn(max = LayoutSize.settingsMaxWidth).fillMaxWidth()
