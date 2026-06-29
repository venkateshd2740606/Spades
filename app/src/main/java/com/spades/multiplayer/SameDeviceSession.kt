package com.spades.multiplayer

import com.spades.domain.model.Difficulty
import com.spades.domain.model.MultiplayerMode
import com.spades.domain.model.MultiplayerSession
import com.spades.domain.model.RoundPhase
import com.spades.domain.model.SpadesGame
import com.spades.domain.model.SpadesPlayer
import com.spades.engine.SpadesEngine
import com.spades.engine.SpadesGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SameDeviceSession @Inject constructor() {
    private val _session = MutableStateFlow<MultiplayerSession?>(null)
    val session: StateFlow<MultiplayerSession?> = _session.asStateFlow()

    private var sharedGame: SpadesGame? = null
    private var playerOneName = "Player 1"
    private var playerTwoName = "Player 2"
    private var playerOneIsHost = true

    fun start(playerOne: String, playerTwo: String, difficulty: Difficulty, seed: Long = System.currentTimeMillis()) {
        playerOneName = playerOne
        playerTwoName = playerTwo
        playerOneIsHost = true
        val level = SpadesGenerator.generate(seed, 1, difficulty)
        sharedGame = SpadesEngine.createInitialGame(level)
        publishSession(difficulty, seed, isActive = true)
    }

    fun getActiveGame(): SpadesGame? = sharedGame

    fun localPlayerForActiveTurn(): SpadesPlayer =
        if (activePlayerIsPlayerOne()) SpadesPlayer.PLAYER else SpadesPlayer.OPPONENT

    fun applyBid(amount: Int): SpadesGame? {
        val game = sharedGame ?: return null
        val local = localPlayerForActiveTurn()
        if (game.currentPlayer != local || game.phase != RoundPhase.BIDDING) return null
        val updated = SpadesEngine.bid(game, amount, local) ?: return null
        sharedGame = updated
        publishSession(
            difficulty = _session.value?.difficulty ?: Difficulty.MEDIUM,
            seed = _session.value?.seed ?: System.currentTimeMillis(),
            isActive = true
        )
        return updated
    }

    fun applyCardClick(cardIndex: Int): SpadesGame? {
        val game = sharedGame ?: return null
        val local = localPlayerForActiveTurn()
        if (game.currentPlayer != local) return null
        val updated = if (local == SpadesPlayer.PLAYER) {
            SpadesEngine.onCardSelected(game, cardIndex)
        } else {
            SpadesEngine.onOpponentCardPlay(game, cardIndex) ?: game
        }
        if (updated == game) return updated
        sharedGame = updated
        handleRoundComplete(updated)
        publishSession(
            difficulty = _session.value?.difficulty ?: Difficulty.MEDIUM,
            seed = _session.value?.seed ?: System.currentTimeMillis(),
            isActive = true
        )
        return updated
    }

    fun end() {
        _session.value = null
        sharedGame = null
    }

    private fun handleRoundComplete(updated: SpadesGame) {
        if (!updated.isCompleted) return
        val session = _session.value ?: return
        val playerOneWon = (updated.winner == SpadesPlayer.PLAYER && playerOneIsHost) ||
            (updated.winner == SpadesPlayer.OPPONENT && !playerOneIsHost)
        val newLocalScore = session.localScore + if (playerOneWon) 1 else 0
        val newRemoteScore = session.remoteScore + if (playerOneWon) 0 else 1
        val newLevel = SpadesGenerator.generate(
            session.seed + newLocalScore + newRemoteScore,
            newLocalScore + newRemoteScore + 1,
            session.difficulty
        )
        sharedGame = SpadesEngine.createInitialGame(newLevel)
        _session.value = session.copy(
            localScore = newLocalScore,
            remoteScore = newRemoteScore
        )
    }

    private fun activePlayerIsPlayerOne(): Boolean {
        val game = sharedGame ?: return true
        return (game.currentPlayer == SpadesPlayer.PLAYER && playerOneIsHost) ||
            (game.currentPlayer == SpadesPlayer.OPPONENT && !playerOneIsHost)
    }

    private fun publishSession(difficulty: Difficulty, seed: Long, isActive: Boolean) {
        val game = sharedGame
        val playerOneTurn = game?.let { activePlayerIsPlayerOne() } ?: true
        _session.value = MultiplayerSession(
            mode = MultiplayerMode.SAME_DEVICE,
            localPlayerName = playerOneName,
            remotePlayerName = playerTwoName,
            activePlayerName = if (playerOneTurn) playerOneName else playerTwoName,
            localScore = _session.value?.localScore ?: 0,
            remoteScore = _session.value?.remoteScore ?: 0,
            isActive = isActive,
            seed = seed,
            difficulty = difficulty
        )
    }
}
