package com.touchlock.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.material.ripple.rememberRipple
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import com.touchlock.presentation.theme.Feedback
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockShape
import com.touchlock.presentation.theme.confirm

@Suppress("DEPRECATION")
@Composable
internal fun rememberTouchRipple(color: Color) = rememberRipple(bounded = true, color = color)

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
    val roles = LocalTextColors.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (pressed && enabled) Motion.pressedScale else Motion.restScale,
            Motion.quick(),
            label = "button-press",
        )
    val fill by
        animateColorAsState(
            targetValue =
                when {
                    !enabled -> scheme.surfaceContainerHigh
                    tone == ButtonTone.Destructive -> scheme.errorContainer
                    else -> scheme.primary
                },
            animationSpec = Motion.gentle(),
            label = "button-fill",
        )
    val ink by
        animateColorAsState(
            targetValue =
                when {
                    !enabled -> roles.disabled
                    tone == ButtonTone.Destructive -> roles.onError
                    else -> roles.onAccent
                },
            animationSpec = Motion.gentle(),
            label = "button-ink",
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
            .clip(TouchLockShape.pill)
            .background(fill)
            .clickable(
                interactionSource = interaction,
                indication = rememberTouchRipple(ink),
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptics.confirm()
                    onClick()
                },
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
    accent: Boolean = false,
) {
    val colors = LocalTextColors.current
    val haptics = LocalHapticFeedback.current
    TextButton(
        onClick = {
            haptics.performHapticFeedback(if (accent) Feedback.confirm else Feedback.key)
            onClick()
        },
        enabled = enabled,
        modifier = modifier.heightIn(min = LayoutSize.minTouch),
        shape = TouchLockShape.md,
        colors =
            ButtonDefaults.textButtonColors(
                contentColor = if (accent) colors.accent else colors.secondary,
                disabledContentColor = colors.disabled,
            ),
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
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (pressed) Motion.pressedScale else Motion.restScale,
            Motion.quick(),
            label = "icon-press",
        )
    IconButton(
        onClick = {
            haptics.performHapticFeedback(Feedback.key)
            onClick()
        },
        modifier =
            modifier.size(LayoutSize.minTouch).graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        interactionSource = interaction,
    ) {
        Box(
            Modifier.size(LayoutSize.iconButtonFace)
                .glassMaterial(tone = GlassTone.Strong, shape = TouchLockShape.pill),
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
                    tint = LocalTextColors.current.primary,
                    modifier = Modifier.size(IconSize.medium),
                )
            }
        }
    }
}
