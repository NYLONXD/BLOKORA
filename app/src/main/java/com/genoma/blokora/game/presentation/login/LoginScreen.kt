package com.genoma.blokora.game.presentation.login

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.genoma.blokora.game.R
import com.genoma.blokora.game.account.CredentialUi
import com.genoma.blokora.game.account.SignInProblem
import com.genoma.blokora.game.presentation.components.BlokoraLogo
import com.genoma.blokora.game.presentation.components.FallingPieces
import com.genoma.blokora.game.presentation.components.GoogleSignInButton
import com.genoma.blokora.game.presentation.components.RainbowText
import com.genoma.blokora.game.presentation.components.TextButton
import com.genoma.blokora.game.presentation.components.TileGridBackdrop
import com.genoma.blokora.game.presentation.components.contentWidth
import com.genoma.blokora.game.presentation.components.dropIn
import com.genoma.blokora.game.presentation.components.rememberEntrance
import com.genoma.blokora.game.presentation.components.rememberReduceMotion
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Spacing

@Composable
fun LoginRoute(
    onDone: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    LaunchedEffect(viewModel) { viewModel.done.collect { onDone() } }
    LoginScreen(
        state = state,
        onGoogle = {
            if (activity != null) viewModel.signInWithGoogle(CredentialUi { activity })
        },
        onGuest = viewModel::continueAsGuest,
    )
}

/**
 * The login screen, in the website hero's style: falling pieces over the drifting tile
 * grid, the BLOKORA mark building itself, the headline, and Continue with Google, or play
 * as a guest. Guests can sign in later from their profile.
 */
@Composable
fun LoginScreen(
    state: LoginUiState,
    onGoogle: () -> Unit,
    onGuest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BlokoraTheme.colors
    val type = BlokoraTheme.type
    val entrance = rememberEntrance(items = 6)
    val reduceMotion = rememberReduceMotion()
    val markProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) { markProgress.animateTo(1f, tween(900, delayMillis = 100, easing = LinearEasing)) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        TileGridBackdrop(Modifier.fillMaxSize())
        FallingPieces(Modifier.fillMaxSize())

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            val viewport = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // At least a screen tall, so the brand sits in the middle and the buttons at the
                // bottom; on small screens or large fonts the content scrolls instead.
                Column(
                    modifier = Modifier
                        .contentWidth()
                        .heightIn(min = viewport),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(56.dp))

                    Column(
                        modifier = Modifier.padding(vertical = Spacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BlokoraLogo(markSize = 84.dp, progress = markProgress.value, wordmarkAlpha = markProgress.value)
                        Spacer(Modifier.height(Spacing.xl))
                        Text(
                            text = stringResource(R.string.login_title),
                            style = type.display,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .dropIn(entrance, 1, distance = 40.dp)
                                .semantics { heading() },
                        )
                        RainbowText(
                            text = stringResource(R.string.hero_line_two),
                            style = type.display,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.dropIn(entrance, 2, distance = 40.dp),
                        )
                        Spacer(Modifier.height(Spacing.md))
                        Text(
                            text = stringResource(R.string.login_body),
                            style = type.body,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.dropIn(entrance, 3),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = Spacing.sm)
                            .dropIn(entrance, 4),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        GoogleSignInButton(onClick = onGoogle, busy = state.isBusy, modifier = Modifier.fillMaxWidth())
                        AnimatedVisibility(
                            visible = state.problem != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Text(
                                text = state.problem?.let { stringResource(it.message) }.orEmpty(),
                                style = type.bodySmall,
                                color = colors.invalid,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = Spacing.sm)
                                    .semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        Spacer(Modifier.height(Spacing.xs))
                        TextButton(
                            text = stringResource(R.string.play_as_guest),
                            onClick = onGuest,
                            color = colors.textPrimary,
                            enabled = !state.isBusy,
                        )
                        PrivacyLink()
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyLink(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val url = stringResource(R.string.privacy_url)
    val noBrowser = stringResource(R.string.link_unavailable)
    TextButton(
        text = stringResource(R.string.login_privacy),
        onClick = {
            try {
                uriHandler.openUri(url)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, noBrowser, Toast.LENGTH_SHORT).show()
            } catch (_: IllegalArgumentException) {
                Toast.makeText(context, noBrowser, Toast.LENGTH_SHORT).show()
            }
        },
        color = BlokoraTheme.colors.textTertiary,
        modifier = modifier,
    )
}

/** What to tell the player about a failed sign-in. */
val SignInProblem.message: Int
    get() = when (this) {
        SignInProblem.NoAccount -> R.string.sign_in_no_account
        SignInProblem.Unavailable -> R.string.sign_in_unavailable
        SignInProblem.NotConfigured -> R.string.sign_in_not_configured
        SignInProblem.Interrupted -> R.string.sign_in_interrupted
        SignInProblem.Unknown -> R.string.sign_in_failed
    }

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun LoginPreview() {
    BlokoraTheme(darkTheme = true) {
        LoginScreen(state = LoginUiState(problem = SignInProblem.NoAccount), onGoogle = {}, onGuest = {})
    }
}
