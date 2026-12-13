package com.genoma.blokora.game.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalBlokoraColors = staticCompositionLocalOf { LightBlokoraColors }
private val LocalBlokoraTypography = staticCompositionLocalOf { DefaultBlokoraTypography }

/** Entry point to the design tokens: `BlokoraTheme.colors`, `BlokoraTheme.type`. */
object BlokoraTheme {
    val colors: BlokoraColors
        @Composable @ReadOnlyComposable get() = LocalBlokoraColors.current

    val type: BlokoraTypography
        @Composable @ReadOnlyComposable get() = LocalBlokoraTypography.current
}

@Composable
fun BlokoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkBlokoraColors else LightBlokoraColors
    // Material components (switches, dialogs, ripples) follow the same palette.
    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            secondary = colors.highlight,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceMuted,
            onSurfaceVariant = colors.textSecondary,
            surfaceContainerHigh = colors.surface,
            outline = colors.outline,
            error = colors.invalid,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            secondary = colors.highlight,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceMuted,
            onSurfaceVariant = colors.textSecondary,
            surfaceContainerHigh = colors.surface,
            outline = colors.outline,
            error = colors.invalid,
        )
    }
    CompositionLocalProvider(
        LocalBlokoraColors provides colors,
        LocalBlokoraTypography provides DefaultBlokoraTypography,
    ) {
        MaterialTheme(colorScheme = materialScheme, content = content)
    }
}
