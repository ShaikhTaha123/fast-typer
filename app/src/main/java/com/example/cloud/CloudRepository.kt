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

    fun observeUserTheme(userId: String): Flow<UserThemeConfig?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user theme read." }
        val path = "users/$uid/settings/theme"
        emitAll(
            db.collection("users").document(uid).collection("settings").document("theme")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(UserThemeConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun saveUserTheme(
        userId: String,
        customization: com.example.game.AppCustomization
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (uid != userId) {
            return Result.failure(IllegalStateException("Signed-in user changed; refusing cross-user theme write."))
        }
        val path = "users/$uid/settings/theme"
        return try {
            val clean = customization.sanitized()
            val themeRef = db.collection("users").document(uid).collection("settings").document("theme")
            val mutableFields = mapOf<String, Any>(
                "backgroundImageUrl" to clean.backgroundImageUrl,
                "backgroundPresetId" to clean.backgroundPresetId,
                "backgroundDim" to clean.backgroundDim.toLong(),
                "backgroundBlur" to clean.backgroundBlur.toLong(),
                "primaryButtonHex" to clean.primaryButtonHex,
                "secondaryButtonHex" to clean.secondaryButtonHex,
                "buttonColorOverrides" to clean.buttonColorOverrides,
                "globalFontId" to clean.globalFontId,
                "pageFontOverrides" to clean.pageFontOverrides,
                "buttonCornerId" to clean.buttonCornerId,
                "cardOpacity" to clean.cardOpacity.toLong(),
                "typingAccentHex" to clean.typingAccentHex,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.runTransaction { transaction ->
                val snap = transaction.get(themeRef)
                if (snap.exists()) {
                    transaction.update(themeRef, mutableFields)
                } else {
                    transaction.set(
                        themeRef,
                        mutableFields + mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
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

    fun observeDailyStats(userId: String, limitCount: Long = 180L): Flow<List<DailyPerformanceStat>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user daily stats read." }
        val path = "users/$uid/daily_stats"
        emitAll(
            db.collection("users").document(uid).collection("daily_stats")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(limitCount)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyPerformanceStat::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.dateKey }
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

    suspend fun purgeExpiredGameSessions(
        userId: String,
        todayDateKey: String = DailyChallengeProvider.todayDateKey()
    ): Result<Int> {
        val path = "users/$userId/game_sessions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user purge." }
            require(DATE_KEY_REGEX.matches(todayDateKey)) { "Invalid dateKey format: $todayDateKey" }

            val userDoc = db.collection("users").document(uid)
            val snapshot = userDoc.collection("game_sessions")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(500L)
                .get()
                .await()

            if (snapshot.isEmpty) return Result.success(0)

            val expiredByDate = linkedMapOf<String, MutableList<DocumentSnapshot>>()
            val expiredDocs = mutableListOf<DocumentSnapshot>()
            for (doc in snapshot.documents) {
                val createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: continue
                val sessionDateKey = DailyChallengeProvider.todayDateKey(createdAt.toDate().time)
                if (sessionDateKey < todayDateKey) {
                    expiredDocs.add(doc)
                    if (DATE_KEY_REGEX.matches(sessionDateKey)) {
                        expiredByDate.getOrPut(sessionDateKey) { mutableListOf() }.add(doc)
                    }
                }
            }

            if (expiredDocs.isEmpty()) return Result.success(0)

            // Backfill any missing daily_stats docs so historical WPM charts never lose older days
            for ((dateKey, docsForDay) in expiredByDate) {
                val statRef = userDoc.collection("daily_stats").document(dateKey)
                val statSnap = statRef.get().await()
                if (!statSnap.exists()) {
                    val sessionsForDay = docsForDay.map { doc ->
                        GameSession(
                            id = doc.id,
                            userId = uid,
                            mode = doc.getString("mode") ?: Mode.NORMAL.name,
                            wpm = (doc.getLong("wpm") ?: 0L).coerceIn(0L, 500L),
                            accuracy = (doc.getLong("accuracy") ?: 0L).coerceIn(0L, 100L),
                            letters = (doc.getLong("letters") ?: 0L).coerceIn(0L, 5000L),
                            seconds = (doc.getLong("seconds") ?: 0L).coerceIn(0L, 600L)
                        )
                    }
                    statRef.set(buildDailyStatCreateMap(uid, dateKey, sessionsForDay)).await()
                }
            }

            for (chunk in expiredDocs.chunked(400)) {
                val batch = db.batch()
                for (doc in chunk) {
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }

            Result.success(expiredDocs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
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
        customPack: Boolean,
        dateKey: String = DailyChallengeProvider.todayDateKey()
    ): Result<Unit> {
        val path = "users/$userId/stats/summary"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user stats write." }
            require(DATE_KEY_REGEX.matches(dateKey)) { "Invalid dateKey format: $dateKey" }

            val safeWpm = wpm.coerceIn(0, 500).toLong()
            val safeAcc = accuracy.coerceIn(0, 100).toLong()
            val safeLetters = letters.coerceIn(0, 5000).toLong()
            val safeSeconds = seconds.coerceIn(0, 600).toLong()

            val userDoc = db.collection("users").document(uid)
            val summaryRef = userDoc.collection("stats").document("summary")
            val dailyStatRef = userDoc.collection("daily_stats").document(dateKey)
            val sessionRef = userDoc.collection("game_sessions").document()

            db.runTransaction { transaction ->
                val summarySnap = transaction.get(summaryRef)
                val dailyStatSnap = transaction.get(dailyStatRef)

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

                val isNormal = mode == Mode.NORMAL
                val isVeryFast = mode == Mode.VERY_FAST
                if (dailyStatSnap.exists()) {
                    val prevDayGames = (dailyStatSnap.getLong("games") ?: 0L).coerceAtLeast(0L)
                    val prevDaySumWpm = (dailyStatSnap.getLong("sumWpm") ?: 0L).coerceAtLeast(0L)
                    val prevDayBestWpm = (dailyStatSnap.getLong("bestWpm") ?: 0L).coerceIn(0L, 500L)
                    val prevDaySumAcc = (dailyStatSnap.getLong("sumAccuracy") ?: 0L).coerceAtLeast(0L)
                    val prevDayBestAcc = (dailyStatSnap.getLong("bestAccuracy") ?: 0L).coerceIn(0L, 100L)
                    val prevDayLetters = (dailyStatSnap.getLong("totalLetters") ?: 0L).coerceAtLeast(0L)
                    val prevDayBestLetters = (dailyStatSnap.getLong("bestLetters") ?: 0L).coerceIn(0L, 5000L)
                    val prevNormGames = (dailyStatSnap.getLong("normalGames") ?: 0L).coerceAtLeast(0L)
                    val prevNormSumWpm = (dailyStatSnap.getLong("normalSumWpm") ?: 0L).coerceAtLeast(0L)
                    val prevNormBestWpm = (dailyStatSnap.getLong("normalBestWpm") ?: 0L).coerceIn(0L, 500L)
                    val prevNormSumAcc = (dailyStatSnap.getLong("normalSumAccuracy") ?: 0L).coerceAtLeast(0L)
                    val prevVfGames = (dailyStatSnap.getLong("veryFastGames") ?: 0L).coerceAtLeast(0L)
                    val prevVfSumWpm = (dailyStatSnap.getLong("veryFastSumWpm") ?: 0L).coerceAtLeast(0L)
                    val prevVfBestWpm = (dailyStatSnap.getLong("veryFastBestWpm") ?: 0L).coerceIn(0L, 500L)
                    val prevVfSumAcc = (dailyStatSnap.getLong("veryFastSumAccuracy") ?: 0L).coerceAtLeast(0L)

                    transaction.update(
                        dailyStatRef,
                        mapOf(
                            "games" to (prevDayGames + 1L).coerceAtMost(10_000L),
                            "sumWpm" to (prevDaySumWpm + safeWpm).coerceAtMost(5_000_000L),
                            "bestWpm" to maxOf(prevDayBestWpm, safeWpm),
                            "sumAccuracy" to (prevDaySumAcc + safeAcc).coerceAtMost(1_000_000L),
                            "bestAccuracy" to maxOf(prevDayBestAcc, safeAcc),
                            "totalLetters" to (prevDayLetters + safeLetters).coerceAtMost(50_000_000L),
                            "bestLetters" to maxOf(prevDayBestLetters, safeLetters),
                            "normalGames" to (prevNormGames + normalInc).coerceAtMost(10_000L),
                            "normalSumWpm" to (prevNormSumWpm + if (isNormal) safeWpm else 0L).coerceAtMost(5_000_000L),
                            "normalBestWpm" to if (isNormal) maxOf(prevNormBestWpm, safeWpm) else prevNormBestWpm,
                            "normalSumAccuracy" to (prevNormSumAcc + if (isNormal) safeAcc else 0L).coerceAtMost(1_000_000L),
                            "veryFastGames" to (prevVfGames + veryFastInc).coerceAtMost(10_000L),
                            "veryFastSumWpm" to (prevVfSumWpm + if (isVeryFast) safeWpm else 0L).coerceAtMost(5_000_000L),
                            "veryFastBestWpm" to if (isVeryFast) maxOf(prevVfBestWpm, safeWpm) else prevVfBestWpm,
                            "veryFastSumAccuracy" to (prevVfSumAcc + if (isVeryFast) safeAcc else 0L).coerceAtMost(1_000_000L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    transaction.set(
                        dailyStatRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "games" to 1L,
                            "sumWpm" to safeWpm,
                            "bestWpm" to safeWpm,
                            "sumAccuracy" to safeAcc,
                            "bestAccuracy" to safeAcc,
                            "totalLetters" to safeLetters,
                            "bestLetters" to safeLetters,
                            "normalGames" to normalInc,
                            "normalSumWpm" to if (isNormal) safeWpm else 0L,
                            "normalBestWpm" to if (isNormal) safeWpm else 0L,
                            "normalSumAccuracy" to if (isNormal) safeAcc else 0L,
                            "veryFastGames" to veryFastInc,
                            "veryFastSumWpm" to if (isVeryFast) safeWpm else 0L,
                            "veryFastBestWpm" to if (isVeryFast) safeWpm else 0L,
                            "veryFastSumAccuracy" to if (isVeryFast) safeAcc else 0L,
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

        internal fun aggregateDailyStat(
            userId: String,
            dateKey: String,
            sessions: List<GameSession>
        ): DailyPerformanceStat {
            var games = 0L
            var sumWpm = 0L
            var bestWpm = 0L
            var sumAcc = 0L
            var bestAcc = 0L
            var totalLetters = 0L
            var bestLetters = 0L
            var normalGames = 0L
            var normalSumWpm = 0L
            var normalBestWpm = 0L
            var normalSumAcc = 0L
            var veryFastGames = 0L
            var veryFastSumWpm = 0L
            var veryFastBestWpm = 0L
            var veryFastSumAcc = 0L

            for (session in sessions) {
                val wpm = session.wpm.coerceIn(0L, 500L)
                val acc = session.accuracy.coerceIn(0L, 100L)
                val letters = session.letters.coerceIn(0L, 5000L)
                games++
                sumWpm += wpm
                if (wpm > bestWpm) bestWpm = wpm
                sumAcc += acc
                if (acc > bestAcc) bestAcc = acc
                totalLetters += letters
                if (letters > bestLetters) bestLetters = letters
                when (session.mode) {
                    Mode.NORMAL.name -> {
                        normalGames++
                        normalSumWpm += wpm
                        if (wpm > normalBestWpm) normalBestWpm = wpm
                        normalSumAcc += acc
                    }
                    Mode.VERY_FAST.name -> {
                        veryFastGames++
                        veryFastSumWpm += wpm
                        if (wpm > veryFastBestWpm) veryFastBestWpm = wpm
                        veryFastSumAcc += acc
                    }
                }
            }

            return DailyPerformanceStat(
                userId = userId,
                dateKey = dateKey,
                games = games.coerceIn(0L, 10_000L),
                sumWpm = sumWpm.coerceIn(0L, 5_000_000L),
                bestWpm = bestWpm.coerceIn(0L, 500L),
                sumAccuracy = sumAcc.coerceIn(0L, 1_000_000L),
                bestAccuracy = bestAcc.coerceIn(0L, 100L),
                totalLetters = totalLetters.coerceIn(0L, 50_000_000L),
                bestLetters = bestLetters.coerceIn(0L, 5000L),
                normalGames = normalGames.coerceIn(0L, 10_000L),
                normalSumWpm = normalSumWpm.coerceIn(0L, 5_000_000L),
                normalBestWpm = normalBestWpm.coerceIn(0L, 500L),
                normalSumAccuracy = normalSumAcc.coerceIn(0L, 1_000_000L),
                veryFastGames = veryFastGames.coerceIn(0L, 10_000L),
                veryFastSumWpm = veryFastSumWpm.coerceIn(0L, 5_000_000L),
                veryFastBestWpm = veryFastBestWpm.coerceIn(0L, 500L),
                veryFastSumAccuracy = veryFastSumAcc.coerceIn(0L, 1_000_000L)
            )
        }

        private fun buildDailyStatCreateMap(
            userId: String,
            dateKey: String,
            sessions: List<GameSession>
        ): Map<String, Any> {
            val agg = aggregateDailyStat(userId, dateKey, sessions)
            return mapOf(
                "userId" to userId,
                "dateKey" to dateKey,
                "games" to agg.games,
                "sumWpm" to agg.sumWpm,
                "bestWpm" to agg.bestWpm,
                "sumAccuracy" to agg.sumAccuracy,
                "bestAccuracy" to agg.bestAccuracy,
                "totalLetters" to agg.totalLetters,
                "bestLetters" to agg.bestLetters,
                "normalGames" to agg.normalGames,
                "normalSumWpm" to agg.normalSumWpm,
                "normalBestWpm" to agg.normalBestWpm,
                "normalSumAccuracy" to agg.normalSumAccuracy,
                "veryFastGames" to agg.veryFastGames,
                "veryFastSumWpm" to agg.veryFastSumWpm,
                "veryFastBestWpm" to agg.veryFastBestWpm,
                "veryFastSumAccuracy" to agg.veryFastSumAccuracy,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
    }
}
