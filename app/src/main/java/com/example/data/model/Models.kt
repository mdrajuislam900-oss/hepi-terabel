package com.example.data.model

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class UserRole(val label: String, val subtitle: String) {
    RIDER("Rider", "Book a Ride"),
    CAPTAIN("Captain", "Drive & Earn"),
    ADMIN("Admin", "Manage Platform")
}

data class FareRate(
    val vehicleType: VehicleType,
    val baseFare: Int,
    val perKmRate: Int
) {
    fun calculateFare(distanceKm: Double): Int =
        (baseFare + (distanceKm * perKmRate)).roundToInt()

    fun calculateDistanceCharge(distanceKm: Double): Int =
        (distanceKm * perKmRate).roundToInt()

    fun formulaText(): String = "₹$baseFare base + ₹$perKmRate/km"
}

enum class VehicleType(
    val displayName: String,
    val tagline: String,
    val baseFare: Int,
    val perKmRate: Int,
    val baseEtaMinutes: Int,
    val seats: String
) {
    BIKE("Bike Taxi", "Beat traffic fast", 20, 7, 2, "1 seat"),
    AUTO("Auto", "Everyday comfort", 30, 11, 3, "3 seats"),
    CAB("Cab", "AC private ride", 50, 15, 5, "4 seats");

    fun defaultFareRate(): FareRate = FareRate(this, baseFare, perKmRate)

    fun calculateFare(distanceKm: Double, rate: FareRate = defaultFareRate()): Int =
        rate.calculateFare(distanceKm)

    fun calculateDistanceCharge(distanceKm: Double, rate: FareRate = defaultFareRate()): Int =
        rate.calculateDistanceCharge(distanceKm)

    fun estimateEtaMinutes(distanceKm: Double): Int {
        return (baseEtaMinutes + (distanceKm * 0.4).roundToInt()).coerceIn(2, 12)
    }

    fun formulaText(rate: FareRate = defaultFareRate()): String = rate.formulaText()
}

val DEFAULT_FARE_RATES: Map<VehicleType, FareRate> =
    VehicleType.entries.associateWith { it.defaultFareRate() }

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI")
}

enum class RideStatus(val label: String) {
    SEARCHING("Searching"),
    ACCEPTED("Confirmed"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

data class Landmark(
    val id: String,
    val name: String,
    val area: String,
    val mapX: Float, // Normalized 0f..1f on mock map
    val mapY: Float, // Normalized 0f..1f on mock map
    val lat: Double = 12.9716,
    val lng: Double = 77.5946
)

val DEFAULT_LANDMARKS = listOf(
    Landmark("mg_road", "MG Road Metro", "Central", 0.24f, 0.36f, 12.9756, 77.6066),
    Landmark("indiranagar", "Indiranagar 100ft Rd", "East", 0.72f, 0.28f, 12.9784, 77.6408),
    Landmark("koramangala", "Koramangala BDA", "South", 0.56f, 0.72f, 12.9352, 77.6245),
    Landmark("hsr_layout", "HSR Sector 2", "South East", 0.78f, 0.76f, 12.9121, 77.6446),
    Landmark("central_stn", "Central Railway Stn", "West", 0.16f, 0.62f, 12.9781, 77.5697),
    Landmark("tech_park", "Cyber Tech Park", "North East", 0.84f, 0.18f, 13.0458, 77.6203),
    Landmark("city_mall", "Orion City Mall", "North", 0.44f, 0.20f, 13.0110, 77.5550),
    Landmark("airport_gate", "City Airport Gate", "North West", 0.18f, 0.19f, 13.1986, 77.7066)
)

fun resolveLandmark(query: String, fallbackIndex: Int = 0): Landmark {
    val trimmed = query.trim()
    val exact = DEFAULT_LANDMARKS.firstOrNull {
        it.name.equals(trimmed, ignoreCase = true) ||
            it.name.contains(trimmed, ignoreCase = true) && trimmed.length >= 3
    }
    if (exact != null) return exact

    if (trimmed.isEmpty()) {
        return DEFAULT_LANDMARKS[fallbackIndex % DEFAULT_LANDMARKS.size]
    }

    // Deterministic map coordinates for arbitrary user-typed locations
    val hash = abs(trimmed.lowercase().hashCode())
    val mx = 0.14f + ((hash % 72) / 100f)
    val my = 0.16f + (((hash / 73) % 68) / 100f)
    return Landmark(
        id = "custom_$hash",
        name = trimmed,
        area = "City Area",
        mapX = mx,
        mapY = my,
        lat = 12.90 + (my * 0.16),
        lng = 77.53 + (mx * 0.15)
    )
}

fun haversineDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lng2 - lng1)
    val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
        kotlin.math.cos(Math.toRadians(lat1)) *
        kotlin.math.cos(Math.toRadians(lat2)) *
        kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
    val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
    return earthRadiusKm * c
}

fun computeDistanceKm(pickup: Landmark, dropoff: Landmark): Double {
    if (pickup.name.equals(dropoff.name, ignoreCase = true)) return 1.2
    val haversineKm = haversineDistanceKm(pickup.lat, pickup.lng, dropoff.lat, dropoff.lng)
    val roadAdjusted = (haversineKm * 1.22).coerceIn(0.8, 120.0)
    return (roadAdjusted * 10.0).roundToInt() / 10.0
}

data class DemoCaptainProfile(
    val name: String,
    val phone: String,
    val rating: Double,
    val ridesCount: Int,
    val plateByVehicle: Map<VehicleType, String>
)

