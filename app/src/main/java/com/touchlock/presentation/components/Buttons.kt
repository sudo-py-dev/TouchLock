package com.touchlock.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockShape
import com.touchlock.presentation.theme.confirm
import com.touchlock.presentation.theme.tick

internal enum class ButtonTone {
    Primary,
    Destructive;

    val fill: Color
        @Composable
        get() =
            when (this) {
                Primary -> MaterialTheme.colorScheme.primary
                Destructive -> MaterialTheme.colorScheme.errorContainer
            }

    /** Label and icon color on top of [fill]. */
    val ink: Color
        @Composable
        get() =
            when (this) {
                Primary -> LocalTextColors.current.onAccent
                Destructive -> LocalTextColors.current.onError
            }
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
    val fill by
        animateColorAsState(
            targetValue = if (enabled) tone.fill else scheme.surfaceContainerHigh,
            animationSpec = Motion.gentle(),
            label = "button-fill",
        )
    val ink by
        animateColorAsState(
            targetValue = if (enabled) tone.ink else roles.disabled,
            animationSpec = Motion.gentle(),
            label = "button-ink",
        )
    Box(
        modifier
            .heightIn(
                min = if (prominent) LayoutSize.primaryActionMinHeight else LayoutSize.minTouch
            )
            .pressScale(interaction, enabled)
            .clip(TouchLockShape.pill)
            .background(fill)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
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
            if (accent) haptics.confirm() else haptics.tick()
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
    IconButton(
        onClick = {
            haptics.tick()
            onClick()
        },
        modifier = modifier.size(LayoutSize.minTouch).pressScale(interaction),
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
