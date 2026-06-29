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
class PuzzleBotSession @Inject constructor() {
    private val _session = MutableStateFlow<MultiplayerSession?>(null)
    val session: StateFlow<MultiplayerSession?> = _session.asStateFlow()

    private var playerGame: SpadesGame? = null
    private var playerName = "You"
    private val botName = "AI Bot"

    fun start(player: String, difficulty: Difficulty, seed: Long = System.currentTimeMillis()) {
        playerName = player
        val level = SpadesGenerator.generate(seed, 1, difficulty)
        var game = SpadesEngine.createInitialGame(level)
        game = runBotTurns(game)
        playerGame = game
        _session.value = MultiplayerSession(
            mode = MultiplayerMode.SAME_DEVICE,
            localPlayerName = playerName,
            remotePlayerName = botName,
            activePlayerName = if (game.currentPlayer == SpadesPlayer.PLAYER) playerName else botName,
            isActive = true,
            seed = seed,
            difficulty = difficulty
        )
    }

    fun getPlayerGame(): SpadesGame? = playerGame

    fun applyPlayerBid(amount: Int): SpadesGame? {
        val game = playerGame ?: return null
        if (game.currentPlayer != SpadesPlayer.PLAYER || game.phase != RoundPhase.BIDDING) return null
        val updated = SpadesEngine.bid(game, amount) ?: return null
        playerGame = runBotTurns(updated)
        publishActivePlayer(playerGame!!)
        return playerGame
    }

    fun applyPlayerCardClick(cardIndex: Int): SpadesGame? {
        val game = playerGame ?: return null
        if (game.currentPlayer != SpadesPlayer.PLAYER) return null
        val updated = SpadesEngine.onCardSelected(game, cardIndex)
        playerGame = updated
        publishActivePlayer(updated)
        return updated
    }

    fun applyBotMove(): SpadesGame? {
        var game = playerGame ?: return null
        game = runBotTurns(game)
        playerGame = game
        publishActivePlayer(game)
        return game
    }

    fun onPlayerWon() {
        val session = _session.value ?: return
        _session.value = session.copy(
            localScore = session.localScore + 1,
            activePlayerName = playerName
        )
        startNewRound(session)
    }

    fun onBotWon() {
        val session = _session.value ?: return
        _session.value = session.copy(
            remoteScore = session.remoteScore + 1,
            activePlayerName = playerName
        )
        startNewRound(session)
    }

    private fun startNewRound(session: MultiplayerSession) {
        val newSeed = session.seed + session.localScore + session.remoteScore
        val level = SpadesGenerator.generate(
            newSeed,
            session.localScore + session.remoteScore + 1,
            session.difficulty
        )
        var game = SpadesEngine.createInitialGame(level)
        game = runBotTurns(game)
        playerGame = game
    }

    private fun runBotTurns(game: SpadesGame): SpadesGame {
        var current = game
        while (current.currentPlayer == SpadesPlayer.OPPONENT && !current.isCompleted) {
            current = when (current.phase) {
                RoundPhase.BIDDING -> SpadesEngine.botBid(current) ?: break
                RoundPhase.PLAYING -> SpadesEngine.botPlay(current) ?: break
            }
        }
        return current
    }

    private fun publishActivePlayer(game: SpadesGame) {
        val session = _session.value ?: return
        _session.value = session.copy(
            activePlayerName = if (game.currentPlayer == SpadesPlayer.PLAYER) playerName else botName
        )
    }

    fun end() {
        _session.value = null
        playerGame = null
    }
}
