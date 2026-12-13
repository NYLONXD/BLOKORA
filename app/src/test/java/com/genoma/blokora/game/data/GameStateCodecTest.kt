package com.genoma.blokora.game.data

import com.genoma.blokora.game.domain.engine.BlockGenerator
import com.genoma.blokora.game.domain.engine.GameController
import com.genoma.blokora.game.domain.engine.PlacementOutcome
import com.genoma.blokora.game.domain.engine.PlacementValidator
import com.genoma.blokora.game.domain.model.GameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class GameStateCodecTest {

    private val codec = GameStateCodec()

    @Test
    fun `a game in progress survives a round trip`() {
        val controller = GameController(BlockGenerator(random = Random(11)))
        var state: GameState = controller.newGame()
        repeat(12) {
            val (slot, origin) = state.tray.withIndex().firstNotNullOf { (i, shape) ->
                shape?.let { PlacementValidator.validOrigins(state.board, it).firstOrNull()?.let { o -> i to o } }
            }
            state = (controller.place(state, slot, origin) as PlacementOutcome.Placed).result.state
        }

        assertEquals(state, codec.decode(codec.encode(state)))
    }

    @Test
    fun `unreadable saves decode to null instead of a broken game`() {
        assertNull(codec.decode(""))
        assertNull(codec.decode("v2;8;..."))
        assertNull(codec.decode("v1;8;1,2,3;dot||;0;0;0;0;0;0;0")) // wrong cell count
        val valid = codec.encode(GameController(BlockGenerator(random = Random(1))).newGame())
        assertNull(codec.decode(valid.replaceFirst(Regex(";[^;|]+\\|"), ";no-such-shape|")))
    }
}
