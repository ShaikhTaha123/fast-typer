package com.example.cloud

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.AppLanguage
import com.example.game.DailyChallengeProvider
import com.example.game.GradeLetter
import com.example.game.Mode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class CloudViewModel(
    private val repository: CloudRepository,
    val currentUserId: String,
    val defaultDisplayName: String
) : ViewModel() {

    val wordPacksState: StateFlow<UiState<List<WordPack>>> = repository.observeWordPacks(currentUserId)
        .map<List<WordPack>, UiState<List<WordPack>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing word packs", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load word packs"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _selectedLeaderboardMode = MutableStateFlow(Mode.NORMAL)
    val selectedLeaderboardMode: StateFlow<Mode> = _selectedLeaderboardMode.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = _selectedLeaderboardMode
        .flatMapLatest { mode ->
            repository.observeLeaderboard(mode)
                .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing leaderboard", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to load leaderboard"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    val statsSummaryState: StateFlow<UiState<UserStatsSummary?>> = repository.observeStatsSummary(currentUserId)
        .map<UserStatsSummary?, UiState<UserStatsSummary?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing stats summary", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load statistics"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val gameSessionsState: StateFlow<UiState<List<GameSession>>> = repository.observeGameSessions(currentUserId)
        .map<List<GameSession>, UiState<List<GameSession>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing game sessions", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load session history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val dailyProgressState: StateFlow<UiState<DailyChallengeProgress?>> = repository.observeDailyProgress(currentUserId)
        .map<DailyChallengeProgress?, UiState<DailyChallengeProgress?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing daily progress", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load daily progress"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _activeDailyDateKey = MutableStateFlow(DailyChallengeProvider.todayDateKey())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val todayDailyRunState: StateFlow<UiState<DailyChallengeRun?>> = _activeDailyDateKey
        .flatMapLatest { dateKey ->
            repository.observeDailyRun(currentUserId, dateKey)
                .map<DailyChallengeRun?, UiState<DailyChallengeRun?>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing daily run", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to load today's run"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _lastDailyRewardOutcome = MutableStateFlow<DailyRewardOutcome?>(null)
    val lastDailyRewardOutcome: StateFlow<DailyRewardOutcome?> = _lastDailyRewardOutcome.asStateFlow()

    fun refreshTodayDateKey() {
        val today = DailyChallengeProvider.todayDateKey()
        if (_activeDailyDateKey.value != today) {
            _activeDailyDateKey.value = today
        }
    }

    fun clearLastDailyRewardOutcome() {
        _lastDailyRewardOutcome.value = null
    }

    fun setLeaderboardMode(mode: Mode) {
        _selectedLeaderboardMode.value = mode
    }

    fun recordCompletedGame(
        mode: Mode,
        wpm: Int,
        accuracy: Int,
        letters: Int,
        seconds: Int,
        grade: GradeLetter,
        language: AppLanguage,
        custom: Boolean,
        customPack: Boolean
    ) {
        viewModelScope.launch {
            repository.recordGameSession(
                userId = currentUserId,
                mode = mode,
                wpm = wpm,
                accuracy = accuracy,
                letters = letters,
                seconds = seconds,
                grade = grade,
                language = language,
                custom = custom,
                customPack = customPack
            )
        }
    }

    fun recordDailyChallengeResult(
        dateKey: String,
        themeTitle: String,
        wpm: Int,
        accuracy: Int,
        letters: Int,
        seconds: Int,
        grade: GradeLetter,
        language: AppLanguage,
        streakCountHit: Int,
        inRunStreakPoints: Int,
        completedAllWords: Boolean
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.recordGameSession(
                userId = currentUserId,
                mode = Mode.DAILY_CHALLENGE,
                wpm = wpm,
                accuracy = accuracy,
                letters = letters,
                seconds = seconds,
                grade = grade,
                language = language,
                custom = false,
                customPack = false
            )
            val result = repository.recordDailyChallengeCompletion(
                userId = currentUserId,
                dateKey = dateKey,
                themeTitle = themeTitle,
                letters = letters,
                wpm = wpm,
                accuracy = accuracy,
                grade = grade,
                streakCountHit = streakCountHit,
                inRunStreakPoints = inRunStreakPoints,
                completedAllWords = completedAllWords
            )
            _isSaving.value = false
            result.fold(
                onSuccess = { outcome ->
                    _lastDailyRewardOutcome.value = outcome
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to save daily streak rewards"
                }
            )
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun saveWordPack(
        editingId: String?,
        name: String,
        kind: WordPackKind,
        rawText: String,
        onDone: (String?) -> Unit
    ) {
        val rawLines = if (kind == WordPackKind.WORDS) {
            rawText.split('\n', ',').map { it.trim() }
        } else {
            rawText.split('\n').map { it.trim() }
        }
        val items = CloudRepository.sanitizeItems(rawLines, kind)
        if (name.trim().isEmpty()) {
            _statusMessage.value = "Enter a pack name"
            return
        }
        if (items.isEmpty()) {
            _statusMessage.value = "Add at least 1 valid word or snippet (max 80 chars)"
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            val result = if (editingId.isNullOrBlank()) {
                repository.createWordPack(currentUserId, name, kind, items)
            } else {
                repository.updateWordPack(currentUserId, editingId, name, kind, items).map { editingId }
            }
            _isSaving.value = false
            result.fold(
                onSuccess = { savedId ->
                    onDone(savedId)
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not save word pack"
                }
            )
        }
    }

    fun deleteWordPack(packId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteWordPack(currentUserId, packId)
            _isSaving.value = false
            result.fold(
                onSuccess = { onDeleted() },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Could not delete word pack"
                }
            )
        }
    }

    fun submitScore(
        displayName: String,
        mode: Mode,
        letters: Int,
        wpm: Int,
        accuracy: Int,
        grade: GradeLetter,
        language: AppLanguage,
        custom: Boolean,
        onComplete: (ScoreSubmissionOutcome?) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.submitLeaderboardScore(
                userId = currentUserId,
                displayName = displayName.ifBlank { defaultDisplayName },
                mode = mode,
                letters = letters,
                wpm = wpm,
                accuracy = accuracy,
                grade = grade,
                language = language,
                custom = custom
            )
            _isSaving.value = false
            result.fold(
                onSuccess = { outcome ->
                    _statusMessage.value = when (outcome) {
                        ScoreSubmissionOutcome.SUBMITTED -> "Score published to global leaderboard!"
                        ScoreSubmissionOutcome.KEPT_HIGHER_BEST -> "Your higher global best score was kept!"
                    }
                    onComplete(outcome)
                },
                onFailure = { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to submit score"
                    onComplete(null)
                }
            )
        }
    }

    private companion object {
        const val TAG = "CloudVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
