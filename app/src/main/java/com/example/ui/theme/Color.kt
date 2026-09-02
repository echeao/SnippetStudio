package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Primary & Brand Tokens
val BrandBlue = Color(0xFF2563EB)
val BrandBlueGlow = Color(0x402563EB)
val BrandCyan = Color(0xFF38BDF8)
val BrandPurple = Color(0xFF8B5CF6)
val BrandAmber = Color(0xFFF59E0B)
val BrandEmerald = Color(0xFF10B981)
val BrandRose = Color(0xFFEF4444)

// Dark Theme Surfaces & Gradients
val DarkBgMain = Color(0xFF0B0F19)
val DarkSurfaceCard = Color(0xFF131B2E)
val DarkSurfaceGutter = Color(0xFF0E1524)
val DarkBorderSubtle = Color(0x2E94A3B8)
val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFF94A3B8)
val DarkTextMuted = Color(0xFF64748B)

// Light Theme Surfaces & Gradients
val LightBgMain = Color(0xFFF8FAFC)
val LightBgGradientStart = Color(0xFFFFFFFF)
val LightBgGradientMid = Color(0xFFF1F5F9)
val LightBgGradientEnd = Color(0xFFE2E8F0)
val LightCardBg = Color(0xFFFFFFFF)
val LightCardBorder = Color(0x2664748B)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)
val LightTextMuted = Color(0xFF94A3B8)

// Modern Gradients
val GlassGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFAFFFFFF),
        Color(0xEEF8FAFC)
    )
)

val DarkGlassGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xEE1E293B),
        Color(0xFA0F172A)
    )
)

val DarkBackgroundGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF0F172A),
        Color(0xFF0B0F19),
        Color(0xFF070A10)
    )
)

val LightBackgroundGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFFFFFF),
        Color(0xFFF8FAFC),
        Color(0xFFF1F5F9)
    )
)

val BrandHeroGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF2563EB),
        Color(0xFF7C3AED)
    )
)

val PulseGreenBg = Color(0x1F10B981)
val PulseGreenText = Color(0xFF059669)
