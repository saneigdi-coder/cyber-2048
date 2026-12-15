package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Cyberpunk Surface & Accent Palette
val CyberVoid = Color(0xFF07090F)
val CyberAbyss = Color(0xFF0B101B)
val CyberSurface = Color(0xFF101726)
val CyberSurfaceElevated = Color(0xFF162035)
val CyberSlotEmpty = Color(0xFF121A2B)
val CyberBorderMuted = Color(0xFF22304C)
val CyberBorderActive = Color(0xFF00E5FF)

val NeonCyan = Color(0xFF00F0FF)
val ElectricBlue = Color(0xFF38BDF8)
val NeonViolet = Color(0xFFA855F7)
val NeonMagenta = Color(0xFFE879F9)
val CyberGold = Color(0xFFFACC15)
val CyberCoral = Color(0xFFFB7185)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

data class TileVisualStyle(
    val bgTop: Color,
    val bgBottom: Color,
    val border: Color,
    val text: Color,
    val glow: Color,
    val glowStrength: Float,
)

object CyberTilePalette {
    fun styleFor(value: Int): TileVisualStyle = when (value) {
        2 -> TileVisualStyle(
            bgTop = Color(0xFF192438),
            bgBottom = Color(0xFF131B2C),
            border = Color(0xFF2D4366),
            text = Color(0xFFCFFAFE),
            glow = Color(0xFF22D3EE),
            glowStrength = 0.08f,
        )
        4 -> TileVisualStyle(
            bgTop = Color(0xFF1B2D48),
            bgBottom = Color(0xFF152339),
            border = Color(0xFF38608F),
            text = Color(0xFF67E8F9),
            glow = Color(0xFF06B6D4),
            glowStrength = 0.14f,
        )
        8 -> TileVisualStyle(
            bgTop = Color(0xFF0E3D4D),
            bgBottom = Color(0xFF0A2C39),
            border = Color(0xFF00E5FF),
            text = Color(0xFFE0FFFF),
            glow = Color(0xFF00F0FF),
            glowStrength = 0.24f,
        )
        16 -> TileVisualStyle(
            bgTop = Color(0xFF113569),
            bgBottom = Color(0xFF0C254B),
            border = Color(0xFF38BDF8),
            text = Color(0xFFF0F9FF),
            glow = Color(0xFF38BDF8),
            glowStrength = 0.28f,
        )
        32 -> TileVisualStyle(
            bgTop = Color(0xFF24246E),
            bgBottom = Color(0xFF19194F),
            border = Color(0xFF818CF8),
            text = Color(0xFFEEF2FF),
            glow = Color(0xFF818CF8),
            glowStrength = 0.32f,
        )
        64 -> TileVisualStyle(
            bgTop = Color(0xFF3A1D6E),
            bgBottom = Color(0xFF28134E),
            border = Color(0xFFC084FC),
            text = Color(0xFFFAF5FF),
            glow = Color(0xFFA855F7),
            glowStrength = 0.36f,
        )
        128 -> TileVisualStyle(
            bgTop = Color(0xFF561868),
            bgBottom = Color(0xFF3A0E47),
            border = Color(0xFFE879F9),
            text = Color(0xFFFDF4FF),
            glow = Color(0xFFE879F9),
            glowStrength = 0.42f,
        )
        256 -> TileVisualStyle(
            bgTop = Color(0xFF6D1352),
            bgBottom = Color(0xFF490B37),
            border = Color(0xFFF472B6),
            text = Color(0xFFFFF1F2),
            glow = Color(0xFFEC4899),
            glowStrength = 0.46f,
        )
        512 -> TileVisualStyle(
            bgTop = Color(0xFF7A153E),
            bgBottom = Color(0xFF520C28),
            border = Color(0xFFFB7185),
            text = Color(0xFFFFF1F2),
            glow = Color(0xFFF43F5E),
            glowStrength = 0.50f,
        )
        1024 -> TileVisualStyle(
            bgTop = Color(0xFF69350D),
            bgBottom = Color(0xFF462107),
            border = Color(0xFFFBBF24),
            text = Color(0xFFFFFBEB),
            glow = Color(0xFFF59E0B),
            glowStrength = 0.56f,
        )
        2048 -> TileVisualStyle(
            bgTop = Color(0xFF0E3E4A),
            bgBottom = Color(0xFF2A184A),
            border = Color(0xFFFACC15),
            text = Color(0xFFFEF08A),
            glow = Color(0xFF00F0FF),
            glowStrength = 0.72f,
        )
        else -> TileVisualStyle(
            bgTop = Color(0xFF193C5A),
            bgBottom = Color(0xFF4C145E),
            border = Color(0xFF00F0FF),
            text = Color(0xFFFFFFFF),
            glow = Color(0xFFE879F9),
            glowStrength = 0.78f,
        )
    }
}
