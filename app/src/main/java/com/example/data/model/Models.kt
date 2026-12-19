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
    val mapY: Float  // Normalized 0f..1f on mock map
)

val DEFAULT_LANDMARKS = listOf(
    Landmark("mg_road", "MG Road Metro", "Central", 0.24f, 0.36f),
    Landmark("indiranagar", "Indiranagar 100ft Rd", "East", 0.72f, 0.28f),
    Landmark("koramangala", "Koramangala BDA", "South", 0.56f, 0.72f),
    Landmark("hsr_layout", "HSR Sector 2", "South East", 0.78f, 0.76f),
    Landmark("central_stn", "Central Railway Stn", "West", 0.16f, 0.62f),
    Landmark("tech_park", "Cyber Tech Park", "North East", 0.84f, 0.18f),
    Landmark("city_mall", "Orion City Mall", "North", 0.44f, 0.20f),
    Landmark("airport_gate", "City Airport Gate", "North West", 0.18f, 0.19f)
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
        mapY = my
    )
}

fun computeDistanceKm(pickup: Landmark, dropoff: Landmark): Double {
    if (pickup.name.equals(dropoff.name, ignoreCase = true)) return 1.2
    val raw = hypot((dropoff.mapX - pickup.mapX).toDouble(), (dropoff.mapY - pickup.mapY).toDouble())
    // Map unit distance into realistic city km range (1.4 km – 16.5 km)
    val scaled = (raw * 17.5).coerceIn(1.4, 16.5)
    return (scaled * 10.0).roundToInt() / 10.0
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
