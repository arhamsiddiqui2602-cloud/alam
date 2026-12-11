package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GameMode
import com.example.data.JewelRepository
import com.example.data.attemptAutoSignIn
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.BrightGold
import com.example.ui.theme.JewelQuestTheme
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

sealed interface AppRoute {
    data object Home : AppRoute
    data object Levels : AppRoute
    data class Game(val mode: GameMode, val levelNumber: Int) : AppRoute
    data object Stats : AppRoute
    data object Guide : AppRoute
    data object Settings : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JewelQuestTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var checkedAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (!checkedAutoSignIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    checkedAutoSignIn = true
                },
                onUnauthenticated = {
                    checkedAutoSignIn = true
                },
                scope = scope
            )
        }
    }

    val user = currentUser
    if (!checkedAutoSignIn) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BrightGold)
        }
    } else if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedJewelApp(user = user, currentUserId = uid)
        }
    }
}

@Composable
private fun AuthenticatedJewelApp(
    user: FirebaseUser,
    currentUserId: String
) {
    val appViewModel: AppViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                AppViewModel(JewelRepository(db), currentUserId)
            }
        }
    )

    val gameViewModel: GameViewModel = viewModel(
        key = "game_$currentUserId",
        factory = viewModelFactory {
            initializer { GameViewModel() }
        }
    )

    LaunchedEffect(currentUserId) {
        appViewModel.ensureProfile(
            displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Jewel Explorer",
            photoUrl = user.photoUrl?.toString()
        )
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
                displayNameFallback = user.displayName ?: "Jewel Explorer",
                onPlayGame = { mode, lvl -> startAndOpenGame(mode, lvl) },
                onOpenLevels = { navigateTo(AppRoute.Levels) },
                onOpenStats = { navigateTo(AppRoute.Stats) },
                onOpenGuide = { navigateTo(AppRoute.Guide) },
                onOpenSettings = { navigateTo(AppRoute.Settings) }
            )
        }
        AppRoute.Levels -> {
            LevelsScreen(
                highestUnlockedLevel = (profile?.highestUnlockedLevel?.toInt() ?: 1).coerceIn(1, 15),
                levelProgress = levelProgress,
                onSelectLevel = { lvl -> startAndOpenGame(GameMode.CLASSIC, lvl) },
                onBack = ::popBack
            )
        }
        is AppRoute.Game -> {
            GameScreen(
                state = gameState,
                soundEnabled = soundEnabled,
                onToggleSound = {
                    appViewModel.updatePreferences(!soundEnabled, hapticsEnabled)
                },
                onCellTapped = gameViewModel::onCellTapped,
                onSwipe = gameViewModel::onSwipe,
                onHintClicked = gameViewModel::onHintClicked,
                onShuffleClicked = gameViewModel::onShuffleClicked,
                onTogglePause = gameViewModel::togglePause,
                onRestart = {
                    gameViewModel.startGame(gameState.mode, gameState.level.number)
                },
                onNextLevel = {
                    val next = (gameState.level.number + 1).coerceAtMost(15)
                    gameViewModel.startGame(GameMode.CLASSIC, next)
                },
                onFinishZen = gameViewModel::finishZenSession,
                onOpenGuide = {
                    gameViewModel.setPaused(false)
                    navigateTo(AppRoute.Guide)
                },
                onExitToHome = {
                    backStack.clear()
                    backStack.add(AppRoute.Home)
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
                displayName = profile?.displayName ?: user.displayName ?: "Jewel Explorer",
                email = user.email,
                soundEnabled = soundEnabled,
                hapticsEnabled = hapticsEnabled,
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
