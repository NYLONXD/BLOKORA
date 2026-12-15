package com.genoma.blokora.game.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.genoma.blokora.game.R

/**
 * Type scale, set in the website's three faces: Unbounded for display text and numbers,
 * Manrope for reading text, and Silkscreen for small pixel-style tags. Numbers use tabular
 * figures so scores don't jitter while they count.
 *
 * The fonts cover Latin only; anything else (a player's name in another script) falls back
 * to the system font automatically.
 */
@Immutable
data class BlokoraTypography(
    val wordmark: TextStyle,
    /** Big hero lines on the home and login screens. */
    val display: TextStyle,
    val score: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val number: TextStyle,
    val label: TextStyle,
    val button: TextStyle,
    /** Pixel-font tags: "Combo ×3", "Coming soon". */
    val pixel: TextStyle,
)

val Unbounded = FontFamily(
    Font(R.font.unbounded_500, FontWeight.Medium),
    Font(R.font.unbounded_600, FontWeight.SemiBold),
    Font(R.font.unbounded_700, FontWeight.Bold),
)

val Manrope = FontFamily(
    Font(R.font.manrope_400, FontWeight.Normal),
    Font(R.font.manrope_500, FontWeight.Medium),
    Font(R.font.manrope_600, FontWeight.SemiBold),
    Font(R.font.manrope_700, FontWeight.Bold),
    Font(R.font.manrope_800, FontWeight.ExtraBold),
)

val Silkscreen = FontFamily(
    Font(R.font.silkscreen_400, FontWeight.Normal),
    Font(R.font.silkscreen_700, FontWeight.Bold),
)

private const val TABULAR = "tnum"

val DefaultBlokoraTypography = BlokoraTypography(
    wordmark = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = 0.3.em),
    display = TextStyle(
        fontFamily = Unbounded,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.035).em,
    ),
    score = TextStyle(
        fontFamily = Unbounded,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.02).em,
        fontFeatureSettings = TABULAR,
    ),
    headline = TextStyle(
        fontFamily = Unbounded,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.02).em,
    ),
    title = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp),
    body = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    number = TextStyle(
        fontFamily = Unbounded,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontFeatureSettings = TABULAR,
    ),
    label = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.em,
    ),
    button = TextStyle(fontFamily = Unbounded, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.01.em),
    pixel = TextStyle(fontFamily = Silkscreen, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
)
