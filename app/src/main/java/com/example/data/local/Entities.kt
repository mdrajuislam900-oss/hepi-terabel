package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.PaymentMethod
import com.example.data.model.RideStatus
import com.example.data.model.UserRole
import com.example.data.model.VehicleType

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val phone: String,
    val name: String,
    val role: String, // UserRole.name
    val defaultPayment: String = PaymentMethod.CASH.name,
    val vehicleNumber: String = "",
    val vehicleType: String = "", // VehicleType.name (BIKE | AUTO | CAB)
    val profilePhotoBase64: String = "",
    val isOnline: Boolean = false,
    val liveLat: Double? = null,
    val liveLng: Double? = null,
    val locationUpdatedAt: Long = 0L,
    val isBlocked: Boolean = false,
    val earnings: Int = 0,
    val distributorId: String = "",
    val loginPin: String = "",
    val uid: String = "",
    val email: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isApproved: Boolean
        get() = !isBlocked

    fun userRole(): UserRole = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.RIDER)
    fun paymentPref(): PaymentMethod =
        runCatching { PaymentMethod.valueOf(defaultPayment) }.getOrDefault(PaymentMethod.CASH)
    fun vehicleTypeEnum(): VehicleType? =
        vehicleType.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { VehicleType.valueOf(raw.uppercase()) }.getOrNull()
        }
}

@Entity(tableName = "rides")
data class RideEntity(
    @PrimaryKey val id: String,
    val riderName: String,
    val riderPhone: String,
    val captainName: String?,
    val captainPhone: String?,
    val captainRating: Double,
    val vehicleNumber: String?,
    val pickupName: String,
    val dropoffName: String,
    val pickupX: Float,
    val pickupY: Float,
    val dropoffX: Float,
    val dropoffY: Float,
    val pickupLat: Double = 12.9756,
    val pickupLng: Double = 77.6066,
    val dropoffLat: Double = 12.9352,
    val dropoffLng: Double = 77.6245,
    val vehicleType: String, // VehicleType.name
    val distanceKm: Double,
    val fareAmount: Int,
    val baseFare: Int,
    val distanceCharge: Int,
    val paymentMethod: String, // PaymentMethod.name
    val otp: String,
    val status: String, // RideStatus.name
    val createdByRole: String, // UserRole.name
    val isSimulated: Boolean = false,
    val commissionPercentApplied: Double = 0.0,
    val commissionAmount: Double = 0.0,
    val netEarning: Double = 0.0,
    val upiUtrNumber: String = "",
    val paymentStatus: String = PAYMENT_STATUS_PENDING, // pending_confirmation | paid
    val captainLiveLat: Double? = null,
    val captainLiveLng: Double? = null,
    val captainLocUpdatedAt: Long = 0L,
    val riderLiveLat: Double? = null,
    val riderLiveLng: Double? = null,
    val riderLocUpdatedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
) {
    fun vehicle(): VehicleType =
        runCatching { VehicleType.valueOf(vehicleType) }.getOrDefault(VehicleType.BIKE)

    fun payment(): PaymentMethod =
        runCatching { PaymentMethod.valueOf(paymentMethod.uppercase()) }.getOrDefault(PaymentMethod.CASH)

    fun rideStatus(): RideStatus =
        runCatching { RideStatus.valueOf(status) }.getOrDefault(RideStatus.SEARCHING)

    fun isPaymentPaid(): Boolean =
        paymentStatus.equals(PAYMENT_STATUS_PAID, ignoreCase = true) ||
            paymentStatus.equals(PAYMENT_STATUS_VERIFIED, ignoreCase = true)

    fun isPaymentVerified(): Boolean = isPaymentPaid()

    companion object {
        const val PAYMENT_STATUS_PENDING = "pending_confirmation"
        const val PAYMENT_STATUS_PAID = "paid"
        const val PAYMENT_STATUS_VERIFIED = "verified"
    }
}

@Entity(tableName = "captain_session")
data class CaptainSessionEntity(
    @PrimaryKey val id: Int = 1,
    val isOnline: Boolean = false,
    val lastOnlineStartMs: Long? = null,
    val accumulatedOnlineMsToday: Long = 0L,
    val dayKey: String = ""
)

@Entity(tableName = "fare_rates")
data class FareRateEntity(
    @PrimaryKey val vehicleType: String, // VehicleType.name
    val baseFare: Int,
    val perKmRate: Int,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun type(): VehicleType =
        runCatching { VehicleType.valueOf(vehicleType) }.getOrDefault(VehicleType.BIKE)
}

