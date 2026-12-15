package com.genoma.blokora.game.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * BLOKORA's colour tokens, taken from the website (blokora.genoma.in): a black page, quiet
 * white type, and seven bright colours. Six of them are the block families; the seventh,
 * candy pink, marks combos. The light theme keeps the same bright blocks on a white page.
 */
@Immutable
data class BlokoraColors(
    val isDark: Boolean,
    val background: Color,
    /** Cards, sheets and round buttons. */
    val surface: Color,
    /** Insets inside a card (summary rows, segmented controls). */
    val surfaceMuted: Color,
    val boardBackground: Color,
    val cellEmpty: Color,
    /** Faint ring drawn around every empty cell. */
    val cellRing: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    /** Selected controls and switches. */
    val accent: Color,
    val onAccent: Color,
    /** The bright highlight: best score, crown, points earned. */
    val highlight: Color,
    /** Combo chips. */
    val combo: Color,
    val invalid: Color,
    /** Hairline ring around cards, buttons and the board. */
    val outline: Color,
    val scrim: Color,
    val shadow: Color,
    /** How strongly blocks glow in their own colour: full on black, faint on white. */
    val glow: Float,
    /** Block colours; board colour index 1 maps to the first entry. */
    val blocks: List<Color>,
) {
    fun block(colorIndex: Int): Color = blocks[(colorIndex - 1).mod(blocks.size)]
}

// The website's colours, "turned all the way up".
val Bolt = Color(0xFF2F7DFF)
val Sun = Color(0xFFFFD60A)
val Mint = Color(0xFF00E57A)
val Flame = Color(0xFFFF5A1F)
val Grape = Color(0xFFB44DFF)
val Aqua = Color(0xFF00E5FF)
val Candy = Color(0xFFFF2D87)

/** One per block family, in ShapeCatalog's colour order: lines, squares, corners, L/J, T, S/Z. */
private val BlockColors = listOf(Bolt, Sun, Mint, Flame, Grape, Aqua)

/** The rainbow used on the primary button's rim and on gradient headlines. Starts and ends on blue. */
val Rainbow = listOf(Bolt, Aqua, Mint, Sun, Flame, Candy, Grape, Bolt)

/** The brand's accent block in the BLOKORA mark. */
val BrandAccent = Flame

val DarkBlokoraColors = BlokoraColors(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF0D0D10),
    surfaceMuted = Color(0xFF17171B),
    boardBackground = Color(0xFF09090B),
    cellEmpty = Color(0xFF141417),
    cellRing = Color(0x0DFFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA1A1AA),
    textTertiary = Color(0xFF5C5C66),
    accent = Sun,
    onAccent = Color(0xFF000000),
    highlight = Sun,
    combo = Candy,
    invalid = Color(0xFFFF2D55),
    outline = Color(0x1FFFFFFF),
    scrim = Color(0xD9000000),
    shadow = Color(0x99000000),
    glow = 1f,
    blocks = BlockColors,
)

val LightBlokoraColors = BlokoraColors(
    isDark = false,
    background = Color(0xFFF4F4F6),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFECECF0),
    boardBackground = Color(0xFFFFFFFF),
    cellEmpty = Color(0xFFEEEEF2),
    cellRing = Color(0x0A000000),
    textPrimary = Color(0xFF0A0A0B),
    textSecondary = Color(0xFF5B5B66),
    textTertiary = Color(0xFFA1A1AA),
    accent = Color(0xFF0A0A0B),
    onAccent = Color(0xFFFFFFFF),
    highlight = Color(0xFFE8590C),
    combo = Color(0xFFE0136C),
    invalid = Color(0xFFE5193F),
    outline = Color(0x1A000000),
    scrim = Color(0x990A0A0B),
    shadow = Color(0x290A0A0B),
    glow = 0.35f,
    blocks = BlockColors,
)

/** A darker shade of this colour, for the bevelled edge of a block. */
fun Color.shade(amount: Float): Color = lerp(this, Color.Black, amount)

/** A lighter tint of this colour. */
fun Color.tint(amount: Float): Color = lerp(this, Color.White, amount)
