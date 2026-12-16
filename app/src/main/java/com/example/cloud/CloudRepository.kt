package com.example.cloud

import android.content.Context
import com.example.R
import com.example.game.AppLanguage
import com.example.game.DailyChallengeProvider
import com.example.game.GradeLetter
import com.example.game.Mode
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

enum class ScoreSubmissionOutcome {
    SUBMITTED,
    KEPT_HIGHER_BEST
}

data class DailyRewardOutcome(
    val currentStreak: Long,
    val bestStreak: Long,
    val totalCompleted: Long,
    val totalRewardPoints: Long,
    val inRunStreakPoints: Long,
    val dailyMultiplierBonus: Long,
    val runTotalReward: Long,
    val unlockedBadges: List<String>,
    val isFirstCompletionToday: Boolean
)

class CloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeWordPacks(userId: String): Flow<List<WordPack>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val path = "users/$uid/word_packs"
        emitAll(
            db.collection("users").document(uid).collection("word_packs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WordPack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createWordPack(
        userId: String,
        name: String,
        kind: WordPackKind,
        items: List<String>
    ): Result<String> {
        var docPath = "users/$userId/word_packs"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val cleanName = name.trim()
            val cleanItems = sanitizeItems(items, kind)
            require(cleanName.length in 1..50) { "Pack name must be 1 to 50 characters." }
            require(cleanItems.size in 1..200) { "Pack must have 1 to 200 items." }

            val docRef = db.collection("users").document(uid).collection("word_packs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "kind" to kind.name,
                "items" to cleanItems,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWordPack(
        userId: String,
        packId: String,
        name: String,
        kind: WordPackKind,
        items: List<String>
    ): Result<Unit> {
        var docPath = "users/$userId/word_packs/$packId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user update." }
            require(packId.isNotBlank()) { "Pack ID must not be blank." }
            val cleanName = name.trim()
            val cleanItems = sanitizeItems(items, kind)
            require(cleanName.length in 1..50) { "Pack name must be 1 to 50 characters." }
            require(cleanItems.size in 1..200) { "Pack must have 1 to 200 items." }

            val docRef = db.collection("users").document(uid).collection("word_packs").document(packId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "kind" to kind.name,
                    "items" to cleanItems,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWordPack(userId: String, packId: String): Result<Unit> {
        var docPath = "users/$userId/word_packs/$packId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(packId.isNotBlank()) { "Pack ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("word_packs").document(packId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(mode: Mode): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection(path)
                .whereEqualTo("mode", mode.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<LeaderboardEntry> { it.letters }
                                .thenByDescending { it.wpm }
                                .thenByDescending { it.accuracy }
                        )
                        .take(50)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitLeaderboardScore(
        userId: String,
        displayName: String,
        mode: Mode,
        letters: Int,
        wpm: Int,
        accuracy: Int,
        grade: GradeLetter,
        language: AppLanguage,
        custom: Boolean
    ): Result<ScoreSubmissionOutcome> {
        val entryId = "${userId}_${mode.name}"
        val docPath = "leaderboard/$entryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user leaderboard write." }

            val cleanName = displayName.trim().ifEmpty { "Player" }.take(40)
            val safeLetters = letters.coerceIn(0, 5000).toLong()
            val safeWpm = wpm.coerceIn(0, 500).toLong()
            val safeAcc = accuracy.coerceIn(0, 100).toLong()

            val docRef = db.collection("leaderboard").document(entryId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val existingLetters = existing.getLong("letters") ?: 0L
                if (existingLetters > safeLetters) {
                    return Result.success(ScoreSubmissionOutcome.KEPT_HIGHER_BEST)
                }
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "letters" to safeLetters,
                        "wpm" to safeWpm,
                        "accuracy" to safeAcc,
                        "grade" to grade.name,
                        "language" to language.code,
                        "custom" to custom,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "mode" to mode.name,
                        "letters" to safeLetters,
                        "wpm" to safeWpm,
                        "accuracy" to safeAcc,
                        "grade" to grade.name,
                        "language" to language.code,
                        "custom" to custom,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ScoreSubmissionOutcome.SUBMITTED)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeStatsSummary(userId: String): Flow<UserStatsSummary?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user stats read." }
        val path = "users/$uid/stats/summary"
        emitAll(
            db.collection("users").document(uid).collection("stats").document("summary")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(UserStatsSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeGameSessions(userId: String, limitCount: Long = 50L): Flow<List<GameSession>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user sessions read." }
        val path = "users/$uid/game_sessions"
        emitAll(
            db.collection("users").document(uid).collection("game_sessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limitCount)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GameSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordGameSession(
        userId: String,
        mode: Mode,
        wpm: Int,
        accuracy: Int,
        letters: Int,
        seconds: Int,
        grade: GradeLetter,
        language: AppLanguage,
        custom: Boolean,
        customPack: Boolean
    ): Result<Unit> {
        val path = "users/$userId/stats/summary"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user stats write." }

            val safeWpm = wpm.coerceIn(0, 500).toLong()
            val safeAcc = accuracy.coerceIn(0, 100).toLong()
            val safeLetters = letters.coerceIn(0, 5000).toLong()
            val safeSeconds = seconds.coerceIn(0, 600).toLong()

            val userDoc = db.collection("users").document(uid)
            val summaryRef = userDoc.collection("stats").document("summary")
            val sessionRef = userDoc.collection("game_sessions").document()

            db.runTransaction { transaction ->
                val summarySnap = transaction.get(summaryRef)

                transaction.set(
                    sessionRef,
                    mapOf(
                        "userId" to uid,
                        "mode" to mode.name,
                        "wpm" to safeWpm,
                        "accuracy" to safeAcc,
                        "letters" to safeLetters,
                        "seconds" to safeSeconds,
                        "grade" to grade.name,
                        "language" to language.code,
                        "custom" to custom,
                        "customPack" to customPack,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val normalInc = if (mode == Mode.NORMAL) 1L else 0L
                val veryFastInc = if (mode == Mode.VERY_FAST) 1L else 0L

                if (summarySnap.exists()) {
                    val prevGames = (summarySnap.getLong("totalGames") ?: 0L).coerceAtLeast(0L)
                    val prevLetters = (summarySnap.getLong("totalLetters") ?: 0L).coerceAtLeast(0L)
                    val prevBestWpm = (summarySnap.getLong("bestWpm") ?: 0L).coerceIn(0L, 500L)
                    val prevBestAcc = (summarySnap.getLong("bestAccuracy") ?: 0L).coerceIn(0L, 100L)
                    val prevBestLetters = (summarySnap.getLong("bestLetters") ?: 0L).coerceIn(0L, 5000L)
                    val prevSumWpm = (summarySnap.getLong("sumWpm") ?: 0L).coerceAtLeast(0L)
                    val prevSumAcc = (summarySnap.getLong("sumAccuracy") ?: 0L).coerceAtLeast(0L)
                    val prevNormal = (summarySnap.getLong("normalGames") ?: 0L).coerceAtLeast(0L)
                    val prevVeryFast = (summarySnap.getLong("veryFastGames") ?: 0L).coerceAtLeast(0L)

                    transaction.update(
                        summaryRef,
                        mapOf(
                            "totalGames" to (prevGames + 1L).coerceAtMost(1_000_000L),
                            "totalLetters" to (prevLetters + safeLetters).coerceAtMost(50_000_000L),
                            "bestWpm" to maxOf(prevBestWpm, safeWpm),
                            "bestAccuracy" to maxOf(prevBestAcc, safeAcc),
                            "bestLetters" to maxOf(prevBestLetters, safeLetters),
                            "sumWpm" to (prevSumWpm + safeWpm).coerceAtMost(500_000_000L),
                            "sumAccuracy" to (prevSumAcc + safeAcc).coerceAtMost(100_000_000L),
                            "normalGames" to (prevNormal + normalInc).coerceAtMost(1_000_000L),
                            "veryFastGames" to (prevVeryFast + veryFastInc).coerceAtMost(1_000_000L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    transaction.set(
                        summaryRef,
                        mapOf(
                            "userId" to uid,
                            "totalGames" to 1L,
                            "totalLetters" to safeLetters,
                            "bestWpm" to safeWpm,
                            "bestAccuracy" to safeAcc,
                            "bestLetters" to safeLetters,
                            "sumWpm" to safeWpm,
                            "sumAccuracy" to safeAcc,
                            "normalGames" to normalInc,
                            "veryFastGames" to veryFastInc,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeDailyProgress(userId: String): Flow<DailyChallengeProgress?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user daily progress read." }
        val path = "users/$uid/daily_challenge/progress"
        emitAll(
            db.collection("users").document(uid).collection("daily_challenge").document("progress")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            DailyChallengeProgress::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDailyRun(userId: String, dateKey: String): Flow<DailyChallengeRun?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user daily run read." }
        require(DATE_KEY_REGEX.matches(dateKey)) { "Invalid dateKey format: $dateKey" }
        val path = "users/$uid/daily_runs/$dateKey"
        emitAll(
            db.collection("users").document(uid).collection("daily_runs").document(dateKey)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            DailyChallengeRun::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordDailyChallengeCompletion(
        userId: String,
        dateKey: String,
        themeTitle: String,
        letters: Int,
        wpm: Int,
        accuracy: Int,
        grade: GradeLetter,
        streakCountHit: Int,
        inRunStreakPoints: Int,
        completedAllWords: Boolean
    ): Result<DailyRewardOutcome> {
        val progressPath = "users/$userId/daily_challenge/progress"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user daily challenge write." }
            require(DATE_KEY_REGEX.matches(dateKey)) { "Invalid dateKey format: $dateKey" }

            val cleanThemeTitle = themeTitle.trim().ifEmpty { "Daily Challenge" }.take(60)
            val safeLetters = letters.coerceIn(0, 5000).toLong()
            val safeWpm = wpm.coerceIn(0, 500).toLong()
            val safeAcc = accuracy.coerceIn(0, 100).toLong()
            val safeStreakHit = streakCountHit.coerceIn(0, 100).toLong()
            val safeInRunPoints = inRunStreakPoints.coerceIn(0, 50_000).toLong()
            val yesterdayKey = DailyChallengeProvider.yesterdayDateKey(dateKey)

            val userDoc = db.collection("users").document(uid)
            val progressRef = userDoc.collection("daily_challenge").document("progress")
            val runRef = userDoc.collection("daily_runs").document(dateKey)

            val outcome = db.runTransaction { transaction ->
                val progressSnap = transaction.get(progressRef)
                val runSnap = transaction.get(runRef)

                val prevLastDate = progressSnap.getString("lastCompletedDate") ?: ""
                val prevCurrentStreak = (progressSnap.getLong("currentStreak") ?: 0L).coerceIn(0L, 36_500L)
                val prevBestStreak = (progressSnap.getLong("bestStreak") ?: 0L).coerceIn(0L, 36_500L)
                val prevTotalCompleted = (progressSnap.getLong("totalCompleted") ?: 0L).coerceIn(0L, 100_000L)
                val prevTotalReward = (progressSnap.getLong("totalRewardPoints") ?: 0L).coerceIn(0L, 100_000_000L)
                @Suppress("UNCHECKED_CAST")
                val prevBadges = (progressSnap.get("unlockedBadges") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?: emptyList()

                val isFirstCompletionToday = !runSnap.exists() && prevLastDate != dateKey
                val newStreak = when {
                    prevLastDate == dateKey -> prevCurrentStreak.coerceAtLeast(1L)
                    yesterdayKey.isNotEmpty() && prevLastDate == yesterdayKey -> (prevCurrentStreak + 1L).coerceAtMost(36_500L)
                    else -> 1L
                }
                val newBestStreak = maxOf(prevBestStreak, newStreak).coerceAtMost(36_500L)
                val newTotalCompleted = if (isFirstCompletionToday) {
                    (prevTotalCompleted + 1L).coerceAtMost(100_000L)
                } else {
                    prevTotalCompleted.coerceAtLeast(1L)
                }

                val multiplierBonus = DailyChallengeProvider.dailyMultiplierBonus(
                    projectedStreak = newStreak,
                    completedAllWords = completedAllWords
                ).coerceIn(0L, 50_000L)
                val runTotalReward = (safeInRunPoints + multiplierBonus).coerceIn(0L, 100_000L)

                val badgeSet = prevBadges.toMutableSet()
                badgeSet.add(DailyChallengeProvider.BADGE_FIRST_SPARK)
                if (newStreak >= 3L) badgeSet.add(DailyChallengeProvider.BADGE_STREAK_3)
                if (newStreak >= 7L) badgeSet.add(DailyChallengeProvider.BADGE_STREAK_7)
                if (newStreak >= 14L) badgeSet.add(DailyChallengeProvider.BADGE_STREAK_14)
                if (newStreak >= 30L) badgeSet.add(DailyChallengeProvider.BADGE_STREAK_30)
                if (completedAllWords) badgeSet.add(DailyChallengeProvider.BADGE_PACK_FINISHER)
                val updatedBadges = badgeSet.toList().distinct().take(20)

                val prevRunTotalReward = (runSnap.getLong("totalRewardPoints") ?: 0L).coerceAtLeast(0L)
                val rewardDelta = if (isFirstCompletionToday) {
                    runTotalReward
                } else {
                    (runTotalReward - prevRunTotalReward).coerceAtLeast(0L)
                }
                val newTotalRewardPoints = (prevTotalReward + rewardDelta).coerceAtMost(100_000_000L)

                if (runSnap.exists()) {
                    val bestRunLetters = maxOf(runSnap.getLong("letters") ?: 0L, safeLetters).coerceIn(0L, 5000L)
                    val bestRunWpm = maxOf(runSnap.getLong("wpm") ?: 0L, safeWpm).coerceIn(0L, 500L)
                    val bestRunAcc = maxOf(runSnap.getLong("accuracy") ?: 0L, safeAcc).coerceIn(0L, 100L)
                    val bestStreakHit = maxOf(runSnap.getLong("streakCountHit") ?: 0L, safeStreakHit).coerceIn(0L, 100L)
                    val bestInRunBonus = maxOf(runSnap.getLong("streakBonusPoints") ?: 0L, safeInRunPoints).coerceIn(0L, 50_000L)
                    val bestMultBonus = maxOf(runSnap.getLong("streakMultiplierBonus") ?: 0L, multiplierBonus).coerceIn(0L, 50_000L)
                    val bestTotalRunReward = maxOf(prevRunTotalReward, runTotalReward).coerceIn(0L, 100_000L)
                    val bestCompletedAll = (runSnap.getBoolean("completedAllWords") == true) || completedAllWords
                    val prevGrade = GradeLetter.entries.firstOrNull { it.name == runSnap.getString("grade") } ?: GradeLetter.F
                    val bestGrade = if (grade.ordinal < prevGrade.ordinal) grade else prevGrade

                    transaction.update(
                        runRef,
                        mapOf(
                            "themeTitle" to cleanThemeTitle,
                            "letters" to bestRunLetters,
                            "wpm" to bestRunWpm,
                            "accuracy" to bestRunAcc,
                            "grade" to bestGrade.name,
                            "streakCountHit" to bestStreakHit,
                            "streakBonusPoints" to bestInRunBonus,
                            "streakMultiplierBonus" to bestMultBonus,
                            "totalRewardPoints" to bestTotalRunReward,
                            "completedAllWords" to bestCompletedAll,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    transaction.set(
                        runRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "themeTitle" to cleanThemeTitle,
                            "letters" to safeLetters,
                            "wpm" to safeWpm,
                            "accuracy" to safeAcc,
                            "grade" to grade.name,
                            "streakCountHit" to safeStreakHit,
                            "streakBonusPoints" to safeInRunPoints,
                            "streakMultiplierBonus" to multiplierBonus,
                            "totalRewardPoints" to runTotalReward,
                            "completedAllWords" to completedAllWords,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (progressSnap.exists()) {
                    transaction.update(
                        progressRef,
                        mapOf(
                            "currentStreak" to newStreak,
                            "bestStreak" to newBestStreak,
                            "totalCompleted" to newTotalCompleted,
                            "totalRewardPoints" to newTotalRewardPoints,
                            "lastCompletedDate" to dateKey,
                            "lastThemeTitle" to cleanThemeTitle,
                            "lastRewardEarned" to maxOf(
                                if (prevLastDate == dateKey) (progressSnap.getLong("lastRewardEarned") ?: 0L) else 0L,
                                runTotalReward
                            ).coerceIn(0L, 100_000L),
                            "unlockedBadges" to updatedBadges,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    transaction.set(
                        progressRef,
                        mapOf(
                            "userId" to uid,
                            "currentStreak" to newStreak,
                            "bestStreak" to newBestStreak,
                            "totalCompleted" to newTotalCompleted,
                            "totalRewardPoints" to newTotalRewardPoints,
                            "lastCompletedDate" to dateKey,
                            "lastThemeTitle" to cleanThemeTitle,
                            "lastRewardEarned" to runTotalReward,
                            "unlockedBadges" to updatedBadges,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                DailyRewardOutcome(
                    currentStreak = newStreak,
                    bestStreak = newBestStreak,
                    totalCompleted = newTotalCompleted,
                    totalRewardPoints = newTotalRewardPoints,
                    inRunStreakPoints = safeInRunPoints,
                    dailyMultiplierBonus = multiplierBonus,
                    runTotalReward = runTotalReward,
                    unlockedBadges = updatedBadges,
                    isFirstCompletionToday = isFirstCompletionToday
                )
            }.await()

            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, progressPath)
            Result.failure(e)
        }
    }

    companion object {
        private val DATE_KEY_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

        fun sanitizeItems(rawItems: List<String>, kind: WordPackKind): List<String> {
            val trimmed = rawItems.map { item ->
                if (kind == WordPackKind.WORDS) item.trim().lowercase() else item.trim()
            }.filter { it.isNotEmpty() && it.length <= 80 }
            return trimmed.distinct().take(200)
        }
    }
}
