package com.genoma.blokora.game.presentation.game

/** What the game screen can ask for. Implemented by [GameViewModel]; previews pass a no-op. */
interface GameActions {
    fun onDragStart(slot: Int): Boolean
    fun onDragMove(slot: Int, row: Float, col: Float)
    fun onDragEnd(slot: Int): Boolean
    fun onDragCancel()
    fun pause()
    fun resume()
    fun restart()
    fun toggleSound()

    object None : GameActions {
        override fun onDragStart(slot: Int) = false
        override fun onDragMove(slot: Int, row: Float, col: Float) = Unit
        override fun onDragEnd(slot: Int) = false
        override fun onDragCancel() = Unit
        override fun pause() = Unit
        override fun resume() = Unit
        override fun restart() = Unit
        override fun toggleSound() = Unit
    }
}
