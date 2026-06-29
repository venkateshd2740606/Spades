package com.spades.engine

import androidx.compose.ui.graphics.Color
import com.spades.domain.model.GameStatus
import com.spades.domain.model.PlayingCard
import com.spades.domain.model.Rank
import com.spades.domain.model.RoundPhase
import com.spades.domain.model.SpadesGame
import com.spades.domain.model.SpadesLevel
import com.spades.domain.model.SpadesPlayer
import com.spades.domain.model.Suit
import com.spades.domain.model.TrickPlay
import kotlin.random.Random

object SpadesPalette {
    val cardFace = Color(0xFFFFF8E1)
    val cardBorder = Color(0xFF37474F)
    val spadesRed = Color(0xFFB71C1C)
    val spadesBlack = Color(0xFF212121)
    val trickBackground = Color(0xFF455A64)
    val selected = Color(0xFF4CAF50)
    val playable = Color(0x804CAF50)
    val bidChip = Color(0xFF5C6BC0)

    fun suitColor(suit: Suit): Color = when (suit) {
        Suit.HEARTS, Suit.DIAMONDS -> spadesRed
        Suit.SPADES, Suit.CLUBS -> spadesBlack
    }
}

object SpadesEngine {

    data class PlayMove(val cardIndex: Int, val card: PlayingCard)

    fun fullDeck(): List<PlayingCard> = buildList {
        Suit.entries.forEach { suit ->
            Rank.entries.forEach { rank ->
                add(card(suit, rank))
            }
        }
    }

    fun createInitialGame(level: SpadesLevel): SpadesGame {
        val preset = level.presetPlayerHand != null && level.presetOpponentHand != null
        val (playerHand, opponentHand) = if (preset) {
            level.presetPlayerHand.orEmpty() to level.presetOpponentHand.orEmpty()
        } else {
            dealHands(level.seed)
        }
        val opponentBid = level.presetOpponentBid
        val phase = if (opponentBid != null) RoundPhase.BIDDING else RoundPhase.BIDDING
        return SpadesGame(
            level = level,
            playerHand = playerHand,
            opponentHand = opponentHand,
            currentPlayer = level.startingPlayer,
            phase = phase,
            opponentBid = opponentBid
        )
    }

    fun dealHands(seed: Long): Pair<List<PlayingCard>, List<PlayingCard>> {
        val shuffled = fullDeck().shuffled(Random(seed))
        val playerHand = shuffled.take(SpadesLevel.HAND_SIZE)
        val opponentHand = shuffled.drop(SpadesLevel.HAND_SIZE).take(SpadesLevel.HAND_SIZE)
        return playerHand to opponentHand
    }

    fun canBid(game: SpadesGame, amount: Int, player: SpadesPlayer = SpadesPlayer.PLAYER): Boolean {
        if (game.status != GameStatus.IN_PROGRESS || game.phase != RoundPhase.BIDDING) return false
        if (game.currentPlayer != player) return false
        if (amount !in SpadesLevel.MIN_BID..SpadesLevel.MAX_BID) return false
        return when (player) {
            SpadesPlayer.PLAYER -> game.playerBid == null
            SpadesPlayer.OPPONENT -> game.opponentBid == null && game.playerBid != null
        }
    }

    fun bid(game: SpadesGame, amount: Int, player: SpadesPlayer = SpadesPlayer.PLAYER): SpadesGame? {
        if (!canBid(game, amount, player)) return null
        var updated = when (player) {
            SpadesPlayer.PLAYER -> {
                var state = game.copy(
                    playerBid = amount,
                    moves = game.moves + 1,
                    lastPlayedAt = System.currentTimeMillis()
                )
                if (state.opponentBid != null) {
                    state = state.copy(
                        phase = RoundPhase.PLAYING,
                        currentPlayer = game.level.startingPlayer
                    )
                } else {
                    state = state.copy(currentPlayer = SpadesPlayer.OPPONENT)
                }
                state
            }
            SpadesPlayer.OPPONENT -> game.copy(
                opponentBid = amount,
                currentPlayer = game.level.startingPlayer,
                phase = RoundPhase.PLAYING,
                moves = game.moves + 1,
                lastPlayedAt = System.currentTimeMillis()
            )
        }
        if (updated.playerBid != null && updated.opponentBid != null && updated.phase != RoundPhase.PLAYING) {
            updated = updated.copy(
                phase = RoundPhase.PLAYING,
                currentPlayer = game.level.startingPlayer
            )
        }
        return updated
    }

    fun botBid(game: SpadesGame): SpadesGame? {
        if (game.currentPlayer != SpadesPlayer.OPPONENT || game.phase != RoundPhase.BIDDING) return null
        val hand = game.opponentHand
        val spades = hand.count { it.suit == Suit.SPADES }
        val highCards = hand.count { it.rank.value >= Rank.QUEEN.value }
        val estimate = ((spades + highCards) / 2).coerceIn(SpadesLevel.MIN_BID, SpadesLevel.MAX_BID)
        return bid(game, estimate, SpadesPlayer.OPPONENT)
    }

