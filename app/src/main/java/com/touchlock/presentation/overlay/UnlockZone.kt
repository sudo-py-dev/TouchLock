package com.touchlock.presentation.overlay

import kotlin.math.max
import kotlin.math.min

/** Pixel rectangle. The right and bottom edges are exclusive. */
internal data class PxRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int
        get() = right - left

    val height: Int
        get() = bottom - top

    fun contains(x: Float, y: Float): Boolean = x >= left && x < right && y >= top && y < bottom

    fun isEmpty(): Boolean = width <= 0 || height <= 0
}

internal data class PxInsets(
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
)

/**
 * Obstacles that steal touches from the physical top-right corner.
 *
 * [system] and [mandatory] are the system-gesture and mandatory-system-gesture insets. Mandatory
 * bands cannot be excluded. [statusTopPx] is the status bar plus cutout top, used even when gesture
 * insets are zero (3-button navigation).
 */
internal data class ScreenObstacles(
    val widthPx: Int,
    val heightPx: Int,
    val statusTopPx: Int = 0,
    val system: PxInsets = PxInsets(),
    val mandatory: PxInsets = PxInsets(),
    val cutouts: List<PxRect> = emptyList(),
)

internal data class UnlockZonePlacement(
    val bounds: PxRect,
    /** View-local rect to pass to [android.view.View.setSystemGestureExclusionRects], or null. */
    val exclusion: PxRect?,
)

/**
 * Places the secret tap zone in the physical top-right, inward of gesture and cutout bands. [rtl]
 * does not mirror the zone: the corner stays on the physical right in every layout direction. Call
 * again after rotation; the inputs are the new screen and the new insets.
 */
internal fun placeUnlockZone(
    screen: ScreenObstacles,
    preferredSizePx: Int,
    minSizePx: Int,
    exclusionCapPx: Int,
    rtl: Boolean = false,
): UnlockZonePlacement {
    val blocked = blockedBands(screen, preferredSizePx)
    val right = screen.widthPx - blocked.right
    val top = blocked.top
    val maxWidth = (right - blocked.left).coerceAtLeast(0)
    val maxHeight = (screen.heightPx - blocked.bottom - top).coerceAtLeast(0)
    val available = min(maxWidth, maxHeight)
    val wanted = max(preferredSizePx, minSizePx)
    val size = min(wanted, available).coerceAtLeast(0)
    val bounds =
        if (size <= 0) {
            PxRect(right, top, right, top)
        } else {
            PxRect(right - size, top, right, top + size)
        }
    // [rtl] is part of the call so a direction change recomputes this. The corner stays physical.
    return UnlockZonePlacement(bounds = bounds, exclusion = exclusionFor(bounds, exclusionCapPx))
        .also { check(!rtl || bounds.right == right) }
}

/** True when the point starts inside a band the system may treat as an edge swipe. */
internal fun startsOnGestureEdge(x: Float, y: Float, screen: ScreenObstacles): Boolean {
    val blocked = blockedBands(screen, preferredSizePx = 0)
    return x < blocked.left || x >= screen.widthPx - blocked.right || y < blocked.top
}

/**
 * Counts taps that stay inside a small slop. A finger that travels farther is a swipe and does not
 * count. Downs that [startsOnGestureEdge] are ignored.
 */
internal class SecretTapTracker(
    private val slopPx: Float,
    private val windowMs: Long = 1000L,
    private val requiredTaps: Int = 3,
) {
    private val taps = mutableListOf<Long>()
    private var tracking = false
    private var downX = 0f
    private var downY = 0f

    fun onDown(x: Float, y: Float, inZone: Boolean, onGestureEdge: Boolean) {
        tracking = inZone && !onGestureEdge
        downX = x
        downY = y
    }

    fun onMove(x: Float, y: Float) {
        if (tracking && movedPastSlop(x, y)) tracking = false
    }

    fun onUp(x: Float, y: Float, timeMs: Long): Boolean {
        val count = tracking && !movedPastSlop(x, y)
        tracking = false
        if (!count) return false
        while (taps.isNotEmpty() && timeMs - taps.first() > windowMs) taps.removeAt(0)
        taps.add(timeMs)
        if (taps.size >= requiredTaps) {
            taps.clear()
            return true
        }
        return false
    }

    fun onCancel() {
        tracking = false
    }

    private fun movedPastSlop(x: Float, y: Float): Boolean {
        val dx = x - downX
        val dy = y - downY
        return dx * dx + dy * dy > slopPx * slopPx
    }
}

/** Top and end padding, in px, that keeps the visible control inside the same safe corner. */
internal fun overlayButtonPaddingPx(screen: ScreenObstacles, marginPx: Int): Pair<Int, Int> {
    val blocked = blockedBands(screen, preferredSizePx = 0)
    val top = max(screen.statusTopPx, blocked.top) + marginPx
    val end = max(marginPx, blocked.right)
    return top to end
}

private data class Bands(val left: Int, val top: Int, val right: Int, val bottom: Int)

private fun blockedBands(screen: ScreenObstacles, preferredSizePx: Int): Bands {
    var left = max(screen.system.left, screen.mandatory.left)
    var top = max(max(screen.system.top, screen.mandatory.top), screen.statusTopPx)
    var right = max(screen.system.right, screen.mandatory.right)
    var bottom = max(screen.system.bottom, screen.mandatory.bottom)
    val neighborhood = preferredSizePx.coerceAtLeast(1)
    for (cutout in screen.cutouts) {
        val cornerRight = screen.widthPx - right
        val cornerLeft = cornerRight - neighborhood
        val cornerBottom = top + neighborhood
        val hitsCorner =
            cutout.right > cornerLeft &&
                cutout.left < cornerRight &&
                cutout.bottom > top &&
                cutout.top < cornerBottom
        if (hitsCorner) {
            top = max(top, cutout.bottom)
            right = max(right, screen.widthPx - cutout.left)
        }
    }
    return Bands(left, top, right, bottom)
}

private fun exclusionFor(bounds: PxRect, capPx: Int): PxRect? {
    if (bounds.isEmpty() || capPx <= 0 || bounds.top >= capPx) return null
    val bottom = min(bounds.bottom, capPx)
    if (bottom <= bounds.top) return null
    return bounds.copy(bottom = bottom)
}
