package com.genoma.blokora.game.domain.model

/** A shape and how often it should appear relative to the others in its catalog. */
data class WeightedShape(val shape: BlockShape, val weight: Double) {
    init {
        require(weight > 0.0) { "Weight of '${shape.id}' must be positive" }
    }
}

/**
 * The pieces BLOKORA can deal.
 *
 * Each family is written once; every distinct rotation of it becomes its own shape, and the
 * family weight is split evenly across those rotations so that, for example, an L piece is
 * not dealt four times as often as a square just because it has four orientations.
 * Families share colours by kind, so the board stays calm with only [COLOR_COUNT] colours.
 */
object ShapeCatalog {
    const val COLOR_COUNT = 6

    private const val COLOR_LINE = 1
    private const val COLOR_SQUARE = 2
    private const val COLOR_CORNER = 3
    private const val COLOR_L = 4
    private const val COLOR_T = 5
    private const val COLOR_S = 6

    val classic: List<WeightedShape> = buildList {
        family("dot", COLOR_LINE, weight = 4.0, "#")
        family("i2", COLOR_LINE, weight = 8.0, "##")
        family("i3", COLOR_LINE, weight = 10.0, "###")
        family("i4", COLOR_LINE, weight = 8.0, "####")
        family("i5", COLOR_LINE, weight = 5.0, "#####")

        family("o2", COLOR_SQUARE, weight = 10.0, "##", "##")
        family("o3", COLOR_SQUARE, weight = 4.0, "###", "###", "###")
        family("slab", COLOR_SQUARE, weight = 5.0, "###", "###")

        family("corner3", COLOR_CORNER, weight = 10.0, "#.", "##")
        family("corner5", COLOR_CORNER, weight = 6.0, "#..", "#..", "###")

        family("l4", COLOR_L, weight = 8.0, "#.", "#.", "##")
        family("j4", COLOR_L, weight = 8.0, ".#", ".#", "##")

        family("t4", COLOR_T, weight = 8.0, "###", ".#.")

        family("s4", COLOR_S, weight = 5.0, ".##", "##.")
        family("z4", COLOR_S, weight = 5.0, "##.", ".##")
    }

    /** Every distinct orientation of [shape], starting with [shape] itself. */
    fun distinctRotations(shape: BlockShape): List<BlockShape> {
        val rotations = generateSequence(shape) { it.rotatedClockwise() }.take(4).toList()
        return rotations.distinctBy { it.cells }
    }

    private fun MutableList<WeightedShape>.family(
        name: String,
        colorIndex: Int,
        weight: Double,
        vararg pattern: String,
    ) {
        val orientations = distinctRotations(BlockShape.fromPattern(name, colorIndex, *pattern))
        orientations.forEachIndexed { turn, shape ->
            val id = if (orientations.size == 1) name else "$name.r$turn"
            add(WeightedShape(shape.copy(id = id), weight / orientations.size))
        }
    }
}
