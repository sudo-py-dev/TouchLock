package com.touchlock.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal object TouchLockColor {
    val clear = Color.Transparent
    val white = Color(0xFFFFFFFF)
    val black = Color(0xFF000000)
    val canvasDark = Color(0xFF07080C)
    val canvasLight = Color(0xFFF4F5F8)
    val ink = Color(0xFF12131A)
    val inkSoft = Color(0xFF16171D)
    val mist = Color(0xFFF2F3F8)
    val mistStrong = Color(0xFFF4F5F8)
    val dialogDark = Color(0xFF1C1E28)
    val dialogLight = Color(0xFFF7F8FB)
    val orbIndigo = Color(0xFF6C7BFF)
    val orbCyan = Color(0xFF3EC6FF)
    val orbViolet = Color(0xFF9B6CFF)
    val orbIndigoLight = Color(0xFF7C8CFF)
    val orbCyanLight = Color(0xFF7AD7FF)
    val orbVioletLight = Color(0xFFB7A6FF)
}

internal data class GlassPalette(
    val canvas: Color,
    val fill: Color,
    val fillStrong: Color,
    val fillFallback: Color,
    val dialog: Color,
    val stroke: Color,
    val highlight: Color,
    val shadow: Color,
    val scrim: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
)

internal val GlassDark =
    GlassPalette(
        canvas = TouchLockColor.canvasDark,
        fill = TouchLockColor.white.copy(alpha = Alpha.glassFill),
        fillStrong = TouchLockColor.white.copy(alpha = Alpha.glassFillStrong),
        fillFallback = TouchLockColor.dialogDark.copy(alpha = Alpha.glassFallback),
        dialog = TouchLockColor.dialogDark.copy(alpha = Alpha.dialog),
        stroke = TouchLockColor.white.copy(alpha = Alpha.glassStroke),
        highlight = TouchLockColor.white.copy(alpha = Alpha.glassHighlight),
        shadow = TouchLockColor.black.copy(alpha = Alpha.shadow),
        scrim = TouchLockColor.black.copy(alpha = Alpha.scrim),
        orbPrimary = TouchLockColor.orbIndigo.copy(alpha = Alpha.orbPrimary),
        orbSecondary = TouchLockColor.orbCyan.copy(alpha = Alpha.orbSecondary),
        orbTertiary = TouchLockColor.orbViolet.copy(alpha = Alpha.orbTertiary),
    )

internal val GlassLight =
    GlassPalette(
        canvas = TouchLockColor.canvasLight,
        fill = TouchLockColor.white.copy(alpha = Alpha.glassFillLight),
        fillStrong = TouchLockColor.white.copy(alpha = Alpha.glassFillStrongLight),
        fillFallback = TouchLockColor.white.copy(alpha = Alpha.glassFallbackLight),
        dialog = TouchLockColor.dialogLight.copy(alpha = Alpha.dialog),
        stroke = TouchLockColor.ink.copy(alpha = Alpha.glassStrokeLight),
        highlight = TouchLockColor.white.copy(alpha = Alpha.glassHighlightLight),
        shadow = TouchLockColor.black.copy(alpha = Alpha.shadowLight),
        scrim = TouchLockColor.black.copy(alpha = Alpha.scrimLight),
        orbPrimary = TouchLockColor.orbIndigoLight.copy(alpha = Alpha.orbPrimaryLight),
        orbSecondary = TouchLockColor.orbCyanLight.copy(alpha = Alpha.orbSecondaryLight),
        orbTertiary = TouchLockColor.orbVioletLight.copy(alpha = Alpha.orbTertiaryLight),
    )

internal val TouchLockLight =
    lightColorScheme(
        primary = TouchLockColor.ink,
        onPrimary = TouchLockColor.white,
        primaryContainer = Color(0xFFE4E6F0),
        onPrimaryContainer = TouchLockColor.ink,
        inversePrimary = Color(0xFFC5CBFF),
        secondary = Color(0xFF4A4E60),
        onSecondary = TouchLockColor.white,
        secondaryContainer = Color(0xFFE2E4EE),
        onSecondaryContainer = TouchLockColor.ink,
        tertiary = Color(0xFF2A348F),
        onTertiary = TouchLockColor.white,
        tertiaryContainer = Color(0xFFDEE2FF),
        onTertiaryContainer = Color(0xFF15215C),
        background = TouchLockColor.canvasLight,
        onBackground = TouchLockColor.inkSoft,
        surface = TouchLockColor.canvasLight,
        onSurface = TouchLockColor.inkSoft,
        surfaceVariant = Color(0xFFE2E4EC),
        onSurfaceVariant = Color(0xFF3E4254),
        surfaceTint = Color(0xFF2A348F),
        inverseSurface = Color(0xFF2C2E36),
        inverseOnSurface = TouchLockColor.mistStrong,
        error = Color(0xFFBA1A1A),
        onError = TouchLockColor.white,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF74788A),
        outlineVariant = Color(0xFFB4B8C6),
        scrim = TouchLockColor.black,
        surfaceBright = TouchLockColor.white,
        surfaceDim = Color(0xFFD8DAE2),
        surfaceContainerLowest = TouchLockColor.white,
        surfaceContainerLow = Color(0xFFF0F1F6),
        surfaceContainer = Color(0xFFEAEBF1),
        surfaceContainerHigh = Color(0xFFE4E5EC),
        surfaceContainerHighest = Color(0xFFDEE0E8),
    )

internal val TouchLockDark =
    darkColorScheme(
        primary = TouchLockColor.mist,
        onPrimary = TouchLockColor.ink,
        primaryContainer = Color(0xFF2A2E3A),
        onPrimaryContainer = TouchLockColor.mist,
        inversePrimary = Color(0xFF3D4DB5),
        secondary = Color(0xFFC6C8D4),
        onSecondary = TouchLockColor.ink,
        secondaryContainer = Color(0xFF2C3040),
        onSecondaryContainer = Color(0xFFE4E6EF),
        tertiary = Color(0xFFC5CBFF),
        onTertiary = Color(0xFF1B2154),
        tertiaryContainer = Color(0xFF2C3358),
        onTertiaryContainer = Color(0xFFE4E7FF),
        background = TouchLockColor.canvasDark,
        onBackground = TouchLockColor.mistStrong,
        surface = TouchLockColor.canvasDark,
        onSurface = TouchLockColor.mistStrong,
        surfaceVariant = Color(0xFF2A2D38),
        onSurfaceVariant = Color(0xFFC6C8D4),
        surfaceTint = Color(0xFFC5CBFF),
        inverseSurface = Color(0xFFE6E7EE),
        inverseOnSurface = TouchLockColor.ink,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF8E93A3),
        outlineVariant = Color(0xFF5C6172),
        scrim = TouchLockColor.black,
        surfaceBright = Color(0xFF2A2D38),
        surfaceDim = TouchLockColor.canvasDark,
        surfaceContainerLowest = Color(0xFF05060A),
        surfaceContainerLow = Color(0xFF101218),
        surfaceContainer = Color(0xFF161820),
        surfaceContainerHigh = Color(0xFF1C1E28),
        surfaceContainerHighest = Color(0xFF262833),
    )
