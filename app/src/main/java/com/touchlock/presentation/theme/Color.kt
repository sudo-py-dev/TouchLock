package com.touchlock.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal val TouchLockLight =
    lightColorScheme(
        primary = Color(0xFF4653A1),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE1E5FF),
        onPrimaryContainer = Color(0xFF202A65),
        secondary = Color(0xFF38645F),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFC2ECE5),
        onSecondaryContainer = Color(0xFF123D39),
        background = Color(0xFFF9F9FF),
        onBackground = Color(0xFF1B1B22),
        surface = Color(0xFFF9F9FF),
        onSurface = Color(0xFF1B1B22),
        surfaceVariant = Color(0xFFE2E2EF),
        onSurfaceVariant = Color(0xFF464654),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF2F2FA),
        surfaceContainer = Color(0xFFECECF5),
        surfaceContainerHigh = Color(0xFFE7E7F0),
        surfaceContainerHighest = Color(0xFFE0E0E9),
        outline = Color(0xFF717183),
        outlineVariant = Color(0xFFC5C5D3),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
    )

internal val TouchLockDark =
    darkColorScheme(
        primary = Color(0xFFBDC5FF),
        onPrimary = Color(0xFF172453),
        primaryContainer = Color(0xFF343F79),
        onPrimaryContainer = Color(0xFFE1E5FF),
        secondary = Color(0xFFA6D4CD),
        onSecondary = Color(0xFF133833),
        secondaryContainer = Color(0xFF274F49),
        onSecondaryContainer = Color(0xFFC2ECE5),
        background = Color(0xFF13131A),
        onBackground = Color(0xFFE3E2EC),
        surface = Color(0xFF13131A),
        onSurface = Color(0xFFE3E2EC),
        surfaceVariant = Color(0xFF454553),
        onSurfaceVariant = Color(0xFFC7C6D6),
        surfaceContainerLowest = Color(0xFF0E0E15),
        surfaceContainerLow = Color(0xFF1B1B23),
        surfaceContainer = Color(0xFF1F1F28),
        surfaceContainerHigh = Color(0xFF292932),
        surfaceContainerHighest = Color(0xFF34343E),
        outline = Color(0xFF9695A6),
        outlineVariant = Color(0xFF484858),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
    )
