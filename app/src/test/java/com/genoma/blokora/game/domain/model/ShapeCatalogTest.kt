package com.genoma.blokora.game.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShapeCatalogTest {

    private val catalog = ShapeCatalog.classic

    @Test
    fun `shape ids are unique`() {
        val ids = catalog.map { it.shape.id }

        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `no two shapes cover the same cells`() {
        val cellSets = catalog.map { it.shape.cells }

        assertEquals(cellSets.size, cellSets.toSet().size)
    }

    @Test
    fun `every shape fits on an empty board and uses a valid colour`() {
        catalog.forEach { (shape, weight) ->
            assertTrue("${shape.id} is too big", shape.width <= GameBoard.DEFAULT_SIZE)
            assertTrue("${shape.id} is too big", shape.height <= GameBoard.DEFAULT_SIZE)
            assertTrue("${shape.id} colour", shape.colorIndex in 1..ShapeCatalog.COLOR_COUNT)
            assertTrue("${shape.id} weight", weight > 0.0)
        }
    }

    @Test
    fun `rotations are expanded per family`() {
        fun count(family: String) = catalog.count { it.shape.id == family || it.shape.id.startsWith("$family.") }

        assertEquals(1, count("dot"))
        assertEquals(2, count("i3"))
        assertEquals(1, count("o2"))
        assertEquals(2, count("slab"))
        assertEquals(4, count("corner3"))
        assertEquals(4, count("l4"))
        assertEquals(4, count("t4"))
        assertEquals(2, count("s4"))
    }

    @Test
    fun `a family's weight is shared across its rotations`() {
        val l4Total = catalog.filter { it.shape.id.startsWith("l4.") }.sumOf { it.weight }
        val o2Total = catalog.filter { it.shape.id == "o2" }.sumOf { it.weight }

        assertEquals(8.0, l4Total, 1e-9)
        assertEquals(10.0, o2Total, 1e-9)
    }

    @Test
    fun `distinctRotations drops repeated orientations`() {
        val square = BlockShape.fromPattern("sq", 1, "##", "##")
        val line = BlockShape.fromPattern("ln", 1, "####")
        val t = BlockShape.fromPattern("t", 1, "###", ".#.")

        assertEquals(1, ShapeCatalog.distinctRotations(square).size)
        assertEquals(2, ShapeCatalog.distinctRotations(line).size)
        assertEquals(4, ShapeCatalog.distinctRotations(t).size)
    }
}
