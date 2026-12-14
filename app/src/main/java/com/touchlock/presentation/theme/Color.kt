package com.touchlock.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Black, neutral grey, and one turquoise. Every scheme and glass color below is built from these
 * values.
 */
internal object TouchLockColor {
    val clear = Color.Transparent
    val white = Color(0xFFFFFFFF)
    val black = Color(0xFF000000)

    val canvasDark = Color(0xFF050505)
    val canvasLight = Color(0xFFF4F4F2)
    val ink = Color(0xFF141414)
    val mist = Color(0xFFF2F2F2)
    val mistMuted = Color(0xFFA3A3A3)
    val greySoft = Color(0xFF5C5C5C)
    val greyLine = Color(0xFF8A8A8A)
    val greyGlass = Color(0xFFA3A3A3)

    val grey950 = Color(0xFF101010)
    val grey900 = Color(0xFF161616)
    val grey850 = Color(0xFF1A1A1A)
    val grey800 = Color(0xFF1E1E1E)
    val grey750 = Color(0xFF262626)
    val grey700 = Color(0xFF2A2A2A)
    val grey300 = Color(0xFFD4D4D2)
    val grey200 = Color(0xFFE6E6E4)
    val grey100 = Color(0xFFEDEDEB)
    val grey50 = Color(0xFFF7F7F5)

    val accent = Color(0xFF1F7F76)
    val accentWashDark = Color(0xFF142826)
    val accentWashInk = Color(0xFFD7EEEB)
    val accentWashLight = Color(0xFFE5F2F0)
    val accentWashInkLight = Color(0xFF12312E)

    val errorDark = Color(0xFFC47C7C)
    val errorDarkInk = Color(0xFF2A1212)
    val errorLight = Color(0xFF8A4545)
    val errorContainer = Color(0xFF6B3030)
    val errorContainerInk = Color(0xFFF4E4E4)
}

internal data class GlassPalette(
    val canvas: Color,
    val fill: Color,
    val fillStrong: Color,
    val fillFallback: Color,
    val dialog: Color,
    val stroke: Color,
    val highlight: Color,
    val rim: Color,
    val sheen: Color,
    val glow: Color,
    val criticalGlow: Color,
    val shadow: Color,
    val scrim: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
)

internal val GlassDark =
    GlassPalette(
        canvas = TouchLockColor.canvasDark,
        fill = TouchLockColor.greyGlass.copy(alpha = Alpha.glassFill),
        fillStrong = TouchLockColor.greyGlass.copy(alpha = Alpha.glassFillStrong),
        fillFallback = TouchLockColor.grey850.copy(alpha = Alpha.glassFallback),
        dialog = TouchLockColor.grey850.copy(alpha = Alpha.glassShield),
        stroke = TouchLockColor.white.copy(alpha = Alpha.glassStroke),
        highlight = TouchLockColor.white.copy(alpha = Alpha.sheenCrest),
        rim = TouchLockColor.white.copy(alpha = Alpha.rim),
        sheen = TouchLockColor.white.copy(alpha = Alpha.sheenCrest),
        glow = TouchLockColor.accent,
        criticalGlow = TouchLockColor.errorDark,
        shadow = TouchLockColor.black.copy(alpha = Alpha.shadow),
        scrim = TouchLockColor.black.copy(alpha = Alpha.scrim),
        orbPrimary = TouchLockColor.white.copy(alpha = Alpha.orbPrimary),
        orbSecondary = TouchLockColor.accent.copy(alpha = Alpha.orbSecondary),
        orbTertiary = TouchLockColor.white.copy(alpha = Alpha.orbTertiary),
    )

internal val GlassLight =
    GlassPalette(
        canvas = TouchLockColor.canvasLight,
        fill = TouchLockColor.white.copy(alpha = Alpha.glassFillLight),
        fillStrong = TouchLockColor.white.copy(alpha = Alpha.glassFillStrongLight),
        fillFallback = TouchLockColor.white.copy(alpha = Alpha.glassFallbackLight),
        dialog = TouchLockColor.white.copy(alpha = Alpha.glassShieldLight),
        stroke = TouchLockColor.ink.copy(alpha = Alpha.glassStrokeLight),
        highlight = TouchLockColor.white.copy(alpha = Alpha.sheenCrestLight),
        rim = TouchLockColor.white.copy(alpha = Alpha.rimLight),
        sheen = TouchLockColor.white.copy(alpha = Alpha.sheenCrestLight),
        glow = TouchLockColor.accent,
        criticalGlow = TouchLockColor.errorLight,
        shadow = TouchLockColor.black.copy(alpha = Alpha.shadowLight),
        scrim = TouchLockColor.black.copy(alpha = Alpha.scrimLight),
        orbPrimary = TouchLockColor.white.copy(alpha = Alpha.orbPrimaryLight),
        orbSecondary = TouchLockColor.accent.copy(alpha = Alpha.orbSecondaryLight),
        orbTertiary = TouchLockColor.greyGlass.copy(alpha = Alpha.orbTertiaryLight),
    )

