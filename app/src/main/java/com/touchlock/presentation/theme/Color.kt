package com.touchlock.presentation.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ── Frosted Linen (Light Mode) ──────────────────────────────────────────────
val SoftIndigo       = Color(0xFF5C6BC0)
val LavenderMist     = Color(0xFFE8EAF6)
val MutedTeal       = Color(0xFF4DB6AC)
val WarmWhite       = Color(0xFFFAFAFA)
val PureWhite       = Color(0xFFFFFFFF)
val CoolGray        = Color(0xFFF0F0F5)
val SoftSlate       = Color(0xC5C6D0FF) // Using hex format from request
val DeepCharcoal    = Color(0xFF1A1B1E)

// ── Obsidian Glass (Dark Mode) ──────────────────────────────────────────────
val Periwinkle      = Color(0xFF8C9EFF)
val DeepNavy        = Color(0xFF1A1F6E)
val DarkIndigo      = Color(0xFF2C3080)
val AquaGlow        = Color(0xFF80CBC4)
val NearBlack       = Color(0xFF0F1013)
val ElevatedDark    = Color(0xFF1A1B1E)
val Graphite        = Color(0xFF2A2B30)
val DimSlate        = Color(0xFF44464F)
val OffWhite        = Color(0xFFE3E2E6)

// ── Status (MD3 Standard) ────────────────────────────────────────────────────
val Success         = Color(0xFF2E7D32)
val Warning         = Color(0xFFED6C02)
val Error           = Color(0xFFB3261E)

// ── Gradients ───────────────────────────────────────────────────────────────
val PrimaryGradient = Brush.linearGradient(
    colors = listOf(SoftIndigo, Periwinkle)
)

val ObsidianGradient = Brush.verticalGradient(
    colors = listOf(ElevatedDark, NearBlack)
)

val LinenGradient = Brush.verticalGradient(
    colors = listOf(PureWhite, WarmWhite)
)

val GlassGradient = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.5f),
        Color.White.copy(alpha = 0.2f)
    )
)
