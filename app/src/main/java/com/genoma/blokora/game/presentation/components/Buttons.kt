package com.genoma.blokora.game.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Motion
import com.genoma.blokora.game.presentation.theme.Radius
import com.genoma.blokora.game.presentation.theme.Rainbow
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

/** The rainbow's slow turn, in degrees; read while drawing so it never recomposes. */
@Composable
fun rememberRainbowSpin(periodMillis: Int = 4000): State<Float> =
    rememberInfiniteTransition(label = "rainbowSpin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(periodMillis, easing = LinearEasing), RepeatMode.Restart),
        label = "rainbowAngle",
    )

/** Fills the element with the website's slowly turning rainbow (a conic gradient). */
fun Modifier.rainbowFill(angle: State<Float>, colors: List<Color> = Rainbow): Modifier = drawBehind {
    val brush = Brush.sweepGradient(colors, center)
    rotate(angle.value) {
        // A circle bigger than the element, so the rotation never shows a corner.
        drawCircle(brush, radius = size.maxDimension, center = center)
    }
}

/**
 * The main call to action, as on the website: a pill with a slowly spinning rainbow rim.
 * While pressed, the rainbow floods the whole button and the label turns dark.
 */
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
    val pressed by interaction.collectIsPressedAsState()
    val angle = rememberRainbowSpin()
    val flood by animateFloatAsState(if (pressed && enabled) 1f else 0f, tween(Motion.QUICK), label = "flood")
    val content by animateColorAsState(
        targetValue = when {
            !enabled -> colors.textTertiary
            pressed -> Color.Black
            else -> colors.textPrimary
        },
        animationSpec = tween(Motion.QUICK),
        label = "primaryContent",
    )
    Box(
        modifier = modifier
            .scaled(scale)
            .defaultMinSize(minHeight = Sizes.buttonHeight)
            .clip(Radius.pill)
            .then(if (enabled) Modifier.rainbowFill(angle) else Modifier.background(colors.outline))
            .padding(2.dp)
            .clip(Radius.pill)
            .drawBehind { drawRect(colors.background, alpha = 1f - flood) }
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
        ButtonContent(text, icon, content)
    }
}

/** Quiet secondary action: a ringed pill that fills with the text colour while pressed. */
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
    val pressed by interaction.collectIsPressedAsState()
    val fill by animateColorAsState(
        if (pressed && enabled) colors.textPrimary else colors.surface,
        tween(Motion.QUICK),
        label = "secondaryFill",
    )
    val content by animateColorAsState(
        targetValue = when {
            !enabled -> colors.textTertiary
            pressed -> colors.background
            else -> colors.textPrimary
        },
        animationSpec = tween(Motion.QUICK),
        label = "secondaryContent",
    )
    Box(
        modifier = modifier
            .scaled(scale)
            .defaultMinSize(minHeight = Sizes.buttonHeight)
            .clip(Radius.pill)
            .background(fill)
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
        ButtonContent(text, icon, content)
    }
}

@Composable
private fun ButtonContent(text: String, icon: BlokoraIcon?, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(Spacing.xs))
        }
        Text(
            text = text,
            style = BlokoraTheme.type.button,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A plain text action, e.g. "Play as guest". At least 48 dp tall so it's easy to hit. */
@Composable
fun TextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = BlokoraTheme.colors.textSecondary,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.94f)
    Box(
        modifier = modifier
            .scaled(scale)
            .defaultMinSize(minHeight = 48.dp)
            .clip(Radius.pill)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = BlokoraTheme.type.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = if (enabled) color else BlokoraTheme.colors.textTertiary,
            textAlign = TextAlign.Center,
        )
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
            .clip(Radius.pill)
            .background(colors.surface)
            .border(1.dp, colors.outline, Radius.pill)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.textPrimary)
    }
}

/** A card as on the website: a near-black (or white) surface with a hairline ring. */
@Composable
fun BlokoraCard(
    modifier: Modifier = Modifier,
    padding: Dp = Spacing.lg,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = BlokoraTheme.colors
    Column(
        modifier = modifier
            .clip(Radius.card)
            .background(colors.surface)
            .border(1.dp, colors.outline, Radius.card)
            .padding(padding),
        content = content,
    )
}

/**
 * A stat as on the website's hero: a big number in [valueColor] over a small muted label.
 */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = BlokoraTheme.colors.textPrimary,
) {
    val colors = BlokoraTheme.colors
    Column(
        modifier = modifier
            .clip(Radius.tile)
            .background(colors.surface)
            .border(1.dp, colors.outline, Radius.tile)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm)
            .semantics(mergeDescendants = true) { },
    ) {
        Text(text = value, style = BlokoraTheme.type.number, color = valueColor, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = BlokoraTheme.type.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A small pill tag in the pixel font, e.g. "Coming soon" or "Combo ×3". */
@Composable
fun PixelTag(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = BlokoraTheme.colors.textPrimary,
    background: Color = BlokoraTheme.colors.surfaceMuted,
    dot: Color? = null,
) {
    Row(
        modifier = modifier
            .clip(Radius.pill)
            .background(background)
            .padding(horizontal = Spacing.sm, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(dot),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(text = text, style = BlokoraTheme.type.pixel, color = color, maxLines = 1)
    }
}

/** Full width on phones, capped at [Sizes.contentMaxWidth] on tablets. */
fun Modifier.contentWidth(): Modifier = this.widthIn(max = Sizes.contentMaxWidth).fillMaxWidth()

/** A soft spot of [color] glowing from the top of the element, behind its content. */
fun Modifier.topGlow(color: Color, strength: Float = 0.22f): Modifier = drawBehind {
    drawRect(
        Brush.radialGradient(
            listOf(color.copy(alpha = strength), Color.Transparent),
            center = Offset(size.width / 2f, 0f),
            radius = size.maxDimension * 0.75f,
        ),
    )
}
