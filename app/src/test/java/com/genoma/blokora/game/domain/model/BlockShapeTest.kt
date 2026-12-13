package com.genoma.blokora.game.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockShapeTest {

    @Test
    fun `pattern is parsed into normalized row-major cells`() {
        val shape = BlockShape.fromPattern("l", 4, "#.", "#.", "##")

        assertEquals(
            listOf(Position(0, 0), Position(1, 0), Position(2, 0), Position(2, 1)),
            shape.cells
        )
        assertEquals(2, shape.width)
        assertEquals(3, shape.height)
        assertEquals(4, shape.size)
    }

    @Test
    fun `of shifts cells so the top-left corner is the origin`() {
        val shape = BlockShape.of("s", 1, listOf(Position(5, 6), Position(4, 7), Position(4, 6)))

        assertEquals(listOf(Position(0, 0), Position(0, 1), Position(1, 0)), shape.cells)
    }

    @Test
    fun `cellsAt offsets every cell by the origin`() {
        val shape = BlockShape.fromPattern("i2", 1, "##")

        assertEquals(listOf(Position(3, 5), Position(3, 6)), shape.cellsAt(Position(3, 5)))
    }

    @Test
    fun `rotating clockwise turns a horizontal line vertical`() {
        val line = BlockShape.fromPattern("i3", 1, "###")

        val rotated = line.rotatedClockwise()

        assertEquals(listOf(Position(0, 0), Position(1, 0), Position(2, 0)), rotated.cells)
        assertEquals(1, rotated.width)
        assertEquals(3, rotated.height)
    }

    @Test
    fun `rotating an L clockwise points its foot left`() {
        val l = BlockShape.fromPattern("l", 4, "#.", "#.", "##")

        val rotated = l.rotatedClockwise()

        assertTrue(rotated.hasSameCellsAs(BlockShape.fromPattern("x", 1, "###", "#..")))
    }

    @Test
    fun `four rotations return the original cells`() {
        val t = BlockShape.fromPattern("t", 5, "###", ".#.")

        val turned = t.rotatedClockwise().rotatedClockwise().rotatedClockwise().rotatedClockwise()

        assertTrue(turned.hasSameCellsAs(t))
    }

    @Test
    fun `same cells match regardless of id and colour`() {
        val a = BlockShape.fromPattern("a", 1, "##")
        val b = BlockShape.fromPattern("b", 2, "##")
        val c = BlockShape.fromPattern("c", 1, "#", "#")

        assertTrue(a.hasSameCellsAs(b))
        assertFalse(a.hasSameCellsAs(c))
    }

    @Test
    fun `invalid shapes are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { BlockShape.fromPattern("empty", 1, "..") }
        assertThrows(IllegalArgumentException::class.java) { BlockShape.fromPattern("bad", 1, "#x") }
        assertThrows(IllegalArgumentException::class.java) { BlockShape.fromPattern("nocolor", 0, "#") }
        assertThrows(IllegalArgumentException::class.java) {
            BlockShape("unnormalized", listOf(Position(1, 1)), 1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BlockShape("unsorted", listOf(Position(0, 1), Position(0, 0)), 1)
        }
    }
}