@Entity(tableName = "captain_kyc")
data class CaptainKycEntity(
    @PrimaryKey val phone: String,
    val fullName: String = "",
    val vehicleType: String = VehicleType.BIKE.name,
    val vehicleNumber: String = "",
    val aadhaarNumber: String = "",
    val aadhaarFrontBase64: String = "",
    val aadhaarBackBase64: String = "",
    val dlNumber: String = "",
    val dlPhotoBase64: String = "",
    val rcNumber: String = "",
    val rcPhotoBase64: String = "",
    val selfieBase64: String = "",
    val personalDone: Boolean = false,
    val aadhaarDone: Boolean = false,
    val dlDone: Boolean = false,
    val rcDone: Boolean = false,
    val selfieDone: Boolean = false,
    val kycStatus: String = STATUS_NOT_SUBMITTED, // not_submitted | pending | approved | rejected
    val rejectionReason: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun completedStepsCount(): Int =
        listOf(personalDone, aadhaarDone, dlDone, rcDone, selfieDone).count { it }

    fun vehicle(): VehicleType =
        runCatching { VehicleType.valueOf(vehicleType.uppercase()) }.getOrDefault(VehicleType.BIKE)

    companion object {
        const val STATUS_NOT_SUBMITTED = "not_submitted"
        const val STATUS_PENDING = "pending"
        const val STATUS_APPROVED = "approved"
        const val STATUS_REJECTED = "rejected"
    }
}

@Entity(tableName = "platform_settings")
data class PlatformSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val commissionPercent: Double = 10.0,
    val defaultDistributorCommissionPercent: Double = 5.0,
    val adminUpiId: String = "6294363152@slc",
    val merchantName: String = "Hepi Terabel",
    val updatedAt: Long = 1L
)

@Entity(tableName = "withdrawals")
data class WithdrawalEntity(
    @PrimaryKey val id: String,
    val captainPhone: String,
    val captainName: String,
    val amount: Double,
    val upiId: String,
    val payoutMethod: String = METHOD_UPI, // UPI | Bank
    val payoutDetails: String = "",
    val status: String = STATUS_PENDING, // pending | paid | rejected
    val adminCommissionDeducted: Double = 0.0,
    val upiNetEarnedSnapshot: Double = 0.0,
    val cashCommissionSnapshot: Double = 0.0,
    val requestedAt: Long = System.currentTimeMillis(),
    val processedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val STATUS_PENDING = "pending"
        const val STATUS_PAID = "paid"
        const val STATUS_REJECTED = "rejected"
        const val METHOD_UPI = "UPI"
        const val METHOD_BANK = "Bank"
    }
}

@Entity(tableName = "distributors")
data class DistributorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val area: String,
    val username: String,
    val password: String,
    val status: String = STATUS_ACTIVE, // active | inactive
    val commissionRate: Double? = null, // null = use global default Distributor Commission %
    val walletBalance: Double = 0.0,
    val totalEarned: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isActive: Boolean
        get() {
            val normalized = status.trim().lowercase()
            return normalized == STATUS_ACTIVE ||
                normalized == "approved" ||
                normalized == "enabled" ||
                normalized == "verified" ||
                normalized == "live" ||
                normalized == "true" ||
                normalized == "1" ||
                normalized == "yes" ||
                normalized == "on"
        }

    fun effectiveCommissionRate(globalDefault: Double): Double =
        (commissionRate ?: globalDefault).coerceIn(0.0, 50.0)

    companion object {
        const val STATUS_ACTIVE = "active"
        const val STATUS_INACTIVE = "inactive"
    }
}

@Entity(tableName = "distributor_earnings")
data class DistributorEarningEntity(
    @PrimaryKey val id: String, // "${distributorId}_${rideId}"
    val distributorId: String,
    val rideId: String,
    val captainName: String,
    val rideFare: Int,
    val commissionRate: Double,
    val commissionAmount: Double,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "distributor_withdrawals")
data class DistributorWithdrawalEntity(
    @PrimaryKey val id: String,
    val distributorId: String,
    val distributorName: String,
    val amount: Double,
    val upiId: String,
    val status: String = STATUS_PENDING, // Pending | Paid | Rejected
    val requestedAt: Long = System.currentTimeMillis(),
    val paidAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val STATUS_PENDING = "Pending"
        const val STATUS_PAID = "Paid"
        const val STATUS_REJECTED = "Rejected"
    }
}

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String,
    val reporterRole: String, // "Rider" | "Captain"
    val reporterId: String,
    val reporterName: String,
    val reporterPhone: String,
    val targetRole: String, // "Distributor" | "Admin"
    val distributorId: String = "",
    val subject: String,
    val message: String,
    val status: String = STATUS_OPEN, // "Open" | "Forwarded" | "Resolved"
    val assignedTo: String = ROLE_DISTRIBUTOR, // "Distributor" | "Admin"
    val resolutionNote: String = "",
    val forwardedByDistributorId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isResolved: Boolean
        get() = status.equals(STATUS_RESOLVED, ignoreCase = true)

    val isForwarded: Boolean
        get() = status.equals(STATUS_FORWARDED, ignoreCase = true)

    companion object {
        const val ROLE_RIDER = "Rider"
        const val ROLE_CAPTAIN = "Captain"
        const val ROLE_DISTRIBUTOR = "Distributor"
        const val ROLE_ADMIN = "Admin"

        const val STATUS_OPEN = "Open"
        const val STATUS_FORWARDED = "Forwarded"
        const val STATUS_RESOLVED = "Resolved"
    }
}
