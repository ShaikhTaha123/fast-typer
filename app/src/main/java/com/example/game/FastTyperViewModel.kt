package com.example.game

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.WordPack
import com.example.cloud.WordPackKind
import com.example.game.words.WordBank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class Screen {
    MENU,
    GAME,
    RESULTS,
    WORD_PACKS,
    LEADERBOARD,
    STATISTICS,
    DAILY_CHALLENGE,
    DEVELOPER,
    CUSTOMIZE
}

enum class GamePhase {
    COUNTDOWN,
    PLAYING,
    PAUSED,
    OVER
}

data class GameState(
    val mode: Mode = Mode.NORMAL,
    val phase: GamePhase = GamePhase.COUNTDOWN,
    val count: Int = 3,
    val timeLeftMs: Long = 30_000L,
    val startTimeMs: Long = 30_000L,
    val elapsedMs: Long = 0L,
    val word: String = "",
    val nextWord: String = "",
    val typed: Int = 0,
    val streak: Int = 0,
    val streakTarget: Int = GameConfigDefaults.STREAK_TARGET,
    val completed: Int = 0,
    val correct: Int = 0,
    val total: Int = 0,
    val wrongAnimCounter: Int = 0,
    val wordDoneAnimCounter: Int = 0,
    val countdownAnimCounter: Int = 0,
    val bonusAnimCounter: Int = 0,
    val lastBonusSeconds: Int = 0,
    val lastBonusPoints: Int = 0,
    val activePackName: String? = null,
    val isCodePack: Boolean = false,
    val packTotalItems: Int = 0,
    val isDailyChallenge: Boolean = false,
    val dailyDateKey: String? = null,
    val dailyThemeTitle: String? = null,
    val dailyStreakTriggers: Int = 0,
    val dailyStreakPoints: Int = 0
)

data class GameResult(
    val letters: Int,
    val accuracy: Int,
    val seconds: Int,
    val wpm: Int,
    val grade: GradeLetter,
    val mode: Mode,
    val isNewBest: Boolean,
    val unlockedVeryFastNow: Boolean,
    val isCustomConfig: Boolean,
    val isCustomPackRun: Boolean,
    val packCompleted: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyDateKey: String? = null,
    val dailyThemeTitle: String? = null,
    val dailyStreakTriggers: Int = 0,
    val dailyStreakPoints: Int = 0,
    val runId: String = java.util.UUID.randomUUID().toString()
)

data class FastTyperUiState(
    val screen: Screen = Screen.MENU,
    val language: AppLanguage = AppLanguage.EN,
    val soundEnabled: Boolean = true,
    val clickSoundProfile: ClickSoundProfile = ClickSoundProfile.CRISP_ACK,
    val bestNormal: BestScore? = null,
    val bestVeryFast: BestScore? = null,
    val badgeUnlocked: Boolean = false,
    val config: GameConfig = GameConfigDefaults.DEFAULT_CONFIG,
    val activeCustomPack: WordPack? = null,
    val game: GameState = GameState(),
    val result: GameResult? = null,
    val showLanguageModal: Boolean = false,
    val showSettingsModal: Boolean = false,
    val showUnlockOverlay: Boolean = false,
    val showLockedModeModal: Boolean = false,
    val lockedShakeCounter: Int = 0,
    val customization: AppCustomization = AppCustomization.DEFAULT
)

class FastTyperViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {
    private val storage = GameStorage(application)
    val sound = SoundEngine(application)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<FastTyperUiState> = _uiState.asStateFlow()

    private val usedWords = mutableSetOf<String>()
    private val remainingCustomItems = ArrayDeque<String>()
    private var activeRunConfig: GameConfig = GameConfigDefaults.DEFAULT_CONFIG
    private var activeRunPack: WordPack? = null
    private var activeDailyPreset: DailyChallengePreset? = null
    private var timerJob: Job? = null

    private var phaseBeforePause: GamePhase = GamePhase.PLAYING
    private var countdownRemainingMs: Long = 0L
    private var lastLoopTickMs: Long = 0L
    private var streakMissedInRoundNotified: Boolean = false

