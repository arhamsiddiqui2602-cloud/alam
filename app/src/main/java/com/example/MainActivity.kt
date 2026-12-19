package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.RewardedAdManager
import com.example.data.GameMode
import com.example.data.JewelDatabase
import com.example.data.JewelLevels
import com.example.data.JewelRepository
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.JewelQuestTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.UiState

sealed interface AppRoute {
    data object Home : AppRoute
    data object Levels : AppRoute
    data class Game(val mode: GameMode, val levelNumber: Int) : AppRoute
    data object Stats : AppRoute
    data object Guide : AppRoute
    data object Settings : AppRoute
}

class MainActivity : ComponentActivity() {
    private lateinit var rewardedAdManager: RewardedAdManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        rewardedAdManager = RewardedAdManager(this)
        rewardedAdManager.initializeAndPreload(this)
        enableEdgeToEdge()
        setContent {
            JewelQuestTheme {
                JewelApp(
                    activity = this,
                    rewardedAdManager = rewardedAdManager
                )
            }
        }
    }
}

@Composable
private fun JewelApp(
    activity: ComponentActivity,
    rewardedAdManager: RewardedAdManager
) {
    val appViewModel: AppViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = JewelDatabase.getInstance(app).jewelDao()
                AppViewModel(JewelRepository(dao))
            }
        }
    )

    val gameViewModel: GameViewModel = viewModel(
        factory = viewModelFactory {
            initializer { GameViewModel() }
        }
    )

    LaunchedEffect(Unit) {
        appViewModel.ensureProfile()
    }

    val profileState by appViewModel.userProfileState.collectAsStateWithLifecycle()
    val levelsState by appViewModel.levelProgressState.collectAsStateWithLifecycle()
    val runsState by appViewModel.gameRunsState.collectAsStateWithLifecycle()
    val gameState by gameViewModel.state.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val levelProgress = (levelsState as? UiState.Success)?.data ?: emptyList()
    val gameRuns = (runsState as? UiState.Success)?.data ?: emptyList()

    val soundEnabled = profile?.soundEnabled ?: true
    val hapticsEnabled = profile?.hapticsEnabled ?: true
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(soundEnabled) {
        gameViewModel.soundEffects.enabled = soundEnabled
    }

    DisposableEffect(hapticsEnabled, appViewModel) {
        gameViewModel.configureCallbacks(
            onHaptic = {
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            },
            onRunCompleted = { finished ->
                appViewModel.recordRun(
                    mode = finished.mode,
                    levelNumber = finished.level.number,
                    score = finished.score,
                    starsEarned = finished.starsEarned,
                    gemsCleared = finished.gemsCleared,
                    maxCombo = finished.maxCombo,
                    specialGemsCreated = finished.specialGemsCreated,
                    levelCompleted = finished.isLevelComplete,
                    coinsEarned = finished.coinsEarned
                )
            }
        )
        onDispose {}
    }

    val backStack = remember { mutableStateListOf<AppRoute>(AppRoute.Home) }
    val currentRoute = backStack.lastOrNull() ?: AppRoute.Home
    val isAdSdkReady by rewardedAdManager.isSdkInitialized.collectAsStateWithLifecycle()

    fun navigateTo(route: AppRoute) {
        backStack.add(route)
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun startAndOpenGame(mode: GameMode, levelNumber: Int) {
        gameViewModel.startGame(mode, levelNumber)
        navigateTo(AppRoute.Game(mode, levelNumber))
    }

    when (currentRoute) {
        AppRoute.Home -> {
            HomeScreen(
                profile = profile,
                levelProgress = levelProgress,
                displayNameFallback = "Jewel Explorer",
                isAdSdkReady = isAdSdkReady,
                onPlayGame = { mode, lvl -> startAndOpenGame(mode, lvl) },
                onOpenLevels = { navigateTo(AppRoute.Levels) },
                onOpenStats = { navigateTo(AppRoute.Stats) },
                onOpenGuide = { navigateTo(AppRoute.Guide) },
                onOpenSettings = { navigateTo(AppRoute.Settings) }
            )
        }
        AppRoute.Levels -> {
            LevelsScreen(
                highestUnlockedLevel = (profile?.highestUnlockedLevel ?: 1).coerceIn(1, JewelLevels.TOTAL_LEVELS),
                levelProgress = levelProgress,
                isAdSdkReady = isAdSdkReady,
                onSelectLevel = { lvl -> startAndOpenGame(GameMode.CLASSIC, lvl) },
                onBack = ::popBack
            )
        }
        is AppRoute.Game -> {
            val isAdLoading by rewardedAdManager.isWaitingToShow.collectAsStateWithLifecycle()

            DisposableEffect(Unit) {
                onDispose {
                    rewardedAdManager.cancelPendingRequest()
                }
            }

            fun runWithRewardedAd(action: () -> Unit) {
                val current = gameViewModel.state.value
                if (current.isAnimating || current.isPaused || current.isAdPaused || current.isLevelComplete || current.isGameOver) return
                rewardedAdManager.showRewardedAd(
                    activity = activity,
                    onPauseForAd = { gameViewModel.setAdPaused(true) },
                    onResumeAfterAd = { gameViewModel.setAdPaused(false) },
                    onRewardEarned = action,
                    onAdUnavailable = { msg -> gameViewModel.showTransientBanner(msg) }
                )
            }

            GameScreen(
                state = gameState,
                soundEnabled = soundEnabled,
                isAdLoading = isAdLoading,
                isAdSdkReady = isAdSdkReady,
                onToggleSound = {
                    appViewModel.updatePreferences(!soundEnabled, hapticsEnabled)
                },
                onCellTapped = gameViewModel::onCellTapped,
                onSwipe = gameViewModel::onSwipe,
                onHintClicked = { runWithRewardedAd(gameViewModel::onHintClicked) },
                onShuffleClicked = { runWithRewardedAd(gameViewModel::onShuffleClicked) },
                onTogglePause = gameViewModel::togglePause,
                onRestart = {
                    if (gameState.isLevelComplete || gameState.isGameOver) {
                        rewardedAdManager.showInterstitialIfReady(activity) {
                            gameViewModel.startGame(gameState.mode, gameState.level.number)
                        }
                    } else {
                        gameViewModel.startGame(gameState.mode, gameState.level.number)
                    }
                },
                onNextLevel = {
                    val next = (gameState.level.number + 1).coerceAtMost(JewelLevels.TOTAL_LEVELS)
                    rewardedAdManager.showInterstitialIfReady(activity) {
                        gameViewModel.startGame(GameMode.CLASSIC, next)
                    }
                },
                onFinishZen = gameViewModel::finishZenSession,
                onOpenGuide = {
                    gameViewModel.setPaused(false)
                    navigateTo(AppRoute.Guide)
                },
                onExitToHome = {
                    rewardedAdManager.showInterstitialIfReady(activity) {
                        backStack.clear()
                        backStack.add(AppRoute.Home)
                    }
                }
            )
        }
        AppRoute.Stats -> {
            StatsScreen(
                profile = profile,
                gameRuns = gameRuns,
                onBack = ::popBack
            )
        }
        AppRoute.Guide -> {
            GuideScreen(onBack = ::popBack)
        }
        AppRoute.Settings -> {
            SettingsScreen(
                displayName = profile?.displayName ?: "Jewel Explorer",
                soundEnabled = soundEnabled,
                hapticsEnabled = hapticsEnabled,
                onSaveDisplayName = appViewModel::updatePlayerName,
                onToggleSound = { nextSound ->
                    appViewModel.updatePreferences(nextSound, hapticsEnabled)
                },
                onToggleHaptics = { nextHaptics ->
                    appViewModel.updatePreferences(soundEnabled, nextHaptics)
                },
                onBack = ::popBack
            )
        }
    }
}
