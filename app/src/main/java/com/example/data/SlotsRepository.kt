package com.example.data

import android.content.Context
import com.example.R
import com.example.model.GameConstants
import com.example.model.PlayerWallet
import com.example.model.ProgressiveJackpot
import com.example.model.SpinOutcome
import com.example.model.SpinRecord
import com.example.model.SpinRecordType
import com.example.model.SpinSyncResult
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

class SlotsRepository(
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

    fun generateReferralCode(uid: String): String {
        val cleaned = uid.filter { it.isLetterOrDigit() }.uppercase()
        val suffix = cleaned.take(6).padEnd(6, '7')
        return "BD$suffix"
    }

    fun observeWallet(userId: String): Flow<PlayerWallet?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        PlayerWallet::class.java,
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
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeProgressiveJackpot(): Flow<ProgressiveJackpot?> = flow {
        val uid = requireUserId()
        val docRef = db.collection("jackpots").document(GameConstants.JACKPOT_ID)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        ProgressiveJackpot::class.java,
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
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeRecentSpins(userId: String): Flow<List<SpinRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
        val collectionPath = "users/$uid/spins"
        emitAll(
            db.collection("users").document(uid).collection("spins")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SpinRecord::class.java,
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
                        handleFirestoreError(exceptionToLog, OperationType.LIST, collectionPath)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureJackpotExists(): Result<Unit> {
        val docRef = db.collection("jackpots").document(GameConstants.JACKPOT_ID)
        return try {
            requireUserId()
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "jackpotId" to GameConstants.JACKPOT_ID,
                        "poolCoins" to GameConstants.JACKPOT_SEED_COINS,
                        "totalContributions" to 0L,
                        "totalJackpotsWon" to 0L,
                        "lastWonAmount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun ensureWalletExists(userId: String, displayName: String): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val safeName = displayName.trim().ifBlank { "Royal Player" }.take(60)
            val referralCode = generateReferralCode(uid)
            val walletRef = db.collection("users").document(uid)
            docPath = walletRef.path
            val walletSnap = walletRef.get().await()
            if (!walletSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "coins" to GameConstants.STARTING_COINS,
                    "totalSpins" to 0L,
                    "totalWon" to 0L,
                    "biggestWin" to 0L,
                    "dailyStreak" to 0L,
                    "dailyReminderEnabled" to false,
                    "referralCode" to referralCode,
                    "referralClaimed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                walletRef.set(payload).await()
            }

            val codeRef = db.collection("referral_codes").document(referralCode)
            docPath = codeRef.path
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                codeRef.set(
                    mapOf(
                        "ownerUid" to uid,
                        "code" to referralCode,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            ensureJackpotExists().getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordSpin(userId: String, outcome: SpinOutcome): Result<SpinSyncResult> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(outcome.betAmount in 1L..10000L) { "Invalid bet amount" }
            ensureJackpotExists().getOrThrow()

            val walletRef = db.collection("users").document(uid)
            val spinRef = walletRef.collection("spins").document()
            val jackpotRef = db.collection("jackpots").document(GameConstants.JACKPOT_ID)
            docPath = walletRef.path

            val result = db.runTransaction { transaction ->
                val walletSnap = transaction.get(walletRef)
                val jackpotSnap = transaction.get(jackpotRef)

                val currentCoins = walletSnap.getLong("coins") ?: 0L
                if (currentCoins < outcome.betAmount) {
                    throw IllegalStateException("Not enough TK coins for this spin.")
                }
                val playerDisplayName = (walletSnap.getString("displayName") ?: "Royal Player")
                    .trim()
                    .ifBlank { "Royal Player" }
                    .take(60)
                val totalSpins = walletSnap.getLong("totalSpins") ?: 0L
                val totalWon = walletSnap.getLong("totalWon") ?: 0L
                val biggestWin = walletSnap.getLong("biggestWin") ?: 0L

                val currentPool = jackpotSnap.getLong("poolCoins") ?: GameConstants.JACKPOT_SEED_COINS
                val totalContributions = jackpotSnap.getLong("totalContributions") ?: 0L
                val totalJackpotsWon = jackpotSnap.getLong("totalJackpotsWon") ?: 0L

                val jackpotWon = if (outcome.isGrandJackpot) currentPool else 0L
                val totalSpinWin = (outcome.winAmount + jackpotWon).coerceIn(0L, 100_000_000L)
                val contribution = if (outcome.isGrandJackpot) {
                    0L
                } else {
                    outcome.jackpotContribution.coerceIn(1L, 1000L)
                }

                val newCoins = (currentCoins - outcome.betAmount + totalSpinWin)
                    .coerceIn(0L, 100_000_000L)
                val newTotalSpins = totalSpins + 1L
                val newTotalWon = (totalWon + totalSpinWin).coerceIn(0L, 1_000_000_000L)
                val newBiggestWin = max(biggestWin, totalSpinWin).coerceIn(0L, 100_000_000L)

                transaction.update(
                    walletRef,
                    mapOf(
                        "coins" to newCoins,
                        "totalSpins" to newTotalSpins,
                        "totalWon" to newTotalWon,
                        "biggestWin" to newBiggestWin,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (outcome.isGrandJackpot) {
                    transaction.update(
                        jackpotRef,
                        mapOf(
                            "poolCoins" to GameConstants.JACKPOT_SEED_COINS,
                            "totalJackpotsWon" to (totalJackpotsWon + 1L),
                            "lastWinnerUid" to uid,
                            "lastWinnerName" to playerDisplayName,
                            "lastWonAmount" to jackpotWon,
                            "lastWonAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val updatedPool = (currentPool + contribution).coerceIn(
                        GameConstants.JACKPOT_SEED_COINS,
                        100_000_000L
                    )
                    val updatedContributions = (totalContributions + (updatedPool - currentPool))
                        .coerceIn(0L, 1_000_000_000L)
                    if (updatedPool > currentPool) {
                        transaction.update(
                            jackpotRef,
                            mapOf(
                                "poolCoins" to updatedPool,
                                "totalContributions" to updatedContributions,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                val label = if (outcome.isGrandJackpot) {
                    "GRAND JACKPOT! (+৳$totalSpinWin)".take(80)
                } else {
                    outcome.headline.take(80).ifBlank { "Slot Spin" }
                }

                transaction.set(
                    spinRef,
                    mapOf(
                        "userId" to uid,
                        "type" to SpinRecordType.SPIN.name,
                        "betAmount" to outcome.betAmount,
                        "winAmount" to totalSpinWin,
                        "jackpotContribution" to contribution,
                        "jackpotPayout" to jackpotWon,
                        "reels" to outcome.centerPayline.map { it.id },
                        "label" to label,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                SpinSyncResult(updatedCoins = newCoins, jackpotWonAmount = jackpotWon)
            }.await()

            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimDailyBonus(userId: String): Result<Long> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val walletRef = db.collection("users").document(uid)
            val spinRef = walletRef.collection("spins").document()
            docPath = walletRef.path

            val newCoins = db.runTransaction { transaction ->
                val snapshot = transaction.get(walletRef)
                val currentCoins = snapshot.getLong("coins") ?: 0L
                val currentStreak = snapshot.getLong("dailyStreak") ?: 0L
                val lastClaim = snapshot.getTimestamp("lastDailyClaimAt")
                val nowMillis = System.currentTimeMillis()
                if (lastClaim != null) {
                    val elapsed = nowMillis - lastClaim.toDate().time
                    if (elapsed < GameConstants.DAILY_COOLDOWN_MILLIS) {
                        throw IllegalStateException("Daily 20 TK bonus is still on 24-hour cooldown.")
                    }
                }
                val updatedCoins = currentCoins + GameConstants.DAILY_BONUS_COINS
                val updatedStreak = currentStreak + 1L

                transaction.update(
                    walletRef,
                    mapOf(
                        "coins" to updatedCoins,
                        "dailyStreak" to updatedStreak,
                        "lastDailyClaimAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    spinRef,
                    mapOf(
                        "userId" to uid,
                        "type" to SpinRecordType.DAILY_BONUS.name,
                        "betAmount" to 0L,
                        "winAmount" to GameConstants.DAILY_BONUS_COINS,
                        "jackpotContribution" to 0L,
                        "jackpotPayout" to 0L,
                        "reels" to listOf("COIN", "COIN", "COIN"),
                        "label" to "Daily Bonus #${updatedStreak} (+৳20 TK)",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updatedCoins
            }.await()

            Result.success(newCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimVirtualTopUpBonus(userId: String): Result<Long> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val walletRef = db.collection("users").document(uid)
            val spinRef = walletRef.collection("spins").document()
            docPath = walletRef.path

            val newCoins = db.runTransaction { transaction ->
                val snapshot = transaction.get(walletRef)
                val currentCoins = snapshot.getLong("coins") ?: 0L
                val lastTopUp = snapshot.getTimestamp("lastTopUpAt")
                val nowMillis = System.currentTimeMillis()
                if (lastTopUp != null) {
                    val elapsed = nowMillis - lastTopUp.toDate().time
                    if (elapsed < GameConstants.VIRTUAL_TOPUP_COOLDOWN_MILLIS) {
                        throw IllegalStateException("50% Virtual Top-Up Boost is on 1-hour cooldown.")
                    }
                }
                val updatedCoins = (currentCoins + GameConstants.VIRTUAL_TOPUP_TOTAL_COINS)
                    .coerceAtMost(100_000_000L)

                transaction.update(
                    walletRef,
                    mapOf(
                        "coins" to updatedCoins,
                        "lastTopUpAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    spinRef,
                    mapOf(
                        "userId" to uid,
                        "type" to SpinRecordType.DEPOSIT_BONUS.name,
                        "betAmount" to 0L,
                        "winAmount" to GameConstants.VIRTUAL_TOPUP_TOTAL_COINS,
                        "jackpotContribution" to 0L,
                        "jackpotPayout" to 0L,
                        "reels" to listOf("COIN", "CROWN", "COIN"),
                        "label" to "50% Virtual Boost (+৳100 + ৳50 = ৳150 TK)",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updatedCoins
            }.await()

            Result.success(newCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun redeemReferralCode(userId: String, rawCode: String): Result<Long> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val cleanCode = rawCode.trim().uppercase()
            require(cleanCode.length in 6..16 && cleanCode.matches(Regex("^[A-Z0-9\\-]+$"))) {
                "Enter a valid referral code (e.g. BD1A2B3C)."
            }

            val codeRef = db.collection("referral_codes").document(cleanCode)
            docPath = codeRef.path
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                throw IllegalArgumentException("Referral code '$cleanCode' was not found.")
            }
            val ownerUid = codeSnap.getString("ownerUid")
            if (ownerUid == uid) {
                throw IllegalArgumentException("You cannot redeem your own referral code.")
            }

            val walletRef = db.collection("users").document(uid)
            val spinRef = walletRef.collection("spins").document()
            docPath = walletRef.path

            val newCoins = db.runTransaction { transaction ->
                val walletSnap = transaction.get(walletRef)
                val alreadyClaimed = walletSnap.getBoolean("referralClaimed") ?: false
                if (alreadyClaimed) {
                    throw IllegalStateException("Referral 500 TK bonus already claimed.")
                }
                val currentCoins = walletSnap.getLong("coins") ?: 0L
                val updatedCoins = currentCoins + GameConstants.REFERRAL_BONUS_COINS

                transaction.update(
                    walletRef,
                    mapOf(
                        "coins" to updatedCoins,
                        "referralClaimed" to true,
                        "referredByCode" to cleanCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                transaction.set(
                    spinRef,
                    mapOf(
                        "userId" to uid,
                        "type" to SpinRecordType.REFERRAL_BONUS.name,
                        "betAmount" to 0L,
                        "winAmount" to GameConstants.REFERRAL_BONUS_COINS,
                        "jackpotContribution" to 0L,
                        "jackpotPayout" to 0L,
                        "reels" to listOf("TIGER", "CROWN", "COIN"),
                        "label" to "Referral Bonus $cleanCode (+৳500 TK)",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                updatedCoins
            }.await()

            Result.success(newCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setDailyReminderEnabled(userId: String, enabled: Boolean): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            db.collection("users").document(uid).update(
                mapOf(
                    "dailyReminderEnabled" to enabled,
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
}
