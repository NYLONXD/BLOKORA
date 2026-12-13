package com.genoma.blokora.game.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Base palette. The full design system (block colours, typography, spacing) arrives in Step 5.
private val LightColors = lightColorScheme(
    primary = Color(0xFF3D5A80),
    onPrimary = Color.White,
    background = Color(0xFFF5F2ED),
    onBackground = Color(0xFF1F2430),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1F2430),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9DB4D3),
    onPrimary = Color(0xFF15171C),
    background = Color(0xFF15171C),
    onBackground = Color(0xFFE8E6E1),
    surface = Color(0xFF1E2128),
    onSurface = Color(0xFFE8E6E1),
)

@Composable
fun BlokoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