    init {
        sound.warmUp()
        storage.recordAppUsageNow()
    }

    fun markAppActive() {
        storage.recordAppUsageNow()
    }

    fun checkAndConsumeSignInWelcome(uid: String): Boolean {
        val lastUid = storage.getLastWelcomedUid()
        if (lastUid == uid) return false
        storage.setLastWelcomedUid(uid)
        return true
    }

    fun clearSignInWelcome() {
        storage.setLastWelcomedUid(null)
    }

    fun onDailyProgressObserved(streakCount: Long, lastCompletedDate: String) {
        storage.setDailyStreakSnapshot(streakCount, lastCompletedDate)
        val todayKey = DailyChallengeProvider.todayDateKey()
        val yesterdayKey = DailyChallengeProvider.yesterdayDateKey(todayKey)
        val lastNotified = storage.getLastStreakNotifiedDate()
        if (NotificationEvaluator.hasMissedDailyStreak(
                lastDailyStreakDate = lastCompletedDate,
                lastDailyStreakCount = streakCount,
                todayKey = todayKey,
                yesterdayKey = yesterdayKey,
                lastStreakNotifiedDate = lastNotified
            )
        ) {
            storage.setLastStreakNotifiedDate(todayKey)
            val app = getApplication<Application>()
            val strings = I18n.stringsFor(_uiState.value.language)
            viewModelScope.launch(Dispatchers.IO) {
                NotificationHelper.showMissedStreakNotification(
                    context = app,
                    missedStreakCount = streakCount,
                    isDailyStreak = true,
                    strings = strings
                )
            }
        }
    }

