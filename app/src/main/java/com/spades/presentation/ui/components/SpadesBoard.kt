package com.spades.presentation.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spades.R
import com.spades.domain.model.PlayingCard
import com.spades.domain.model.RoundPhase
import com.spades.domain.model.SpadesGame
import com.spades.domain.model.SpadesLevel
import com.spades.domain.model.SpadesPlayer
import com.spades.engine.SpadesEngine
import com.spades.engine.SpadesPalette

@Composable
fun SpadesBoard(
    game: SpadesGame,
    localPlayer: SpadesPlayer,
    reducedMotion: Boolean,
    onCardClick: (Int) -> Unit,
    onBidClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val boardDescription = stringResource(R.string.color_sort)
    val isLocalTurn = game.currentPlayer == localPlayer
    val localHand = game.handFor(localPlayer)
    val opponentCount = game.handFor(localPlayer.opponent()).size
    val playable = if (isLocalTurn && game.phase == RoundPhase.PLAYING) {
        SpadesEngine.legalMoves(game, localPlayer)
    } else {
        emptyList()
    }
    val hintMove = if (isLocalTurn) SpadesEngine.getHintMove(game) else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp)
            .semantics { contentDescription = boardDescription },
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.opponent_hand, opponentCount),
                style = MaterialTheme.typography.titleSmall
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(
                        R.string.tricks_score,
                        game.playerTricksWon,
                        game.opponentTricksWon
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
                if (game.playerBid != null || game.opponentBid != null) {
                    Text(
                        text = stringResource(
                            R.string.bids_score,
                            game.playerBid ?: 0,
                            game.opponentBid ?: 0
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        TrickArea(
            trick = game.currentTrick,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        if (game.phase == RoundPhase.BIDDING && isLocalTurn && game.playerBid == null) {
            BidSelector(onBidClick = onBidClick)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            localHand.forEachIndexed { index, card ->
                val isPlayable = playable.any { it.cardIndex == index }
                val isHinted = hintMove?.cardIndex == index
                SpadesCardView(
                    card = card,
                    highlighted = isHinted || (isPlayable && game.phase == RoundPhase.PLAYING),
                    enabled = isLocalTurn && game.phase == RoundPhase.PLAYING && isPlayable,
                    onClick = { onCardClick(index) }
                )
            }
        }
    }
}

@Composable
private fun BidSelector(onBidClick: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.place_bid),
            style = MaterialTheme.typography.titleSmall
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (bid in SpadesLevel.MIN_BID..SpadesLevel.MAX_BID) {
                Button(onClick = { onBidClick(bid) }) {
                    Text(bid.toString())
                }
            }
        }
    }
}

@Composable
private fun TrickArea(
    trick: List<com.spades.domain.model.TrickPlay>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SpadesPalette.trickBackground.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center
    ) {
        if (trick.isEmpty()) {
            Text(
                text = stringResource(R.string.trick_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                trick.forEach { play ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        SpadesCardView(
                            card = play.card,
                            highlighted = false,
                            enabled = false,
                            onClick = {}
                        )
                        Text(
                            text = if (play.player == SpadesPlayer.PLAYER) "You" else "AI",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpadesCardView(
    card: PlayingCard,
    highlighted: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        highlighted -> SpadesPalette.selected
        else -> SpadesPalette.cardBorder
    }
    Box(
        modifier = modifier
            .width(56.dp)
            .height(80.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = if (highlighted) 3.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .background(SpadesPalette.cardFace)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = card.displayLabel(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = SpadesPalette.suitColor(card.suit),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun GameStatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
    )
}
