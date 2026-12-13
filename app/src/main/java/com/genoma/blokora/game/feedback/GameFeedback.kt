package com.genoma.blokora.game.feedback

/**
 * Sound and haptic reactions to game events. The ViewModel calls these; implementations
 * decide whether sound or vibration is currently enabled.
 */
interface GameFeedback {
    fun pickUp()
    fun place()
    fun clear(lines: Int, comboStreak: Int)
    fun invalidDrop()
    fun gameOver(newBest: Boolean)

    /** Feedback that does nothing, for tests and previews. */
    object None : GameFeedback {
        override fun pickUp() = Unit
        override fun place() = Unit
        override fun clear(lines: Int, comboStreak: Int) = Unit
        override fun invalidDrop() = Unit
        override fun gameOver(newBest: Boolean) = Unit
    }
}
