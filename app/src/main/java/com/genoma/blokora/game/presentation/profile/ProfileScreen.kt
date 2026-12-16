package com.genoma.blokora.game.presentation.profile

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.genoma.blokora.game.R
import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.account.CredentialUi
import com.genoma.blokora.game.account.UserProfile
import com.genoma.blokora.game.data.PlayerStats
import com.genoma.blokora.game.presentation.components.ActionRow
import com.genoma.blokora.game.presentation.components.BlokoraCard
import com.genoma.blokora.game.presentation.components.BlokoraIcon
import com.genoma.blokora.game.presentation.components.GoogleSignInButton
import com.genoma.blokora.game.presentation.components.PixelTag
import com.genoma.blokora.game.presentation.components.ProfileAvatar
import com.genoma.blokora.game.presentation.components.RowDivider
import com.genoma.blokora.game.presentation.components.ScreenTopBar
import com.genoma.blokora.game.presentation.components.SettingsSection
import com.genoma.blokora.game.presentation.components.StatTile
import com.genoma.blokora.game.presentation.components.contentWidth
import com.genoma.blokora.game.presentation.components.dropIn
import com.genoma.blokora.game.presentation.components.formatScore
import com.genoma.blokora.game.presentation.components.rememberEntrance
import com.genoma.blokora.game.presentation.components.topGlow
import com.genoma.blokora.game.presentation.login.message
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Bolt
import com.genoma.blokora.game.presentation.theme.Grape
import com.genoma.blokora.game.presentation.theme.Mint
import com.genoma.blokora.game.presentation.theme.Radius
import com.genoma.blokora.game.presentation.theme.Spacing
import com.genoma.blokora.game.presentation.theme.Sun
import java.text.DateFormat
import java.util.Date

@Composable
fun ProfileRoute(
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    LaunchedEffect(viewModel) { viewModel.signedOut.collect { onSignedOut() } }
    ProfileScreen(
        state = state,
        onBack = onBack,
        onSignIn = { if (activity != null) viewModel.signInWithGoogle(CredentialUi { activity }) },
        onSignOut = viewModel::signOut,
        onDeleteAccount = { if (activity != null) viewModel.deleteAccount(CredentialUi { activity }) },
    )
}

/**
 * The player's profile: their Google photo, name and email (or a guest card that offers
 * sign-in), their lifetime stats, and signing out.
 */
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BlokoraTheme.colors
    val entrance = rememberEntrance(items = 4)
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val profile = (state.account as? AccountState.SignedIn)?.profile

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ScreenTopBar(title = stringResource(R.string.profile), onBack = onBack, modifier = Modifier.contentWidth())
        Spacer(Modifier.height(Spacing.lg))

        IdentityCard(
            state = state,
            profile = profile,
            onSignIn = onSignIn,
            modifier = Modifier
                .contentWidth()
                .dropIn(entrance, 0),
        )

        Spacer(Modifier.height(Spacing.lg))
        Column(
            Modifier
                .contentWidth()
                .dropIn(entrance, 1),
        ) {
            Text(
                text = stringResource(R.string.profile_stats).uppercase(),
                style = BlokoraTheme.type.label,
                color = colors.textSecondary,
                modifier = Modifier
                    .padding(start = Spacing.xs, bottom = Spacing.xs)
                    .semantics { heading() },
            )
            StatsGrid(state.stats)
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = stringResource(if (profile != null) R.string.profile_stats_note else R.string.profile_stats_note_guest),
                style = BlokoraTheme.type.bodySmall,
                color = colors.textTertiary,
                modifier = Modifier.padding(horizontal = Spacing.xs),
            )
        }

        if (state.account != null && state.account != AccountState.Undecided) {
            Spacer(Modifier.height(Spacing.lg))
            SettingsSection(
                title = stringResource(R.string.account),
                modifier = Modifier
                    .contentWidth()
                    .dropIn(entrance, 2),
            ) {
                if (profile != null) {
                    ActionRow(
                        icon = BlokoraIcon.SignOut,
                        tint = colors.textSecondary,
                        title = stringResource(R.string.sign_out),
                        description = stringResource(R.string.sign_out_description),
                        onClick = { confirmSignOut = true },
                        showChevron = false,
                    )
                    RowDivider()
                    ActionRow(
                        icon = BlokoraIcon.Trash,
                        tint = colors.invalid,
                        title = stringResource(if (state.isDeleting) R.string.deleting_account else R.string.delete_account),
                        description = stringResource(R.string.delete_account_description),
                        onClick = { if (!state.isDeleting) confirmDelete = true },
                        titleColor = colors.invalid,
                        showChevron = false,
                    )
                } else {
                    ActionRow(
                        icon = BlokoraIcon.SignOut,
                        tint = colors.textSecondary,
                        title = stringResource(R.string.leave_guest),
                        description = stringResource(R.string.leave_guest_description),
                        onClick = onSignOut,
                        showChevron = false,
                    )
                }
            }
            AnimatedVisibility(visible = state.deleteFailed) {
                Text(
                    text = stringResource(R.string.delete_account_failed),
                    style = BlokoraTheme.type.bodySmall,
                    color = colors.invalid,
                    modifier = Modifier
                        .contentWidth()
                        .padding(horizontal = Spacing.xs, vertical = Spacing.sm)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        Spacer(Modifier.height(Spacing.xl))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_account_confirm_title)) },
            text = { Text(stringResource(R.string.delete_account_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDeleteAccount()
                }) {
                    Text(stringResource(R.string.delete_account_confirm), color = colors.invalid)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.cancel), color = colors.textPrimary)
                }
            },
            containerColor = colors.surfaceMuted,
        )
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text(stringResource(R.string.sign_out_confirm_title)) },
            text = { Text(stringResource(R.string.sign_out_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    onSignOut()
                }) {
                    Text(stringResource(R.string.sign_out), color = colors.invalid)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) {
                    Text(stringResource(R.string.cancel), color = colors.textPrimary)
                }
            },
            containerColor = colors.surfaceMuted,
        )
    }
}

