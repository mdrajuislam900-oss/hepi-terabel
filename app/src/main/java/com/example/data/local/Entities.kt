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
    val defaultPayment: String = PaymentMethod.UPI.name,
    val vehicleNumber: String = "",
    val isBlocked: Boolean = false,
    val earnings: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isApproved: Boolean
        get() = !isBlocked

    fun userRole(): UserRole = runCatching { UserRole.valueOf(role) }.getOrDefault(UserRole.RIDER)
    fun paymentPref(): PaymentMethod =
        runCatching { PaymentMethod.valueOf(defaultPayment) }.getOrDefault(PaymentMethod.UPI)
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
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
) {
    fun vehicle(): VehicleType =
        runCatching { VehicleType.valueOf(vehicleType) }.getOrDefault(VehicleType.BIKE)

    fun payment(): PaymentMethod =
        runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.CASH)

    fun rideStatus(): RideStatus =
        runCatching { RideStatus.valueOf(status) }.getOrDefault(RideStatus.SEARCHING)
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
