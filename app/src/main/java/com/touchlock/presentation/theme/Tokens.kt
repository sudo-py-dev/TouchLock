package com.touchlock.presentation.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 4dp spacing scale. [screen] is the page inset used by every screen. */
internal object Spacing {
    val none = 0.dp
    val xs = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val large = 16.dp
    val screen = large
}

internal object LayoutFraction {
    const val fill = 1f
    const val square = 1f
}

internal object TouchLockCorner {
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 26.dp
    val xl = 28.dp
}

internal object IconSize {
    val small = 16.dp
    val medium = 20.dp
    val large = 24.dp
    val hero = 28.dp
}

/** Layout measurements that are not a spacing step or an icon glyph. */
internal object LayoutSize {
    val settingsMaxWidth = 600.dp
    val dialogMaxWidth = 400.dp
    val patternSetupSize = 280.dp
    val patternUnlockSize = 260.dp
    val numpadMaxWidth = 252.dp
    val primaryActionMinHeight = 56.dp
    val minTouch = 48.dp
    val iconButtonFace = 40.dp
    val overlayControl = 56.dp
    val overlayControlIcon = IconSize.hero
    val pinIndicatorHeight = 48.dp
    val pinDot = 12.dp
    val unlockTriggerZone = 100.dp
    val unlockTriggerMin = 48.dp
    val unlockTapSlop = 16.dp
    val gestureExclusionCap = 200.dp
    val shakeDistance = 10.dp
}

internal object Elevation {
    val none = 0.dp
    val card = 0.dp
    val bar = 4.dp
    val dialog = 8.dp
}

internal object Stroke {
    val hairline = 1.dp
}

internal object Blur {
    val radius = 24.dp
}

/** Opacities for glass, scrims, and pattern strokes. */
internal object Alpha {
    const val none = 0f
    const val opaque = 1f
    const val hairline = 0.08f
    const val chromeRim = 0.14f
    const val chromeRimLight = 0.10f
    const val dialog = 0.96f
    const val scrim = 0.62f
    const val scrimLight = 0.38f
    const val shadow = 0.28f
    const val shadowLight = 0.08f
    const val patternTrail = 0.50f
    const val patternRing = 0.45f
}

/** Durations are milliseconds. Easing curves are the shared motion language. */
internal object Motion {
    const val fast = 140
    const val medium = 240
    const val stagger = 45
    const val shake = 420
    const val feedbackHold = 1400
    const val tick = 1000
    const val focusDelay = 48
    const val pressedScale = 0.98f
    const val restScale = 1f
    const val enterScale = 0.96f
    const val slideDivisor = 8

    val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val decelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val accelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    val shakeFractions = floatArrayOf(0f, -1f, 1f, -1f, 1f, -0.7f, 0.7f, -0.35f, 0f)

    fun <T> quick(): FiniteAnimationSpec<T> = tween(durationMillis = fast, easing = standard)

    fun <T> gentle(): FiniteAnimationSpec<T> = tween(durationMillis = medium, easing = decelerate)

    fun <T> exit(): FiniteAnimationSpec<T> = tween(durationMillis = fast, easing = accelerate)
}

/** Pattern-lock geometry, in dp so it stays consistent across densities. */
internal object PatternMetric {
    val stroke = 5.dp
    val dot = 7.dp
    val dotSelected = 11.dp
    val ring = 20.dp
    val ringStroke = 2.dp
    val hit = 28.dp
    val centerEpsilon = 2.dp
    const val grid = 3
    const val hitCellFraction = 0.42f
    const val dotCellFraction = 0.16f
    const val selectedCellFraction = 0.22f
    const val ringCellFraction = 0.34f
}

/** Fill the available width on phones; don't stretch settings across a tablet. */
internal fun Modifier.settingsWidth(): Modifier =
    widthIn(max = LayoutSize.settingsMaxWidth).fillMaxWidth()
