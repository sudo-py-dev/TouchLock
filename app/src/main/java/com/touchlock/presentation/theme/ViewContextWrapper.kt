package com.touchlock.presentation.theme

import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat

data class WindowInsetsData(
    val top: Dp = Spacing.none,
    val bottom: Dp = Spacing.none,
    val left: Dp = Spacing.none,
    val right: Dp = Spacing.none,
)

object ViewContextWrapper {
    fun getWindowInsets(view: View): WindowInsetsData {
        val context = view.context
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val insets =
                metrics.windowInsets.getInsets(
                    android.view.WindowInsets.Type.systemBars() or
                        android.view.WindowInsets.Type.displayCutout()
                )
            val density = context.resources.displayMetrics.density
            WindowInsetsData(
                top = (insets.top / density).dp,
                bottom = (insets.bottom / density).dp,
                left = (insets.left / density).dp,
                right = (insets.right / density).dp,
            )
        } else {
            // Fallback for older versions
            val rect = Rect()
            view.getWindowVisibleDisplayFrame(rect)
            val density = context.resources.displayMetrics.density
            val root = view.rootWindowInsets
            val statusBarHeight =
                if (root == null) {
                    0
                } else {
                    WindowInsetsCompat.toWindowInsetsCompat(root, view)
                        .getInsets(
                            WindowInsetsCompat.Type.statusBars() or
                                WindowInsetsCompat.Type.displayCutout()
                        )
                        .top
                }
            WindowInsetsData(
                top = (statusBarHeight / density).dp,
                bottom = Spacing.none,
            )
        }
    }
}
