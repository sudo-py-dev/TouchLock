package com.touchlock.presentation.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.touchlock.presentation.theme.Alpha
import com.touchlock.presentation.theme.Blur
import com.touchlock.presentation.theme.Elevation
import com.touchlock.presentation.theme.GlassLayout
import com.touchlock.presentation.theme.LayoutFraction
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.LocalBlurEnabled
import com.touchlock.presentation.theme.LocalGlassColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Sheen
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.Stroke
import com.touchlock.presentation.theme.TouchLockColor
import com.touchlock.presentation.theme.TouchLockShape
import com.touchlock.presentation.theme.glassBlur
import com.touchlock.presentation.theme.settingsWidth

internal enum class GlassTone {
    Regular,
    Strong,
    Dialog,
}

internal enum class GlassGlowKind {
    None,
    Accent,
    Critical,
}

@Composable
internal fun glassFill(tone: GlassTone): Color {
    val glass = LocalGlassColors.current
    val blur = LocalBlurEnabled.current
    return when (tone) {
        GlassTone.Dialog -> glass.dialog
        GlassTone.Strong -> if (blur) glass.fillStrong else glass.fillFallback
        GlassTone.Regular -> if (blur) glass.fill else glass.fillFallback
    }
}

@Composable
internal fun GlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalGlassColors.current
    Box(modifier.fillMaxSize().background(glass.canvas)) {
        Atmosphere(Modifier.matchParentSize())
        content()
    }
}

@Composable
private fun Atmosphere(modifier: Modifier) {
    val glass = LocalGlassColors.current
    Canvas(modifier.glassBlur(Blur.radiusStrong)) {
        fun field(color: Color, x: Float, y: Float, radiusFraction: Float) {
            val center = Offset(size.width * x, size.height * y)
            val radius = size.width * radiusFraction
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(color, color.copy(alpha = Alpha.none)),
                        center = center,
                        radius = radius,
                    ),
                radius = radius,
                center = center,
            )
        }
        field(
            glass.orbPrimary,
            GlassLayout.orbPrimaryX,
            GlassLayout.orbPrimaryY,
            GlassLayout.orbPrimaryRadius,
        )
        field(
            glass.orbSecondary,
            GlassLayout.orbSecondaryX,
            GlassLayout.orbSecondaryY,
            GlassLayout.orbSecondaryRadius,
        )
        field(
            glass.orbTertiary,
            GlassLayout.orbTertiaryX,
            GlassLayout.orbTertiaryY,
            GlassLayout.orbTertiaryRadius,
        )
    }
}

@Composable
internal fun Modifier.glassMaterial(
    tone: GlassTone = GlassTone.Regular,
    shape: Shape = TouchLockShape.lg,
    glow: GlassGlowKind = GlassGlowKind.None,
    glowLevel: Float = Alpha.none,
    rim: Color? = null,
    rimmed: Boolean = true,
): Modifier {
    val glass = LocalGlassColors.current
    val frost = glassFill(tone)
    val rimColor = rim ?: glass.rim
    val glowColor =
        when (glow) {
            GlassGlowKind.None -> glass.shadow
            GlassGlowKind.Accent -> glass.glow.copy(alpha = glowLevel)
            GlassGlowKind.Critical -> glass.criticalGlow.copy(alpha = glowLevel)
        }
    val lit = glow != GlassGlowKind.None && glowLevel > Alpha.none
    val resting =
        when (tone) {
            GlassTone.Regular -> Elevation.card
            GlassTone.Strong -> Elevation.bar
            GlassTone.Dialog -> Elevation.dialog
        }
    val depth by
        animateDpAsState(
            targetValue = if (lit) Elevation.glow else Elevation.none,
            animationSpec = Motion.gentle(),
            label = "glass-depth",
        )
    val sheen = glass.sheen
    return this.shadow(
            resting,
            shape,
            ambientColor = glass.shadow,
            spotColor = glass.shadow,
        )
        .shadow(depth, shape, ambientColor = glowColor, spotColor = glowColor)
        .clip(shape)
        .background(frost)
        .drawBehind {
            drawRect(
                brush =
                    Brush.verticalGradient(
                        colorStops =
                            arrayOf(
                                Sheen.origin to sheen,
                                Sheen.crest to sheen.copy(alpha = Alpha.sheenFalloff),
                                Sheen.fade to sheen.copy(alpha = Alpha.none),
                            )
                    )
            )
        }
        .then(if (rimmed) Modifier.border(Stroke.rim, rimColor, shape) else Modifier)
}

