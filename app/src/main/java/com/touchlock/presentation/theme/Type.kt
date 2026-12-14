package com.touchlock.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.em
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
        Font(googleFont = InterFont, fontProvider = provider, weight = FontWeight.Medium),
        Font(googleFont = InterFont, fontProvider = provider, weight = FontWeight.SemiBold),
        Font(googleFont = InterFont, fontProvider = provider, weight = FontWeight.Bold),
    )

val DMSansFamily =
    FontFamily(
        Font(googleFont = DMSansFont, fontProvider = provider),
        Font(googleFont = DMSansFont, fontProvider = provider, weight = FontWeight.Medium),
        Font(googleFont = DMSansFont, fontProvider = provider, weight = FontWeight.Bold),
    )

private val Display =
    TextStyle(fontFamily = DMSansFamily, fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em)

private val Title =
    TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.01).em,
    )

private val Body =
    TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Normal, letterSpacing = 0.em)

private val Label =
    TextStyle(fontFamily = InterFamily, fontWeight = FontWeight.Medium, letterSpacing = 0.01.em)

val TouchLockTypography =
    Typography(
        displayLarge = Display.copy(fontSize = 40.sp, lineHeight = 48.sp),
        displayMedium = Display.copy(fontSize = 36.sp, lineHeight = 44.sp),
        displaySmall = Display.copy(fontSize = 32.sp, lineHeight = 40.sp),
        headlineLarge = Display.copy(fontSize = 28.sp, lineHeight = 36.sp),
        headlineMedium = Display.copy(fontSize = 24.sp, lineHeight = 32.sp),
        headlineSmall = Display.copy(fontSize = 22.sp, lineHeight = 28.sp),
        titleLarge = Title.copy(fontSize = 20.sp, lineHeight = 28.sp),
        titleMedium = Title.copy(fontSize = 16.sp, lineHeight = 24.sp),
        titleSmall = Title.copy(fontSize = 14.sp, lineHeight = 20.sp),
        bodyLarge = Body.copy(fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = Body.copy(fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = Body.copy(fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = Label.copy(fontSize = 14.sp, lineHeight = 20.sp),
        labelMedium = Label.copy(fontSize = 12.sp, lineHeight = 16.sp),
        labelSmall = Label.copy(fontSize = 11.sp, lineHeight = 16.sp),
    )
