package com.touchlock.lock.touch

import android.annotation.SuppressLint
import android.content.res.Resources
import android.graphics.Rect
import android.os.Build
import android.view.MotionEvent
import android.view.View
import com.touchlock.lock.overlay.OverlayState
import com.touchlock.ui.theme.LayoutSize
import com.touchlock.ui.theme.Spacing

/**
 * Swallows touches while the shield is up and opens the unlock screen after the secret taps. Taps
 * on the visible control pass through to it.
 */
internal class ShieldTouchListener(
    resources: Resources,
    private val state: OverlayState,
    private val onSecretTaps: () -> Unit,
) : View.OnTouchListener {
    // Counts completed taps. Downs that start in a gesture band are ignored.
    private val secretTaps =
        SecretTapTracker(slopPx = LayoutSize.unlockTapSlop.value * resources.displayMetrics.density)
    private var buttonGesture = false

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(view: View, event: MotionEvent): Boolean {
        val shieldActive = state.shieldActive.value
        val showingDialog = state.dialogOpen.value
        if (!shieldActive || showingDialog) {
            buttonGesture = false
            secretTaps.onCancel()
            return false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                buttonGesture = overlayButtonContains(view, event.x, event.y)
                if (!buttonGesture) {
                    val screen = readScreenObstacles(view)
                    val zone = placeZone(view, screen)
                    secretTaps.onDown(
                        event.rawX,
                        event.rawY,
                        inZone = zone.bounds.contains(event.rawX, event.rawY),
                        onGestureEdge = startsOnGestureEdge(event.rawX, event.rawY, screen),
                    )
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (!buttonGesture) secretTaps.onMove(event.rawX, event.rawY)
            }
            MotionEvent.ACTION_UP -> {
                if (!buttonGesture && secretTaps.onUp(event.rawX, event.rawY, event.eventTime)) {
                    onSecretTaps()
                }
                buttonGesture = false
            }
            MotionEvent.ACTION_CANCEL -> {
                secretTaps.onCancel()
                buttonGesture = false
            }
        }
        return !buttonGesture
    }
}

/** Lets the visible control receive the tap while the rest of the shield swallows touches. */
private fun overlayButtonContains(view: View, x: Float, y: Float): Boolean {
    if (view.width <= 0) return false
    val density = view.resources.displayMetrics.density
    val margin = (Spacing.large.value * density).toInt()
    val (topPad, endPad) = overlayButtonPaddingPx(readScreenObstacles(view), margin)
    val slop = Spacing.xs.value * density
    val size = LayoutSize.overlayControl.value * density
    val left = view.width - endPad - size - slop
    val right = view.width - endPad + slop
    val top = topPad - slop
    val bottom = topPad + size + slop
    return x in left..right && y in top..bottom
}

private fun placeZone(view: View, screen: ScreenObstacles): UnlockZonePlacement {
    val density = view.resources.displayMetrics.density
    return placeUnlockZone(
        screen = screen,
        preferredSizePx = (LayoutSize.unlockTriggerZone.value * density).toInt(),
        minSizePx = (LayoutSize.unlockTriggerMin.value * density).toInt(),
        exclusionCapPx = (LayoutSize.gestureExclusionCap.value * density).toInt(),
        rtl = view.layoutDirection == View.LAYOUT_DIRECTION_RTL,
    )
}

/**
 * Best-effort exclusion for the secret zone. The system ignores exclusions outside the gesture band
 * and refuses more than 200dp of vertical exclusion per edge, so the zone is also placed inward of
 * the reported insets.
 */
internal fun applyGestureExclusion(view: View, shieldActive: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
    if (!shieldActive || view.width <= 0) {
        view.systemGestureExclusionRects = emptyList()
        return
    }
    val exclusion = placeZone(view, readScreenObstacles(view)).exclusion
    if (exclusion == null) {
        view.systemGestureExclusionRects = emptyList()
        return
    }
    val origin = IntArray(2)
    view.getLocationOnScreen(origin)
    val local =
        Rect(
            (exclusion.left - origin[0]).coerceIn(0, view.width),
            (exclusion.top - origin[1]).coerceIn(0, view.height),
            (exclusion.right - origin[0]).coerceIn(0, view.width),
            (exclusion.bottom - origin[1]).coerceIn(0, view.height),
        )
    view.systemGestureExclusionRects =
        if (local.width() > 0 && local.height() > 0) listOf(local) else emptyList()
}
