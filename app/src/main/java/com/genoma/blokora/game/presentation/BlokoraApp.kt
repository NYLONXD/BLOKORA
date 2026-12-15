package com.genoma.blokora.game.presentation

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.genoma.blokora.game.data.GamePreferences
import com.genoma.blokora.game.data.ThemeMode
import com.genoma.blokora.game.navigation.AppNavigation
import com.genoma.blokora.game.navigation.Routes
import com.genoma.blokora.game.presentation.theme.BlokoraTheme

/** The whole app: the theme the player picked, and the screens. */
@Composable
fun BlokoraApp(preferences: GamePreferences) {
    val settings by preferences.settings.collectAsStateWithLifecycle(initialValue = null)
    val darkTheme = when (settings?.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM, null -> isSystemInDarkTheme()
    }
    BlokoraTheme(darkTheme = darkTheme) {
        val navController = rememberNavController()
        val entry by navController.currentBackStackEntryAsState()
        // The studio splash is white in both themes.
        val onSplash = entry == null || entry?.destination?.route == Routes.SPLASH
        SystemBarIcons(darkIcons = onSplash || !darkTheme)
        AppNavigation(navController)
    }
}

/** Dark status and navigation bar icons on light screens, light ones on dark screens. */
@Composable
private fun SystemBarIcons(darkIcons: Boolean) {
    val view = LocalView.current
    val activity = LocalActivity.current ?: return
    if (view.isInEditMode) return
    SideEffect {
        WindowCompat.getInsetsController(activity.window, view).run {
            isAppearanceLightStatusBars = darkIcons
            isAppearanceLightNavigationBars = darkIcons
        }
    }
}
