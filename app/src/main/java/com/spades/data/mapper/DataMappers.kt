package com.spades.data.mapper

import com.google.gson.Gson
import com.spades.data.local.database.entity.AchievementEntity
import com.spades.data.local.database.entity.ChallengeEntity
import com.spades.data.local.database.entity.EconomyEntity
import com.spades.data.local.database.entity.GameEntity
import com.spades.data.local.database.entity.ProfileEntity
import com.spades.data.local.database.entity.StatsEntity
import com.spades.domain.model.Achievement
import com.spades.domain.model.ChallengeRecord
import com.spades.domain.model.ChallengeType
import com.spades.domain.model.Difficulty
import com.spades.domain.model.EconomyState
import com.spades.domain.model.GameStatus
import com.spades.domain.model.PlayingCard
import com.spades.domain.model.PuzzleArchetype
import com.spades.domain.model.PuzzleProfile
import com.spades.domain.model.PuzzleProfileMetrics
import com.spades.domain.model.Rank
import com.spades.domain.model.RoundPhase
import com.spades.domain.model.SkillCategory
import com.spades.domain.model.SpadesGame
import com.spades.domain.model.SpadesLevel
import com.spades.domain.model.SpadesPlayer
import com.spades.domain.model.Suit
import com.spades.domain.model.TrickPlay
import com.spades.domain.model.UserStats

object DataMappers {
    private val gson = Gson()

    fun toEntity(game: SpadesGame): GameEntity = GameEntity(
        id = game.id,
        seed = game.level.seed,
        levelNumber = game.level.levelNumber,
        difficulty = game.level.difficulty.name,
        status = game.status.name,
        tubeStateJson = gson.toJson(toGameStateJson(game)),
        selectedTubeId = game.selectedCardIndex ?: -1,
        moves = game.moves,
        hintsUsed = game.hintsUsed,
        elapsedSeconds = game.elapsedSeconds,
        createdAt = game.createdAt,
        lastPlayedAt = game.lastPlayedAt,
        completedAt = game.completedAt,
        isTutorial = game.level.isTutorial,
        isEndless = game.level.isEndless,
        challengeType = game.level.challengeType?.name,
        challengeKey = game.level.challengeKey,
        levelJson = gson.toJson(toLevelJson(game.level)),
        coinsEarned = game.coinsEarned,
        xpEarned = game.xpEarned
    )

    fun fromEntity(entity: GameEntity): SpadesGame {
        val levelJson = gson.fromJson(entity.levelJson, LevelJson::class.java)
        val state = gson.fromJson(entity.tubeStateJson, GameStateJson::class.java)
        val level = fromLevelJson(entity, levelJson)
        return SpadesGame(
            id = entity.id,
            level = level,
            status = GameStatus.valueOf(entity.status),
            playerHand = state.playerHand.map { it.toCard() },
            opponentHand = state.opponentHand.map { it.toCard() },
            currentTrick = state.currentTrick.map { TrickPlay(SpadesPlayer.valueOf(it.player), it.card.toCard()) },
            completedTricks = state.completedTricks,
            playerBid = state.playerBid,
            opponentBid = state.opponentBid,
            playerTricksWon = state.playerTricksWon,
            opponentTricksWon = state.opponentTricksWon,
            currentPlayer = SpadesPlayer.valueOf(state.currentPlayer),
            phase = RoundPhase.valueOf(state.phase),
            ledSuit = state.ledSuit?.let { Suit.valueOf(it) },
            spadesBroken = state.spadesBroken,
            selectedCardIndex = entity.selectedTubeId.takeIf { it >= 0 },
            winner = state.winner?.let { SpadesPlayer.valueOf(it) },
            moves = entity.moves,
            hintsUsed = entity.hintsUsed,
            elapsedSeconds = entity.elapsedSeconds,
            createdAt = entity.createdAt,
            lastPlayedAt = entity.lastPlayedAt,
            completedAt = entity.completedAt,
            coinsEarned = entity.coinsEarned,
            xpEarned = entity.xpEarned
        )
    }

    private fun fromLevelJson(entity: GameEntity, levelJson: LevelJson): SpadesLevel = SpadesLevel(
        id = entity.id,
        seed = entity.seed,
        levelNumber = entity.levelNumber,
        difficulty = Difficulty.valueOf(entity.difficulty),
        presetPlayerHand = levelJson.presetPlayerHand?.map { it.toCard() },
        presetOpponentHand = levelJson.presetOpponentHand?.map { it.toCard() },
        presetOpponentBid = levelJson.presetOpponentBid,
        targetBid = levelJson.targetBid,
        startingPlayer = levelJson.startingPlayer?.let { SpadesPlayer.valueOf(it) } ?: SpadesPlayer.PLAYER,
        isTutorial = entity.isTutorial,
        isEndless = entity.isEndless,
        challengeType = entity.challengeType?.let { ChallengeType.valueOf(it) },
        challengeKey = entity.challengeKey
    )