internal val TouchLockLight =
    lightColorScheme(
        primary = TouchLockColor.accent,
        onPrimary = TouchLockColor.white,
        primaryContainer = TouchLockColor.accent,
        onPrimaryContainer = TouchLockColor.white,
        inversePrimary = TouchLockColor.accent,
        secondary = TouchLockColor.greySoft,
        onSecondary = TouchLockColor.white,
        secondaryContainer = TouchLockColor.grey200,
        onSecondaryContainer = TouchLockColor.ink,
        tertiary = TouchLockColor.accent,
        onTertiary = TouchLockColor.white,
        tertiaryContainer = TouchLockColor.accentWashLight,
        onTertiaryContainer = TouchLockColor.accentWashInkLight,
        background = TouchLockColor.canvasLight,
        onBackground = TouchLockColor.ink,
        surface = TouchLockColor.canvasLight,
        onSurface = TouchLockColor.ink,
        surfaceVariant = TouchLockColor.grey200,
        onSurfaceVariant = TouchLockColor.greySoft,
        surfaceTint = TouchLockColor.canvasLight,
        inverseSurface = TouchLockColor.grey850,
        inverseOnSurface = TouchLockColor.mist,
        error = TouchLockColor.errorLight,
        onError = TouchLockColor.white,
        errorContainer = TouchLockColor.errorContainer,
        onErrorContainer = TouchLockColor.errorContainerInk,
        outline = TouchLockColor.greyLine,
        outlineVariant = TouchLockColor.grey200,
        scrim = TouchLockColor.black,
        surfaceBright = TouchLockColor.white,
        surfaceDim = TouchLockColor.grey300,
        surfaceContainerLowest = TouchLockColor.white,
        surfaceContainerLow = TouchLockColor.grey50,
        surfaceContainer = TouchLockColor.grey100,
        surfaceContainerHigh = TouchLockColor.grey200,
        surfaceContainerHighest = TouchLockColor.grey300,
    )

internal val TouchLockDark =
    darkColorScheme(
        primary = TouchLockColor.accent,
        onPrimary = TouchLockColor.white,
        primaryContainer = TouchLockColor.accent,
        onPrimaryContainer = TouchLockColor.white,
        inversePrimary = TouchLockColor.accent,
        secondary = TouchLockColor.mistMuted,
        onSecondary = TouchLockColor.ink,
        secondaryContainer = TouchLockColor.grey700,
        onSecondaryContainer = TouchLockColor.mist,
        tertiary = TouchLockColor.accent,
        onTertiary = TouchLockColor.white,
        tertiaryContainer = TouchLockColor.accentWashDark,
        onTertiaryContainer = TouchLockColor.accentWashInk,
        background = TouchLockColor.canvasDark,
        onBackground = TouchLockColor.mist,
        surface = TouchLockColor.canvasDark,
        onSurface = TouchLockColor.mist,
        surfaceVariant = TouchLockColor.grey800,
        onSurfaceVariant = TouchLockColor.mistMuted,
        surfaceTint = TouchLockColor.canvasDark,
        inverseSurface = TouchLockColor.mist,
        inverseOnSurface = TouchLockColor.ink,
        error = TouchLockColor.errorDark,
        onError = TouchLockColor.errorDarkInk,
        errorContainer = TouchLockColor.errorContainer,
        onErrorContainer = TouchLockColor.errorContainerInk,
        outline = TouchLockColor.greyLine,
        outlineVariant = TouchLockColor.grey700,
        scrim = TouchLockColor.black,
        surfaceBright = TouchLockColor.grey700,
        surfaceDim = TouchLockColor.canvasDark,
        surfaceContainerLowest = TouchLockColor.black,
        surfaceContainerLow = TouchLockColor.grey950,
        surfaceContainer = TouchLockColor.grey900,
        surfaceContainerHigh = TouchLockColor.grey800,
        surfaceContainerHighest = TouchLockColor.grey750,
    )
