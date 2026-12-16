package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cloud.CloudRepository
import com.example.cloud.CloudViewModel
import com.example.cloud.UiState
import com.example.cloud.attemptAutoSignIn
import com.example.cloud.authStateFlow
import com.example.cloud.signOutUser
import com.example.game.DailyChallengeProvider
import com.example.game.FastTyperViewModel
import com.example.game.GamePhase
import com.example.game.GameResult
import com.example.game.I18n
import com.example.game.Mode
import com.example.game.NotificationHelper
import com.example.game.Screen
import com.example.ui.components.ElegantSignInBanner
import com.example.ui.components.GameBackground
import com.example.ui.modals.LanguageModal
import com.example.ui.modals.LockedModeInfoModal
import com.example.ui.modals.PauseOverlay
import com.example.ui.modals.ResultSharePreviewModal
import com.example.ui.modals.SettingsModal
import com.example.ui.modals.UnlockOverlay
import com.example.ui.screens.CloudAuthGateScreen
import com.example.ui.screens.DailyChallengeScreen
import com.example.ui.screens.DeveloperProfileScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.WordPacksScreen
import com.example.ui.theme.FastTyperTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            FastTyperTheme {
                FastTyperApp()
            }
        }
    }
}

@Composable
fun FastTyperApp(
    viewModel: FastTyperViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = I18n.stringsFor(state.language)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var welcomeBannerInfo by remember { mutableStateOf<Pair<String, String?>?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        NotificationHelper.createNotificationChannels(context)
        NotificationHelper.scheduleDailyInactivityAndStreakCheck(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val cm = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = cm,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    LaunchedEffect(welcomeBannerInfo) {
        if (welcomeBannerInfo != null) {
            kotlinx.coroutines.delay(4500L)
            welcomeBannerInfo = null
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.markAppActive()
            } else if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.onAppBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val user = currentUser
    if (user == null) {
        FastTyperShell(
            viewModel = viewModel,
            state = state,
            strings = strings,
            cloudViewModel = null,
            welcomeBannerInfo = welcomeBannerInfo,
            onDismissWelcomeBanner = { welcomeBannerInfo = null },
            onSignOut = {}
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Player"

        LaunchedEffect(uid) {
            if (viewModel.checkAndConsumeSignInWelcome(uid)) {
                welcomeBannerInfo = displayName to user.email
                NotificationHelper.showSignInWelcomeNotification(
                    context = context,
                    displayName = displayName,
                    email = user.email,
                    strings = strings
                )
            }
        }

        key(uid) {
            val cloudVm: CloudViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        CloudViewModel(
                            repository = CloudRepository(db),
                            currentUserId = uid,
                            defaultDisplayName = displayName
                        )
                    }
                }
            )
            FastTyperShell(
                viewModel = viewModel,
                state = state,
                strings = strings,
                cloudViewModel = cloudVm,
                welcomeBannerInfo = welcomeBannerInfo,
                onDismissWelcomeBanner = { welcomeBannerInfo = null },
                onSignOut = {
                    val cm = CredentialManager.create(context)
                    viewModel.clearSignInWelcome()
                    welcomeBannerInfo = null
                    viewModel.setActiveCustomPack(null)
                    viewModel.goToMenu()
                    signOutUser(cm, scope)
                }
            )
        }
    }
}

@Composable
private fun FastTyperShell(
    viewModel: FastTyperViewModel,
    state: com.example.game.FastTyperUiState,
    strings: com.example.game.UiStrings,
    cloudViewModel: CloudViewModel?,
    welcomeBannerInfo: Pair<String, String?>?,
    onDismissWelcomeBanner: () -> Unit,
    onSignOut: () -> Unit
) {
    var submittedResultKey by remember { mutableStateOf<GameResult?>(null) }
    var recordedRunId by remember { mutableStateOf<String?>(null) }
    var sharePreviewResult by remember { mutableStateOf<GameResult?>(null) }

    if (cloudViewModel != null) {
        val packsState by cloudViewModel.wordPacksState.collectAsStateWithLifecycle()
        LaunchedEffect(packsState) {
            val success = packsState as? UiState.Success
            if (success != null) {
                viewModel.syncActivePackIfUpdated(success.data)
            }
        }

        val observedDailyProgress by cloudViewModel.dailyProgressState.collectAsStateWithLifecycle()
        LaunchedEffect(observedDailyProgress) {
            val progress = (observedDailyProgress as? UiState.Success)?.data
            if (progress != null) {
                viewModel.onDailyProgressObserved(
                    streakCount = progress.currentStreak,
                    lastCompletedDate = progress.lastCompletedDate
                )
            }
        }

        val currentRes = state.result
        LaunchedEffect(state.screen, currentRes?.runId, cloudViewModel) {
            if (state.screen == Screen.RESULTS && currentRes != null && recordedRunId != currentRes.runId) {
                recordedRunId = currentRes.runId
                if (currentRes.isDailyChallenge) {
                    cloudViewModel.recordDailyChallengeResult(
                        dateKey = currentRes.dailyDateKey ?: DailyChallengeProvider.todayDateKey(),
                        themeTitle = currentRes.dailyThemeTitle ?: strings.dailyChallengeTitle,
                        wpm = currentRes.wpm,
                        accuracy = currentRes.accuracy,
                        letters = currentRes.letters,
                        seconds = currentRes.seconds,
                        grade = currentRes.grade,
                        language = state.language,
                        streakCountHit = currentRes.dailyStreakTriggers,
                        inRunStreakPoints = currentRes.dailyStreakPoints,
                        completedAllWords = currentRes.packCompleted
                    )
                } else {
                    cloudViewModel.recordCompletedGame(
                        mode = currentRes.mode,
                        wpm = currentRes.wpm,
                        accuracy = currentRes.accuracy,
                        letters = currentRes.letters,
                        seconds = currentRes.seconds,
                        grade = currentRes.grade,
                        language = state.language,
                        custom = currentRes.isCustomConfig,
                        customPack = currentRes.isCustomPackRun
                    )
                }
            }
        }
    }

    GameBackground(
        applySafeDrawing = state.screen != Screen.GAME
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (state.screen) {
                Screen.MENU -> {
                    MainMenuScreen(
                        strings = strings,
                        language = state.language,
                        badgeUnlocked = state.badgeUnlocked,
                        bestNormal = state.bestNormal,
                        bestVeryFast = state.bestVeryFast,
                        activePackName = state.activeCustomPack?.name,
                        lockedShakeCounter = state.lockedShakeCounter,
                        onOpenDeveloperProfile = viewModel::openDeveloperProfile,
                        onStartMode = viewModel::startGame,
                        onLockedTap = viewModel::onLockedModeTapped,
                        onOpenLanguage = viewModel::openLanguageModal,
                        onOpenSettings = viewModel::openSettingsModal,
                        onOpenWordPacks = viewModel::openWordPacks,
                        onOpenLeaderboard = viewModel::openLeaderboard,
                        onOpenStatistics = viewModel::openStatistics,
                        onOpenDailyChallenge = {
                            cloudViewModel?.refreshTodayDateKey()
                            viewModel.openDailyChallenge()
                        },
                        onClearActivePack = {
                            viewModel.onButtonTap()
                            viewModel.setActiveCustomPack(null)
                        }
                    )
                }
                Screen.GAME -> {
                    GameScreen(
                        game = state.game,
                        strings = strings,
                        onTypeChars = viewModel::typeChars,
                        onPause = { viewModel.pauseGame(playButtonSound = true) }
                    )
                }
                Screen.RESULTS -> {
                    val res = state.result
                    if (res != null) {
                        val isSaving = if (cloudViewModel != null) {
                            val saving by cloudViewModel.isSaving.collectAsStateWithLifecycle()
                            saving
                        } else false
                        val statusMsg = if (cloudViewModel != null) {
                            val msg by cloudViewModel.statusMessage.collectAsStateWithLifecycle()
                            msg
                        } else null
                        val dailyOutcome = if (cloudViewModel != null && res.isDailyChallenge) {
                            val outcome by cloudViewModel.lastDailyRewardOutcome.collectAsStateWithLifecycle()
                            outcome
                        } else null

                        ResultsScreen(
                            result = res,
                            strings = strings,
                            isSignedIn = cloudViewModel != null,
                            isSubmittingScore = isSaving,
                            scoreSubmitted = submittedResultKey == res,
                            submissionMessage = statusMsg,
                            dailyRewardOutcome = dailyOutcome,
                            onButtonTap = viewModel::onButtonTap,
                            onSubmitScore = {
                                cloudViewModel?.submitScore(
                                    displayName = cloudViewModel.defaultDisplayName,
                                    mode = res.mode,
                                    letters = res.letters,
                                    wpm = res.wpm,
                                    accuracy = res.accuracy,
                                    grade = res.grade,
                                    language = state.language,
                                    custom = res.isCustomConfig
                                ) { outcome ->
                                    if (outcome != null) {
                                        submittedResultKey = res
                                    }
                                }
                            },
                            onSignedInFromResults = {
                                cloudViewModel?.clearStatusMessage()
                            },
                            onShareImage = {
                                sharePreviewResult = res
                            },
                            onRestart = {
                                sharePreviewResult = null
                                cloudViewModel?.clearStatusMessage()
                                cloudViewModel?.clearLastDailyRewardOutcome()
                                submittedResultKey = null
                                viewModel.restartGame()
                            },
                            onMenu = {
                                sharePreviewResult = null
                                cloudViewModel?.clearStatusMessage()
                                cloudViewModel?.clearLastDailyRewardOutcome()
                                submittedResultKey = null
                                viewModel.goToMenu()
                            }
                        )
                    }
                }
                Screen.WORD_PACKS -> {
                    if (cloudViewModel == null) {
                        CloudAuthGateScreen(
                            strings = strings,
                            onButtonTap = viewModel::onButtonTap,
                            onBack = viewModel::goToMenu,
                            onAuthSuccess = {}
                        )
                    } else {
                        val packsState by cloudViewModel.wordPacksState.collectAsStateWithLifecycle()
                        val isSaving by cloudViewModel.isSaving.collectAsStateWithLifecycle()
                        val statusMsg by cloudViewModel.statusMessage.collectAsStateWithLifecycle()

                        WordPacksScreen(
                            strings = strings,
                            packsState = packsState,
                            activeCustomPack = state.activeCustomPack,
                            isSaving = isSaving,
                            statusMessage = statusMsg,
                            onClearStatus = cloudViewModel::clearStatusMessage,
                            onButtonTap = viewModel::onButtonTap,
                            onSelectBuiltIn = {
                                viewModel.setActiveCustomPack(null)
                                viewModel.goToMenu()
                            },
                            onSelectPack = { pack ->
                                viewModel.setActiveCustomPack(pack)
                                viewModel.goToMenu()
                            },
                            onSavePack = cloudViewModel::saveWordPack,
                            onDeletePack = { id ->
                                if (state.activeCustomPack?.id == id) {
                                    viewModel.setActiveCustomPack(null)
                                }
                                cloudViewModel.deleteWordPack(id)
                            },
                            onBack = viewModel::goToMenu
                        )
                    }
                }
                Screen.LEADERBOARD -> {
                    if (cloudViewModel == null) {
                        CloudAuthGateScreen(
                            strings = strings,
                            onButtonTap = viewModel::onButtonTap,
                            onBack = viewModel::goToMenu,
                            onAuthSuccess = {}
                        )
                    } else {
                        val mode by cloudViewModel.selectedLeaderboardMode.collectAsStateWithLifecycle()
                        val leaderboardState by cloudViewModel.leaderboardState.collectAsStateWithLifecycle()

                        LeaderboardScreen(
                            strings = strings,
                            currentUserId = cloudViewModel.currentUserId,
                            selectedMode = mode,
                            leaderboardState = leaderboardState,
                            onButtonTap = viewModel::onButtonTap,
                            onSelectMode = cloudViewModel::setLeaderboardMode,
                            onSignOut = onSignOut,
                            onBack = viewModel::goToMenu
                        )
                    }
                }
                Screen.STATISTICS -> {
                    if (cloudViewModel == null) {
                        CloudAuthGateScreen(
                            strings = strings,
                            onButtonTap = viewModel::onButtonTap,
                            onBack = viewModel::goToMenu,
                            onAuthSuccess = {}
                        )
                    } else {
                        val summaryState by cloudViewModel.statsSummaryState.collectAsStateWithLifecycle()
                        val sessionsState by cloudViewModel.gameSessionsState.collectAsStateWithLifecycle()

                        StatisticsScreen(
                            strings = strings,
                            summaryState = summaryState,
                            sessionsState = sessionsState,
                            onButtonTap = viewModel::onButtonTap,
                            onSignOut = onSignOut,
                            onBack = viewModel::goToMenu
                        )
                    }
                }
                Screen.DAILY_CHALLENGE -> {
                    if (cloudViewModel == null) {
                        CloudAuthGateScreen(
                            strings = strings,
                            onButtonTap = viewModel::onButtonTap,
                            onBack = viewModel::goToMenu,
                            onAuthSuccess = {}
                        )
                    } else {
                        LaunchedEffect(Unit) {
                            cloudViewModel.refreshTodayDateKey()
                        }
                        val todayKey = DailyChallengeProvider.todayDateKey()
                        val preset = remember(todayKey, state.language) {
                            DailyChallengeProvider.presetForDate(todayKey, state.language)
                        }
                        val progressState by cloudViewModel.dailyProgressState.collectAsStateWithLifecycle()
                        val todayRunState by cloudViewModel.todayDailyRunState.collectAsStateWithLifecycle()

                        DailyChallengeScreen(
                            strings = strings,
                            preset = preset,
                            progressState = progressState,
                            todayRunState = todayRunState,
                            onButtonTap = viewModel::onButtonTap,
                            onStartDaily = {
                                cloudViewModel.clearLastDailyRewardOutcome()
                                viewModel.startDailyChallenge(todayKey)
                            },
                            onSignOut = onSignOut,
                            onBack = viewModel::goToMenu
                        )
                    }
                }
                Screen.DEVELOPER -> {
                    DeveloperProfileScreen(
                        strings = strings,
                        onButtonTap = viewModel::onButtonTap,
                        onBack = viewModel::goToMenu
                    )
                }
            }

            if (state.screen == Screen.GAME && state.game.phase == GamePhase.PAUSED) {
                PauseOverlay(
                    strings = strings,
                    onResume = viewModel::resumeGame,
                    onMenu = viewModel::goToMenu
                )
            }

            if (state.showLanguageModal) {
                LanguageModal(
                    currentLanguage = state.language,
                    strings = strings,
                    onSelect = viewModel::selectLanguage,
                    onClose = viewModel::closeLanguageModal
                )
            }

            if (state.showSettingsModal) {
                SettingsModal(
                    config = state.config,
                    clickSoundProfile = state.clickSoundProfile,
                    strings = strings,
                    onButtonTap = viewModel::onButtonTap,
                    onPreviewClickSound = viewModel::previewClickSound,
                    onSave = viewModel::saveConfig,
                    onResetDefault = viewModel::resetConfigToDefault,
                    onClose = viewModel::closeSettingsModal
                )
            }

            if (state.showUnlockOverlay) {
                UnlockOverlay(
                    strings = strings,
                    onDismiss = viewModel::dismissUnlockOverlay
                )
            }

            if (state.showLockedModeModal) {
                LockedModeInfoModal(
                    config = state.config,
                    bestNormal = state.bestNormal,
                    strings = strings,
                    onButtonTap = viewModel::onButtonTap,
                    onPlayNormal = {
                        viewModel.dismissLockedModeModal()
                        viewModel.startGame(Mode.NORMAL)
                    },
                    onDismiss = viewModel::dismissLockedModeModal
                )
            }

            val previewRes = sharePreviewResult
            if (state.screen == Screen.RESULTS && previewRes != null) {
                ResultSharePreviewModal(
                    result = previewRes,
                    language = state.language,
                    strings = strings,
                    onButtonTap = viewModel::onButtonTap,
                    onClose = { sharePreviewResult = null }
                )
            }

            ElegantSignInBanner(
                visible = welcomeBannerInfo != null,
                displayName = welcomeBannerInfo?.first.orEmpty(),
                email = welcomeBannerInfo?.second,
                title = strings.welcomeBackTitle,
                subtitle = strings.cloudSyncReadyBadge,
                closeDesc = strings.closeDesc,
                onDismiss = onDismissWelcomeBanner,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .then(if (state.screen == Screen.GAME) Modifier.statusBarsPadding() else Modifier)
            )
        }
    }
}