    private fun toGameStateJson(game: SpadesGame): GameStateJson = GameStateJson(
        playerHand = game.playerHand.map { CardJson.from(it) },
        opponentHand = game.opponentHand.map { CardJson.from(it) },
        currentTrick = game.currentTrick.map { TrickJson(it.player.name, CardJson.from(it.card)) },
        completedTricks = game.completedTricks,
        playerBid = game.playerBid,
        opponentBid = game.opponentBid,
        playerTricksWon = game.playerTricksWon,
        opponentTricksWon = game.opponentTricksWon,
        currentPlayer = game.currentPlayer.name,
        phase = game.phase.name,
        ledSuit = game.ledSuit?.name,
        spadesBroken = game.spadesBroken,
        winner = game.winner?.name
    )

    private fun toLevelJson(level: SpadesLevel): LevelJson = LevelJson(
        presetPlayerHand = level.presetPlayerHand?.map { CardJson.from(it) },
        presetOpponentHand = level.presetOpponentHand?.map { CardJson.from(it) },
        presetOpponentBid = level.presetOpponentBid,
        targetBid = level.targetBid,
        startingPlayer = level.startingPlayer.name
    )

    fun toStatsEntity(stats: UserStats): StatsEntity = StatsEntity(
        gamesPlayed = stats.gamesPlayed,
        gamesWon = stats.gamesWon,
        gamesAbandoned = stats.gamesAbandoned,
        totalPlayTimeSeconds = stats.totalPlayTimeSeconds,
        fastestTimeBeginner = stats.fastestTimeBeginner,
        fastestTimeEasy = stats.fastestTimeEasy,
        fastestTimeMedium = stats.fastestTimeMedium,
        fastestTimeHard = stats.fastestTimeHard,
        fastestTimeExpert = stats.fastestTimeExpert,
        fastestTimeMaster = stats.fastestTimeMaster,
        currentStreak = stats.currentStreak,
        longestStreak = stats.longestStreak,
        lastPlayedDate = stats.lastPlayedDate,
        xpPoints = stats.xpPoints,
        level = stats.level,
        hintsUsedTotal = stats.hintsUsedTotal,
        perfectGames = stats.perfectGames,
        poursTotal = stats.poursTotal,
        endlessHighScore = stats.endlessHighScore
    )

    fun fromStatsEntity(entity: StatsEntity?): UserStats {
        if (entity == null) return UserStats()
        return UserStats(
            gamesPlayed = entity.gamesPlayed,
            gamesWon = entity.gamesWon,
            gamesAbandoned = entity.gamesAbandoned,
            totalPlayTimeSeconds = entity.totalPlayTimeSeconds,
            fastestTimeBeginner = entity.fastestTimeBeginner,
            fastestTimeEasy = entity.fastestTimeEasy,
            fastestTimeMedium = entity.fastestTimeMedium,
            fastestTimeHard = entity.fastestTimeHard,
            fastestTimeExpert = entity.fastestTimeExpert,
            fastestTimeMaster = entity.fastestTimeMaster,
            currentStreak = entity.currentStreak,
            longestStreak = entity.longestStreak,
            lastPlayedDate = entity.lastPlayedDate,
            xpPoints = entity.xpPoints,
            level = entity.level,
            hintsUsedTotal = entity.hintsUsedTotal,
            perfectGames = entity.perfectGames,
            poursTotal = entity.poursTotal,
            endlessHighScore = entity.endlessHighScore
        )
    }

    fun toChallengeEntity(record: ChallengeRecord): ChallengeEntity = ChallengeEntity(
        key = record.key,
        type = record.type.name,
        seed = record.seed,
        difficulty = record.difficulty.name,
        isCompleted = record.isCompleted,
        completionTime = record.completionTime,
        moves = record.moves,
        rewardCoins = record.rewardCoins,
        rewardXp = record.rewardXp,
        streakDay = record.streakDay
    )

    fun fromChallengeEntity(entity: ChallengeEntity): ChallengeRecord = ChallengeRecord(
        key = entity.key,
        type = ChallengeType.valueOf(entity.type),
        seed = entity.seed,
        difficulty = Difficulty.valueOf(entity.difficulty),
        isCompleted = entity.isCompleted,
        completionTime = entity.completionTime,
        moves = entity.moves,
        rewardCoins = entity.rewardCoins,
        rewardXp = entity.rewardXp,
        streakDay = entity.streakDay
    )

