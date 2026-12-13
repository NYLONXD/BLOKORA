package com.genoma.blokora.game.presentation.components

import java.text.NumberFormat

/** Formats a score with the device's digit grouping, e.g. 12,480. */
fun formatScore(value: Int): String = NumberFormat.getIntegerInstance().format(value)
