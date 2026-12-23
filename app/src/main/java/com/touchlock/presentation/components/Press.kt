package com.touchlock.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.touchlock.presentation.theme.Motion

/** Shrinks a control slightly while it is held. Every pressable control uses this. */
@Composable
internal fun Modifier.pressScale(
    interaction: InteractionSource,
    enabled: Boolean = true,
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (pressed && enabled) Motion.pressedScale else Motion.restScale,
            Motion.quick(),
            label = "press-scale",
        )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