/** Avatar, name and email for a signed-in player; for a guest, a short note and the sign-in button. */
@Composable
private fun IdentityCard(
    state: ProfileUiState,
    profile: UserProfile?,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BlokoraTheme.colors
    val type = BlokoraTheme.type
    BlokoraCard(
        modifier = modifier
            .clip(Radius.card)
            .topGlow(Grape, strength = if (colors.isDark) 0.2f else 0.1f),
        padding = Spacing.lg,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ProfileAvatar(account = state.account, photoFile = state.photoFile, size = 104.dp, ring = true)
            Spacer(Modifier.height(Spacing.md))
            if (profile != null) {
                Text(
                    text = profile.name,
                    style = type.headline,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = profile.email,
                    style = type.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Spacing.md))
                PixelTag(text = stringResource(R.string.signed_in_with_google), dot = Mint, background = colors.surfaceMuted)
                if (profile.signedInAt > 0) {
                    Spacer(Modifier.height(Spacing.xs))
                    val since = remember(profile.signedInAt) {
                        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(profile.signedInAt))
                    }
                    Text(
                        text = stringResource(R.string.member_since, since),
                        style = type.bodySmall,
                        color = colors.textTertiary,
                    )
                }
            } else {
                Text(text = stringResource(R.string.guest_player), style = type.headline, color = colors.textPrimary)
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.guest_body),
                    style = type.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Spacing.lg))
                GoogleSignInButton(onClick = onSignIn, busy = state.isSigningIn, modifier = Modifier.fillMaxWidth())
                AnimatedVisibility(visible = state.problem != null) {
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
            }
        }
    }
}

@Composable
private fun StatsGrid(stats: PlayerStats) {
    val colors = BlokoraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            StatTile(stringResource(R.string.best_score), formatScore(stats.bestScore), Modifier.weight(1f), valueColor = Sun)
            StatTile(stringResource(R.string.games_played), formatScore(stats.gamesPlayed), Modifier.weight(1f), valueColor = Mint)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            StatTile(stringResource(R.string.lines_cleared), formatScore(stats.totalLinesCleared), Modifier.weight(1f), valueColor = Bolt)
            StatTile(
                label = stringResource(R.string.best_combo),
                value = if (stats.bestCombo > 0) stringResource(R.string.combo_value, stats.bestCombo) else "–",
                modifier = Modifier.weight(1f),
                valueColor = colors.combo,
            )
        }
    }
}

@Preview(widthDp = 393, heightDp = 900)
@Composable
private fun ProfilePreview() {
    BlokoraTheme(darkTheme = true) {
        ProfileScreen(
            state = ProfileUiState(
                account = AccountState.SignedIn(
                    UserProfile(id = "1", name = "Asha Rao", email = "asha@example.com", photoUrl = null, signedInAt = 1_765_000_000_000),
                ),
                stats = PlayerStats(bestScore = 12480, gamesPlayed = 37, totalLinesCleared = 412, bestCombo = 4),
            ),
            onBack = {},
            onSignIn = {},
            onSignOut = {},
            onDeleteAccount = {},
        )
    }
}

@Preview(widthDp = 393, heightDp = 900)
@Composable
private fun GuestProfilePreview() {
    BlokoraTheme(darkTheme = false) {
        ProfileScreen(
            state = ProfileUiState(account = AccountState.Guest),
            onBack = {},
            onSignIn = {},
            onSignOut = {},
            onDeleteAccount = {},
        )
    }
}
