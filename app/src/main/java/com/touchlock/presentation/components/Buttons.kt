package com.touchlock.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import com.touchlock.presentation.theme.Elevation
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.LocalGlassColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.Stroke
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
    val containerTarget =
        when {
            !enabled -> scheme.surfaceContainerHigh
            tone == ButtonTone.Destructive -> scheme.error
            else -> scheme.primary
        }
    val contentTarget =
        when {
            !enabled -> scheme.onSurfaceVariant
            tone == ButtonTone.Destructive -> scheme.onError
            else -> scheme.onPrimary
        }
    val container by animateColorAsState(containerTarget, Motion.gentle(), label = "button-fill")
    val content by animateColorAsState(contentTarget, Motion.gentle(), label = "button-ink")
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (pressed && enabled) Motion.pressedScale else Motion.restScale,
            Motion.quick(),
            label = "button-press",
        )
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier =
            modifier
                .heightIn(
                    min = if (prominent) LayoutSize.primaryActionMinHeight else LayoutSize.minTouch
                )
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        shape = TouchLockShape.pill,
        interactionSource = interaction,
        elevation =
            ButtonDefaults.buttonElevation(
                defaultElevation = Elevation.none,
                pressedElevation = Elevation.none,
                focusedElevation = Elevation.none,
                hoveredElevation = Elevation.none,
                disabledElevation = Elevation.none,
            ),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = container,
                contentColor = content,
                disabledContainerColor = container,
                disabledContentColor = content,
            ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(IconSize.medium))
            Spacer(Modifier.width(Spacing.small))
        }
        Text(text, style = MaterialTheme.typography.titleMedium)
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
                .clip(TouchLockShape.pill)
                .background(glassFill(GlassTone.Strong))
                .border(Stroke.hairline, LocalGlassColors.current.stroke, TouchLockShape.pill),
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
