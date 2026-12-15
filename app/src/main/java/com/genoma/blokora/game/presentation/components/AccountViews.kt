package com.genoma.blokora.game.presentation.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.genoma.blokora.game.R
import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.account.UserProfile
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Bolt
import com.genoma.blokora.game.presentation.theme.Candy
import com.genoma.blokora.game.presentation.theme.Grape
import com.genoma.blokora.game.presentation.theme.Radius
import com.genoma.blokora.game.presentation.theme.Sizes
import com.genoma.blokora.game.presentation.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * "Continue with Google", following Google's branding rules for the button: the full-colour
 * "G" on a white (light theme) or near-black (dark theme) pill with a grey border, set in
 * the system font. Shows a spinner while [busy].
 */
@Composable
fun GoogleSignInButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
) {
    val dark = BlokoraTheme.colors.isDark
    val fill = if (dark) Color(0xFF131314) else Color.White
    val border = if (dark) Color(0xFF8E918F) else Color(0xFF747775)
    val content = if (dark) Color(0xFFE3E3E3) else Color(0xFF1F1F1F)
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Box(
        modifier = modifier
            .scaled(scale)
            .defaultMinSize(minHeight = Sizes.buttonHeight)
            .clip(Radius.pill)
            .background(fill)
            .border(1.dp, border, Radius.pill)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = !busy,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = Spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (busy) {
                CircularProgressIndicator(color = content, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Image(painter = painterResource(R.drawable.ic_google_g), contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(if (busy) R.string.signing_in else R.string.continue_with_google),
                style = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 15.sp),
                color = content,
                maxLines = 1,
            )
        }
    }
}

/** Loads the saved profile photo; null until it's loaded, or when there is none. */
@Composable
private fun rememberProfilePhoto(profile: UserProfile?, photoFile: File?): ImageBitmap? {
    val savedAt = profile?.photoSavedAt ?: 0L
    val photo by produceState<ImageBitmap?>(initialValue = null, photoFile, savedAt) {
        value = if (photoFile == null || savedAt <= 0L) {
            null
        } else {
            withContext(Dispatchers.IO) {
                photoFile.takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }?.asImageBitmap()
            }
        }
    }
    return photo
}

/**
 * The player's avatar: their Google photo, or their initials on a colour gradient, or a
 * person icon for guests. With [ring] it sits in the website's spinning rainbow rim.
 */
@Composable
fun ProfileAvatar(
    account: AccountState?,
    photoFile: File?,
    size: Dp,
    modifier: Modifier = Modifier,
    ring: Boolean = false,
) {
    val colors = BlokoraTheme.colors
    val profile = (account as? AccountState.SignedIn)?.profile
    val photo = rememberProfilePhoto(profile, photoFile)
    val ringWidth = if (ring) (size.value * 0.04f).coerceAtLeast(2f).dp else 0.dp
    val angle = if (ring) rememberRainbowSpin(periodMillis = 6000) else null
    val description = profile?.let { stringResource(R.string.avatar_description, it.name) }
    Box(
        modifier = modifier
            .size(size)
            .clip(Radius.pill)
            .then(if (angle != null) Modifier.rainbowFill(angle) else Modifier.background(colors.outline))
            .padding(if (ring) ringWidth else 1.dp)
            .clip(Radius.pill)
            .background(colors.background)
            .padding(if (ring) ringWidth else 0.dp)
            .clip(Radius.pill)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        when {
            photo != null -> Image(
                bitmap = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            profile != null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Bolt, Grape, Candy))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = profile.initials,
                    style = BlokoraTheme.type.title.copy(fontSize = (size.value * 0.34f).sp, lineHeight = (size.value * 0.4f).sp),
                    color = Color.White,
                    maxLines = 1,
                )
            }

            else -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(BlokoraIcon.Profile, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(size * 0.5f))
            }
        }
    }
}

/** The round avatar button in Home's top bar, opening the profile. */
@Composable
fun AvatarButton(
    account: AccountState?,
    photoFile: File?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.88f)
    val description = stringResource(R.string.open_profile)
    Box(
        modifier = modifier
            .size(Sizes.iconButton)
            .scaled(scale)
            .clip(Radius.pill)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        ProfileAvatar(account = account, photoFile = photoFile, size = Sizes.iconButton)
    }
}
