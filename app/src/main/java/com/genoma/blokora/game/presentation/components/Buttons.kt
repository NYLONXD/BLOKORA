package com.genoma.blokora.game.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Radius
import com.genoma.blokora.game.presentation.theme.Sizes
import com.genoma.blokora.game.presentation.theme.Spacing

/** Scale for a pressable element: springs down while pressed and back on release. */
@Composable
fun rememberPressScale(interaction: MutableInteractionSource, pressedScale: Float = 0.96f): () -> Float {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "pressScale",
    )
    return { scale }
}

/** Applies a scale read lazily in the draw phase, so pressing doesn't recompose. */
fun Modifier.scaled(scale: () -> Float): Modifier = graphicsLayer {
    val s = scale()
    scaleX = s
    scaleY = s
}

/** Large pill-shaped call to action. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: BlokoraIcon? = null,
    enabled: Boolean = true,
) {
    val colors = BlokoraTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Box(
        modifier = modifier
            .scaled(scale)
            .defaultMinSize(minHeight = Sizes.buttonHeight)
            .shadow(if (enabled) 10.dp else 0.dp, Radius.pill, ambientColor = colors.shadow, spotColor = colors.shadow)
            .clip(Radius.pill)
            .background(if (enabled) colors.accent else colors.surfaceMuted)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = Spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        val content = if (enabled) colors.onAccent else colors.textTertiary
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content)
                Spacer(Modifier.width(Spacing.xs))
            }
            Text(text = text, style = BlokoraTheme.type.button, color = content, maxLines = 1)
        }
    }
}

/** Quiet secondary action: an outlined pill. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: BlokoraIcon? = null,
    enabled: Boolean = true,
) {
    val colors = BlokoraTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    val content = if (enabled) colors.textPrimary else colors.textTertiary
    Box(
        modifier = modifier
            .scaled(scale)
            .defaultMinSize(minHeight = Sizes.buttonHeight)
            .clip(Radius.pill)
            .background(colors.surface)
            .border(1.dp, colors.outline, Radius.pill)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = Spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = content)
                Spacer(Modifier.width(Spacing.xs))
            }
            Text(
                text = text,
                style = BlokoraTheme.type.button,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Round icon-only button; [contentDescription] is what screen readers announce. */
@Composable
fun CircleIconButton(
    icon: BlokoraIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BlokoraTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.88f)
    Box(
        modifier = modifier
            .size(Sizes.iconButton)
            .scaled(scale)
            .shadow(3.dp, Radius.pill, ambientColor = colors.shadow, spotColor = colors.shadow)
            .clip(Radius.pill)
            .background(colors.surface)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary)
    }
}

/** A rounded tile showing a small label over a number. */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = BlokoraTheme.colors
    Column(
        modifier = modifier
            .clip(Radius.tile)
            .background(colors.surface)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
    ) {
        Text(
            text = label.uppercase(),
            style = BlokoraTheme.type.label,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(Spacing.xxs))
        Text(text = value, style = BlokoraTheme.type.number, color = colors.textPrimary, maxLines = 1)
    }
}

/** Full width on phones, capped at [Sizes.contentMaxWidth] on tablets. */
fun Modifier.contentWidth(): Modifier = this.widthIn(max = Sizes.contentMaxWidth).fillMaxWidth()
