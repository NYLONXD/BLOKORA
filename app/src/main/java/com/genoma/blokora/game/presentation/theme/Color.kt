package com.genoma.blokora.game.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * BLOKORA's colour tokens. The interface itself uses only ink, paper and one warm
 * highlight; the six block colours are the only saturated colours on screen.
 */
@Immutable
data class BlokoraColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val boardBackground: Color,
    val cellEmpty: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    /** Primary buttons: ink on light, paper on dark. */
    val accent: Color,
    val onAccent: Color,
    /** The single warm highlight: logo block, new best, combo. */
    val highlight: Color,
    val invalid: Color,
    val outline: Color,
    val scrim: Color,
    val shadow: Color,
    /** Block colours; board colour index 1 maps to the first entry. */
    val blocks: List<Color>,
) {
    fun block(colorIndex: Int): Color = blocks[(colorIndex - 1).mod(blocks.size)]
}

private val Ink = Color(0xFF1E222B)
private val Paper = Color(0xFFF3EFE8)
private val Terracotta = Color(0xFFE07A5F)

val LightBlokoraColors = BlokoraColors(
    isDark = false,
    background = Paper,
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFEAE5DC),
    boardBackground = Color(0xFFE5DFD4),
    cellEmpty = Color(0xFFD9D2C5),
    textPrimary = Ink,
    textSecondary = Color(0xFF6B6F7B),
    textTertiary = Color(0xFFA09F9F),
    accent = Ink,
    onAccent = Paper,
    highlight = Terracotta,
    invalid = Color(0xFFD2564A),
    outline = Color(0xFFD8D1C4),
    scrim = Color(0x991E222B),
    shadow = Color(0x331E222B),
    blocks = listOf(
        Color(0xFF5B84C4), // lines: calm blue
        Color(0xFFE5A73E), // squares: honey
        Color(0xFF6BB38A), // corners: sage
        Terracotta, // L/J
        Color(0xFF9179C2), // T: lavender
        Color(0xFF4FA8B6), // S/Z: teal
    ),
)

val DarkBlokoraColors = BlokoraColors(
    isDark = true,
    background = Color(0xFF121419),
    surface = Color(0xFF1C1F26),
    surfaceMuted = Color(0xFF22262E),
    boardBackground = Color(0xFF1A1D24),
    cellEmpty = Color(0xFF272B34),
    textPrimary = Color(0xFFEEEBE5),
    textSecondary = Color(0xFF9A9EA8),
    textTertiary = Color(0xFF5E636E),
    accent = Color(0xFFEEEBE5),
    onAccent = Color(0xFF121419),
    highlight = Color(0xFFF08B70),
    invalid = Color(0xFFE5675A),
    outline = Color(0xFF2E323B),
    scrim = Color(0xB3000000),
    shadow = Color(0x66000000),
    blocks = listOf(
        Color(0xFF6F97D6),
        Color(0xFFEFB552),
        Color(0xFF7CC49B),
        Color(0xFFEC8B71),
        Color(0xFFA28CD4),
        Color(0xFF5EBAC8),
    ),
)

/** A darker shade of this colour, for the bevelled edge of a block. */
fun Color.shade(amount: Float): Color = lerp(this, Color.Black, amount)

/** A lighter tint of this colour. */
fun Color.tint(amount: Float): Color = lerp(this, Color.White, amount)
