package com.touchlock.presentation.overlay

import android.view.View
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.touchlock.R
import com.touchlock.presentation.icons.TouchLockIcons
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.LocalGlassColors
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.Stroke
import com.touchlock.presentation.theme.TouchLockColor
import com.touchlock.presentation.theme.TouchLockShape
import com.touchlock.presentation.theme.confirm

@Composable
fun InvisibleOverlay(isShieldActive: Boolean, onToggleShield: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val text = LocalTextColors.current
    val haptics = LocalHapticFeedback.current
    val fill by
        animateColorAsState(
            if (isShieldActive) scheme.errorContainer else scheme.primary,
            Motion.gentle(),
            label = "overlay-fill",
        )
    val ink by
        animateColorAsState(
            if (isShieldActive) text.onError else text.onAccent,
            Motion.gentle(),
            label = "overlay-ink",
        )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (pressed) Motion.pressedScale else Motion.restScale,
            Motion.quick(),
            label = "overlay-press",
        )
    val (topPad, endPad) = rememberCornerPadding()
    // Stay on the physical top-right so the control matches the secret tap zone.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier =
                if (isShieldActive) {
                    Modifier.fillMaxSize().background(TouchLockColor.clear).pointerInput(Unit) {
                        detectTapGestures {}
                    }
                } else {
                    Modifier.wrapContentSize().padding(top = topPad, end = endPad)
                },
            contentAlignment = Alignment.TopEnd,
        ) {
            Box(
                modifier =
                    Modifier.then(
                            if (isShieldActive) {
                                Modifier.align(Alignment.TopEnd).padding(top = topPad, end = endPad)
                            } else {
                                Modifier
                            }
                        )
                        .size(LayoutSize.overlayControl)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(TouchLockShape.pill)
                        .background(fill)
                        .border(
                            Stroke.hairline,
                            LocalGlassColors.current.rim,
                            TouchLockShape.pill,
                        )
                        .combinedClickable(
                            interactionSource = interaction,
                            indication = rememberRipple(bounded = true, color = ink),
                            onClick = {
                                haptics.confirm()
                                onToggleShield()
                            },
                            onLongClick =
                                if (isShieldActive) {
                                    {
                                        haptics.confirm()
                                        onToggleShield()
                                    }
                                } else {
                                    null
                                },
                        ),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = isShieldActive,
                    transitionSpec = {
                        fadeIn(Motion.quick()) togetherWith fadeOut(Motion.quick())
                    },
                    label = "overlay-icon",
                ) { active ->
                    Icon(
                        imageVector = if (active) Icons.Default.Lock else TouchLockIcons.LockOpen,
                        contentDescription =
                            stringResource(
                                if (active) R.string.unlock_shield else R.string.lock_shield
                            ),
                        tint = ink,
                        modifier = Modifier.size(LayoutSize.overlayControlIcon),
                    )
                }
            }
        }
    }
}

/**
 * Padding that keeps the visible control inside the same safe corner as the secret tap zone.
 * Recomputed when the window lays out, including rotation.
 */
@Composable
private fun rememberCornerPadding(): Pair<Dp, Dp> {
    val view = LocalView.current
    val density = LocalDensity.current
    var paddingPx by remember { mutableStateOf(0 to 0) }
    DisposableEffect(view) {
        fun update(target: View) {
            val margin = (Spacing.large.value * target.resources.displayMetrics.density).toInt()
            paddingPx = overlayButtonPaddingPx(readScreenObstacles(target), margin)
        }
        update(view)
        val listener = View.OnLayoutChangeListener { target, _, _, _, _, _, _, _, _ ->
            update(target)
        }
        view.addOnLayoutChangeListener(listener)
        onDispose { view.removeOnLayoutChangeListener(listener) }
    }
    return with(density) { paddingPx.first.toDp() to paddingPx.second.toDp() }
}
