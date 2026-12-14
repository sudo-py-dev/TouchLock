package com.touchlock.presentation.theme

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/** Real blur needs Android 12. Older releases keep the translucent tint only. */
internal object BlurCapability {
    fun renderEffectSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun crossWindowBlurEnabled(windowManager: WindowManager): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            windowManager.isCrossWindowBlurEnabled
        } else {
            false
        }
    }

    fun radiusPx(density: Float): Int = (Blur.radius.value * density).toInt()
}

@Composable
internal fun Modifier.glassBlur(radius: Dp): Modifier {
    if (!BlurCapability.renderEffectSupported()) return this
    val px = with(LocalDensity.current) { radius.toPx() }
    if (px <= Alpha.none) return this
    return graphicsLayer {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            renderEffect =
                RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP).asComposeRenderEffect()
        }
        clip = false
    }
}
