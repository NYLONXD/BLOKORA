package com.genoma.blokora.game.presentation.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.genoma.blokora.game.R
import com.genoma.blokora.game.presentation.components.BRAND_NAME
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Spacing
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The splash stays up at least this long, so the studio logo is seen, not flashed. */
private const val MIN_SPLASH_MS = 1500

/** Size of the logo image: the same as the system splash icon, so the hand-over is invisible. */
private val LogoSize = 288.dp

// The GENOMA logo's charcoal and red, for the loading bar.
private val StudioCharcoal = Color(0xFF1F2233)
private val StudioRed = Color(0xFFE3001B)
private val StudioTrack = Color(0xFFEDEDF0)
private val StudioMuted = Color(0xFF8A8A94)

@Composable
fun SplashRoute(
    onFinished: (StartDestination) -> Unit,
    viewModel: SplashViewModel = viewModel(factory = SplashViewModel.Factory),
) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    SplashScreen(destination = destination, onFinished = onFinished)
}

/**
 * The studio splash: the GENOMA logo on white, exactly where the system splash drew it,
 * with a thin loading bar in the logo's colours. The bar fills over [MIN_SPLASH_MS] while
 * the app loads, completes once loading is done, and then the app takes over.
 */
@Composable
fun SplashScreen(destination: StartDestination?, onFinished: (StartDestination) -> Unit) {
    val progress = remember { Animatable(0f) }
    val extrasAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(1f) }
    val currentDestination by rememberUpdatedState(destination)
    val currentOnFinished by rememberUpdatedState(onFinished)

    LaunchedEffect(Unit) {
        launch { extrasAlpha.animateTo(1f, tween(360, delayMillis = 120)) }
        // A gentle breath on the logo while it waits.
        launch {
            logoScale.animateTo(1.04f, tween(MIN_SPLASH_MS / 2, easing = FastOutSlowInEasing))
            logoScale.animateTo(1f, tween(MIN_SPLASH_MS / 2, easing = FastOutSlowInEasing))
        }
        progress.animateTo(0.86f, tween(MIN_SPLASH_MS, easing = FastOutSlowInEasing))
        val next = snapshotFlow { currentDestination }.filterNotNull().first()
        progress.animateTo(1f, tween(220, easing = LinearEasing))
        currentOnFinished(next)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
    ) {
        Image(
            painter = painterResource(R.drawable.genoma_splash_logo),
            contentDescription = stringResource(R.string.studio_name),
            modifier = Modifier
                .align(Alignment.Center)
                .size(LogoSize)
                .graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                },
        )
        val loading = stringResource(R.string.loading)
        LoadingBar(
            progress = { progress.value },
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 104.dp)
                .width(136.dp)
                .height(4.dp)
                .graphicsLayer { alpha = extrasAlpha.value }
                .semantics {
                    contentDescription = loading
                    progressBarRangeInfo = ProgressBarRangeInfo(progress.value, 0f..1f)
                },
        )
        Text(
            text = BRAND_NAME,
            style = BlokoraTheme.type.label.copy(letterSpacing = 0.32.em),
            color = StudioMuted,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = Spacing.xl)
                .graphicsLayer { alpha = extrasAlpha.value },
        )
    }
}

/** A rounded track that fills from charcoal to red, like the logo's two strokes. */
@Composable
private fun LoadingBar(progress: () -> Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(StudioTrack, cornerRadius = radius)
        val filled = size.width * progress().coerceIn(0f, 1f)
        if (filled > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(StudioCharcoal, StudioRed), startX = 0f, endX = size.width),
                topLeft = Offset.Zero,
                size = Size(filled, size.height),
                cornerRadius = radius,
            )
        }
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun SplashPreview() {
    BlokoraTheme { SplashScreen(destination = null, onFinished = {}) }
}