val DEMO_CAPTAINS = listOf(
    DemoCaptainProfile(
        name = "Arjun Mehta",
        phone = "9876543210",
        rating = 4.9,
        ridesCount = 1240,
        plateByVehicle = mapOf(
            VehicleType.BIKE to "KA 05 HT 4821",
            VehicleType.AUTO to "KA 03 AC 9042",
            VehicleType.CAB to "KA 01 MJ 7734"
        )
    ),
    DemoCaptainProfile(
        name = "Rohan Verma",
        phone = "9820112233",
        rating = 4.8,
        ridesCount = 875,
        plateByVehicle = mapOf(
            VehicleType.BIKE to "DL 04 SB 2290",
            VehicleType.AUTO to "DL 1R AA 5180",
            VehicleType.CAB to "DL 02 CB 6412"
        )
    ),
    DemoCaptainProfile(
        name = "Vikram Nair",
        phone = "9900445566",
        rating = 4.9,
        ridesCount = 1520,
        plateByVehicle = mapOf(
            VehicleType.BIKE to "MH 12 RT 3019",
            VehicleType.AUTO to "MH 14 AU 6741",
            VehicleType.CAB to "MH 02 CA 1188"
        )
    )
)

fun generateRideOtp(): String = (1000..9999).random().toString()

fun generateVehicleNumber(vehicleType: VehicleType): String {
    val num = (1000..9999).random()
    return when (vehicleType) {
        VehicleType.BIKE -> "HT 05 BK $num"
        VehicleType.AUTO -> "HT 03 AU $num"
        VehicleType.CAB -> "HT 01 CB $num"
    }
}

const val DEFAULT_COMMISSION_PERCENT = 10.0
const val DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT = 5.0
const val DEFAULT_ADMIN_UPI_ID = "6294363152@slc"
const val DEFAULT_MERCHANT_NAME = "Hepi Terabel"

fun roundToTwoDecimals(value: Double): Double =
    (value * 100.0).roundToInt() / 100.0

fun formatRupee(amount: Double): String {
    val rounded = roundToTwoDecimals(amount)
    val absVal = abs(rounded)
    val sign = if (rounded < -0.004) "-" else ""
    return if (abs(absVal - absVal.roundToInt()) < 0.005) {
        "$sign₹${absVal.roundToInt()}"
    } else {
        "$sign₹${String.format(java.util.Locale.US, "%.2f", absVal)}"
    }
}

fun formatPercent(percent: Double): String {
    val rounded = roundToTwoDecimals(percent)
    return if (abs(rounded - rounded.roundToInt()) < 0.005) {
        "${rounded.roundToInt()}%"
    } else {
        "${String.format(java.util.Locale.US, "%.1f", rounded)}%"
    }
}

data class RideCommissionBreakdown(
    val commissionPercent: Double,
    val commissionAmount: Double,
    val netEarning: Double
)

fun calculateRideCommission(fareAmount: Int, commissionPercent: Double): RideCommissionBreakdown {
    val safePct = commissionPercent.coerceIn(0.0, 90.0)
    val comm = roundToTwoDecimals(fareAmount * (safePct / 100.0))
    val net = roundToTwoDecimals((fareAmount - comm).coerceAtLeast(0.0))
    return RideCommissionBreakdown(
        commissionPercent = safePct,
        commissionAmount = comm,
        netEarning = net
    )
}

data class CaptainWalletBreakdown(
    val captainPhone: String,
    val cashRideCount: Int = 0,
    val cashCollected: Double = 0.0,
    val cashCommission: Double = 0.0,
    val upiRideCount: Int = 0,
    val upiCollected: Double = 0.0,
    val upiCommission: Double = 0.0,
    val alreadyWithdrawnPaid: Double = 0.0,
    val pendingWithdrawalAmount: Double = 0.0
) {
    val totalRides: Int get() = cashRideCount + upiRideCount
    val totalCollected: Double get() = roundToTwoDecimals(cashCollected + upiCollected)
    val totalCommission: Double get() = roundToTwoDecimals(cashCommission + upiCommission)
    val upiNetEarned: Double get() = roundToTwoDecimals((upiCollected - upiCommission).coerceAtLeast(0.0))
    val totalNetEarned: Double get() = roundToTwoDecimals((totalCollected - totalCommission).coerceAtLeast(0.0))
    val withdrawnOrPending: Double get() = roundToTwoDecimals(alreadyWithdrawnPaid + pendingWithdrawalAmount)
    /**
     * Exact formula requested:
     * (Total UPI Net Earnings) - (Total Admin Commission on Cash Rides) - (Already Withdrawn/Pending Amount)
     */
    val rawAvailableBalance: Double
        get() = roundToTwoDecimals(upiNetEarned - cashCommission - withdrawnOrPending)
    val netAvailableBalance: Double
        get() = rawAvailableBalance.coerceAtLeast(0.0)
    val cashCommissionDueToAdmin: Double
        get() = if (rawAvailableBalance < 0.0) roundToTwoDecimals(-rawAvailableBalance) else 0.0
}

data class RideChatMessage(
    val id: String,
    val rideId: String,
    val senderRole: String, // "rider" | "captain"
    val text: String,
    val timestamp: Long
) {
    val isFromCaptain: Boolean
        get() = senderRole.equals("captain", ignoreCase = true)
}

val CAPTAIN_QUICK_CHAT_REPLIES: List<String> = listOf(
    "Ami chole esechi",
    "2 minute wait korun",
    "Kothay achen?"
)

val RIDER_QUICK_CHAT_REPLIES: List<String> = listOf(
    "Aschi, 1 min",
    "Main road-e achi",
    "Ektu age ese daraan"
)
