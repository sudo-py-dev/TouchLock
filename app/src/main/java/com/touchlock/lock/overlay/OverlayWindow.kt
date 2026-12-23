package com.touchlock.lock.overlay

import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.touchlock.lock.touch.applyGestureExclusion
import com.touchlock.ui.theme.BlurCapability

/** Owns the overlay view in the window manager: adding, sizing, focus, and removal. */
internal class OverlayWindow(
    private val windowManager: WindowManager,
    private val state: OverlayState,
) {
    private var content: View? = null

    val isAdded: Boolean
        get() = content != null

    /** Returns false when the system refuses the window. */
    fun add(view: View): Boolean {
        val params =
            WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT,
                )
                .apply {
                    gravity = Gravity.TOP or Gravity.END
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }

        return try {
            windowManager.addView(view, params)
            content = view
            true
        } catch (_: SecurityException) {
            false
        } catch (_: WindowManager.BadTokenException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
    }

    /** Full screen while the shield or PIN screen is up. Otherwise it wraps the button. */
    fun update() {
        content?.let { view ->
            val params = view.layoutParams as WindowManager.LayoutParams
            val isShieldActive = state.shieldActive.value
            val isShowingPinDialog = state.dialogOpen.value
            // shrinkForPhoneUnlock hides the window. The button must be visible in every state.
            params.alpha = 1f
            if (isShieldActive || isShowingPinDialog) {
                params.width = WindowManager.LayoutParams.MATCH_PARENT
                params.height = WindowManager.LayoutParams.MATCH_PARENT
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

                // Focus only while the PIN screen is up, or when volume is an opted-in opener.
                val needsFocus =
                    isShowingPinDialog || (isShieldActive && state.volumeShortcut.value)

                if (needsFocus) {
                    params.flags =
                        params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                } else {
                    params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                }
            } else {
                // Allow the window to wrap the button + padding to avoid clipping
                params.width = WindowManager.LayoutParams.WRAP_CONTENT
                params.height = WindowManager.LayoutParams.WRAP_CONTENT
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
                params.flags =
                    params.flags and WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS.inv()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                params.blurBehindRadius =
                    if (isShowingPinDialog && windowManager.isCrossWindowBlurEnabled) {
                        BlurCapability.radiusPx(view.resources.displayMetrics.density)
                    } else {
                        0
                    }
            }
            windowManager.updateViewLayout(view, params)
            view.post { applyGestureExclusion(view, state.shieldActive.value) }
        }
    }

    /** Hides the window behind the system credential screen. [update] restores it. */
    fun shrinkForPhoneUnlock() {
        content?.let { view ->
            val params = view.layoutParams as WindowManager.LayoutParams
            params.alpha = 0f
            params.width = 1
            params.height = 1
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    fun remove() {
        content?.let { if (it.isAttachedToWindow) windowManager.removeView(it) }
        content = null
    }
}
