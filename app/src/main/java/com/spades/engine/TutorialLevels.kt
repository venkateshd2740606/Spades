package com.spades.engine

import com.spades.domain.model.Difficulty
import com.spades.domain.model.PlayingCard
import com.spades.domain.model.Rank
import com.spades.domain.model.SpadesLevel
import com.spades.domain.model.SpadesPlayer
import com.spades.domain.model.Suit

object TutorialLevels {

    val all: List<SpadesLevel> = listOf(
        level1Basics(),
        level2FollowSuit(),
        level3Trump(),
        level4MeetBid(),
        level5Challenge()
    )

    fun getTutorialLevel(index: Int): SpadesLevel? = all.getOrNull(index)

    private fun card(suit: Suit, rank: Rank, suffix: String = "t"): PlayingCard =
        PlayingCard(
            id = "${suit.name.lowercase()}_${rank.name.lowercase()}_$suffix",
            suit = suit,
            rank = rank
        )

    private fun level1Basics(): SpadesLevel = SpadesLevel(
        seed = 1,
        levelNumber = 1,
        difficulty = Difficulty.BEGINNER,
        isTutorial = true,
        targetBid = 1,
        presetOpponentBid = 2,
        startingPlayer = SpadesPlayer.PLAYER,
        presetPlayerHand = listOf(
            card(Suit.HEARTS, Rank.ACE, "p1"),
            card(Suit.HEARTS, Rank.KING, "p2"),
            card(Suit.CLUBS, Rank.TWO, "p3")
        ) + filler(Suit.DIAMONDS, 10, "pf"),
        presetOpponentHand = filler(Suit.CLUBS, 13, "o")
    )

    private fun level2FollowSuit(): SpadesLevel = SpadesLevel(
        seed = 2,
        levelNumber = 2,
        difficulty = Difficulty.BEGINNER,
        isTutorial = true,
        targetBid = 2,
        presetOpponentBid = 3,
        startingPlayer = SpadesPlayer.PLAYER,
        presetPlayerHand = listOf(
            card(Suit.DIAMONDS, Rank.ACE, "p1"),
            card(Suit.DIAMONDS, Rank.TEN, "p2"),
            card(Suit.SPADES, Rank.FIVE, "p3"),
            card(Suit.CLUBS, Rank.NINE, "p4")
        ) + filler(Suit.HEARTS, 9, "pf"),
        presetOpponentHand = filler(Suit.SPADES, 13, "o")
    )

    private fun level3Trump(): SpadesLevel = SpadesLevel(
        seed = 3,
        levelNumber = 3,
        difficulty = Difficulty.EASY,
        isTutorial = true,
        targetBid = 3,
        presetOpponentBid = 4,
        startingPlayer = SpadesPlayer.OPPONENT,
        presetPlayerHand = listOf(
            card(Suit.SPADES, Rank.ACE, "p1"),
            card(Suit.SPADES, Rank.KING, "p2"),
            card(Suit.SPADES, Rank.QUEEN, "p3"),
            card(Suit.HEARTS, Rank.TWO, "p4")
        ) + filler(Suit.DIAMONDS, 9, "pf"),
        presetOpponentHand = filler(Suit.CLUBS, 13, "o")
    )

    private fun level4MeetBid(): SpadesLevel = SpadesLevel(
        seed = 4,
        levelNumber = 4,
        difficulty = Difficulty.EASY,
        isTutorial = true,
        targetBid = 4,
        presetOpponentBid = 5,
        startingPlayer = SpadesPlayer.PLAYER,
        presetPlayerHand = listOf(
            card(Suit.SPADES, Rank.ACE, "p1"),
            card(Suit.SPADES, Rank.TEN, "p2"),
            card(Suit.HEARTS, Rank.ACE, "p3"),
            card(Suit.HEARTS, Rank.KING, "p4"),
            card(Suit.DIAMONDS, Rank.ACE, "p5")
        ) + filler(Suit.CLUBS, 8, "pf"),
        presetOpponentHand = filler(Suit.HEARTS, 13, "o")
    )

    private fun level5Challenge(): SpadesLevel = SpadesLevel(
        seed = 5,
        levelNumber = 5,
        difficulty = Difficulty.MEDIUM,
        isTutorial = true,
        targetBid = 5,
        presetOpponentBid = 6,
        startingPlayer = SpadesPlayer.PLAYER,
        presetPlayerHand = listOf(
            card(Suit.SPADES, Rank.ACE, "p1"),
            card(Suit.SPADES, Rank.KING, "p2"),
            card(Suit.SPADES, Rank.JACK, "p3"),
            card(Suit.HEARTS, Rank.ACE, "p4"),
            card(Suit.DIAMONDS, Rank.KING, "p5"),
            card(Suit.CLUBS, Rank.ACE, "p6")
        ) + filler(Suit.HEARTS, 7, "pf"),
        presetOpponentHand = filler(Suit.DIAMONDS, 13, "o")
    )

    private fun filler(suit: Suit, count: Int, prefix: String): List<PlayingCard> {
        val ranks = Rank.entries.take(count)
        return ranks.mapIndexed { index, rank ->
            card(suit, rank, "${prefix}_$index")
        }
    }
}
