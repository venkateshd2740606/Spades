package com.spades.multiplayer

import com.spades.domain.model.Difficulty
import com.spades.domain.model.MultiplayerMode
import com.spades.domain.model.MultiplayerSession
import com.spades.domain.model.P2PRole
import com.spades.domain.model.RoundPhase
import com.spades.domain.model.SpadesGame
import com.spades.domain.model.SpadesPlayer
import com.spades.engine.SpadesEngine
import com.spades.engine.SpadesGenerator
import com.spades.network.P2PMessage
import com.spades.network.P2PSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkPuzzleSession @Inject constructor(
    private val p2pSessionManager: P2PSessionManager
) {
    private val _session = MutableStateFlow<MultiplayerSession?>(null)
    val session: StateFlow<MultiplayerSession?> = _session.asStateFlow()

    private var sharedGame: SpadesGame? = null
    private var localName = "Player 1"
    private var remoteName = "Player 2"
    private var isMyTurn = false
    private var localIsPlayer = true

    val isLocalTurn: Boolean get() = isMyTurn
    fun localPlayer(): SpadesPlayer = if (localIsPlayer) SpadesPlayer.PLAYER else SpadesPlayer.OPPONENT

    suspend fun startAsHost(localPlayer: String, remotePlayer: String, difficulty: Difficulty) {
        localName = localPlayer
        remoteName = remotePlayer
        val seed = System.currentTimeMillis()
        val level = SpadesGenerator.generate(seed, 1, difficulty)
        val game = SpadesEngine.createInitialGame(level)
        sharedGame = game
        localIsPlayer = true
        isMyTurn = game.currentPlayer == SpadesPlayer.PLAYER
        publishSession(difficulty, seed, isActive = true)
        p2pSessionManager.send(
            P2PMessage.gameStart(
                levelSeed = seed,
                levelNumber = 1,
                hostName = localName,
                difficulty = difficulty.name
            )
        )
    }

    fun getGame(): SpadesGame? = sharedGame

    suspend fun applyLocalBid(amount: Int): SpadesGame? {
        if (!isMyTurn) return null
        val game = sharedGame ?: return null
        val updated = SpadesEngine.bid(game, amount, localPlayer()) ?: return null
        sharedGame = updated
        if (!updated.isCompleted) {
            isMyTurn = updated.currentPlayer == localPlayer()
            publishSession(updated.level.difficulty, updated.level.seed, isActive = true)
        }
        p2pSessionManager.send(P2PMessage.move(SpadesEngine.encodeBidMessage(amount)))
        return updated
    }

    suspend fun applyLocalCardClick(cardIndex: Int): SpadesGame? {
        if (!isMyTurn) return null
        val game = sharedGame ?: return null
        val prevMoves = game.moves
        val updated = if (localIsPlayer) {
            SpadesEngine.onCardSelected(game, cardIndex)
        } else {
            SpadesEngine.onOpponentCardPlay(game, cardIndex) ?: game
        }
        if (updated.moves > prevMoves) {
            val hand = if (localIsPlayer) game.playerHand else game.opponentHand
            val card = hand.getOrNull(cardIndex)
            if (card != null) {
                sharedGame = updated
                if (!updated.isCompleted) {
                    isMyTurn = updated.currentPlayer == localPlayer()
                    publishSession(updated.level.difficulty, updated.level.seed, isActive = true)
                }
                p2pSessionManager.send(P2PMessage.move(SpadesEngine.encodePlayMessage(card.id)))
            }
        } else {
            sharedGame = updated
        }
        return updated
    }

    suspend fun onRemoteMessage(message: P2PMessage): SpadesGame? {
        return when (message.type) {
            P2PMessage.TYPE_GAME_START -> {
                val seed = message.levelSeed ?: return null
                val levelNumber = message.levelNumber ?: 1
                val difficulty = message.difficulty?.let {
                    runCatching { Difficulty.valueOf(it) }.getOrNull()
                } ?: Difficulty.MEDIUM
                val level = SpadesGenerator.generate(seed, levelNumber, difficulty)
                val game = SpadesEngine.createInitialGame(level)
                sharedGame = game
                localIsPlayer = false
                isMyTurn = game.currentPlayer == SpadesPlayer.OPPONENT
                remoteName = message.playerName ?: remoteName
                publishSession(difficulty, seed, isActive = true)
                game
            }
            P2PMessage.TYPE_MOVE -> {
                if (isMyTurn) return sharedGame
                val payload = message.movePayload ?: return null
                val game = sharedGame ?: return null
                val updated = when {
                    payload.startsWith("bid:") -> {
                        val amount = SpadesEngine.decodeBidMessage(payload) ?: return null
                        val remotePlayer = if (localIsPlayer) SpadesPlayer.OPPONENT else SpadesPlayer.PLAYER
                        SpadesEngine.bid(game, amount, remotePlayer)
                    }
                    payload.startsWith("play:") -> {
                        val cardId = SpadesEngine.decodePlayMessage(payload) ?: return null
                        val remotePlayer = if (localIsPlayer) SpadesPlayer.OPPONENT else SpadesPlayer.PLAYER
                        val hand = game.handFor(remotePlayer)
                        val index = SpadesEngine.findCardIndex(hand, cardId)
                        if (index < 0) return null
                        if (remotePlayer == SpadesPlayer.PLAYER) {
                            SpadesEngine.playCard(game, index)
                        } else {
                            SpadesEngine.onOpponentCardPlay(game, index)
                        }
                    }
                    else -> return null
                } ?: return null
                sharedGame = updated
                if (!updated.isCompleted) {
                    isMyTurn = updated.currentPlayer == localPlayer()
                    publishSession(updated.level.difficulty, updated.level.seed, isActive = true)
                }
                updated
            }
            P2PMessage.TYPE_RESIGN -> {
                isMyTurn = false
                sharedGame
            }
            else -> sharedGame
        }
    }

    suspend fun resign() {
        p2pSessionManager.send(P2PMessage.resign())
    }

    fun onRoundWon(localWon: Boolean) {
        val session = _session.value ?: return
        val newLocal = session.localScore + if (localWon) 1 else 0
        val newRemote = session.remoteScore + if (localWon) 0 else 1
        val newLevel = SpadesGenerator.generate(
            session.seed + newLocal + newRemote,
            newLocal + newRemote + 1,
            session.difficulty
        )
        val newGame = SpadesEngine.createInitialGame(newLevel)
        sharedGame = newGame
        isMyTurn = if (localWon) {
            p2pSessionManager.role.value != P2PRole.HOST
        } else {
            p2pSessionManager.role.value == P2PRole.HOST
        }
        localIsPlayer = p2pSessionManager.role.value == P2PRole.HOST
        _session.value = session.copy(
            localScore = newLocal,
            remoteScore = newRemote,
            activePlayerName = if (isMyTurn) localName else remoteName
        )
    }

    fun end() {
        _session.value = null
        sharedGame = null
        isMyTurn = false
        localIsPlayer = true
    }

    private fun publishSession(difficulty: Difficulty, seed: Long, isActive: Boolean) {
        _session.value = MultiplayerSession(
            mode = MultiplayerMode.LOCAL_P2P,
            localPlayerName = localName,
            remotePlayerName = remoteName,
            activePlayerName = if (isMyTurn) localName else remoteName,
            localScore = _session.value?.localScore ?: 0,
            remoteScore = _session.value?.remoteScore ?: 0,
            isActive = isActive,
            seed = seed,
            difficulty = difficulty
        )
    }
}
