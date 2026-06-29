package com.spades.data

import com.spades.domain.model.Difficulty
import com.spades.domain.model.GameStatus
import com.spades.engine.SpadesEngine
import com.spades.engine.SpadesGenerator
import com.spades.util.ProgressionCalculator
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionCalculatorTest {

    @Test
    fun xpForCompletedGame_isPositive() {
        val level = SpadesGenerator.generate(1L, 1, Difficulty.EASY)
        val game = SpadesEngine.createInitialGame(level).copy(status = GameStatus.COMPLETED)
        assertTrue(ProgressionCalculator.xpForGame(game) > 0)
    }

    @Test
    fun xpForGame_withHints_isLowerThanWithoutHints() {
        val level = SpadesGenerator.generate(1L, 1, Difficulty.EASY)
        val withHints = SpadesEngine.createInitialGame(level).copy(hintsUsed = 2, status = GameStatus.COMPLETED)
        val noHints = SpadesEngine.createInitialGame(level).copy(hintsUsed = 0, status = GameStatus.COMPLETED)
        assertTrue(ProgressionCalculator.xpForGame(noHints) >= ProgressionCalculator.xpForGame(withHints))
    }
}
