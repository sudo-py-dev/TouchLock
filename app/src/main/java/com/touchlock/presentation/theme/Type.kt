package com.touchlock.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.touchlock.R

val provider =
    GoogleFont.Provider(
        providerAuthority = "com.google.android.gms.fonts",
        providerPackage = "com.google.android.gms",
        certificates = R.array.com_google_android_gms_fonts_certs,
    )

val InterFont = GoogleFont("Inter")
val DMSansFont = GoogleFont("DM Sans")

val InterFamily =
    FontFamily(
        Font(googleFont = InterFont, fontProvider = provider),
        Font(googleFont = InterFont, fontProvider = provider, weight = FontWeight.Bold),
        Font(googleFont = InterFont, fontProvider = provider, weight = FontWeight.SemiBold),
        Font(googleFont = InterFont, fontProvider = provider, weight = FontWeight.Medium),
    )

val DMSansFamily =
    FontFamily(
        Font(googleFont = DMSansFont, fontProvider = provider),
        Font(googleFont = DMSansFont, fontProvider = provider, weight = FontWeight.Bold),
        Font(googleFont = DMSansFont, fontProvider = provider, weight = FontWeight.Medium),
    )

val TouchLockTypography =
    Typography(
        displayLarge =
            TextStyle(
                fontFamily = DMSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 72.sp,
                lineHeight = 80.sp,
            ),
        headlineLarge =
            TextStyle(
                fontFamily = DMSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                lineHeight = 40.sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = DMSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                lineHeight = 32.sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = InterFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = InterFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                lineHeight = 24.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = InterFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = InterFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = InterFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = InterFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            ),
    )
