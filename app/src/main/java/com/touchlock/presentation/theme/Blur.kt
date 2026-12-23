package com.touchlock.presentation.theme

import android.os.Build
import android.view.WindowManager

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
