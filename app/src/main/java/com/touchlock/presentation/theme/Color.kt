package com.touchlock.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Grok-like palette: pure black, dark neutral greys, and one solid turquoise. Every scheme and
 * glass color below is built from these values.
 */
internal object TouchLockColor {
    val clear = Color.Transparent
    val white = Color(0xFFFFFFFF)
    val black = Color(0xFF000000)

    val canvasDark = Color(0xFF000000)
    val surfaceDark = Color(0xFF1C1C1E)
    val chromeDark = Color(0xFF2C2C2E)
    val chromeRaised = Color(0xFF3A3A3C)
    val textDark = Color(0xFFFFFFFF)
    val textMuted = Color(0xFF8E8E93)
    val textDisabled = Color(0xFF636366)

    val canvasLight = Color(0xFFF5F5F7)
    val surfaceLight = Color(0xFFFFFFFF)
    val chromeLight = Color(0xFFE8E8ED)
    val chromeRaisedLight = Color(0xFFD8D8DE)
    val textLight = Color(0xFF111111)
    val textMutedLight = Color(0xFF6E6E73)
    val textDisabledLight = Color(0xFFAEAEB2)

    val accent = Color(0xFF1F7F76)

    val errorDark = Color(0xFFC47C7C)
    val errorDarkInk = Color(0xFF2A1212)
    val errorLight = Color(0xFF8A4545)
    val errorContainer = Color(0xFF6B3030)
    val errorContainerInk = Color(0xFFF4E4E4)
}

/**
 * Text roles. A role has one color in each theme, so a label and the icon beside it never pick
 * different greys.
 *
 * primary — titles, values, digits, icons next to those titles secondary — captions, hints,
 * placeholders, chevrons, dismiss actions disabled — disabled controls and inactive PIN or pattern
 * marks accent — links and selected marks onAccent — label on a turquoise fill error — error copy
 * and the icon beside it onError — label on the destructive fill
 */
internal data class TextPalette(
    val primary: Color,
    val secondary: Color,
    val disabled: Color,
    val accent: Color,
    val onAccent: Color,
    val error: Color,
    val onError: Color,
)

internal val TextDark =
    TextPalette(
        primary = TouchLockColor.textDark,
        secondary = TouchLockColor.textMuted,
        disabled = TouchLockColor.textDisabled,
        accent = TouchLockColor.accent,
        onAccent = TouchLockColor.white,
        error = TouchLockColor.errorDark,
        onError = TouchLockColor.errorContainerInk,
    )

internal val TextLight =
    TextPalette(
        primary = TouchLockColor.textLight,
        secondary = TouchLockColor.textMutedLight,
        disabled = TouchLockColor.textDisabledLight,
        accent = TouchLockColor.accent,
        onAccent = TouchLockColor.white,
        error = TouchLockColor.errorLight,
        onError = TouchLockColor.errorContainerInk,
    )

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
        fill = TouchLockColor.surfaceDark,
        fillStrong = TouchLockColor.chromeDark,
        fillFallback = TouchLockColor.surfaceDark,
        dialog = TouchLockColor.surfaceDark.copy(alpha = Alpha.dialog),
        stroke = TouchLockColor.white.copy(alpha = Alpha.hairline),
        highlight = TouchLockColor.white.copy(alpha = Alpha.none),
        rim = TouchLockColor.white.copy(alpha = Alpha.chromeRim),
        sheen = TouchLockColor.white.copy(alpha = Alpha.none),
        glow = TouchLockColor.accent.copy(alpha = Alpha.none),
        criticalGlow = TouchLockColor.errorDark.copy(alpha = Alpha.none),
        shadow = TouchLockColor.black.copy(alpha = Alpha.shadow),
        scrim = TouchLockColor.black.copy(alpha = Alpha.scrim),
        orbPrimary = TouchLockColor.white.copy(alpha = Alpha.none),
        orbSecondary = TouchLockColor.accent.copy(alpha = Alpha.none),
        orbTertiary = TouchLockColor.white.copy(alpha = Alpha.none),
    )

internal val GlassLight =
    GlassPalette(
        canvas = TouchLockColor.canvasLight,
        fill = TouchLockColor.surfaceLight,
        fillStrong = TouchLockColor.chromeLight,
        fillFallback = TouchLockColor.surfaceLight,
        dialog = TouchLockColor.surfaceLight.copy(alpha = Alpha.dialog),
        stroke = TouchLockColor.textLight.copy(alpha = Alpha.hairline),
        highlight = TouchLockColor.white.copy(alpha = Alpha.none),
        rim = TouchLockColor.textLight.copy(alpha = Alpha.chromeRimLight),
        sheen = TouchLockColor.white.copy(alpha = Alpha.none),
        glow = TouchLockColor.accent.copy(alpha = Alpha.none),
        criticalGlow = TouchLockColor.errorLight.copy(alpha = Alpha.none),
        shadow = TouchLockColor.black.copy(alpha = Alpha.shadowLight),
        scrim = TouchLockColor.black.copy(alpha = Alpha.scrimLight),
        orbPrimary = TouchLockColor.white.copy(alpha = Alpha.none),
        orbSecondary = TouchLockColor.accent.copy(alpha = Alpha.none),
        orbTertiary = TouchLockColor.textMutedLight.copy(alpha = Alpha.none),
    )