    fun legalMoves(game: SpadesGame, player: SpadesPlayer = game.currentPlayer): List<PlayMove> {
        if (game.status != GameStatus.IN_PROGRESS || game.phase != RoundPhase.PLAYING) return emptyList()
        if (game.currentPlayer != player) return emptyList()
        val hand = game.handFor(player)
        if (hand.isEmpty()) return emptyList()

        val playableCards = if (game.currentTrick.isEmpty()) {
            val nonSpades = hand.filter { it.suit != Suit.SPADES }
            when {
                !game.spadesBroken && nonSpades.isNotEmpty() -> nonSpades
                else -> hand
            }
        } else {
            val led = game.ledSuit ?: return emptyList()
            val follow = hand.filter { it.suit == led }
            if (follow.isNotEmpty()) follow else hand
        }

        return hand.mapIndexedNotNull { index, card ->
            if (card in playableCards) PlayMove(index, card) else null
        }
    }

    fun canPlayCard(game: SpadesGame, cardIndex: Int, player: SpadesPlayer = game.currentPlayer): Boolean =
        legalMoves(game, player).any { it.cardIndex == cardIndex }

    fun playCard(game: SpadesGame, cardIndex: Int, player: SpadesPlayer = game.currentPlayer): SpadesGame? {
        if (!canPlayCard(game, cardIndex, player)) return null
        val hand = game.handFor(player).toMutableList()
        val card = hand.removeAt(cardIndex)
        val trick = game.currentTrick + TrickPlay(player, card)
        val ledSuit = game.ledSuit ?: card.suit
        val spadesBroken = game.spadesBroken || card.suit == Suit.SPADES

        var updated = updateHand(game, player, hand).copy(
            currentTrick = trick,
            ledSuit = ledSuit,
            spadesBroken = spadesBroken,
            selectedCardIndex = null,
            moves = game.moves + 1,
            lastPlayedAt = System.currentTimeMillis()
        )

        if (trick.size < 2) {
            return updated.copy(currentPlayer = player.opponent())
        }

        val winner = trickWinner(trick)
        val playerTricks = updated.playerTricksWon + if (winner == SpadesPlayer.PLAYER) 1 else 0
        val opponentTricks = updated.opponentTricksWon + if (winner == SpadesPlayer.OPPONENT) 1 else 0
        val tricksDone = updated.completedTricks + 1

        updated = updated.copy(
            currentTrick = emptyList(),
            ledSuit = null,
            currentPlayer = winner,
            playerTricksWon = playerTricks,
            opponentTricksWon = opponentTricks,
            completedTricks = tricksDone
        )

        if (tricksDone >= SpadesLevel.HAND_SIZE) {
            return finalizeRound(updated)
        }
        return updated
    }

    fun botPlay(game: SpadesGame): SpadesGame? {
        if (game.currentPlayer != SpadesPlayer.OPPONENT || game.phase != RoundPhase.PLAYING) return null
        val moves = legalMoves(game, SpadesPlayer.OPPONENT)
        if (moves.isEmpty()) return null
        val move = selectBotMove(game, moves)
        return playCard(game, move.cardIndex, SpadesPlayer.OPPONENT)
    }

    fun onCardSelected(game: SpadesGame, cardIndex: Int): SpadesGame {
        if (game.phase != RoundPhase.PLAYING || game.currentPlayer != SpadesPlayer.PLAYER) return game
        return playCard(game, cardIndex, SpadesPlayer.PLAYER) ?: game
    }

    fun onOpponentCardPlay(game: SpadesGame, cardIndex: Int): SpadesGame? {
        if (game.currentPlayer != SpadesPlayer.OPPONENT) return null
        return playCard(game, cardIndex, SpadesPlayer.OPPONENT)
    }

    fun isWon(game: SpadesGame): Boolean =
        game.status == GameStatus.COMPLETED && game.winner == SpadesPlayer.PLAYER

    fun getHintMove(game: SpadesGame): PlayMove? {
        if (game.phase == RoundPhase.BIDDING && game.playerBid == null) {
            val estimate = botBidEstimate(game.playerHand)
            return null
        }
        return legalMoves(game, SpadesPlayer.PLAYER).firstOrNull()
    }

    fun getHintBid(game: SpadesGame): Int? {
        if (game.phase != RoundPhase.BIDDING || game.playerBid != null) return null
        return botBidEstimate(game.playerHand)
    }

