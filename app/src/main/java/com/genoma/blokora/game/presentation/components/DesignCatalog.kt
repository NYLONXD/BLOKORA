package com.genoma.blokora.game.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.genoma.blokora.game.domain.model.ShapeCatalog
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Spacing

/** Every design token and component on one screen, for reviewing the design system. */
@Composable
fun DesignCatalog(modifier: Modifier = Modifier) {
    val colors = BlokoraTheme.colors
    val type = BlokoraTheme.type
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        BlokoraLogo(modifier = Modifier.fillMaxWidth())
        BlokoraLockup()

        Text("Blocks", style = type.title, color = colors.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            for (index in 1..ShapeCatalog.COLOR_COUNT) {
                Canvas(Modifier.size(40.dp)) { drawBlock(colors.block(index), Offset.Zero, size.width, glow = colors.glow) }
            }
            Canvas(Modifier.size(40.dp)) { drawEmptyCell(colors.cellEmpty, Offset.Zero, size.width, colors.cellRing) }
        }

        Text("Interface", style = type.title, color = colors.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            listOf(
                colors.background, colors.surface, colors.boardBackground, colors.textPrimary,
                colors.textSecondary, colors.highlight, colors.invalid,
            ).forEach { swatch ->
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(swatch))
            }
        }

        Text("Type", style = type.title, color = colors.textPrimary)
        Text("Fill a line.", style = type.display, color = colors.textPrimary)
        RainbowText("Watch it clear.", style = type.display)
        Text("12 480", style = type.score, color = colors.textPrimary)
        Text("Headline", style = type.headline, color = colors.textPrimary)
        Text("Body text for descriptions and settings.", style = type.body, color = colors.textSecondary)
        Text("LABEL", style = type.label, color = colors.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            PixelTag("Block puzzle", dot = colors.blocks[2])
            PixelTag("Combo ×3", color = Color.White, background = colors.combo)
        }

        Text("Components", style = type.title, color = colors.textPrimary)
        PrimaryButton(text = "Play", onClick = {}, icon = BlokoraIcon.Play, modifier = Modifier.fillMaxWidth())
        SecondaryButton(text = "Settings", onClick = {}, icon = BlokoraIcon.Settings, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            BlokoraIcon.entries.forEach { icon ->
                CircleIconButton(icon = icon, contentDescription = icon.name, onClick = {})
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            StatTile("Best", "12 480", Modifier.weight(1f), valueColor = colors.blocks[0])
            StatTile("Games", "37", Modifier.weight(1f), valueColor = colors.blocks[2])
            StatTile("Lines", "412", Modifier.weight(1f), valueColor = colors.blocks[1])
        }
        BlokoraCard(Modifier.fillMaxWidth()) {
            Text("Card", style = type.title, color = colors.textPrimary)
            Text("A surface with a hairline ring.", style = type.bodySmall, color = colors.textSecondary)
        }
    }
}

@Preview(name = "Light", heightDp = 1400)
@Composable
private fun DesignCatalogLightPreview() {
    BlokoraTheme(darkTheme = false) { DesignCatalog() }
}

@Preview(name = "Dark", heightDp = 1400)
@Composable
private fun DesignCatalogDarkPreview() {
    BlokoraTheme(darkTheme = true) { DesignCatalog() }
}