internal val TouchLockLight =
    lightColorScheme(
        primary = TouchLockColor.accent,
        onPrimary = TouchLockColor.white,
        primaryContainer = TouchLockColor.accent,
        onPrimaryContainer = TouchLockColor.white,
        inversePrimary = TouchLockColor.accent,
        secondary = TouchLockColor.textMutedLight,
        onSecondary = TouchLockColor.white,
        secondaryContainer = TouchLockColor.chromeLight,
        onSecondaryContainer = TouchLockColor.textLight,
        tertiary = TouchLockColor.accent,
        onTertiary = TouchLockColor.white,
        tertiaryContainer = TouchLockColor.chromeLight,
        onTertiaryContainer = TouchLockColor.textLight,
        background = TouchLockColor.canvasLight,
        onBackground = TouchLockColor.textLight,
        surface = TouchLockColor.canvasLight,
        onSurface = TouchLockColor.textLight,
        surfaceVariant = TouchLockColor.chromeLight,
        onSurfaceVariant = TouchLockColor.textMutedLight,
        surfaceTint = TouchLockColor.canvasLight,
        inverseSurface = TouchLockColor.surfaceDark,
        inverseOnSurface = TouchLockColor.textDark,
        error = TouchLockColor.errorLight,
        onError = TouchLockColor.white,
        errorContainer = TouchLockColor.errorContainer,
        onErrorContainer = TouchLockColor.errorContainerInk,
        outline = TouchLockColor.textDisabledLight,
        outlineVariant = TouchLockColor.chromeRaisedLight,
        scrim = TouchLockColor.black,
        surfaceBright = TouchLockColor.white,
        surfaceDim = TouchLockColor.chromeLight,
        surfaceContainerLowest = TouchLockColor.white,
        surfaceContainerLow = TouchLockColor.canvasLight,
        surfaceContainer = TouchLockColor.surfaceLight,
        surfaceContainerHigh = TouchLockColor.chromeLight,
        surfaceContainerHighest = TouchLockColor.chromeRaisedLight,
    )

internal val TouchLockDark =
    darkColorScheme(
        primary = TouchLockColor.accent,
        onPrimary = TouchLockColor.white,
        primaryContainer = TouchLockColor.accent,
        onPrimaryContainer = TouchLockColor.white,
        inversePrimary = TouchLockColor.accent,
        secondary = TouchLockColor.textMuted,
        onSecondary = TouchLockColor.black,
        secondaryContainer = TouchLockColor.chromeDark,
        onSecondaryContainer = TouchLockColor.textDark,
        tertiary = TouchLockColor.accent,
        onTertiary = TouchLockColor.white,
        tertiaryContainer = TouchLockColor.chromeDark,
        onTertiaryContainer = TouchLockColor.textDark,
        background = TouchLockColor.canvasDark,
        onBackground = TouchLockColor.textDark,
        surface = TouchLockColor.canvasDark,
        onSurface = TouchLockColor.textDark,
        surfaceVariant = TouchLockColor.chromeDark,
        onSurfaceVariant = TouchLockColor.textMuted,
        surfaceTint = TouchLockColor.canvasDark,
        inverseSurface = TouchLockColor.textDark,
        inverseOnSurface = TouchLockColor.black,
        error = TouchLockColor.errorDark,
        onError = TouchLockColor.errorDarkInk,
        errorContainer = TouchLockColor.errorContainer,
        onErrorContainer = TouchLockColor.errorContainerInk,
        outline = TouchLockColor.textDisabled,
        outlineVariant = TouchLockColor.chromeRaised,
        scrim = TouchLockColor.black,
        surfaceBright = TouchLockColor.chromeRaised,
        surfaceDim = TouchLockColor.canvasDark,
        surfaceContainerLowest = TouchLockColor.black,
        surfaceContainerLow = TouchLockColor.surfaceDark,
        surfaceContainer = TouchLockColor.surfaceDark,
        surfaceContainerHigh = TouchLockColor.chromeDark,
        surfaceContainerHighest = TouchLockColor.chromeRaised,
    )
