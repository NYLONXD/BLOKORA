package com.genoma.blokora.game.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.genoma.blokora.game.R
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Radius
import com.genoma.blokora.game.presentation.theme.Spacing

/** A sub-screen's header: a round Back button and the screen's title. */
@Composable
fun ScreenTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(icon = BlokoraIcon.Back, contentDescription = stringResource(R.string.back), onClick = onBack)
        Spacer(Modifier.width(Spacing.md))
        Text(
            text = title,
            style = BlokoraTheme.type.headline,
            color = BlokoraTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** A titled group of rows on one ringed card. */
@Composable
fun SettingsSection(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = BlokoraTheme.colors
    Column(modifier = modifier) {
        Text(
            text = title.uppercase(),
            style = BlokoraTheme.type.label,
            color = colors.textSecondary,
            modifier = Modifier
                .padding(start = Spacing.xs, bottom = Spacing.xs)
                .semantics { heading() },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(Radius.card)
                .background(colors.surface)
                .border(1.dp, colors.outline, Radius.card),
            content = content,
        )
    }
}

/** A hairline between rows of a section. */
@Composable
fun RowDivider() {
    Box(
        Modifier
            .padding(start = 68.dp)
            .fillMaxWidth()
            .height(1.dp)
            .background(BlokoraTheme.colors.outline),
    )
}

/** The coloured square that leads each settings row. */
@Composable
fun RowIcon(icon: BlokoraIcon, tint: Color) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(Radius.tile)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun RowText(title: String, description: String?, titleColor: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(text = title, style = BlokoraTheme.type.body.copy(fontSize = 16.sp), color = titleColor)
        if (description != null) {
            Text(text = description, style = BlokoraTheme.type.bodySmall, color = BlokoraTheme.colors.textSecondary)
        }
    }
}

/** A row whose whole area toggles a switch. */
@Composable
fun SwitchRow(
    icon: BlokoraIcon,
    tint: Color,
    title: String,
    description: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = BlokoraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon, tint)
        Spacer(Modifier.width(Spacing.md))
        RowText(title, description, colors.textPrimary, Modifier.weight(1f))
        Spacer(Modifier.width(Spacing.sm))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                checkedBorderColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surfaceMuted,
                uncheckedBorderColor = colors.outline,
            ),
        )
    }
}

/** A tappable row, with a chevron unless [showChevron] is false. */
@Composable
fun ActionRow(
    icon: BlokoraIcon,
    tint: Color,
    title: String,
    description: String?,
    onClick: () -> Unit,
    titleColor: Color = BlokoraTheme.colors.textPrimary,
    showChevron: Boolean = true,
    trailing: @Composable (() -> Unit)? = null,
) {
    val colors = BlokoraTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.98f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .scaled(scale)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon, tint)
        Spacer(Modifier.width(Spacing.md))
        RowText(title, description, titleColor, Modifier.weight(1f))
        if (trailing != null) {
            Spacer(Modifier.width(Spacing.sm))
            trailing()
        }
        if (showChevron) {
            Spacer(Modifier.width(Spacing.xs))
            Icon(BlokoraIcon.Chevron, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

/** A row of mutually exclusive pills, like a segmented button. */
@Composable
fun <T> SegmentedChoice(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BlokoraTheme.colors
    Row(
        modifier = modifier
            .clip(Radius.pill)
            .background(colors.surfaceMuted)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(Radius.pill)
                    .background(if (isSelected) colors.accent else Color.Transparent)
                    .toggleable(value = isSelected, role = Role.RadioButton, onValueChange = { onSelect(option) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = BlokoraTheme.type.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isSelected) colors.onAccent else colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}
