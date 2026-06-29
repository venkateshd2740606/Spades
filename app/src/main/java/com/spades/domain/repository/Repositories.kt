package com.spades.domain.repository

import com.spades.domain.model.Achievement
import com.spades.domain.model.ChallengeRecord
import com.spades.domain.model.ChallengeType
import com.spades.domain.model.SpadesGame
import com.spades.domain.model.SpadesLevel
import com.spades.domain.model.Difficulty
import com.spades.domain.model.EconomyState
import com.spades.domain.model.PuzzleProfile
import com.spades.domain.model.UserStats
import kotlinx.coroutines.flow.Flow

interface GameRepository {
    suspend fun createNewGame(difficulty: Difficulty, levelNumber: Int): SpadesGame
    suspend fun createGameFromSeed(seed: Long, levelNumber: Int, difficulty: Difficulty): SpadesGame
    suspend fun createTutorialGame(tutorialIndex: Int): SpadesGame?
    suspend fun createEndlessGame(wave: Int): SpadesGame
    suspend fun saveGame(game: SpadesGame): Long
    suspend fun getGame(gameId: Long): SpadesGame?
    suspend fun getInProgressGame(): SpadesGame?
    fun observeInProgressGame(): Flow<SpadesGame?>
    suspend fun completeGame(game: SpadesGame): SpadesGame
    suspend fun abandonGame(gameId: Long)
    suspend fun getLevel(seed: Long, levelNumber: Int, difficulty: Difficulty): SpadesLevel
}

interface ChallengeRepository {
    suspend fun getChallenge(type: ChallengeType, key: String): ChallengeRecord?
    suspend fun createChallenge(type: ChallengeType, key: String, difficulty: Difficulty): ChallengeRecord
    suspend fun resolveActiveChallenge(type: ChallengeType): ChallengeRecord
    fun observeActiveChallenge(type: ChallengeType): Flow<ChallengeRecord?>
    suspend fun completeChallenge(record: ChallengeRecord, timeSeconds: Long, moves: Int): ChallengeRecord
    fun observeChallengeHistory(type: ChallengeType): Flow<List<ChallengeRecord>>
    suspend fun getCurrentStreak(type: ChallengeType): Int
    suspend fun getChallengeGame(record: ChallengeRecord): SpadesGame
}

interface ProgressionRepository {
    fun observeStats(): Flow<UserStats>
    suspend fun getStats(): UserStats
    suspend fun updateStatsAfterGame(game: SpadesGame)
    suspend fun grantChallengeRewards(rewardCoins: Int, rewardXp: Int)
    fun observePuzzleProfile(): Flow<PuzzleProfile>
    suspend fun getPuzzleProfile(): PuzzleProfile
    fun observeAchievements(): Flow<List<Achievement>>
    suspend fun checkAndUnlockAchievements(
        game: SpadesGame,
        sameDevicePlayed: Boolean = false
    ): List<Achievement>
    fun observeEconomy(): Flow<EconomyState>
    suspend fun getEconomy(): EconomyState
    suspend fun spendCoins(amount: Int): Boolean
    suspend fun earnCoins(amount: Int)
    suspend fun unlockTheme(themeId: String): Boolean
}

interface PreferencesRepository {
    fun getUserPreferences(): Flow<com.spades.domain.model.UserPreferences>
    suspend fun updatePreferences(transform: (com.spades.domain.model.UserPreferences) -> com.spades.domain.model.UserPreferences)
    suspend fun getCampaignLevel(difficulty: Difficulty): Int
    suspend fun advanceCampaignLevel(difficulty: Difficulty): Int
}
