package com.touchlock.presentation.overlay

import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.core.view.WindowInsetsCompat
import kotlin.math.max

/** Reads gesture, status-bar, and cutout obstacles in pixels. Safe on API 26. */
internal fun readScreenObstacles(view: View): ScreenObstacles {
    val metrics = view.resources.displayMetrics
    val width = metrics.widthPixels
    val height = metrics.heightPixels
    val root = view.rootWindowInsets
    if (root == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        return ScreenObstacles(widthPx = width, heightPx = height, statusTopPx = statusTop(view))
    }
    val fromView = gestureInsets(root)
    val fromMetrics =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            metricsInsets(view)
        } else {
            MetricInsets(statusTop(view), PxInsets(), PxInsets())
        }
    val cutouts =
        root.displayCutout
            ?.boundingRects
            ?.map { PxRect(it.left, it.top, it.right, it.bottom) }
            .orEmpty()
    return ScreenObstacles(
        widthPx = width,
        heightPx = height,
        statusTopPx = max(fromView.statusTop, max(fromMetrics.top, statusTop(view))),
        system = fromView.system.largest(fromMetrics.system),
        mandatory = fromView.mandatory.largest(fromMetrics.mandatory),
        cutouts = cutouts,
    )
}

private data class ReadInsets(val statusTop: Int, val system: PxInsets, val mandatory: PxInsets)

@RequiresApi(Build.VERSION_CODES.Q)
private fun gestureInsets(root: WindowInsets): ReadInsets {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        return ReadInsets(
            statusTop =
                root.inset(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()).top,
            system = root.inset(WindowInsets.Type.systemGestures()),
            mandatory = root.inset(WindowInsets.Type.mandatorySystemGestures()),
        )
    }
    @Suppress("DEPRECATION")
    return ReadInsets(
        statusTop = root.systemWindowInsetTop,
        system =
            PxInsets(
                root.systemGestureInsets.left,
                root.systemGestureInsets.top,
                root.systemGestureInsets.right,
                root.systemGestureInsets.bottom,
            ),
        mandatory =
            PxInsets(
                root.mandatorySystemGestureInsets.left,
                root.mandatorySystemGestureInsets.top,
                root.mandatorySystemGestureInsets.right,
                root.mandatorySystemGestureInsets.bottom,
            ),
    )
}

private data class MetricInsets(val top: Int, val system: PxInsets, val mandatory: PxInsets)

@RequiresApi(Build.VERSION_CODES.R)
private fun metricsInsets(view: View): MetricInsets {
    val windowManager = view.context.getSystemService(WindowManager::class.java)
    val insets = windowManager.currentWindowMetrics.windowInsets
    return MetricInsets(
        top = insets.inset(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()).top,
        system = insets.inset(WindowInsets.Type.systemGestures()),
        mandatory = insets.inset(WindowInsets.Type.mandatorySystemGestures()),
    )
}

@RequiresApi(Build.VERSION_CODES.R)
private fun WindowInsets.inset(type: Int): PxInsets {
    val insets = getInsets(type)
    return PxInsets(insets.left, insets.top, insets.right, insets.bottom)
}

private fun PxInsets.largest(other: PxInsets): PxInsets =
    PxInsets(
        left = max(left, other.left),
        top = max(top, other.top),
        right = max(right, other.right),
        bottom = max(bottom, other.bottom),
    )

private fun statusTop(view: View): Int {
    val root = view.rootWindowInsets ?: return 0
    val insets = WindowInsetsCompat.toWindowInsetsCompat(root, view)
    return insets
        .getInsets(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout())
        .top
}
