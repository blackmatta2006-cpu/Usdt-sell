package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountStatus
import com.example.data.AdminRecord
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.KycStatus
import com.example.data.OrderStatus
import com.example.data.PayoutMethod
import com.example.data.PayoutType
import com.example.data.PlatformConfig
import com.example.data.SellOrder
import com.example.data.SwapDeskRepository
import com.example.data.UiState
import com.example.data.UsdtNetwork
import com.example.data.UserProfile
import com.example.data.friendlyFirestoreErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SwapDeskViewModel(
    private val repository: SwapDeskRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val isEmailVerified: Boolean
) : ViewModel() {

    private val isBootstrappedAdmin: Boolean =
        currentUserEmail.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && isEmailVerified

    val isAdmin: StateFlow<Boolean> = if (isBootstrappedAdmin) {
        MutableStateFlow(true).asStateFlow()
    } else {
        repository.observeIsAdminDoc(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Admin doc check failed, defaulting to false", firestoreError ?: error)
                emit(false)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)
    }

    val platformConfig: StateFlow<UiState<PlatformConfig>> =
        repository.observePlatformConfig().toUiStateFlow("Failed to load live USDT rate")

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("Failed to load account profile")

    val payoutMethods: StateFlow<UiState<List<PayoutMethod>>> =
        repository.observePayoutMethods(currentUserId).toUiStateFlow("Failed to load payout methods")

    val myOrders: StateFlow<UiState<List<SellOrder>>> =
        repository.observeUserSellOrders(currentUserId).toUiStateFlow("Failed to load your orders")

    // Admin streams are ONLY attached when isAdmin emits true (zero unauthorized queries)
    val allOrders: StateFlow<UiState<List<SellOrder>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllSellOrders().asUiState("Failed to load all sell orders")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allUsers: StateFlow<UiState<List<UserProfile>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllUsers().asUiState("Failed to load registered users")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allAdmins: StateFlow<UiState<List<AdminRecord>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAdmins().asUiState("Failed to load admin list")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _lastCreatedOrderId = MutableStateFlow<String?>(null)
    val lastCreatedOrderId: StateFlow<String?> = _lastCreatedOrderId.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearLastCreatedOrderId() {
        _lastCreatedOrderId.value = null
    }

    fun completeSignUp(
        fullName: String,
        phone: String,
        referralCode: String?,
        initialUpiId: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val profileResult = repository.createUserProfile(
                fullName = fullName,
                email = currentUserEmail.ifBlank { "user@swapdesk.app" },
                phone = phone,
                referralCode = referralCode
            )
            profileResult.fold(
                onSuccess = {
                    val cleanUpi = initialUpiId?.trim()
                    if (!cleanUpi.isNullOrBlank() && cleanUpi.contains("@")) {
                        repository.addPayoutMethod(
                            methodType = PayoutType.UPI,
                            label = "Primary UPI",
                            holderName = fullName.trim(),
                            upiId = cleanUpi,
                            bankName = null,
                            accountNumber = null,
                            ifscCode = null,
                            primaryMethod = true
                        )
                    }
                    _feedbackMessage.value = "Account activated! Welcome to SwapDesk."
                },
                onFailure = { error ->
                    _feedbackMessage.value = friendlyFirestoreErrorMessage(
                        error,
                        "Unable to complete sign up."
                    )
                }
            )
            _isBusy.value = false
        }
    }

    fun updateProfileContact(fullName: String, phone: String, referralCode: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateUserProfileContact(fullName, phone, referralCode).fold(
                onSuccess = { _feedbackMessage.value = "Profile updated." },
                onFailure = { err ->
                    _feedbackMessage.value = friendlyFirestoreErrorMessage(err, "Failed to update profile.")
                }
            )
            _isBusy.value = false
        }
    }

    fun addPayoutMethod(
        methodType: PayoutType,
        label: String,
        holderName: String,
        upiId: String?,
        bankName: String?,
        accountNumber: String?,
        ifscCode: String?,
        primaryMethod: Boolean,
        onAdded: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addPayoutMethod(
                methodType = methodType,
                label = label,
                holderName = holderName,
                upiId = upiId,
                bankName = bankName,
                accountNumber = accountNumber,
                ifscCode = ifscCode,
                primaryMethod = primaryMethod
            ).fold(
                onSuccess = {
                    _feedbackMessage.value = "Payout account saved."
                    onAdded()
                },
                onFailure = { err ->
                    _feedbackMessage.value = friendlyFirestoreErrorMessage(err, "Could not save payout account.")
                }
            )
            _isBusy.value = false
        }
    }

    fun deletePayoutMethod(methodId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deletePayoutMethod(methodId).fold(
                onSuccess = { _feedbackMessage.value = "Payout account removed." },
                onFailure = { err ->
                    _feedbackMessage.value = friendlyFirestoreErrorMessage(err, "Could not delete payout account.")
                }
            )
            _isBusy.value = false
        }
    }

    fun submitSellOrder(
        profile: UserProfile,
        config: PlatformConfig,
        amountUsdt: Double,
        network: UsdtNetwork,
        txHash: String,
        payoutMethod: PayoutMethod,
        userNote: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createSellOrder(
                profile = profile,
                config = config,
                amountUsdt = amountUsdt,
                network = network,
                txHash = txHash,
                payoutMethod = payoutMethod,
                userNote = userNote
            ).fold(
                onSuccess = { orderId ->
                    _lastCreatedOrderId.value = orderId
                    _feedbackMessage.value = "Sell order submitted! Admin will verify your TXID shortly."
                    onSuccess()
                },
                onFailure = { err ->
                    _feedbackMessage.value = friendlyFirestoreErrorMessage(err, "Order submission failed.")
                }
            )
            _isBusy.value = false
        }
    }

    fun cancelOwnOrder(orderId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.cancelOwnOrder(orderId).fold(
                onSuccess = { _feedbackMessage.value = "Order cancelled." },
                onFailure = { err ->
                    _feedbackMessage.value = friendlyFirestoreErrorMessage(err, "Unable to cancel order.")
                }
            )
            _isBusy.value = false
        }
    }

    fun adminUpdateOrderStatus(
        orderId: String,
        newStatus: OrderStatus,
        utrNumber: String?,
        adminNote: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminUpdateOrderStatus(orderId, newStatus, utrNumber, adminNote).fold(
                onSuccess = {
                    _feedbackMessage.value = "Order marked ${newStatus.label}."
                    onDone()
                },
                onFailure = { err ->
                    _feedbackMessage.value = friendlyFirestoreErrorMessage(err, "Failed to update order.")
                }
            )
            _isBusy.value = false
        }
    }

    fun adminSavePlatformConfig(
        usdtSellRateInr: Double,
        minUsdt: Double,
        maxUsdt: Double,
        trc20Address: String,
        bep20Address: String,
        polygonAddress: String,
        deskActive: Boolean,
        announcement: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSavePlatformConfig(
                usdtSellRateInr = usdtSellRateInr,
                minUsdt = minUsdt,
                maxUsdt = maxUsdt,
                trc20Address = trc20Address,
                bep20Address = bep20Address,
                polygonAddress = polygonAddress,
                deskActive = deskActive,
                announcement = announcement
            ).fold(
                onSuccess = { _feedbackMessage.value = "Live exchange rate & wallet config published!" },
                onFailure = { err ->
                    _feedbackMessage.value = friendlyFirestoreErrorMessage(err, "Failed to save config.")
                }
            )
            _isBusy.value = false
        }
    }

    fun adminUpdateUserStatus(
        targetUserId: String,
        kycStatus: KycStatus,
        accountStatus: AccountStatus
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminUpdateUserStatus(targetUserId, kycStatus, accountStatus).fold(
                onSuccess = { _feedbackMessage.value = "User status updated." },
                onFailure = { err ->
                    _feedbackMessage.value = friendlyFirestoreErrorMessage(err, "Failed to update user status.")
                }
            )
            _isBusy.value = false
        }
    }

    fun adminGrantAdminAccess(user: UserProfile) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminGrantAdminAccess(user.userId, user.email, user.fullName).fold(
                onSuccess = { _feedbackMessage.value = "${user.fullName} granted Admin access." },
                onFailure = { err ->
                    _feedbackMessage.value = friendlyFirestoreErrorMessage(err, "Failed to grant admin access.")
                }
            )
            _isBusy.value = false
        }
    }

    fun adminRevokeAdminAccess(targetUserId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminRevokeAdminAccess(targetUserId).fold(
                onSuccess = { _feedbackMessage.value = "Admin access revoked." },
                onFailure = { err ->
                    _feedbackMessage.value = friendlyFirestoreErrorMessage(err, "Failed to revoke admin access.")
                }
            )
            _isBusy.value = false
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): StateFlow<UiState<T>> =
        asUiState(fallbackMessage).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private fun <T> Flow<T>.asUiState(fallbackMessage: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMessage, rootError)
                emit(UiState.Error(friendlyFirestoreErrorMessage(rootError, fallbackMessage)))
            }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "SwapDeskVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
