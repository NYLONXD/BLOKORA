package com.genoma.blokora.game.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.genoma.blokora.game.presentation.game.GameRoute
import com.genoma.blokora.game.presentation.game.GameViewModel
import com.genoma.blokora.game.presentation.home.HomeRoute
import com.genoma.blokora.game.presentation.settings.SettingsRoute
import com.genoma.blokora.game.presentation.splash.SplashRoute
import com.genoma.blokora.game.presentation.splash.StartDestination
import com.genoma.blokora.game.presentation.theme.Motion

object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val SETTINGS = "settings"

    private const val NEW_GAME = GameViewModel.ARG_NEW_GAME
    const val GAME = "game?$NEW_GAME={$NEW_GAME}"

    /** The game screen; [newGame] starts over instead of continuing the saved game. */
    fun game(newGame: Boolean) = "game?$NEW_GAME=$newGame"
}

/**
 * The app's screens: the studio splash, then Home, from which the game and Settings open.
 * Sub-screens slide in from the side; the splash and the game fade.
 */
@Composable
fun AppNavigation(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        enterTransition = { fadeIn(tween(Motion.EMPHASIS)) },
        exitTransition = { fadeOut(tween(Motion.STANDARD)) },
        popEnterTransition = { fadeIn(tween(Motion.EMPHASIS)) },
        popExitTransition = { fadeOut(tween(Motion.STANDARD)) },
    ) {
        composable(Routes.SPLASH, exitTransition = { fadeOut(tween(Motion.EMPHASIS + 120)) }) { entry ->
            SplashRoute(
                onFinished = { destination ->
                    navController.navigateFrom(entry, destination.route) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.HOME, enterTransition = { homeEnter() }) { entry ->
            HomeRoute(
                onPlay = { navController.navigateFrom(entry, Routes.game(newGame = false)) },
                onNewGame = { navController.navigateFrom(entry, Routes.game(newGame = true)) },
                onSettings = { navController.navigateFrom(entry, Routes.SETTINGS) },
            )
        }

        composable(
            route = Routes.GAME,
            arguments = listOf(
                navArgument(GameViewModel.ARG_NEW_GAME) {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
            enterTransition = { fadeIn(tween(Motion.EMPHASIS)) + scaleIn(tween(Motion.EMPHASIS), initialScale = 0.96f) },
        ) {
            GameRoute(onHome = { navController.backToHome() })
        }

        composable(
            route = Routes.SETTINGS,
            enterTransition = { slideIn() },
            popExitTransition = { slideOut() },
        ) {
            SettingsRoute(onBack = { navController.popBackStack() })
        }
    }
}

val StartDestination.route: String
    get() = when (this) {
        StartDestination.Home -> Routes.HOME
    }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.homeEnter(): EnterTransition =
    fadeIn(tween(Motion.EMPHASIS + 120))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideIn(): EnterTransition =
    slideInHorizontally(tween(Motion.EMPHASIS)) { it / 5 } + fadeIn(tween(Motion.STANDARD))

private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideOut(): ExitTransition =
    slideOutHorizontally(tween(Motion.STANDARD)) { it / 5 } + fadeOut(tween(Motion.QUICK))

/**
 * Navigates only while [from] is the screen on top, so a double tap (or a tap during a
 * transition) can't open the same screen twice.
 */
fun NavHostController.navigateFrom(from: NavBackStackEntry, route: String, builder: NavOptionsBuilder.() -> Unit = {}) {
    if (from.lifecycle.currentState == Lifecycle.State.RESUMED) navigate(route, builder)
}

/** Back to Home, wherever it is in the back stack; opens it if it isn't there. */
fun NavHostController.backToHome() {
    if (!popBackStack(Routes.HOME, inclusive = false)) {
        navigate(Routes.HOME) { popUpTo(0) }
    }
}
