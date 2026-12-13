package com.genoma.blokora.game.domain.engine

import com.genoma.blokora.game.domain.engine.TestShapes.dot
import com.genoma.blokora.game.domain.engine.TestShapes.i2
import com.genoma.blokora.game.domain.engine.TestShapes.o2
import com.genoma.blokora.game.domain.engine.TestShapes.o3
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.ShapeCatalog
import com.genoma.blokora.game.domain.model.WeightedShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BlockGeneratorTest {

    @Test
    fun `same seed deals the same pieces`() {
        val a = BlockGenerator(random = Random(42))
        val b = BlockGenerator(random = Random(42))

        repeat(20) { assertEquals(a.nextTray(GameBoard.empty()), b.nextTray(GameBoard.empty())) }
    }

    @Test
    fun `a tray has three pieces from the catalog`() {
        val generator = BlockGenerator(random = Random(7))
        val catalogShapes = ShapeCatalog.classic.map { it.shape }.toSet()

        repeat(50) {
            val tray = generator.nextTray(GameBoard.empty())
            assertEquals(3, tray.size)
            assertTrue(tray.all { it in catalogShapes })
        }
    }

    @Test
    fun `pieces are dealt in proportion to their weights`() {
        val generator = BlockGenerator(
            catalog = listOf(WeightedShape(dot, 9.0), WeightedShape(o2, 1.0)),
            random = Random(1),
        )

        val draws = 20_000
        val dots = (1..draws).count { generator.nextShape() == dot }

        assertEquals(0.9, dots.toDouble() / draws, 0.01)
    }

    @Test
    fun `every shape in the classic catalog gets dealt`() {
        val generator = BlockGenerator(random = Random(3))
        val seen = (1..20_000).map { generator.nextShape().id }.toSet()

        assertEquals(ShapeCatalog.classic.map { it.shape.id }.toSet(), seen)
    }

    @Test
    fun `at least one piece fits when the board only has room for a dot`() {
        val board = TestBoards.onlyDotsFit()
        val catalog = listOf(
            WeightedShape(o3, 50.0),
            WeightedShape(i2, 50.0),
            WeightedShape(dot, 0.1), // Rarely drawn by weight, so the fallback must kick in.
        )

        repeat(200) { seed ->
            val tray = BlockGenerator(catalog = catalog, random = Random(seed)).nextTray(board)

            assertEquals(3, tray.size)
            assertTrue("seed $seed dealt $tray", PlacementValidator.canPlaceAny(board, tray))
        }
    }

    @Test
    fun `a full tray is still dealt when no catalog piece fits`() {
        val board = TestBoards.onlyDotsFit()
        val generator = BlockGenerator(catalog = listOf(WeightedShape(o3, 1.0), WeightedShape(i2, 1.0)), random = Random(5))

        val tray = generator.nextTray(board)

        assertEquals(3, tray.size)
        assertTrue(!PlacementValidator.canPlaceAny(board, tray))
    }
}
