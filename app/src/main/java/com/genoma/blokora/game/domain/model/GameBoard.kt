package com.genoma.blokora.game.domain.model

/**
 * An immutable square grid. Each cell holds [EMPTY] or a block colour index (1 and up).
 *
 * Cells are stored row-major in a private array that is never exposed or mutated after
 * construction: every change returns a new board.
 */
class GameBoard private constructor(
    val size: Int,
    private val cells: IntArray,
) {
    init {
        require(size > 0) { "Board size must be positive" }
        require(cells.size == size * size) { "Expected ${size * size} cells, got ${cells.size}" }
        require(cells.all { it >= EMPTY }) { "Cell values must be $EMPTY or a colour index" }
    }

    /** Number of occupied cells. */
    val filledCount: Int = cells.count { it != EMPTY }

    val isCompletelyEmpty: Boolean get() = filledCount == 0

    operator fun get(row: Int, col: Int): Int {
        require(isInside(row, col)) { "($row, $col) is outside the ${size}×$size board" }
        return cells[index(row, col)]
    }

    operator fun get(position: Position): Int = get(position.row, position.col)

    fun isInside(row: Int, col: Int): Boolean = row in 0 until size && col in 0 until size

    fun isInside(position: Position): Boolean = isInside(position.row, position.col)

    fun isEmpty(row: Int, col: Int): Boolean = get(row, col) == EMPTY

    fun isEmpty(position: Position): Boolean = get(position) == EMPTY

    fun isRowFull(row: Int): Boolean {
        require(row in 0 until size) { "Row $row is outside the board" }
        return (0 until size).all { col -> cells[index(row, col)] != EMPTY }
    }

    fun isColumnFull(col: Int): Boolean {
        require(col in 0 until size) { "Column $col is outside the board" }
        return (0 until size).all { row -> cells[index(row, col)] != EMPTY }
    }

    /**
     * Returns a board with [positions] filled with [colorIndex].
     *
     * This is a low-level write that guards the board's invariants; placement rules
     * (and the friendly "can't place here" answer) belong to the engine's validator.
     *
     * @throws IllegalArgumentException if a position is outside the board, already
     * occupied, or listed twice.
     */
    fun withCells(positions: Collection<Position>, colorIndex: Int): GameBoard {
        require(colorIndex > EMPTY) { "Colour index must be above $EMPTY" }
        val next = cells.copyOf()
        for (position in positions) {
            require(isInside(position)) { "$position is outside the ${size}×$size board" }
            val i = index(position.row, position.col)
            require(next[i] == EMPTY) { "$position is already occupied" }
            next[i] = colorIndex
        }
        return GameBoard(size, next)
    }

    /**
     * Returns a board with every cell of [rows] and [cols] emptied in one pass, so a cell
     * where a cleared row meets a cleared column is simply emptied once.
     */
    fun withCleared(rows: Collection<Int>, cols: Collection<Int>): GameBoard {
        if (rows.isEmpty() && cols.isEmpty()) return this
        val next = cells.copyOf()
        for (row in rows) {
            require(row in 0 until size) { "Row $row is outside the board" }
            for (col in 0 until size) next[index(row, col)] = EMPTY
        }
        for (col in cols) {
            require(col in 0 until size) { "Column $col is outside the board" }
            for (row in 0 until size) next[index(row, col)] = EMPTY
        }
        return GameBoard(size, next)
    }

    /** A copy of the cells in row-major order, for saving a game. */
    fun toCellArray(): IntArray = cells.copyOf()

    private fun index(row: Int, col: Int): Int = row * size + col

    override fun equals(other: Any?): Boolean =
        other is GameBoard && size == other.size && cells.contentEquals(other.cells)

    override fun hashCode(): Int = 31 * size + cells.contentHashCode()

    /** Rows of `.` (empty) and colour digits; `#` for colours above 9. */
    override fun toString(): String = (0 until size).joinToString("\n") { row ->
        (0 until size).joinToString("") { col ->
            when (val value = cells[index(row, col)]) {
                EMPTY -> "."
                in 1..9 -> value.toString()
                else -> "#"
            }
        }
    }

    companion object {
        const val DEFAULT_SIZE = 8
        const val EMPTY = 0

        fun empty(size: Int = DEFAULT_SIZE): GameBoard = GameBoard(size, IntArray(size * size))

        /** Restores a board saved with [toCellArray]. */
        fun fromCellArray(size: Int, cells: IntArray): GameBoard = GameBoard(size, cells.copyOf())

        /**
         * Builds a board from text rows (handy in tests): `.` is empty, `1`–`9` is that
         * colour, `#` is colour 1. All rows must have the same length as the row count.
         */
        fun fromRows(vararg rows: String): GameBoard {
            val size = rows.size
            require(rows.all { it.length == size }) { "Every row needs $size characters" }
            val cells = IntArray(size * size)
            rows.forEachIndexed { row, line ->
                line.forEachIndexed { col, char ->
                    cells[row * size + col] = when (char) {
                        '.' -> EMPTY
                        '#' -> 1
                        in '1'..'9' -> char - '0'
                        else -> throw IllegalArgumentException("Unexpected '$char' at ($row, $col)")
                    }
                }
            }
            return GameBoard(size, cells)
        }
    }
}
