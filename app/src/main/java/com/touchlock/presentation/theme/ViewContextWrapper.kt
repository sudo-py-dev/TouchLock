package com.touchlock.presentation.theme

import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
            val statusBarHeight = getStatusBarHeight(context)
            WindowInsetsData(
                top = (statusBarHeight / density).dp,
                bottom = Spacing.none,
            )
        }
    }

    private fun getStatusBarHeight(context: Context): Int {
        val resourceId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) context.resources.getDimensionPixelSize(resourceId) else 0
    }
}
