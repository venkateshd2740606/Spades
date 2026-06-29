package com.spades.presentation.ui.screens.game

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spades.R
import com.spades.ads.AdManager
import com.spades.domain.model.ChallengeType
import com.spades.domain.model.Difficulty
import com.spades.engine.SpadesEngine
import com.spades.presentation.ui.components.AdBanner
import com.spades.presentation.ui.components.GameStatChip
import com.spades.presentation.ui.components.SpadesBoard
import com.spades.presentation.viewmodel.GameLoadError
import com.spades.presentation.viewmodel.GameViewModel
import com.spades.util.FeedbackHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    gameId: Long?,
    difficulty: Difficulty?,
    tutorialIndex: Int?,
    endlessWave: Int?,
    seed: Long?,
    levelNumber: Int,
    challengeType: ChallengeType?,
    sameDevice: Boolean,
    networkP2P: Boolean = false,
    vsAi: Boolean = false,
    playerOne: String,
    playerTwo: String,
    hapticFeedback: Boolean,
    soundEnabled: Boolean,
    timerVisible: Boolean,
    onNavigateBack: () -> Unit,
    adManager: AdManager,
    adsEnabled: Boolean = true,
    reducedMotion: Boolean = false,
    viewModel: GameViewModel = hiltViewModel()
) {
    val game by viewModel.game.collectAsStateWithLifecycle()
    val showWin by viewModel.showWinDialog.collectAsStateWithLifecycle()
    val winState by viewModel.winDialogState.collectAsStateWithLifecycle()
    val shareText by viewModel.shareText.collectAsStateWithLifecycle()
    val sameDeviceSession by viewModel.sameDeviceSessionState.collectAsStateWithLifecycle()
    val networkSession by viewModel.networkSessionState.collectAsStateWithLifecycle()
    val botSession by viewModel.botSessionState.collectAsStateWithLifecycle()
    val multiplayerSession = when {
        networkP2P -> networkSession
        vsAi -> botSession
        else -> sameDeviceSession
    }
    val isMultiplayer = sameDevice || networkP2P || vsAi
    val hintsRemaining by viewModel.hintsRemaining.collectAsStateWithLifecycle()
    val showNoHintsDialog by viewModel.showNoHintsDialog.collectAsStateWithLifecycle()
    val loadError by viewModel.loadError.collectAsStateWithLifecycle()
    val rewardedAdReady by adManager.rewardedAdReady.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    var paused by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val adNotReadyMessage = stringResource(R.string.ad_loading_try_again)

    fun watchAdForHint() {
        val act = activity ?: return
        viewModel.dismissNoHintsDialog()
        adManager.showRewardedAd(
            activity = act,
            onRewarded = { count -> viewModel.onHintAdRewarded(count) },
            onFailed = {
                adManager.showRewardedInterstitialAd(
                    activity = act,
                    onRewarded = { count -> viewModel.onHintAdRewarded(count) },
                    onFailed = {
                        viewModel.showNoHintsDialog()
                        scope.launch { snackbarHostState.showSnackbar(adNotReadyMessage) }
                    }
                )
            }
        )
    }

    val sessionKey = remember(
        gameId,
        difficulty,
        tutorialIndex,
        endlessWave,
        seed,
        levelNumber,
        challengeType,
        sameDevice,
        networkP2P,
        vsAi,
        playerOne,
        playerTwo
    ) {
        listOf(
            gameId,
            difficulty?.name,
            tutorialIndex,
            endlessWave,
            seed,
            levelNumber,
            challengeType?.name,
            sameDevice,
            networkP2P,
            vsAi,
            playerOne,
            playerTwo
        ).joinToString("|")
    }

    LaunchedEffect(sessionKey) {
        viewModel.initializeSession(sessionKey) {
            when {
                gameId != null -> viewModel.loadGame(gameId)
                networkP2P -> viewModel.startNetworkP2P(difficulty ?: Difficulty.MEDIUM)
                vsAi -> viewModel.startVsAi(difficulty ?: Difficulty.MEDIUM)
                sameDevice -> viewModel.startSameDevice(playerOne, playerTwo, difficulty ?: Difficulty.MEDIUM)
                challengeType != null -> viewModel.startChallenge(challengeType)
                seed != null -> viewModel.startFromSeed(seed, levelNumber, difficulty ?: Difficulty.MEDIUM)
                tutorialIndex != null -> viewModel.startTutorial(tutorialIndex)
                endlessWave != null -> viewModel.startEndless(endlessWave)
                difficulty != null && !sameDevice && !networkP2P && !vsAi -> viewModel.startNewGame(difficulty)
            }
        }
    }

    var solvedFeedbackPlayed by remember { mutableStateOf(false) }
    LaunchedEffect(game?.id) {
        solvedFeedbackPlayed = false
    }

    LaunchedEffect(game?.completedAt) {
        if (game?.isCompleted == true && !solvedFeedbackPlayed) {
            solvedFeedbackPlayed = true
            FeedbackHelper.onPuzzleSolved(context, hapticFeedback, soundEnabled)
        }
    }

    LaunchedEffect(game?.id, paused, isMultiplayer) {
        while (true) {
            delay(1000)
            if (paused || isMultiplayer) continue
            viewModel.tickElapsed()
        }
    }

    loadError?.let { error ->
        val message = when (error) {
            GameLoadError.GAME_NOT_FOUND -> stringResource(R.string.load_error_game_not_found)
            GameLoadError.CHALLENGE_ALREADY_COMPLETED -> stringResource(R.string.load_error_challenge_completed)
            GameLoadError.TUTORIAL_NOT_FOUND -> stringResource(R.string.load_error_tutorial_not_found)
        }
        AlertDialog(
            onDismissRequest = {
                viewModel.clearLoadError()
                onNavigateBack()
            },
            title = { Text(stringResource(R.string.load_error_title)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearLoadError()
                    onNavigateBack()
                }) { Text(stringResource(R.string.ok)) }
            }
        )
    }

    if (showWin) {
        AlertDialog(
            onDismissRequest = {
                viewModel.dismissWinDialog()
                if (sameDevice) {
                    // Continue same-device match
                } else {
                    viewModel.endSameDeviceSession()
                    onNavigateBack()
                }
            },
            title = { Text(stringResource(R.string.puzzle_solved)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isMultiplayer) {
                            stringResource(
                                R.string.same_device_round_won,
                                winState.sameDeviceLocalScore,
                                winState.sameDeviceRemoteScore
                            )
                        } else {
                            stringResource(R.string.congratulations)
                        }
                    )
                    if (!sameDevice && game != null) {
                        Text(stringResource(R.string.level_seed_display, game!!.level.seed))
                    }
                    if (winState.challengeRewardCoins > 0) {
                        Text(stringResource(R.string.reward_coins, winState.challengeRewardCoins))
                        Text(stringResource(R.string.reward_xp, winState.challengeRewardXp))
                    }
                }
            },
            confirmButton = {
                if (winState.showNextLevel && !isMultiplayer) {
                    TextButton(onClick = viewModel::startNextLevel) {
                        Text(stringResource(R.string.next_level))
                    }
                } else {
                    TextButton(onClick = {
                        viewModel.dismissWinDialog()
                        if (isMultiplayer) {
                            // stay in same-device match
                        } else {
                            activity?.let { adManager.maybeShowInterstitialAd(it) { onNavigateBack() } }
                                ?: onNavigateBack()
                        }
                    }) {
                        Text(if (isMultiplayer) stringResource(R.string.next_round) else stringResource(R.string.ok))
                    }
                }
            },
            dismissButton = when {
                shareText != null && !isMultiplayer -> {
                    {
                        TextButton(onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                            )
                        }) { Text(stringResource(R.string.share_level)) }
                    }
                }
                winState.showNextLevel && !isMultiplayer -> {
                    {
                        TextButton(onClick = {
                            viewModel.dismissWinDialog()
                            activity?.let { adManager.maybeShowInterstitialAd(it) { onNavigateBack() } }
                                ?: onNavigateBack()
                        }) { Text(stringResource(R.string.back)) }
                    }
                }
                else -> null
            }
        )
    }

    if (showNoHintsDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissNoHintsDialog,
            icon = {
                Icon(
                    Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text(stringResource(R.string.no_hints_title)) },
            text = {
                Text(
                    stringResource(
                        if (adsEnabled && rewardedAdReady) R.string.no_hints_message
                        else R.string.ad_loading_try_again
                    )
                )
            },
            confirmButton = {
                if (adsEnabled) {
                    Button(
                        onClick = { watchAdForHint() },
                        enabled = rewardedAdReady
                    ) {
                        Text(stringResource(R.string.watch_ad_hints))
                    }
                } else {
                    TextButton(onClick = viewModel::dismissNoHintsDialog) {
                        Text(stringResource(R.string.ok))
                    }
                }
            },
            dismissButton = {
                if (adsEnabled) {
                    TextButton(onClick = viewModel::dismissNoHintsDialog) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        )
    }

    val hintAvailable = game?.let {
        SpadesEngine.getHintMove(it) != null || SpadesEngine.getHintBid(it) != null
    } == true
    val outOfHints = hintsRemaining <= 0

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isMultiplayer) stringResource(R.string.two_player)
                        else stringResource(R.string.color_sort)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.endMultiplayerSession()
                        onNavigateBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (!sameDevice && game != null) {
                        IconButton(onClick = {
                            val text = com.spades.engine.SpadesGenerator.formatShareText(
                                game!!.level.seed,
                                game!!.level.levelNumber,
                                game!!.level.difficulty
                            )
                            context.startActivity(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                            )
                        }) {
                            Icon(Icons.Default.Share, contentDescription = stringResource(R.string.share_level))
                        }
                    }
                    if (!isMultiplayer) {
                        IconButton(onClick = { paused = !paused }) {
                            Icon(Icons.Default.Pause, contentDescription = stringResource(R.string.pause))
                        }
                        IconButton(
                            onClick = { viewModel.requestHint() },
                            enabled = hintAvailable
                        ) {
                            Icon(
                                Icons.Default.Lightbulb,
                                contentDescription = stringResource(R.string.hint),
                                tint = when {
                                    !hintAvailable -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    outOfHints && adsEnabled -> MaterialTheme.colorScheme.primary
                                    else -> LocalContentColor.current
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = { AdBanner(adManager, adsEnabled = adsEnabled) }
    ) { padding ->
        if (loadError != null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        game?.let { g ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (isMultiplayer && multiplayerSession != null) {
                    Text(
                        text = stringResource(
                            R.string.same_device_turn,
                            multiplayerSession!!.activePlayerName,
                            multiplayerSession!!.localScore,
                            multiplayerSession!!.remoteScore
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (!sameDevice && timerVisible) {
                        GameStatChip(stringResource(R.string.time), g.completionTimeFormatted)
                    }
                    GameStatChip(stringResource(R.string.moves), g.moves.toString())
                    if (!isMultiplayer) {
                        GameStatChip(
                            stringResource(R.string.hints),
                            stringResource(R.string.hints_remaining, hintsRemaining)
                        )
                        GameStatChip(stringResource(R.string.level_seed), g.level.seed.toString())
                    }
                }
                if (!sameDevice && outOfHints && hintAvailable && adsEnabled) {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                stringResource(R.string.hints_watch_ad_banner),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Button(
                                onClick = {
                                    if (rewardedAdReady) watchAdForHint()
                                    else viewModel.showNoHintsDialog()
                                }
                            ) {
                                Text(stringResource(R.string.watch_ad_hints))
                            }
                        }
                    }
                }
                if (paused && !isMultiplayer) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.game_paused), style = MaterialTheme.typography.headlineMedium)
                    }
                } else {
                    SpadesBoard(
                        game = g,
                        localPlayer = viewModel.localPlayerForUi(),
                        reducedMotion = reducedMotion,
                        onCardClick = { cardIndex ->
                            viewModel.onCardClick(cardIndex)
                            FeedbackHelper.onPour(context, hapticFeedback, soundEnabled)
                        },
                        onBidClick = { amount ->
                            viewModel.onBid(amount)
                            FeedbackHelper.onPour(context, hapticFeedback, soundEnabled)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } ?: Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}
