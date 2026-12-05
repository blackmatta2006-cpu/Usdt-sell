package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

class SwapDeskRepository(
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

    // -------------------------------------------------------------------------
    // Real-time Observation Streams
    // -------------------------------------------------------------------------

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        val uid = requireUserId()
        val path = "platform_config/$PLATFORM_CONFIG_DOC_ID"
        emitAll(
            db.collection("platform_config")
                .document(PLATFORM_CONFIG_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlatformConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: PlatformConfig()
                    } else {
                        PlatformConfig()
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeIsAdminDoc(userId: String): Flow<Boolean> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch while checking admin status." }
        val path = "admins/$userId"
        emitAll(
            db.collection("admins")
                .document(userId)
                .snapshots()
                .map { snapshot -> snapshot.exists() }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch while observing user profile." }
        val path = "users/$userId"
        emitAll(
            db.collection("users")
                .document(userId)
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
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observePayoutMethods(userId: String): Flow<List<PayoutMethod>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch while observing payout methods." }
        val path = "users/$userId/payout_methods"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("payout_methods")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PayoutMethod::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeUserSellOrders(userId: String): Flow<List<SellOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch while observing user orders." }
        val path = "sell_orders"
        emitAll(
            db.collection("sell_orders")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SellOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllSellOrders(): Flow<List<SellOrder>> = flow {
        val uid = requireUserId()
        val path = "sell_orders"
        emitAll(
            db.collection("sell_orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SellOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeAdmins(): Flow<List<AdminRecord>> = flow {
        val uid = requireUserId()
        val path = "admins"
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // -------------------------------------------------------------------------
    // User Registration, Profile & Payout Method Mutations
    // -------------------------------------------------------------------------

    suspend fun createUserProfile(
        fullName: String,
        email: String,
        phone: String,
        referralCode: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            val cleanEmail = email.trim()
            val cleanPhone = phone.trim()
            val cleanReferral = referralCode?.trim()?.takeIf { it.isNotEmpty() }

            require(cleanName.length in 2..80) { "Full name must be between 2 and 80 characters." }
            require(cleanEmail.length in 3..120) { "Valid email address is required." }
            require(cleanPhone.length in 6..20) { "Enter a valid phone number (6–20 digits)." }
            if (cleanReferral != null) {
                require(cleanReferral.length <= 32) { "Referral code must be 32 characters or less." }
            }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "fullName" to cleanName,
                "email" to cleanEmail,
                "phone" to cleanPhone,
                "referralCode" to cleanReferral,
                "kycStatus" to KycStatus.PENDING.code,
                "accountStatus" to AccountStatus.ACTIVE.code,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfileContact(
        fullName: String,
        phone: String,
        referralCode: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            val cleanPhone = phone.trim()
            val cleanReferral = referralCode?.trim()

            require(cleanName.length in 2..80) { "Full name must be between 2 and 80 characters." }
            require(cleanPhone.length in 6..20) { "Enter a valid phone number (6–20 digits)." }
            if (cleanReferral != null) {
                require(cleanReferral.length <= 32) { "Referral code must be 32 characters or less." }
            }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val updates = mutableMapOf<String, Any?>(
                "fullName" to cleanName,
                "phone" to cleanPhone,
                "referralCode" to cleanReferral?.takeIf { it.isNotEmpty() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPayoutMethod(
        methodType: PayoutType,
        label: String,
        holderName: String,
        upiId: String?,
        bankName: String?,
        accountNumber: String?,
        ifscCode: String?,
        primaryMethod: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payout_methods"
        return try {
            val uid = requireUserId()
            val cleanLabel = label.trim()
            val cleanHolder = holderName.trim()
            val cleanUpi = upiId?.trim()?.takeIf { it.isNotEmpty() }
            val cleanBank = bankName?.trim()?.takeIf { it.isNotEmpty() }
            val cleanAcc = accountNumber?.trim()?.takeIf { it.isNotEmpty() }
            val cleanIfsc = ifscCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }

            require(cleanLabel.length in 1..60) { "Label must be 1–60 characters." }
            require(cleanHolder.length in 2..80) { "Account holder name must be 2–80 characters." }

            when (methodType) {
                PayoutType.UPI -> {
                    require(!cleanUpi.isNullOrBlank() && cleanUpi.length in 3..80 && cleanUpi.contains("@")) {
                        "Enter a valid UPI ID (e.g. name@upi)."
                    }
                }
                PayoutType.BANK -> {
                    require(!cleanBank.isNullOrBlank() && cleanBank.length in 2..80) {
                        "Enter a valid bank name."
                    }
                    require(!cleanAcc.isNullOrBlank() && cleanAcc.length in 6..40) {
                        "Enter a valid bank account number (6–40 digits)."
                    }
                    require(!cleanIfsc.isNullOrBlank() && cleanIfsc.length in 4..20) {
                        "Enter a valid IFSC code."
                    }
                }
            }

            val docRef = db.collection("users")
                .document(uid)
                .collection("payout_methods")
                .document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "methodType" to methodType.code,
                "label" to cleanLabel,
                "holderName" to cleanHolder,
                "upiId" to if (methodType == PayoutType.UPI) cleanUpi else null,
                "bankName" to if (methodType == PayoutType.BANK) cleanBank else null,
                "accountNumber" to if (methodType == PayoutType.BANK) cleanAcc else null,
                "ifscCode" to if (methodType == PayoutType.BANK) cleanIfsc else null,
                "primaryMethod" to primaryMethod,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePayoutMethod(methodId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/payout_methods/$methodId"
        return try {
            val uid = requireUserId()
            require(methodId.isNotBlank()) { "Payout method ID cannot be blank." }
            val docRef = db.collection("users")
                .document(uid)
                .collection("payout_methods")
                .document(methodId)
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

    // -------------------------------------------------------------------------
    // Sell Order Lifecycle Mutations
    // -------------------------------------------------------------------------

    suspend fun createSellOrder(
        profile: UserProfile,
        config: PlatformConfig,
        amountUsdt: Double,
        network: UsdtNetwork,
        txHash: String,
        payoutMethod: PayoutMethod,
        userNote: String?
    ): Result<String> {
        var docPath = "sell_orders"
        return try {
            val uid = requireUserId()
            check(profile.userId == uid) { "Profile mismatch." }
            require(config.deskActive) { "Sell desk is currently paused by Admin." }
            require(profile.resolvedAccountStatus() == AccountStatus.ACTIVE) {
                "Your account is currently frozen. Contact support."
            }
            require(amountUsdt >= config.minUsdt && amountUsdt <= config.maxUsdt) {
                "Amount must be between ${config.minUsdt} and ${config.maxUsdt} USDT."
            }
            val cleanTx = txHash.trim()
            require(cleanTx.length in 6..128) { "Transaction hash (TXID) must be 6–128 characters." }

            val depositAddress = config.addressFor(network).trim()
            require(depositAddress.length in 10..128) { "Deposit address unavailable for ${network.displayName}." }

            val payoutSummary = payoutMethod.fullAdminSummary().trim()
            require(payoutSummary.length in 3..160) { "Invalid payout destination." }

            val cleanNote = userNote?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanNote != null) {
                require(cleanNote.length <= 240) { "Note must be 240 characters or less." }
            }

            val totalInr = ((amountUsdt * config.usdtSellRateInr) * 100.0).roundToLong() / 100.0
            require(totalInr > 0.0) { "Calculated INR payout must be positive." }

            val docRef = db.collection("sell_orders").document()
            docPath = docRef.path

            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "userName" to profile.fullName.trim(),
                "userPhone" to profile.phone.trim(),
                "userEmail" to profile.email.trim(),
                "amountUsdt" to amountUsdt,
                "rateInr" to config.usdtSellRateInr,
                "totalInr" to totalInr,
                "network" to network.code,
                "depositAddress" to depositAddress,
                "txHash" to cleanTx,
                "payoutType" to payoutMethod.methodType,
                "payoutSummary" to payoutSummary,
                "payoutHolderName" to payoutMethod.holderName.trim(),
                "userNote" to cleanNote,
                "status" to OrderStatus.PENDING.code,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelOwnOrder(orderId: String): Result<Unit> {
        val docPath = "sell_orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Order ID cannot be blank." }
            db.collection("sell_orders")
                .document(orderId)
                .update(
                    mapOf(
                        "status" to OrderStatus.CANCELLED.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Admin Panel Mutations
    // -------------------------------------------------------------------------

    suspend fun adminUpdateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        utrNumber: String?,
        adminNote: String?
    ): Result<Unit> {
        val docPath = "sell_orders/$orderId"
        return try {
            val adminUid = requireUserId()
            require(orderId.isNotBlank()) { "Order ID cannot be blank." }
            val cleanUtr = utrNumber?.trim()?.takeIf { it.isNotEmpty() }
            val cleanNote = adminNote?.trim()?.takeIf { it.isNotEmpty() }

            if (newStatus == OrderStatus.PAID) {
                require(!cleanUtr.isNullOrBlank() && cleanUtr.length in 4..64) {
                    "Enter a valid Bank UTR / UPI Reference (4–64 characters) to mark Paid."
                }
            }
            if (cleanNote != null) {
                require(cleanNote.length <= 240) { "Admin note must be 240 characters or less." }
            }

            val updates = mutableMapOf<String, Any?>(
                "status" to newStatus.code,
                "utrNumber" to cleanUtr,
                "adminNote" to cleanNote,
                "processedBy" to adminUid,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("sell_orders")
                .document(orderId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminSavePlatformConfig(
        usdtSellRateInr: Double,
        minUsdt: Double,
        maxUsdt: Double,
        trc20Address: String,
        bep20Address: String,
        polygonAddress: String,
        deskActive: Boolean,
        announcement: String
    ): Result<Unit> {
        val docPath = "platform_config/$PLATFORM_CONFIG_DOC_ID"
        return try {
            val adminUid = requireUserId()
            require(usdtSellRateInr > 0.0 && usdtSellRateInr <= 10000.0) {
                "Sell rate must be between ₹0.01 and ₹10,000."
            }
            require(minUsdt >= 1.0 && minUsdt <= 100000.0) { "Min USDT must be between 1 and 100,000." }
            require(maxUsdt >= minUsdt && maxUsdt <= 1000000.0) {
                "Max USDT must be at least Min USDT and up to 1,000,000."
            }
            val cleanTrc = trc20Address.trim()
            val cleanBep = bep20Address.trim()
            val cleanPoly = polygonAddress.trim()
            val cleanAnnouncement = announcement.trim()

            require(cleanTrc.length in 10..128) { "TRC-20 address must be 10–128 characters." }
            require(cleanBep.length in 10..128) { "BEP-20 address must be 10–128 characters." }
            require(cleanPoly.length in 10..128) { "Polygon address must be 10–128 characters." }
            require(cleanAnnouncement.length <= 300) { "Announcement must be 300 characters or less." }

            val docRef = db.collection("platform_config").document(PLATFORM_CONFIG_DOC_ID)
            val exists = docRef.get().await().exists()

            if (exists) {
                docRef.update(
                    mapOf(
                        "usdtSellRateInr" to usdtSellRateInr,
                        "minUsdt" to minUsdt,
                        "maxUsdt" to maxUsdt,
                        "trc20Address" to cleanTrc,
                        "bep20Address" to cleanBep,
                        "polygonAddress" to cleanPoly,
                        "deskActive" to deskActive,
                        "announcement" to cleanAnnouncement,
                        "updatedBy" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "usdtSellRateInr" to usdtSellRateInr,
                        "minUsdt" to minUsdt,
                        "maxUsdt" to maxUsdt,
                        "trc20Address" to cleanTrc,
                        "bep20Address" to cleanBep,
                        "polygonAddress" to cleanPoly,
                        "deskActive" to deskActive,
                        "announcement" to cleanAnnouncement,
                        "updatedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserStatus(
        targetUserId: String,
        kycStatus: KycStatus,
        accountStatus: AccountStatus
    ): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID cannot be blank." }
            db.collection("users")
                .document(targetUserId)
                .update(
                    mapOf(
                        "kycStatus" to kycStatus.code,
                        "accountStatus" to accountStatus.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminGrantAdminAccess(
        targetUserId: String,
        email: String,
        displayName: String
    ): Result<Unit> {
        val docPath = "admins/$targetUserId"
        return try {
            val adminUid = requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID cannot be blank." }
            val cleanEmail = email.trim()
            val cleanName = displayName.trim().ifEmpty { "Admin" }
            require(cleanEmail.length in 3..120) { "Valid email required." }

            db.collection("admins")
                .document(targetUserId)
                .set(
                    mapOf(
                        "email" to cleanEmail,
                        "displayName" to cleanName.take(80),
                        "grantedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminRevokeAdminAccess(targetUserId: String): Result<Unit> {
        val docPath = "admins/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "Target user ID cannot be blank." }
            db.collection("admins").document(targetUserId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
