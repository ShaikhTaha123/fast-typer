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
import androidx.compose.runtime.withFrameNanos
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
import com.example.game.AppPage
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
import com.example.ui.screens.CustomizeStudioScreen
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            FastTyperApp()
        }
    }
}

@Composable
fun FastTyperApp(
    viewModel: FastTyperViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(state.language) { I18n.stringsFor(state.language) }
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val scope = rememberCoroutineScope()

    val auth = remember { Firebase.auth }
    val authFlow = remember(auth) { auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var welcomeBannerInfo by remember { mutableStateOf<Pair<String, String?>?>(null) }

    val triggerAutoSignIn = remember(context, credentialManager, scope, auth) {
        {
            if (auth.currentUser == null) {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {},
                    onUnauthenticated = {},
                    scope = scope
                )
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        triggerAutoSignIn()
    }

    LaunchedEffect(Unit) {
        // Wait for the initial window frame sync to settle before invoking Binder IPCs
        // or opening system permission/credential windows.
        withFrameNanos { }
        withFrameNanos { }
        withContext(Dispatchers.IO) {
            NotificationHelper.createNotificationChannels(appContext)
            NotificationHelper.scheduleDailyInactivityAndStreakCheck(appContext)
        }
        delay(350L)
        val needsNotificationPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (needsNotificationPrompt) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            triggerAutoSignIn()
        }
    }

    LaunchedEffect(welcomeBannerInfo) {
        if (welcomeBannerInfo != null) {
            delay(4500L)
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

    val activePage = remember(state.screen) { AppPage.fromScreen(state.screen) }
    FastTyperTheme(
        customization = state.customization,
        activePage = activePage
    ) {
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
                    val email = user.email
                    welcomeBannerInfo = displayName to email
                    withContext(Dispatchers.IO) {
                        NotificationHelper.showSignInWelcomeNotification(
                            context = appContext,
                            displayName = displayName,
                            email = email,
                            strings = strings
                        )
                    }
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
                        viewModel.clearSignInWelcome()
                        welcomeBannerInfo = null
                        viewModel.setActiveCustomPack(null)
                        viewModel.goToMenu()
                        signOutUser(credentialManager, scope)
                    }
                )
            }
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
        val shellLifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(shellLifecycleOwner, cloudViewModel) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    cloudViewModel.refreshTodayDateKeyAndPurge()
                }
            }
            shellLifecycleOwner.lifecycle.addObserver(observer)
            onDispose { shellLifecycleOwner.lifecycle.removeObserver(observer) }
        }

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

        val userThemeState by cloudViewModel.userThemeState.collectAsStateWithLifecycle()
        var hasSyncedInitialTheme by remember(cloudViewModel.currentUserId) { mutableStateOf(false) }
        LaunchedEffect(userThemeState, cloudViewModel.currentUserId) {
            val success = userThemeState as? UiState.Success ?: return@LaunchedEffect
            val remote = success.data
            if (remote != null) {
                viewModel.applyCloudCustomization(remote.toAppCustomization())
                hasSyncedInitialTheme = true
            } else if (!hasSyncedInitialTheme) {
                hasSyncedInitialTheme = true
                if (!state.customization.isDefault()) {
                    cloudViewModel.saveUserTheme(state.customization, immediate = true)
                }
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
                        onOpenCustomizeStudio = viewModel::openCustomizeStudio,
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
                        LaunchedEffect(Unit) {
                            cloudViewModel.refreshTodayDateKeyAndPurge()
                        }
                        val summaryState by cloudViewModel.statsSummaryState.collectAsStateWithLifecycle()
                        val sessionsState by cloudViewModel.gameSessionsState.collectAsStateWithLifecycle()
                        val dailyStatsState by cloudViewModel.dailyStatsState.collectAsStateWithLifecycle()
                        val activeDateKey by cloudViewModel.activeDateKey.collectAsStateWithLifecycle()

                        StatisticsScreen(
                            strings = strings,
                            summaryState = summaryState,
                            sessionsState = sessionsState,
                            dailyStatsState = dailyStatsState,
                            activeDateKey = activeDateKey,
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
                            cloudViewModel.refreshTodayDateKeyAndPurge()
                        }
                        val todayKey by cloudViewModel.activeDateKey.collectAsStateWithLifecycle()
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
                Screen.CUSTOMIZE -> {
                    CustomizeStudioScreen(
                        customization = state.customization,
                        strings = strings,
                        onButtonTap = viewModel::onButtonTap,
                        onUpdateCustomization = { next, immediate ->
                            val saved = viewModel.updateCustomization(next)
                            cloudViewModel?.saveUserTheme(saved, immediate = immediate)
                        },
                        onResetCustomization = {
                            val reset = viewModel.resetCustomization()
                            cloudViewModel?.saveUserTheme(reset, immediate = true)
                        },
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
                FastTyperTheme(
                    customization = state.customization,
                    activePage = AppPage.SETTINGS
                ) {
                    LanguageModal(
                        currentLanguage = state.language,
                        strings = strings,
                        onSelect = viewModel::selectLanguage,
                        onClose = viewModel::closeLanguageModal
                    )
                }
            }

            if (state.showSettingsModal) {
                FastTyperTheme(
                    customization = state.customization,
                    activePage = AppPage.SETTINGS
                ) {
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
