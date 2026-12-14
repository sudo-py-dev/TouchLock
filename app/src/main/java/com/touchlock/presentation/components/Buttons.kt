package com.touchlock.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import com.touchlock.presentation.theme.Alpha
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockShape

internal enum class ButtonTone {
    Primary,
    Destructive,
}

@Composable
internal fun TouchButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    prominent: Boolean = false,
    tone: ButtonTone = ButtonTone.Primary,
) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (pressed && enabled) Motion.pressedScale else Motion.restScale,
            Motion.quick(),
            label = "button-press",
        )
    val glowLevel by
        animateFloatAsState(
            targetValue =
                when {
                    !enabled -> Alpha.none
                    pressed -> Alpha.glowPressed
                    else -> Alpha.glowActive
                },
            animationSpec = Motion.gentle(),
            label = "button-glow",
        )
    val ink by
        animateColorAsState(
            targetValue =
                when {
                    !enabled -> scheme.onSurfaceVariant
                    tone == ButtonTone.Destructive -> scheme.error
                    else -> scheme.onSurface
                },
            animationSpec = Motion.gentle(),
            label = "button-ink",
        )
    val rim by
        animateColorAsState(
            targetValue =
                when {
                    !enabled -> scheme.outline
                    tone == ButtonTone.Destructive -> scheme.error
                    else -> scheme.primary
                }.copy(alpha = Alpha.rimActive),
            animationSpec = Motion.gentle(),
            label = "button-rim",
        )
    Box(
        modifier
            .heightIn(
                min = if (prominent) LayoutSize.primaryActionMinHeight else LayoutSize.minTouch
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .glassMaterial(
                tone = if (prominent) GlassTone.Strong else GlassTone.Regular,
                shape = TouchLockShape.pill,
                glow =
                    if (!enabled) GlassGlowKind.None
                    else if (tone == ButtonTone.Destructive) GlassGlowKind.Critical
                    else GlassGlowKind.Accent,
                glowLevel = glowLevel,
                rim = rim,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = Spacing.large, vertical = Spacing.small),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = ink,
                    modifier = Modifier.size(IconSize.large),
                )
                Spacer(Modifier.width(Spacing.small))
            }
            Text(text, style = MaterialTheme.typography.titleMedium, color = ink)
        }
    }
}

@Composable
internal fun TouchTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = LayoutSize.minTouch),
        shape = TouchLockShape.md,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.tertiary),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (pressed) Motion.pressedScale else Motion.restScale,
            Motion.quick(),
            label = "icon-press",
        )
    IconButton(
        onClick = onClick,
        modifier =
            modifier.size(LayoutSize.minTouch).graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        interactionSource = interaction,
    ) {
        Box(
            Modifier.size(LayoutSize.iconButtonFace)
                .glassMaterial(
                    tone = GlassTone.Regular,
                    shape = TouchLockShape.pill,
                    glow = if (pressed) GlassGlowKind.Accent else GlassGlowKind.None,
                    glowLevel = if (pressed) Alpha.glowPressed else Alpha.none,
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = { fadeIn(Motion.quick()) togetherWith fadeOut(Motion.quick()) },
                contentAlignment = Alignment.Center,
                label = "icon",
            ) { glyph ->
                Icon(
                    glyph,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(IconSize.medium),
                )
            }
        }
    }
}
