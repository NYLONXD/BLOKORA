package com.genoma.blokora.game.presentation.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.genoma.blokora.game.R
import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.data.Settings
import com.genoma.blokora.game.data.ThemeMode
import com.genoma.blokora.game.presentation.components.ActionRow
import com.genoma.blokora.game.presentation.components.BlokoraIcon
import com.genoma.blokora.game.presentation.components.RowDivider
import com.genoma.blokora.game.presentation.components.RowIcon
import com.genoma.blokora.game.presentation.components.ScreenTopBar
import com.genoma.blokora.game.presentation.components.SegmentedChoice
import com.genoma.blokora.game.presentation.components.SettingsSection
import com.genoma.blokora.game.presentation.components.SwitchRow
import com.genoma.blokora.game.presentation.components.contentWidth
import com.genoma.blokora.game.presentation.theme.Aqua
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Bolt
import com.genoma.blokora.game.presentation.theme.Grape
import com.genoma.blokora.game.presentation.theme.Mint
import com.genoma.blokora.game.presentation.theme.Spacing
import com.genoma.blokora.game.presentation.theme.Sun

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onProfile: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resetDone = stringResource(R.string.statistics_reset_done)
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            when (message) {
                SettingsMessage.StatisticsReset -> Toast.makeText(context, resetDone, Toast.LENGTH_SHORT).show()
            }
        }
    }
    SettingsScreen(
        state = state,
        onBack = onBack,
        onSoundChange = viewModel::setSoundEnabled,
        onHapticsChange = viewModel::setHapticsEnabled,
        onThemeChange = viewModel::setThemeMode,
        onResetStatistics = viewModel::resetStatistics,
        onProfile = onProfile,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onResetStatistics: () -> Unit,
    onProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BlokoraTheme.colors
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    val settings = state.settings

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ScreenTopBar(title = stringResource(R.string.settings), onBack = onBack, modifier = Modifier.contentWidth())
        Spacer(Modifier.height(Spacing.lg))

        Column(Modifier.contentWidth()) {
            val profile = (state.account as? AccountState.SignedIn)?.profile
            SettingsSection(stringResource(R.string.account)) {
                ActionRow(
                    icon = BlokoraIcon.Profile,
                    tint = Sun,
                    title = profile?.name ?: stringResource(R.string.guest_player),
                    description = profile?.email ?: stringResource(R.string.account_row_guest_description),
                    onClick = onProfile,
                )
            }
            Spacer(Modifier.height(Spacing.lg))

            SettingsSection(stringResource(R.string.settings_game)) {
                SwitchRow(
                    icon = if (settings.soundEnabled) BlokoraIcon.SoundOn else BlokoraIcon.SoundOff,
                    tint = Bolt,
                    title = stringResource(R.string.sound),
                    description = stringResource(R.string.sound_description),
                    checked = settings.soundEnabled,
                    onCheckedChange = onSoundChange,
                    enabled = !state.isLoading,
                )
                RowDivider()
                SwitchRow(
                    icon = BlokoraIcon.Vibrate,
                    tint = Mint,
                    title = stringResource(R.string.haptics),
                    description = stringResource(R.string.haptics_description),
                    checked = settings.hapticsEnabled,
                    onCheckedChange = onHapticsChange,
                    enabled = !state.isLoading,
                )
            }

            Spacer(Modifier.height(Spacing.lg))
            SettingsSection(stringResource(R.string.settings_look)) {
                Column(Modifier.padding(Spacing.md)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RowIcon(BlokoraIcon.Moon, Grape)
                        Spacer(Modifier.width(Spacing.md))
                        Column {
                            Text(text = stringResource(R.string.theme), style = BlokoraTheme.type.body, color = colors.textPrimary)
                            Text(
                                text = stringResource(R.string.theme_description),
                                style = BlokoraTheme.type.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(Spacing.sm))
                    SegmentedChoice(
                        options = ThemeMode.entries,
                        selected = settings.themeMode,
                        label = { mode ->
                            stringResource(
                                when (mode) {
                                    ThemeMode.SYSTEM -> R.string.theme_system
                                    ThemeMode.LIGHT -> R.string.theme_light
                                    ThemeMode.DARK -> R.string.theme_dark
                                },
                            )
                        },
                        onSelect = onThemeChange,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(Spacing.lg))
            SettingsSection(stringResource(R.string.statistics)) {
                ActionRow(
                    icon = BlokoraIcon.Restart,
                    tint = colors.invalid,
                    title = stringResource(R.string.reset_statistics),
                    description = stringResource(R.string.reset_statistics_description),
                    onClick = { confirmReset = true },
                    titleColor = colors.invalid,
                    showChevron = false,
                )
            }

            Spacer(Modifier.height(Spacing.lg))
            val uriHandler = LocalUriHandler.current
            val context = LocalContext.current
            val privacyUrl = stringResource(R.string.privacy_url)
            val noBrowser = stringResource(R.string.link_unavailable)
            SettingsSection(stringResource(R.string.settings_about)) {
                ActionRow(
                    icon = BlokoraIcon.Shield,
                    tint = Aqua,
                    title = stringResource(R.string.privacy_policy),
                    description = stringResource(R.string.privacy_description),
                    onClick = {
                        try {
                            uriHandler.openUri(privacyUrl)
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, noBrowser, Toast.LENGTH_SHORT).show()
                        } catch (_: IllegalArgumentException) {
                            Toast.makeText(context, noBrowser, Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }

            Spacer(Modifier.height(Spacing.lg))
            Text(
                text = stringResource(R.string.version, remember(context) { context.versionName() }),
                style = BlokoraTheme.type.bodySmall,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Spacing.xl))
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.reset_confirm_title)) },
            text = { Text(stringResource(R.string.reset_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    onResetStatistics()
                }) {
                    Text(stringResource(R.string.reset), color = colors.invalid)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(stringResource(R.string.cancel), color = colors.textPrimary)
                }
            },
            containerColor = colors.surfaceMuted,
        )
    }
}

/** The installed version name, e.g. "1.0.0". */
private fun Context.versionName(): String = try {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageInfo(packageName, 0)
    }
    info.versionName.orEmpty()
} catch (_: Exception) {
    ""
}

@Preview(widthDp = 393, heightDp = 1000)
@Composable
private fun SettingsPreview() {
    BlokoraTheme(darkTheme = true) {
        SettingsScreen(
            state = SettingsUiState(isLoading = false, settings = Settings(themeMode = ThemeMode.DARK)),
            onBack = {},
            onSoundChange = {},
            onHapticsChange = {},
            onThemeChange = {},
            onResetStatistics = {},
            onProfile = {},
        )
    }
}
