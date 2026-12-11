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
import kotlin.math.max

class JewelRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureUserProfile(
        displayName: String,
        photoUrl: String?
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            path = userDoc.path
            val snapshot = userDoc.get().await()
            if (!snapshot.exists()) {
                val safeName = displayName.trim().ifBlank { "Jewel Explorer" }.take(50)
                val safePhoto = photoUrl?.trim()?.takeIf { it.isNotBlank() && it.length <= 500 }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "highestUnlockedLevel" to 1L,
                    "totalScore" to 0L,
                    "bestClassicScore" to 0L,
                    "bestBlitzScore" to 0L,
                    "bestZenScore" to 0L,
                    "totalGemsCleared" to 0L,
                    "bestCombo" to 0L,
                    "coins" to 50L,
                    "soundEnabled" to true,
                    "hapticsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userDoc.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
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
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLevelProgress(userId: String): Flow<List<LevelProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/levelProgress"
        emitAll(
            db.collection("users").document(userId)
                .collection("levelProgress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LevelProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.levelNumber }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGameRuns(userId: String): Flow<List<GameRun>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/gameRuns"
        emitAll(
            db.collection("users").document(userId)
                .collection("gameRuns")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GameRun::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updatePreferences(
        userId: String,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean
    ): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userDoc = db.collection("users").document(userId)
            path = userDoc.path
            userDoc.update(
                mapOf(
                    "soundEnabled" to soundEnabled,
                    "hapticsEnabled" to hapticsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCompletedRun(
        userId: String,
        mode: GameMode,
        levelNumber: Int,
        score: Int,
        starsEarned: Int,
        gemsCleared: Int,
        maxCombo: Int,
        specialGemsCreated: Int,
        levelCompleted: Boolean,
        coinsEarned: Int
    ): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeLevel = levelNumber.coerceIn(1, 15)
            val safeScore = max(0, score)
            val safeStars = starsEarned.coerceIn(0, 3)
            val safeGems = max(0, gemsCleared)
            val safeCombo = max(0, maxCombo)
            val safeSpecial = max(0, specialGemsCreated)
            val safeCoins = max(0, coinsEarned)

            val userRef = db.collection("users").document(userId)
            path = userRef.path
            val userSnap = userRef.get().await()
            val currentProfile = if (userSnap.exists()) {
                userSnap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }

            if (currentProfile != null) {
                val nextUnlocked = if (mode == GameMode.CLASSIC && levelCompleted) {
                    max(currentProfile.highestUnlockedLevel.toInt(), (safeLevel + 1).coerceAtMost(15))
                } else {
                    currentProfile.highestUnlockedLevel.toInt().coerceIn(1, 15)
                }

                val updatedClassic = if (mode == GameMode.CLASSIC) {
                    max(currentProfile.bestClassicScore, safeScore.toLong())
                } else currentProfile.bestClassicScore

                val updatedBlitz = if (mode == GameMode.BLITZ) {
                    max(currentProfile.bestBlitzScore, safeScore.toLong())
                } else currentProfile.bestBlitzScore

                val updatedZen = if (mode == GameMode.ZEN) {
                    max(currentProfile.bestZenScore, safeScore.toLong())
                } else currentProfile.bestZenScore

                userRef.update(
                    mapOf(
                        "highestUnlockedLevel" to nextUnlocked.toLong(),
                        "totalScore" to (currentProfile.totalScore + safeScore),
                        "bestClassicScore" to updatedClassic,
                        "bestBlitzScore" to updatedBlitz,
                        "bestZenScore" to updatedZen,
                        "totalGemsCleared" to (currentProfile.totalGemsCleared + safeGems),
                        "bestCombo" to max(currentProfile.bestCombo, safeCombo.toLong()),
                        "coins" to (currentProfile.coins + safeCoins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (mode == GameMode.CLASSIC) {
                val levelRef = userRef.collection("levelProgress").document("level_$safeLevel")
                path = levelRef.path
                val levelSnap = levelRef.get().await()
                if (levelSnap.exists()) {
                    val prevBest = levelSnap.getLong("bestScore") ?: 0L
                    val prevStars = levelSnap.getLong("stars") ?: 0L
                    val prevDone = levelSnap.getBoolean("completed") ?: false
                    levelRef.update(
                        mapOf(
                            "bestScore" to max(prevBest, safeScore.toLong()),
                            "stars" to max(prevStars, safeStars.toLong()),
                            "completed" to (prevDone || levelCompleted),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    levelRef.set(
                        mapOf(
                            "levelNumber" to safeLevel.toLong(),
                            "bestScore" to safeScore.toLong(),
                            "stars" to safeStars.toLong(),
                            "completed" to levelCompleted,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val runRef = userRef.collection("gameRuns").document()
            path = runRef.path
            runRef.set(
                mapOf(
                    "mode" to mode.name,
                    "levelNumber" to safeLevel.toLong(),
                    "score" to safeScore.toLong(),
                    "starsEarned" to safeStars.toLong(),
                    "gemsCleared" to safeGems.toLong(),
                    "maxCombo" to safeCombo.toLong(),
                    "specialGemsCreated" to safeSpecial.toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
