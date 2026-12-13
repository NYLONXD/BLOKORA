package com.genoma.blokora.game.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Spacing scale (4 dp grid). */
object Spacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
}

/** Corner radii and the shapes built from them. */
object Radius {
    val sm = 10.dp
    val md = 16.dp
    val lg = 22.dp
    val xl = 28.dp

    val card = RoundedCornerShape(xl)
    val board = RoundedCornerShape(lg)
    val tile = RoundedCornerShape(md)
    val pill = RoundedCornerShape(percent = 50)
}

/** Fixed component sizes. */
object Sizes {
    val buttonHeight = 56.dp
    val iconButton = 44.dp
    val icon = 22.dp
    val contentMaxWidth = 520.dp
}

/** Motion durations in milliseconds: short enough to never slow play down. */
object Motion {
    const val QUICK = 120
    const val STANDARD = 220
    const val EMPHASIS = 360
    const val CLEAR = 320
}