    fun applyHint(game: SpadesGame): SpadesGame {
        if (game.phase == RoundPhase.BIDDING && game.playerBid == null) {
            val amount = getHintBid(game) ?: return game
            return bid(game, amount, SpadesPlayer.PLAYER)?.copy(hintsUsed = game.hintsUsed + 1) ?: game
        }
        val move = getHintMove(game) ?: return game
        return playCard(game, move.cardIndex, SpadesPlayer.PLAYER)
            ?.copy(hintsUsed = game.hintsUsed + 1) ?: game
    }

    fun validateLevel(level: SpadesLevel): Boolean {
        if (level.presetPlayerHand != null) {
            return level.presetPlayerHand.size == SpadesLevel.HAND_SIZE &&
                level.presetOpponentHand?.size == SpadesLevel.HAND_SIZE
        }
        return level.targetBid in SpadesLevel.MIN_BID..SpadesLevel.MAX_BID
    }

    fun optimalMoveCount(game: SpadesGame): Int = game.level.targetBid.coerceAtLeast(1)

    fun solve(game: SpadesGame): List<PlayMove>? = getHintMove(game)?.let { listOf(it) }

    fun encodePlayMessage(cardId: String): String = "play:$cardId"
    fun encodeBidMessage(amount: Int): String = "bid:$amount"

    fun decodePlayMessage(payload: String): String? {
        if (!payload.startsWith("play:")) return null
        return payload.removePrefix("play:").takeIf { it.isNotEmpty() }
    }

    fun decodeBidMessage(payload: String): Int? {
        if (!payload.startsWith("bid:")) return null
        return payload.removePrefix("bid:").toIntOrNull()
    }

    fun findCardIndex(hand: List<PlayingCard>, cardId: String): Int =
        hand.indexOfFirst { it.id == cardId }

    private fun finalizeRound(game: SpadesGame): SpadesGame {
        val playerBid = game.playerBid ?: game.level.targetBid
        val metBid = game.playerTricksWon >= playerBid
        val status = if (metBid) GameStatus.COMPLETED else GameStatus.FAILED
        val winner = if (metBid) SpadesPlayer.PLAYER else SpadesPlayer.OPPONENT
        return game.copy(
            status = status,
            winner = winner,
            completedAt = System.currentTimeMillis()
        )
    }

    private fun trickWinner(trick: List<TrickPlay>): SpadesPlayer {
        val spadesPlayed = trick.filter { it.card.suit == Suit.SPADES }
        val winningPlay = if (spadesPlayed.isNotEmpty()) {
            spadesPlayed.maxBy { it.card.rank.value }
        } else {
            val led = trick.first().card.suit
            trick.filter { it.card.suit == led }.maxBy { it.card.rank.value }
        }
        return winningPlay.player
    }

    private fun selectBotMove(game: SpadesGame, moves: List<PlayMove>): PlayMove {
        if (game.currentTrick.isEmpty()) {
            return moves.minByOrNull { it.card.rank.value } ?: moves.first()
        }
        val trick = game.currentTrick
        val led = trick.first().card.suit
        val winningValue = trickWinnerValue(trick)
        val canWin = moves.filter { move ->
            cardBeats(move.card, led, winningValue)
        }
        return when {
            canWin.isNotEmpty() -> canWin.minBy { it.card.rank.value }
            else -> moves.maxBy { it.card.rank.value }
        }
    }

    private fun trickWinnerValue(trick: List<TrickPlay>): Pair<Suit?, Int> {
        val spades = trick.filter { it.card.suit == Suit.SPADES }
        return if (spades.isNotEmpty()) {
            Suit.SPADES to spades.maxOf { it.card.rank.value }
        } else {
            val led = trick.first().card.suit
            led to trick.filter { it.card.suit == led }.maxOf { it.card.rank.value }
        }
    }

    private fun cardBeats(card: PlayingCard, ledSuit: Suit, winning: Pair<Suit?, Int>): Boolean {
        val (winSuit, winValue) = winning
        return when {
            card.suit == Suit.SPADES && winSuit != Suit.SPADES -> true
            card.suit == Suit.SPADES && winSuit == Suit.SPADES -> card.rank.value > winValue
            winSuit == Suit.SPADES -> false
            card.suit == ledSuit -> card.rank.value > winValue
            else -> false
        }
    }

    private fun botBidEstimate(hand: List<PlayingCard>): Int {
        val spades = hand.count { it.suit == Suit.SPADES }
        val highCards = hand.count { it.rank.value >= Rank.QUEEN.value }
        return ((spades + highCards) / 2).coerceIn(SpadesLevel.MIN_BID, SpadesLevel.MAX_BID)
    }

    private fun updateHand(game: SpadesGame, player: SpadesPlayer, hand: List<PlayingCard>): SpadesGame =
        if (player == SpadesPlayer.PLAYER) game.copy(playerHand = hand) else game.copy(opponentHand = hand)

    private fun card(suit: Suit, rank: Rank): PlayingCard =
        PlayingCard(
            id = "${suit.name.lowercase()}_${rank.name.lowercase()}",
            suit = suit,
            rank = rank
        )
}
