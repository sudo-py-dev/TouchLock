package com.touchlock.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme =
    darkColorScheme(
        primary = Periwinkle,
        onPrimary = DeepNavy,
        primaryContainer = DarkIndigo,
        onPrimaryContainer = Periwinkle,
        secondary = AquaGlow,
        onSecondary = DeepNavy,
        background = NearBlack,
        onBackground = OffWhite,
        surface = ElevatedDark,
        onSurface = OffWhite,
        surfaceVariant = Graphite,
        onSurfaceVariant = OffWhite.copy(alpha = 0.7f),
        error = Error,
        outline = DimSlate,
    )

private val LightColorScheme =
    lightColorScheme(
        primary = SoftIndigo,
        onPrimary = PureWhite,
        primaryContainer = LavenderMist,
        onPrimaryContainer = SoftIndigo,
        secondary = MutedTeal,
        onSecondary = PureWhite,
        background = WarmWhite,
        onBackground = DeepCharcoal,
        surface = PureWhite,
        onSurface = DeepCharcoal,
        surfaceVariant = CoolGray,
        onSurfaceVariant = DeepCharcoal.copy(alpha = 0.7f),
        error = Error,
        outline = SoftSlate,
    )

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

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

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
