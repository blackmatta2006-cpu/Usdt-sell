package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "blackmatta2006@gmail.com"
const val PLATFORM_CONFIG_DOC_ID = "exchange_rates"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UsdtNetwork(val code: String, val displayName: String, val feeNote: String) {
    TRC20("TRC20", "TRC-20 (Tron)", "~1 USDT network fee • Fast"),
    BEP20("BEP20", "BEP-20 (BSC)", "Low fee • 1-2 min confirm"),
    POLYGON("POLYGON", "Polygon (MATIC)", "Ultra-low fee • Fast");

    companion object {
        fun fromCode(raw: String): UsdtNetwork =
            entries.firstOrNull { it.code == raw } ?: TRC20
    }
}

enum class PayoutType(val code: String, val label: String) {
    UPI("UPI", "UPI Instant"),
    BANK("BANK", "Bank Transfer (IMPS/NEFT)");

    companion object {
        fun fromCode(raw: String): PayoutType =
            entries.firstOrNull { it.code == raw } ?: UPI
    }
}

enum class OrderStatus(val code: String, val label: String) {
    PENDING("PENDING", "Pending"),
    VERIFYING("VERIFYING", "Verifying"),
    PAID("PAID", "Paid"),
    REJECTED("REJECTED", "Rejected"),
    CANCELLED("CANCELLED", "Cancelled");

    companion object {
        fun fromCode(raw: String): OrderStatus =
            entries.firstOrNull { it.code == raw } ?: PENDING
    }
}

enum class KycStatus(val code: String, val label: String) {
    PENDING("PENDING", "KYC Pending"),
    VERIFIED("VERIFIED", "KYC Verified"),
    REJECTED("REJECTED", "KYC Rejected");

    companion object {
        fun fromCode(raw: String): KycStatus =
            entries.firstOrNull { it.code == raw } ?: PENDING
    }
}

enum class AccountStatus(val code: String, val label: String) {
    ACTIVE("ACTIVE", "Active"),
    FROZEN("FROZEN", "Frozen");

    companion object {
        fun fromCode(raw: String): AccountStatus =
            entries.firstOrNull { it.code == raw } ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "",
    val usdtSellRateInr: Double = 89.50,
    val minUsdt: Double = 10.0,
    val maxUsdt: Double = 50000.0,
    val trc20Address: String = "TXYZopYRdj2D9XRtbG411XZZ3kM5VkAeBf",
    val bep20Address: String = "0x71C7656EC7ab88b098defB751B7401B5f6d8976F",
    val polygonAddress: String = "0x71C7656EC7ab88b098defB751B7401B5f6d8976F",
    val deskActive: Boolean = true,
    val announcement: String = "24x7 Instant INR Settlements via UPI & IMPS. Zero hidden fees.",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun addressFor(network: UsdtNetwork): String = when (network) {
        UsdtNetwork.TRC20 -> trc20Address
        UsdtNetwork.BEP20 -> bep20Address
        UsdtNetwork.POLYGON -> polygonAddress
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val referralCode: String = "",
    val kycStatus: String = KycStatus.PENDING.code,
    val accountStatus: String = AccountStatus.ACTIVE.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedKyc(): KycStatus = KycStatus.fromCode(kycStatus)
    fun resolvedAccountStatus(): AccountStatus = AccountStatus.fromCode(accountStatus)
}

@Keep
@IgnoreExtraProperties
data class PayoutMethod(
    @DocumentId val id: String = "",
    val userId: String = "",
    val methodType: String = PayoutType.UPI.code,
    val label: String = "",
    val holderName: String = "",
    val upiId: String = "",
    val bankName: String = "",
    val accountNumber: String = "",
    val ifscCode: String = "",
    val primaryMethod: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): PayoutType = PayoutType.fromCode(methodType)

    fun formattedSummary(): String = when (resolvedType()) {
        PayoutType.UPI -> upiId
        PayoutType.BANK -> {
            val masked = if (accountNumber.length > 4) {
                "••••${accountNumber.takeLast(4)}"
            } else {
                accountNumber
            }
            "$bankName • $masked • $ifscCode"
        }
    }

    fun fullAdminSummary(): String = when (resolvedType()) {
        PayoutType.UPI -> "UPI: $upiId"
        PayoutType.BANK -> "$bankName | A/C: $accountNumber | IFSC: $ifscCode"
    }
}

@Keep
@IgnoreExtraProperties
data class SellOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val userEmail: String = "",
    val amountUsdt: Double = 0.0,
    val rateInr: Double = 0.0,
    val totalInr: Double = 0.0,
    val network: String = UsdtNetwork.TRC20.code,
    val depositAddress: String = "",
    val txHash: String = "",
    val payoutType: String = PayoutType.UPI.code,
    val payoutSummary: String = "",
    val payoutHolderName: String = "",
    val userNote: String = "",
    val status: String = OrderStatus.PENDING.code,
    val utrNumber: String = "",
    val adminNote: String = "",
    val processedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedStatus(): OrderStatus = OrderStatus.fromCode(status)
    fun resolvedNetwork(): UsdtNetwork = UsdtNetwork.fromCode(network)
    fun resolvedPayoutType(): PayoutType = PayoutType.fromCode(payoutType)
}