    private fun loadInitialState(): FastTyperUiState {
        val clickProfile = storage.getClickSoundProfile()
        sound.soundEnabled = true
        sound.clickSoundProfile = clickProfile
        return FastTyperUiState(
            language = storage.getLanguage(),
            soundEnabled = true,
            clickSoundProfile = clickProfile,
            bestNormal = storage.getBestScore(Mode.NORMAL),
            bestVeryFast = storage.getBestScore(Mode.VERY_FAST),
            badgeUnlocked = storage.getBadgeUnlocked(),
            config = storage.getConfig(),
            customization = storage.getCustomization()
        )
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        sound.soundEnabled = next
        storage.setSoundEnabled(next)
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) sound.buttonTap() else sound.stopActiveTone()
    }

    fun onButtonTap() {
        sound.buttonTap()
    }

    fun onLockedModeTapped() {
        sound.error()
        _uiState.update {
            it.copy(
                lockedShakeCounter = it.lockedShakeCounter + 1,
                showLockedModeModal = true
            )
        }
    }

    fun dismissLockedModeModal() {
        sound.buttonTap()
        _uiState.update { it.copy(showLockedModeModal = false) }
    }

    fun openLanguageModal() {
        sound.buttonTap()
        _uiState.update { it.copy(showLanguageModal = true) }
    }

    fun closeLanguageModal() {
        sound.buttonTap()
        _uiState.update { it.copy(showLanguageModal = false) }
    }

    fun selectLanguage(language: AppLanguage) {
        sound.buttonTap()
        storage.setLanguage(language)
        _uiState.update { it.copy(language = language, showLanguageModal = false) }
    }

    fun openSettingsModal() {
        sound.buttonTap()
        _uiState.update { it.copy(showSettingsModal = true) }
    }

    fun closeSettingsModal() {
        sound.buttonTap()
        _uiState.update { it.copy(showSettingsModal = false) }
    }

    fun previewClickSound(profile: ClickSoundProfile) {
        sound.previewClick(profile)
    }

    fun saveConfig(newConfig: GameConfig, newProfile: ClickSoundProfile = _uiState.value.clickSoundProfile) {
        sound.buttonTap()
        storage.setConfig(newConfig)
        storage.setClickSoundProfile(newProfile)
        sound.clickSoundProfile = newProfile
        _uiState.update {
            it.copy(
                config = newConfig,
                clickSoundProfile = newProfile,
                showSettingsModal = false
            )
        }
    }

    fun resetConfigToDefault() {
        sound.buttonTap()
        val def = GameConfigDefaults.DEFAULT_CONFIG
        val defProfile = ClickSoundProfile.CRISP_ACK
        storage.setConfig(def)
        storage.setClickSoundProfile(defProfile)
        sound.clickSoundProfile = defProfile
        _uiState.update {
            it.copy(
                config = def,
                clickSoundProfile = defProfile,
                showSettingsModal = false
            )
        }
    }

    fun dismissUnlockOverlay() {
        sound.buttonTap()
        _uiState.update { it.copy(showUnlockOverlay = false) }
    }

    fun openWordPacks() {
        sound.buttonTap()
        _uiState.update { it.copy(screen = Screen.WORD_PACKS) }
    }

    fun openLeaderboard() {
        sound.buttonTap()
        _uiState.update { it.copy(screen = Screen.LEADERBOARD) }
    }

    fun openStatistics() {
        sound.buttonTap()
        _uiState.update { it.copy(screen = Screen.STATISTICS) }
    }

    fun openDailyChallenge() {
        sound.buttonTap()
        _uiState.update { it.copy(screen = Screen.DAILY_CHALLENGE) }
    }

    fun openDeveloperProfile() {
        sound.buttonTap()
        _uiState.update { it.copy(screen = Screen.DEVELOPER) }
    }

    fun openCustomizeStudio() {
        sound.buttonTap()
        _uiState.update { it.copy(screen = Screen.CUSTOMIZE) }
    }

    fun updateCustomization(next: AppCustomization): AppCustomization {
        val clean = next.copy(clientUpdatedAtMs = System.currentTimeMillis()).sanitized()
        storage.setCustomization(clean)
        _uiState.update { it.copy(customization = clean) }
        return clean
    }

    fun resetCustomization(): AppCustomization {
        sound.buttonTap()
        val clean = AppCustomization.DEFAULT.copy(clientUpdatedAtMs = System.currentTimeMillis())
        storage.setCustomization(clean)
        _uiState.update { it.copy(customization = clean) }
        return clean
    }

    fun applyCloudCustomization(remote: AppCustomization) {
        val cleanRemote = remote.sanitized()
        val current = _uiState.value.customization
        if (current.sameVisualsAs(cleanRemote)) {
            if (cleanRemote.clientUpdatedAtMs > current.clientUpdatedAtMs) {
                storage.setCustomization(cleanRemote)
                _uiState.update { it.copy(customization = cleanRemote) }
            }
            return
        }
        val shouldAdopt = current.clientUpdatedAtMs == 0L ||
            cleanRemote.clientUpdatedAtMs >= current.clientUpdatedAtMs
        if (shouldAdopt) {
            storage.setCustomization(cleanRemote)
            _uiState.update { it.copy(customization = cleanRemote) }
        }
    }

    fun setActiveCustomPack(pack: WordPack?) {
        _uiState.update { it.copy(activeCustomPack = pack) }
    }

    fun syncActivePackIfUpdated(packs: List<WordPack>) {
        val current = _uiState.value.activeCustomPack ?: return
        val updated = packs.firstOrNull { it.id == current.id }
        if (updated != current) {
            _uiState.update { it.copy(activeCustomPack = updated) }
        }
    }

    fun startGame(mode: Mode) {
        if (mode == Mode.DAILY_CHALLENGE) {
            startDailyChallenge()
            return
        }
        if (mode == Mode.VERY_FAST && !_uiState.value.badgeUnlocked) {
            onLockedModeTapped()
            return
        }
        sound.buttonTap()
        timerJob?.cancel()

        val cfg = _uiState.value.config
        activeRunConfig = cfg
        activeDailyPreset = null
        val customPack = _uiState.value.activeCustomPack?.takeIf { it.items.isNotEmpty() }
        activeRunPack = customPack
        val timing = cfg.timingFor(mode)
        val startMs = timing.startTime * 1000L
        val lang = _uiState.value.language

        usedWords.clear()
        remainingCustomItems.clear()
        val packItemsCount: Int
        val firstWord: String
        val secondWord: String
        if (customPack != null) {
            val shuffled = customPack.items.shuffled()
            packItemsCount = shuffled.size
            remainingCustomItems.addAll(shuffled)
            firstWord = remainingCustomItems.removeFirst()
            secondWord = remainingCustomItems.removeFirstOrNull() ?: ""
        } else {
            packItemsCount = 0
            firstWord = WordBank.pickWord(lang, mode, 0, usedWords)
            secondWord = WordBank.pickWord(lang, mode, 1, usedWords)
        }

        phaseBeforePause = GamePhase.COUNTDOWN
        countdownRemainingMs = 800L
        streakMissedInRoundNotified = false

        _uiState.update { state ->
            state.copy(
                screen = Screen.GAME,
                result = null,
                showUnlockOverlay = false,
                showLockedModeModal = false,
                game = GameState(
                    mode = mode,
                    phase = GamePhase.COUNTDOWN,
                    count = 3,
                    timeLeftMs = startMs,
                    startTimeMs = startMs,
                    elapsedMs = 0L,
                    word = firstWord,
                    nextWord = secondWord,
                    typed = 0,
                    streak = 0,
                    streakTarget = GameConfigDefaults.STREAK_TARGET,
                    completed = 0,
                    correct = 0,
                    total = 0,
                    countdownAnimCounter = 1,
                    activePackName = customPack?.name,
                    isCodePack = customPack?.resolvedKind() == WordPackKind.CODE,
                    packTotalItems = packItemsCount,
                    isDailyChallenge = false
                )
            )
        }
        sound.countdown(3)
        launchLoop()
    }

    fun startDailyChallenge(dateKey: String = DailyChallengeProvider.todayDateKey()) {
        sound.buttonTap()
        timerJob?.cancel()

        val preset = DailyChallengeProvider.presetForDate(dateKey, _uiState.value.language)
        activeRunConfig = GameConfigDefaults.DEFAULT_CONFIG
        activeRunPack = null
        activeDailyPreset = preset

        usedWords.clear()
        remainingCustomItems.clear()
        remainingCustomItems.addAll(preset.items)
        val firstWord = remainingCustomItems.removeFirstOrNull() ?: ""
        val secondWord = remainingCustomItems.removeFirstOrNull() ?: ""
        val startMs = preset.startSeconds * 1000L

        phaseBeforePause = GamePhase.COUNTDOWN
        countdownRemainingMs = 800L
        streakMissedInRoundNotified = false

        _uiState.update { state ->
            state.copy(
                screen = Screen.GAME,
                result = null,
                showUnlockOverlay = false,
                game = GameState(
                    mode = Mode.DAILY_CHALLENGE,
                    phase = GamePhase.COUNTDOWN,
                    count = 3,
                    timeLeftMs = startMs,
                    startTimeMs = startMs,
                    elapsedMs = 0L,
                    word = firstWord,
                    nextWord = secondWord,
                    typed = 0,
                    streak = 0,
                    streakTarget = preset.streakTarget,
                    completed = 0,
                    correct = 0,
                    total = 0,
                    countdownAnimCounter = 1,
                    activePackName = preset.title,
                    isCodePack = preset.hasSpaces,
                    packTotalItems = preset.items.size,
                    isDailyChallenge = true,
                    dailyDateKey = preset.dateKey,
                    dailyThemeTitle = preset.title,
                    dailyStreakTriggers = 0,
                    dailyStreakPoints = 0
                )
            )
        }
        sound.countdown(3)
        launchLoop()
    }

    fun pauseGame(playButtonSound: Boolean = true) {
        val current = _uiState.value
        if (current.screen != Screen.GAME) return
        if (current.game.phase == GamePhase.PAUSED || current.game.phase == GamePhase.OVER) return
        if (playButtonSound) sound.buttonTap()
        timerJob?.cancel()
        phaseBeforePause = current.game.phase
        _uiState.update { it.copy(game = it.game.copy(phase = GamePhase.PAUSED)) }
    }

    fun resumeGame() {
        val current = _uiState.value
        if (current.screen != Screen.GAME || current.game.phase != GamePhase.PAUSED) return
        sound.buttonTap()
        _uiState.update { it.copy(game = it.game.copy(phase = phaseBeforePause)) }
        launchLoop()
    }

    fun goToMenu() {
        sound.buttonTap()
        timerJob?.cancel()
        _uiState.update { it.copy(screen = Screen.MENU, showUnlockOverlay = false) }
    }

    fun restartGame() {
        val mode = _uiState.value.result?.mode ?: _uiState.value.game.mode
        startGame(mode)
    }

    fun onAppBackgrounded() {
        val current = _uiState.value
        if (current.screen == Screen.GAME &&
            (current.game.phase == GamePhase.COUNTDOWN || current.game.phase == GamePhase.PLAYING)
        ) {
            pauseGame(playButtonSound = false)
        }
    }

    fun typeChars(rawInput: String) {
        val current = _uiState.value
        if (current.screen != Screen.GAME || current.game.phase != GamePhase.PLAYING) return
        if (rawInput.isEmpty()) return

        var g = current.game
        val lang = current.language
        val timing = activeRunConfig.timingFor(g.mode)
        var triggerBonusSound = false

        for (ch in rawInput) {
            if (ch == '\n' || ch == '\r' || ch == '\t') continue
            if (ch == ' ' && !g.isCodePack) continue
            if (g.word.isEmpty() || g.typed >= g.word.length) continue

            val expected = g.word[g.typed]
            if (WordBank.matchesChar(expected, ch)) {
                if (g.typed + 1 < g.word.length) {
                    g = g.copy(
                        typed = g.typed + 1,
                        correct = g.correct + 1,
                        total = g.total + 1
                    )
                    sound.click()
                } else {
                    val newCompleted = g.completed + 1
                    var newStreak = g.streak + 1
                    var newTimeLeft = g.timeLeftMs
                    var bonusCounter = g.bonusAnimCounter
                    var bonusSec = g.lastBonusSeconds
                    var bonusPts = g.lastBonusPoints
                    var dailyTriggers = g.dailyStreakTriggers
                    var dailyPts = g.dailyStreakPoints

                    sound.wordDone()

                    if (newStreak >= g.streakTarget) {
                        newStreak = 0
                        if (g.isDailyChallenge) {
                            dailyTriggers += 1
                            bonusPts = DailyChallengeProvider.streakPointsForTrigger(dailyTriggers)
                            dailyPts += bonusPts
                            bonusSec = DailyChallengeProvider.STREAK_BONUS_SECONDS
                        } else {
                            bonusSec = timing.streakBonus
                            bonusPts = 0
                        }
                        newTimeLeft += bonusSec * 1000L
                        bonusCounter += 1
                        triggerBonusSound = true
                    }

                    val isFinitePreset = activeRunPack != null || activeDailyPreset != null
                    if (isFinitePreset) {
                        if (g.nextWord.isEmpty()) {
                            timerJob?.cancel()
                            val extraElapsed = if (lastLoopTickMs > 0L) {
                                (SystemClock.elapsedRealtime() - lastLoopTickMs).coerceIn(0L, 100L)
                            } else {
                                0L
                            }
                            val finishedGame = g.copy(
                                word = "",
                                nextWord = "",
                                typed = 0,
                                correct = g.correct + 1,
                                total = g.total + 1,
                                completed = newCompleted,
                                streak = newStreak,
                                timeLeftMs = newTimeLeft,
                                elapsedMs = g.elapsedMs + extraElapsed,
                                phase = GamePhase.OVER,
                                wordDoneAnimCounter = g.wordDoneAnimCounter + 1,
                                bonusAnimCounter = bonusCounter,
                                lastBonusSeconds = bonusSec,
                                lastBonusPoints = bonusPts,
                                dailyStreakTriggers = dailyTriggers,
                                dailyStreakPoints = dailyPts
                            )
                            finishGame(finishedGame, packCompleted = true)
                            return
                        }
                        val upcoming = remainingCustomItems.removeFirstOrNull() ?: ""
                        g = g.copy(
                            word = g.nextWord,
                            nextWord = upcoming,
                            typed = 0,
                            correct = g.correct + 1,
                            total = g.total + 1,
                            completed = newCompleted,
                            streak = newStreak,
                            timeLeftMs = newTimeLeft,
                            wordDoneAnimCounter = g.wordDoneAnimCounter + 1,
                            bonusAnimCounter = bonusCounter,
                            lastBonusSeconds = bonusSec,
                            lastBonusPoints = bonusPts,
                            dailyStreakTriggers = dailyTriggers,
                            dailyStreakPoints = dailyPts
                        )
                    } else {
                        val upcoming = WordBank.pickWord(lang, g.mode, newCompleted + 1, usedWords)
                        g = g.copy(
                            word = g.nextWord,
                            nextWord = upcoming,
                            typed = 0,
                            correct = g.correct + 1,
                            total = g.total + 1,
                            completed = newCompleted,
                            streak = newStreak,
                            timeLeftMs = newTimeLeft,
                            wordDoneAnimCounter = g.wordDoneAnimCounter + 1,
                            bonusAnimCounter = bonusCounter,
                            lastBonusSeconds = bonusSec,
                            lastBonusPoints = bonusPts,
                            dailyStreakTriggers = dailyTriggers,
                            dailyStreakPoints = dailyPts
                        )
                    }
                }
            } else {
                val brokenStreak = g.streak
                if (brokenStreak >= 1 && !streakMissedInRoundNotified) {
                    streakMissedInRoundNotified = true
                    val app = getApplication<Application>()
                    val strings = I18n.stringsFor(lang)
                    viewModelScope.launch(Dispatchers.IO) {
                        NotificationHelper.showMissedStreakNotification(
                            context = app,
                            missedStreakCount = brokenStreak.toLong(),
                            isDailyStreak = false,
                            strings = strings
                        )
                    }
                }
                g = g.copy(
                    total = g.total + 1,
                    streak = 0,
                    wrongAnimCounter = g.wrongAnimCounter + 1
                )
                sound.error()
                sound.vibrate()
            }
        }

        _uiState.update { it.copy(game = g) }
        if (triggerBonusSound) {
            viewModelScope.launch {
                delay(140L)
                sound.bonus()
            }
        }
    }

    private fun launchLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var lastTick = SystemClock.elapsedRealtime()
            lastLoopTickMs = lastTick
            while (isActive) {
                delay(50L)
                val now = SystemClock.elapsedRealtime()
                val dt = (now - lastTick).coerceAtLeast(0L)
                lastTick = now
                lastLoopTickMs = now

                val state = _uiState.value
                if (state.screen != Screen.GAME) break
                val g = state.game
                if (g.phase == GamePhase.PAUSED || g.phase == GamePhase.OVER) break

                if (g.phase == GamePhase.COUNTDOWN) {
                    countdownRemainingMs -= dt
                    if (countdownRemainingMs <= 0L) {
                        when (g.count) {
                            3 -> {
                                countdownRemainingMs = 800L
                                _uiState.update {
                                    it.copy(
                                        game = it.game.copy(
                                            count = 2,
                                            countdownAnimCounter = it.game.countdownAnimCounter + 1
                                        )
                                    )
                                }
                                sound.countdown(2)
                            }
                            2 -> {
                                countdownRemainingMs = 800L
                                _uiState.update {
                                    it.copy(
                                        game = it.game.copy(
                                            count = 1,
                                            countdownAnimCounter = it.game.countdownAnimCounter + 1
                                        )
                                    )
                                }
                                sound.countdown(1)
                            }
                            1 -> {
                                countdownRemainingMs = 500L
                                _uiState.update {
                                    it.copy(
                                        game = it.game.copy(
                                            count = 0,
                                            countdownAnimCounter = it.game.countdownAnimCounter + 1
                                        )
                                    )
                                }
                                sound.countdown(0)
                            }
                            else -> {
                                _uiState.update {
                                    it.copy(game = it.game.copy(phase = GamePhase.PLAYING))
                                }
                            }
                        }
                    }
                } else if (g.phase == GamePhase.PLAYING) {
                    val prevSec = ceil(g.timeLeftMs / 1000.0).toInt()
                    val newTimeLeft = (g.timeLeftMs - dt).coerceAtLeast(0L)
                    val newElapsed = g.elapsedMs + dt
                    val newSec = ceil(newTimeLeft / 1000.0).toInt()

                    if (newSec < prevSec && newSec in 1..5) {
                        sound.tick()
                    }

                    if (newTimeLeft <= 0L) {
                        finishGame(g.copy(timeLeftMs = 0L, elapsedMs = newElapsed, phase = GamePhase.OVER))
                        break
                    } else {
                        _uiState.update {
                            it.copy(
                                game = it.game.copy(
                                    timeLeftMs = newTimeLeft,
                                    elapsedMs = newElapsed
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun finishGame(finalGame: GameState, packCompleted: Boolean = false) {
        storage.recordGamePlayedToday()
        if (packCompleted) {
            viewModelScope.launch {
                delay(140L)
                sound.bonus()
            }
        } else {
            sound.gameOver()
        }
        val letters = finalGame.correct
        val accuracy = if (finalGame.total == 0) 0 else ((finalGame.correct.toDouble() / finalGame.total) * 100.0).roundToInt()
        val rawSeconds = (finalGame.elapsedMs / 1000.0).roundToInt()
        val seconds = if (packCompleted && letters > 0) rawSeconds.coerceAtLeast(1) else rawSeconds
        val wpmVal = GameConfigDefaults.wpm(letters, seconds)
        val cutoffs = activeRunConfig.cutoffsFor(finalGame.mode)
        val grade = GameConfigDefaults.gradeFor(letters, accuracy, cutoffs)
        val isCustomConfig = !finalGame.isDailyChallenge && !GameConfigDefaults.isDefaultConfig(activeRunConfig)
        val isCustomPackRun = !finalGame.isDailyChallenge && finalGame.activePackName != null

        val currentState = _uiState.value
        var isNewBest = false
        var updatedBestNormal = currentState.bestNormal
        var updatedBestVeryFast = currentState.bestVeryFast
        var unlockedNow = false

        if (!isCustomPackRun && !finalGame.isDailyChallenge) {
            val previousBest = when (finalGame.mode) {
                Mode.NORMAL -> currentState.bestNormal
                Mode.VERY_FAST -> currentState.bestVeryFast
                Mode.DAILY_CHALLENGE -> null
            }
            isNewBest = previousBest == null || letters > previousBest.letters
            if (isNewBest) {
                val saved = BestScore(
                    letters = letters,
                    grade = grade,
                    accuracy = accuracy,
                    wpm = wpmVal,
                    custom = isCustomConfig
                )
                storage.setBestScore(finalGame.mode, saved)
                if (finalGame.mode == Mode.NORMAL) updatedBestNormal = saved else updatedBestVeryFast = saved
            }

            unlockedNow = finalGame.mode == Mode.NORMAL &&
                !currentState.badgeUnlocked &&
                (grade == GradeLetter.A || grade == GradeLetter.S)
            if (unlockedNow) {
                storage.setBadgeUnlocked(true)
                sound.unlock()
            }
        }

        val result = GameResult(
            letters = letters,
            accuracy = accuracy,
            seconds = seconds,
            wpm = wpmVal,
            grade = grade,
            mode = finalGame.mode,
            isNewBest = isNewBest,
            unlockedVeryFastNow = unlockedNow,
            isCustomConfig = isCustomConfig,
            isCustomPackRun = isCustomPackRun,
            packCompleted = packCompleted,
            isDailyChallenge = finalGame.isDailyChallenge,
            dailyDateKey = finalGame.dailyDateKey,
            dailyThemeTitle = finalGame.dailyThemeTitle,
            dailyStreakTriggers = finalGame.dailyStreakTriggers,
            dailyStreakPoints = finalGame.dailyStreakPoints
        )

        _uiState.update { state ->
            state.copy(
                screen = Screen.RESULTS,
                game = finalGame,
                result = result,
                bestNormal = updatedBestNormal,
                bestVeryFast = updatedBestVeryFast,
                badgeUnlocked = state.badgeUnlocked || unlockedNow,
                showUnlockOverlay = unlockedNow
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        sound.release()
    }
}
