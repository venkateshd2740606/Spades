package com.spades.engine

import com.spades.domain.model.Difficulty
import com.spades.domain.model.RoundPhase
import com.spades.domain.model.SpadesLevel
import com.spades.domain.model.SpadesPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpadesEngineTest {

    @Test
    fun tutorialLevel_isValid() {
        val level = TutorialLevels.getTutorialLevel(0)!!
        assertTrue(SpadesEngine.validateLevel(level))
    }

    @Test
    fun fullDeck_hasFiftyTwoCards() {
        assertEquals(52, SpadesEngine.fullDeck().size)
    }

    @Test
    fun bid_startsPlayPhase() {
        val level = SpadesGenerator.generate(42L, 1, Difficulty.EASY)
        var game = SpadesEngine.createInitialGame(level)
        game = SpadesEngine.bid(game, 3)!!
        assertEquals(3, game.playerBid)
        game = SpadesEngine.botBid(game)!!
        assertEquals(RoundPhase.PLAYING, game.phase)
    }

    @Test
    fun playCard_followsSuitRules() {
        val level = SpadesGenerator.generate(77L, 1, Difficulty.EASY)
        var game = SpadesEngine.createInitialGame(level)
        game = SpadesEngine.bid(game, 2)!!
        game = SpadesEngine.botBid(game)!!
        assertEquals(RoundPhase.PLAYING, game.phase)
        val move = SpadesEngine.legalMoves(game, SpadesPlayer.PLAYER).first()
        game = SpadesEngine.playCard(game, move.cardIndex, SpadesPlayer.PLAYER)!!
        assertTrue(game.moves >= 2)
    }

    @Test
    fun encodeDecode_playMessage() {
        val payload = SpadesEngine.encodePlayMessage("hearts_ace_p1")
        assertEquals("play:hearts_ace_p1", payload)
        assertEquals("hearts_ace_p1", SpadesEngine.decodePlayMessage(payload))
    }

    @Test
    fun encodeDecode_bidMessage() {
        val payload = SpadesEngine.encodeBidMessage(5)
        assertEquals("bid:5", payload)
        assertEquals(5, SpadesEngine.decodeBidMessage(payload))
    }

    @Test
    fun generatedLevel_isValid() {
        val level = SpadesGenerator.generate(12345L, 1, Difficulty.EASY)
        assertTrue(SpadesEngine.validateLevel(level))
        val game = SpadesEngine.createInitialGame(level)
        assertEquals(SpadesLevel.HAND_SIZE, game.playerHand.size)
        assertEquals(SpadesLevel.HAND_SIZE, game.opponentHand.size)
    }

    @Test
    fun botPlay_returnsUpdatedGame() {
        val level = SpadesGenerator.generate(99L, 1, Difficulty.EASY)
        var game = SpadesEngine.createInitialGame(level)
        game = SpadesEngine.bid(game, 2)!!
        game = SpadesEngine.botBid(game)!!
        if (game.currentPlayer == SpadesPlayer.OPPONENT) {
            val played = SpadesEngine.botPlay(game)
            assertNotNull(played)
        }
    }

    @Test
    fun generator_sameSeed_producesSameLevel() {
        val a = SpadesGenerator.generate(999L, 5, Difficulty.MEDIUM)
        val b = SpadesGenerator.generate(999L, 5, Difficulty.MEDIUM)
        assertEquals(a.targetBid, b.targetBid)
        assertEquals(a.seed, b.seed)
    }
}
