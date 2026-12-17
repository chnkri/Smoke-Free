package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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

class ClearAirRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<QuitProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            QuitProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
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

    fun observeDailyLogs(userId: String): Flow<List<DailyLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/dailyLogs"
        emitAll(
            db.collection("users").document(uid).collection("dailyLogs")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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

    fun observeCravingWins(userId: String): Flow<List<CravingWin>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/cravingWins"
        emitAll(
            db.collection("users").document(uid).collection("cravingWins")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CravingWin::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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

    suspend fun createInitialProfile(
        userId: String,
        baselineCigsPerDay: Long,
        dailyTargetCigs: Long,
        cigarettesPerPack: Long,
        packPriceCents: Long,
        currencySymbol: String,
        motivationReason: String,
        quitStartEpochMs: Long,
        lastSmokeEpochMs: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeSymbol = currencySymbol.trim().take(5).ifBlank { "₹" }
            val safeReason = motivationReason.trim().take(200)
                .ifBlank { "Breathe easier and feel stronger every day" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "quitStartEpochMs" to quitStartEpochMs.coerceAtLeast(0L),
                    "lastSmokeEpochMs" to lastSmokeEpochMs.coerceAtLeast(0L),
                    "baselineCigsPerDay" to baselineCigsPerDay.coerceIn(1L, 100L),
                    "dailyTargetCigs" to dailyTargetCigs.coerceIn(0L, 100L),
                    "cigarettesPerPack" to cigarettesPerPack.coerceIn(1L, 50L),
                    "packPriceCents" to packPriceCents.coerceIn(0L, 100_000L),
                    "currencySymbol" to safeSymbol,
                    "cravingsDefeated" to 0L,
                    "bestMiniGameScore" to 0L,
                    "motivationReason" to safeReason,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "quitStartEpochMs" to quitStartEpochMs.coerceAtLeast(0L),
                        "lastSmokeEpochMs" to lastSmokeEpochMs.coerceAtLeast(0L),
                        "baselineCigsPerDay" to baselineCigsPerDay.coerceIn(1L, 100L),
                        "dailyTargetCigs" to dailyTargetCigs.coerceIn(0L, 100L),
                        "cigarettesPerPack" to cigarettesPerPack.coerceIn(1L, 50L),
                        "packPriceCents" to packPriceCents.coerceIn(0L, 100_000L),
                        "currencySymbol" to safeSymbol,
                        "motivationReason" to safeReason,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun migrateLegacyCurrencyIfNeeded(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existingCurrency = snap.getString("currencySymbol")
                val existingPackPrice = snap.getLong("packPriceCents") ?: 0L
                if (existingCurrency == "$" && existingPackPrice == 1200L) {
                    docRef.update(
                        mapOf(
                            "currencySymbol" to "₹",
                            "cigarettesPerPack" to 10L,
                            "packPriceCents" to 18000L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun wipeProfileAndStartAfresh(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userDoc = db.collection("users").document(uid)

            val dailyLogs = userDoc.collection("dailyLogs").get().await().documents
            dailyLogs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            val cravingWins = userDoc.collection("cravingWins").get().await().documents
            cravingWins.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustDailyCount(
        userId: String,
        dateKey: String,
        delta: Int,
        trigger: String? = null
    ): Result<Long> {
        val logPath = "users/$userId/dailyLogs/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(DateKeys.isValid(dateKey)) { "Invalid dateKey format: $dateKey" }
            val sanitizedTrigger = trigger?.trim()?.take(40)?.ifBlank { null }
            val logRef = db.collection("users").document(uid)
                .collection("dailyLogs").document(dateKey)
            val existingSnap = logRef.get().await()
            val currentCount = (existingSnap.getLong("count") ?: 0L).coerceIn(0L, 200L)
            val nextCount = (currentCount + delta).coerceIn(0L, 200L)

            if (!existingSnap.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "dateKey" to dateKey,
                    "count" to nextCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (sanitizedTrigger != null) {
                    createPayload["lastTrigger"] = sanitizedTrigger
                }
                logRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "count" to nextCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (sanitizedTrigger != null) {
                    updatePayload["lastTrigger"] = sanitizedTrigger
                }
                logRef.update(updatePayload).await()
            }

            // If user smoked a cigarette today, update lastSmokeEpochMs so recovery timeline stays accurate
            if (delta > 0 && dateKey == DateKeys.todayKey()) {
                val userRef = db.collection("users").document(uid)
                val userSnap = userRef.get().await()
                if (userSnap.exists()) {
                    userRef.update(
                        mapOf(
                            "lastSmokeEpochMs" to System.currentTimeMillis(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(nextCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, logPath)
            Result.failure(e)
        }
    }

    suspend fun setDailyCountDirect(
        userId: String,
        dateKey: String,
        targetCount: Long,
        updateLastSmokeIfToday: Boolean
    ): Result<Unit> {
        val logPath = "users/$userId/dailyLogs/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(DateKeys.isValid(dateKey)) { "Invalid dateKey format: $dateKey" }
            val boundedCount = targetCount.coerceIn(0L, 200L)
            val logRef = db.collection("users").document(uid)
                .collection("dailyLogs").document(dateKey)
            val existingSnap = logRef.get().await()
            if (!existingSnap.exists()) {
                logRef.set(
                    mapOf(
                        "dateKey" to dateKey,
                        "count" to boundedCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                logRef.update(
                    mapOf(
                        "count" to boundedCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (updateLastSmokeIfToday && dateKey == DateKeys.todayKey()) {
                val userRef = db.collection("users").document(uid)
                if (userRef.get().await().exists()) {
                    userRef.update(
                        mapOf(
                            "lastSmokeEpochMs" to System.currentTimeMillis(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, logPath)
            Result.failure(e)
        }
    }

    suspend fun updateQuitPlan(
        userId: String,
        baselineCigsPerDay: Long,
        dailyTargetCigs: Long,
        cigarettesPerPack: Long,
        packPriceCents: Long,
        currencySymbol: String,
        motivationReason: String,
        quitStartEpochMs: Long,
        lastSmokeEpochMs: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeSymbol = currencySymbol.trim().take(5).ifBlank { "₹" }
            val safeReason = motivationReason.trim().take(200)
            val updates = mapOf(
                "quitStartEpochMs" to quitStartEpochMs.coerceAtLeast(0L),
                "lastSmokeEpochMs" to lastSmokeEpochMs.coerceAtLeast(0L),
                "baselineCigsPerDay" to baselineCigsPerDay.coerceIn(1L, 100L),
                "dailyTargetCigs" to dailyTargetCigs.coerceIn(0L, 100L),
                "cigarettesPerPack" to cigarettesPerPack.coerceIn(1L, 50L),
                "packPriceCents" to packPriceCents.coerceIn(0L, 100_000L),
                "currencySymbol" to safeSymbol,
                "motivationReason" to safeReason,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCravingVictory(
        userId: String,
        tool: ToolkitTool,
        trigger: String,
        miniGameScore: Long? = null,
        currentBestScore: Long = 0L
    ): Result<Unit> {
        val winCollectionPath = "users/$userId/cravingWins"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeTrigger = trigger.trim().take(40).ifBlank { "Craving Now" }
            val winRef = db.collection("users").document(uid)
                .collection("cravingWins").document()
            winRef.set(
                mapOf(
                    "toolUsed" to tool.wireValue,
                    "trigger" to safeTrigger,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val profileUpdates = mutableMapOf<String, Any>(
                "cravingsDefeated" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (miniGameScore != null && miniGameScore > currentBestScore) {
                profileUpdates["bestMiniGameScore"] = miniGameScore.coerceIn(0L, 1_000_000L)
            }
            db.collection("users").document(uid).update(profileUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, winCollectionPath)
            Result.failure(e)
        }
    }
}