@Composable
internal fun GlassSurface(
    modifier: Modifier = Modifier,
    tone: GlassTone = GlassTone.Regular,
    shape: Shape = TouchLockShape.lg,
    glow: GlassGlowKind = GlassGlowKind.None,
    glowLevel: Float = Alpha.none,
    rim: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier.glassMaterial(
            tone = tone,
            shape = shape,
            glow = glow,
            glowLevel = glowLevel,
            rim = rim,
        ),
        content = content,
    )
}

@Composable
internal fun GlassCard(
    modifier: Modifier = Modifier,
    tone: GlassTone = GlassTone.Regular,
    contentPadding: PaddingValues = PaddingValues(Spacing.large),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(Spacing.medium),
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassSurface(modifier = modifier, tone = tone) {
        Column(
            Modifier.fillMaxWidth().padding(contentPadding),
            verticalArrangement = verticalArrangement,
            content = content,
        )
    }
}

@Composable
internal fun GlassScaffold(
    title: String,
    modifier: Modifier = Modifier,
    navigation: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    GlassBackground(modifier) {
        Scaffold(
            containerColor = TouchLockColor.clear,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets =
                WindowInsets(
                    left = Spacing.none,
                    top = Spacing.none,
                    right = Spacing.none,
                    bottom = Spacing.none,
                ),
            topBar = { GlassTopBar(title = title, navigation = navigation, actions = actions) },
            bottomBar = bottomBar,
        ) { padding ->
            Box(
                Modifier.padding(padding)
                    .consumeWindowInsets(padding)
                    .windowInsetsPadding(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                    .fillMaxSize(),
                content = content,
            )
        }
    }
}

@Composable
internal fun GlassTopBar(
    title: String,
    navigation: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val glass = LocalGlassColors.current
    Box(
        Modifier.fillMaxWidth()
            .glassMaterial(tone = GlassTone.Strong, shape = RectangleShape, rimmed = false)
            .drawWithContent {
                drawContent()
                val stroke = Stroke.rim.toPx()
                val y = size.height - stroke / 2f
                drawLine(glass.rim, Offset(0f, y), Offset(size.width, y), stroke)
            }
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout)),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.settingsWidth()
                .heightIn(min = LayoutSize.minTouch)
                .padding(horizontal = Spacing.medium, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigation?.invoke()
            Text(
                text = title,
                modifier =
                    Modifier.weight(LayoutFraction.fill)
                        .padding(
                            start = if (navigation == null) Spacing.xs else Spacing.small,
                            end = Spacing.small,
                        ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
    }
}

@Composable
internal fun GlassBottomBar(content: @Composable BoxScope.() -> Unit) {
    val glass = LocalGlassColors.current
    Box(
        Modifier.fillMaxWidth()
            .glassMaterial(tone = GlassTone.Strong, shape = RectangleShape, rimmed = false)
            .drawWithContent {
                drawContent()
                val stroke = Stroke.rim.toPx()
                drawLine(
                    glass.rim,
                    Offset(0f, stroke / 2f),
                    Offset(size.width, stroke / 2f),
                    stroke,
                )
            }
            .windowInsetsPadding(
                WindowInsets.navigationBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
internal fun FadeRise(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val progress by
        animateFloatAsState(
            targetValue = if (shown) Alpha.opaque else Alpha.none,
            animationSpec =
                tween(
                    durationMillis = Motion.medium,
                    delayMillis = index * Motion.stagger,
                    easing = Motion.decelerate,
                ),
            label = "fade-rise",
        )
    val offset = with(LocalDensity.current) { Spacing.medium.toPx() }
    Box(
        modifier.graphicsLayer {
            alpha = progress
            translationY = (Alpha.opaque - progress) * offset
        }
    ) {
        content()
    }
}
