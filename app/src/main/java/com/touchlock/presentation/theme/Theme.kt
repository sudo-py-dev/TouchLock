package com.touchlock.presentation.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.touchlock.domain.model.AppTheme

internal val LocalGlassColors = staticCompositionLocalOf { GlassDark }

internal val LocalTextColors = staticCompositionLocalOf { TextDark }

internal val LocalBlurEnabled = staticCompositionLocalOf { false }

@Composable
fun TouchLockTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    selection: AppTheme = AppTheme.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark =
        when (selection) {
            AppTheme.SYSTEM -> darkTheme
            AppTheme.LIGHT -> false
            AppTheme.DARK -> true
        }
    val colorScheme = animateScheme(if (isDark) TouchLockDark else TouchLockLight)
    val glass = animateGlass(if (isDark) GlassDark else GlassLight)
    val text = animateText(if (isDark) TextDark else TextLight)
    val blurEnabled = BlurCapability.renderEffectSupported()

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val context = view.context
            if (context is Activity) {
                val window = context.window
                WindowCompat.setDecorFitsSystemWindows(window, false)
                val canvas = glass.canvas.toArgb()
                window.decorView.setBackgroundColor(canvas)
                @Suppress("DEPRECATION")
                window.statusBarColor = canvas
                @Suppress("DEPRECATION")
                window.navigationBarColor = canvas
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isStatusBarContrastEnforced = false
                    window.isNavigationBarContrastEnforced = false
                }
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !isDark
                insetsController.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalGlassColors provides glass,
        LocalTextColors provides text,
        LocalBlurEnabled provides blurEnabled,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TouchLockTypography,
            shapes = TouchLockShapes,
            content = content,
        )
    }
}

@Composable
private fun anim(color: Color): Color =
    animateColorAsState(
            color,
            animationSpec = tween(durationMillis = Motion.medium, easing = Motion.standard),
            label = "palette",
        )
        .value

@Composable
private fun animateScheme(target: ColorScheme): ColorScheme =
    target.copy(
        primary = anim(target.primary),
        onPrimary = anim(target.onPrimary),
        primaryContainer = anim(target.primaryContainer),
        onPrimaryContainer = anim(target.onPrimaryContainer),
        inversePrimary = anim(target.inversePrimary),
        secondary = anim(target.secondary),
        onSecondary = anim(target.onSecondary),
        secondaryContainer = anim(target.secondaryContainer),
        onSecondaryContainer = anim(target.onSecondaryContainer),
        tertiary = anim(target.tertiary),
        onTertiary = anim(target.onTertiary),
        tertiaryContainer = anim(target.tertiaryContainer),
        onTertiaryContainer = anim(target.onTertiaryContainer),
        background = anim(target.background),
        onBackground = anim(target.onBackground),
        surface = anim(target.surface),
        onSurface = anim(target.onSurface),
        surfaceVariant = anim(target.surfaceVariant),
        onSurfaceVariant = anim(target.onSurfaceVariant),
        surfaceTint = anim(target.surfaceTint),
        inverseSurface = anim(target.inverseSurface),
        inverseOnSurface = anim(target.inverseOnSurface),
        error = anim(target.error),
        onError = anim(target.onError),
        errorContainer = anim(target.errorContainer),
        onErrorContainer = anim(target.onErrorContainer),
        outline = anim(target.outline),
        outlineVariant = anim(target.outlineVariant),
        scrim = anim(target.scrim),
        surfaceBright = anim(target.surfaceBright),
        surfaceDim = anim(target.surfaceDim),
        surfaceContainer = anim(target.surfaceContainer),
        surfaceContainerHigh = anim(target.surfaceContainerHigh),
        surfaceContainerHighest = anim(target.surfaceContainerHighest),
        surfaceContainerLow = anim(target.surfaceContainerLow),
        surfaceContainerLowest = anim(target.surfaceContainerLowest),
    )

@Composable
private fun animateText(target: TextPalette): TextPalette =
    target.copy(
        primary = anim(target.primary),
        secondary = anim(target.secondary),
        disabled = anim(target.disabled),
        accent = anim(target.accent),
        onAccent = anim(target.onAccent),
        error = anim(target.error),
        onError = anim(target.onError),
    )

@Composable
private fun animateGlass(target: GlassPalette): GlassPalette =
    target.copy(
        canvas = anim(target.canvas),
        fill = anim(target.fill),
        fillStrong = anim(target.fillStrong),
        fillFallback = anim(target.fillFallback),
        dialog = anim(target.dialog),
        stroke = anim(target.stroke),
        highlight = anim(target.highlight),
        rim = anim(target.rim),
        sheen = anim(target.sheen),
        glow = anim(target.glow),
        criticalGlow = anim(target.criticalGlow),
        shadow = anim(target.shadow),
        scrim = anim(target.scrim),
        orbPrimary = anim(target.orbPrimary),
        orbSecondary = anim(target.orbSecondary),
        orbTertiary = anim(target.orbTertiary),
    )
