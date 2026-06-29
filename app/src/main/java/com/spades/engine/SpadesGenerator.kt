package com.spades.engine

import com.spades.domain.model.Difficulty
import com.spades.domain.model.GenerationProfile
import com.spades.domain.model.SpadesLevel

object SpadesGenerator {

    fun generate(
        seed: Long,
        levelNumber: Int,
        difficulty: Difficulty,
        generationProfile: GenerationProfile = GenerationProfile()
    ): SpadesLevel = SpadesLevel(
        seed = seed,
        levelNumber = levelNumber,
        difficulty = difficulty,
        targetBid = targetBidFor(difficulty, generationProfile.targetBidModifier),
        isEndless = difficulty == Difficulty.ENDLESS
    )

    fun generateForChallenge(
        seed: Long,
        levelNumber: Int,
        difficulty: Difficulty
    ): SpadesLevel = generate(seed, levelNumber, difficulty)

    fun seedFromLevelNumber(levelNumber: Int, difficulty: Difficulty): Long {
        val difficultyOffset = difficulty.ordinal * 100_000L
        return levelNumber.toLong() * 9973L + difficultyOffset + 42L
    }

    fun formatShareText(seed: Long, levelNumber: Int, difficulty: Difficulty): String =
        "Spades\nSeed: $seed\nRound: $levelNumber\nDifficulty: ${difficulty.name}"

    private fun targetBidFor(difficulty: Difficulty, modifier: Int): Int {
        val base = when (difficulty) {
            Difficulty.BEGINNER -> 2
            Difficulty.EASY -> 3
            Difficulty.MEDIUM -> 4
            Difficulty.HARD -> 5
            Difficulty.EXPERT, Difficulty.MASTER -> 6
            Difficulty.ENDLESS -> 4
        }
        return (base + modifier).coerceIn(SpadesLevel.MIN_BID, SpadesLevel.MAX_BID)
    }
}
