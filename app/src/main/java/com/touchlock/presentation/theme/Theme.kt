package com.touchlock.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun TouchLockTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    selection: com.touchlock.domain.model.AppTheme = com.touchlock.domain.model.AppTheme.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark =
        when (selection) {
            com.touchlock.domain.model.AppTheme.SYSTEM -> darkTheme
            com.touchlock.domain.model.AppTheme.LIGHT -> false
            com.touchlock.domain.model.AppTheme.DARK -> true
        }

    val colorScheme = if (isDark) TouchLockDark else TouchLockLight

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val context = view.context
            if (context is Activity) {
                val window = context.window
                WindowCompat.setDecorFitsSystemWindows(window, false)
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !isDark
                insetsController.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TouchLockTypography,
        content = content,
    )
}