    fun toEconomyEntity(state: EconomyState): EconomyEntity = EconomyEntity(
        coins = state.coins,
        totalCoinsEarned = state.totalCoinsEarned,
        totalCoinsSpent = state.totalCoinsSpent,
        unlockedThemes = gson.toJson(state.unlockedThemeIds.toList())
    )

    fun fromEconomyEntity(entity: EconomyEntity?): EconomyState {
        if (entity == null) return EconomyState()
        val unlocked: List<String> = gson.fromJson(entity.unlockedThemes, Array<String>::class.java)?.toList()
            ?: emptyList()
        return EconomyState(
            coins = entity.coins,
            totalCoinsEarned = entity.totalCoinsEarned,
            totalCoinsSpent = entity.totalCoinsSpent,
            unlockedThemeIds = unlocked.toSet()
        )
    }

    fun mergeAchievement(def: Achievement, entity: AchievementEntity?): Achievement =
        def.copy(
            isUnlocked = entity?.isUnlocked ?: false,
            unlockedAt = entity?.unlockedAt,
            progress = entity?.progress ?: 0
        )

    fun toProfileEntity(profile: PuzzleProfile): ProfileEntity = ProfileEntity(
        gamesAnalyzed = profile.metrics.gamesAnalyzed,
        totalSolveTimeSeconds = profile.metrics.totalSolveTimeSeconds,
        totalMoves = profile.metrics.totalMoves,
        totalOptimalMoves = profile.metrics.totalOptimalMoves,
        totalHintsUsed = profile.metrics.totalHintsUsed,
        fastCompletions = profile.metrics.fastCompletions,
        slowCompletions = profile.metrics.slowCompletions,
        perfectCompletions = profile.metrics.perfectCompletions,
        complexChainWins = profile.metrics.complexChainWins,
        inefficientWins = profile.metrics.inefficientWins,
        hintHeavyWins = profile.metrics.hintHeavyWins,
        archetype = profile.archetype.name,
        strength = profile.strength.name,
        weakness = profile.weakness.name,
        adaptiveColorModifier = profile.adaptiveColorModifier
    )

    fun fromProfileEntity(entity: ProfileEntity?): PuzzleProfile {
        if (entity == null) return PuzzleProfile()
        val metrics = PuzzleProfileMetrics(
            gamesAnalyzed = entity.gamesAnalyzed,
            totalSolveTimeSeconds = entity.totalSolveTimeSeconds,
            totalMoves = entity.totalMoves,
            totalOptimalMoves = entity.totalOptimalMoves,
            totalHintsUsed = entity.totalHintsUsed,
            fastCompletions = entity.fastCompletions,
            slowCompletions = entity.slowCompletions,
            perfectCompletions = entity.perfectCompletions,
            complexChainWins = entity.complexChainWins,
            inefficientWins = entity.inefficientWins,
            hintHeavyWins = entity.hintHeavyWins
        )
        return PuzzleProfile(
            metrics = metrics,
            archetype = runCatching { PuzzleArchetype.valueOf(entity.archetype) }
                .getOrDefault(PuzzleArchetype.EXPLORER),
            strength = runCatching { SkillCategory.valueOf(entity.strength) }
                .getOrDefault(SkillCategory.PATTERN_RECOGNITION),
            weakness = runCatching { SkillCategory.valueOf(entity.weakness) }
                .getOrDefault(SkillCategory.TIME_PRESSURE),
            adaptiveColorModifier = entity.adaptiveColorModifier
        )
    }

    data class CardJson(val id: String, val suit: String, val rank: String) {
        fun toCard(): PlayingCard = PlayingCard(
            id = id,
            suit = Suit.valueOf(suit),
            rank = Rank.valueOf(rank)
        )

        companion object {
            fun from(card: PlayingCard) = CardJson(
                id = card.id,
                suit = card.suit.name,
                rank = card.rank.name
            )
        }
    }

    data class TrickJson(val player: String, val card: CardJson)

    data class GameStateJson(
        val playerHand: List<CardJson>,
        val opponentHand: List<CardJson>,
        val currentTrick: List<TrickJson>,
        val completedTricks: Int,
        val playerBid: Int?,
        val opponentBid: Int?,
        val playerTricksWon: Int,
        val opponentTricksWon: Int,
        val currentPlayer: String,
        val phase: String,
        val ledSuit: String?,
        val spadesBroken: Boolean,
        val winner: String?
    )

    data class LevelJson(
        val presetPlayerHand: List<CardJson>? = null,
        val presetOpponentHand: List<CardJson>? = null,
        val presetOpponentBid: Int? = null,
        val targetBid: Int = 1,
        val startingPlayer: String? = null
    )
}
