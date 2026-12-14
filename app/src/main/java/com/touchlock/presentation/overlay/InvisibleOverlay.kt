package com.touchlock.presentation.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.touchlock.R
import com.touchlock.presentation.components.GlassGlowKind
import com.touchlock.presentation.components.GlassTone
import com.touchlock.presentation.components.glassMaterial
import com.touchlock.presentation.theme.Alpha
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockColor
import com.touchlock.presentation.theme.TouchLockShape

@Composable
fun InvisibleOverlay(
    isShieldActive: Boolean,
    topSafeArea: Dp = Spacing.none,
    onToggleShield: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val ink by
        animateColorAsState(
            if (isShieldActive) scheme.error else scheme.onSurface,
            Motion.gentle(),
            label = "overlay-ink",
        )
    val rim by
        animateColorAsState(
            (if (isShieldActive) scheme.error else scheme.primary).copy(alpha = Alpha.rimActive),
            Motion.gentle(),
            label = "overlay-rim",
        )
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (pressed) Motion.pressedScale else Motion.restScale,
            Motion.quick(),
            label = "overlay-press",
        )
    // Stay on the physical top-right so the control matches the secret tap zone.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier =
                if (isShieldActive) {
                    Modifier.fillMaxSize().background(TouchLockColor.clear).pointerInput(Unit) {
                        detectTapGestures {}
                    }
                } else {
                    Modifier.wrapContentSize()
                        .padding(top = topSafeArea + Spacing.large, end = Spacing.large)
                },
            contentAlignment = Alignment.TopEnd,
        ) {
            IconButton(
                onClick = onToggleShield,
                interactionSource = interaction,
                modifier =
                    Modifier.then(
                            if (isShieldActive) {
                                Modifier.align(Alignment.TopEnd)
                                    .padding(top = topSafeArea + Spacing.large, end = Spacing.large)
                            } else {
                                Modifier
                            }
                        )
                        .size(LayoutSize.overlayControl)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .glassMaterial(
                            tone = GlassTone.Dialog,
                            shape = TouchLockShape.pill,
                            glow =
                                if (isShieldActive) GlassGlowKind.Critical
                                else GlassGlowKind.Accent,
                            glowLevel = if (pressed) Alpha.glowPressed else Alpha.glowActive,
                            rim = rim,
                        ),
            ) {
                AnimatedContent(
                    targetState = isShieldActive,
                    transitionSpec = {
                        fadeIn(Motion.quick()) togetherWith fadeOut(Motion.quick())
                    },
                    label = "overlay-icon",
                ) { active ->
                    Icon(
                        imageVector = if (active) Icons.Default.Lock else Icons.Default.LockOpen,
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
