package com.genoma.blokora.game.domain.model

/**
 * A block piece: its cells are offsets from the piece's top-left corner.
 *
 * Cells are normalized (the smallest row and the smallest column are both 0) and kept in
 * row-major order, so two shapes covering the same cells have equal [cells] lists.
 * Create shapes with [fromPattern] or [of]; both normalize the cells.
 */
data class BlockShape(
    val id: String,
    val cells: List<Position>,
    /** Colour slot written into the board, from 1 to [ShapeCatalog.COLOR_COUNT]. */
    val colorIndex: Int,
) {
    init {
        require(cells.isNotEmpty()) { "Shape '$id' has no cells" }
        require(cells.toSet().size == cells.size) { "Shape '$id' has duplicate cells" }
        require(cells.minOf { it.row } == 0 && cells.minOf { it.col } == 0) {
            "Shape '$id' is not normalized: $cells"
        }
        require(cells == cells.sortedWith(rowMajor)) { "Shape '$id' cells must be in row-major order" }
        require(colorIndex > GameBoard.EMPTY) { "Shape '$id' needs a colour index above 0" }
    }

    val width: Int = cells.maxOf { it.col } + 1
    val height: Int = cells.maxOf { it.row } + 1
    val size: Int get() = cells.size

    /** Board cells this shape covers when its top-left corner sits on [origin]. */
    fun cellsAt(origin: Position): List<Position> = cells.map { origin + it }

    /** This shape turned 90° clockwise. */
    fun rotatedClockwise(newId: String = id): BlockShape =
        of(newId, colorIndex, cells.map { Position(row = it.col, col = height - 1 - it.row) })

    /** True when both shapes cover the same cells, whatever their id or colour. */
    fun hasSameCellsAs(other: BlockShape): Boolean = cells == other.cells

    override fun toString(): String = buildString {
        append("BlockShape(").append(id).append(")\n")
        for (row in 0 until height) {
            for (col in 0 until width) append(if (Position(row, col) in cells) '#' else '.')
            if (row < height - 1) append('\n')
        }
    }

    companion object {
        private val rowMajor = compareBy<Position>({ it.row }, { it.col })

        /** Builds a shape from cell offsets, shifting them so the top-left corner is (0, 0). */
        fun of(id: String, colorIndex: Int, cells: Collection<Position>): BlockShape {
            require(cells.isNotEmpty()) { "Shape '$id' has no cells" }
            val minRow = cells.minOf { it.row }
            val minCol = cells.minOf { it.col }
            val normalized = cells.map { Position(it.row - minRow, it.col - minCol) }.sortedWith(rowMajor)
            return BlockShape(id, normalized, colorIndex)
        }

        /**
         * Builds a shape from text rows, one string per row: `#` is a cell, `.` is empty.
         *
         * ```
         * fromPattern("L", 4, "#.", "#.", "##")
         * ```
         */
        fun fromPattern(id: String, colorIndex: Int, vararg rows: String): BlockShape {
            val cells = buildList {
                rows.forEachIndexed { row, line ->
                    line.forEachIndexed { col, char ->
                        when (char) {
                            '#' -> add(Position(row, col))
                            '.' -> Unit
                            else -> throw IllegalArgumentException("Shape '$id': unexpected '$char' in pattern")
                        }
                    }
                }
            }
            return of(id, colorIndex, cells)
        }
    }
}
