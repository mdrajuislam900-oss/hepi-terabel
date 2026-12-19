package com.example.data.remote

import com.example.data.local.CaptainKycEntity
import com.example.data.local.FareRateEntity
import com.example.data.local.PlatformSettingsEntity
import com.example.data.local.RideEntity
import com.example.data.local.UserEntity
import com.example.data.local.WithdrawalEntity
import com.example.data.model.DEFAULT_ADMIN_UPI_ID
import com.example.data.model.DEFAULT_COMMISSION_PERCENT
import com.example.data.model.DEFAULT_MERCHANT_NAME
import com.example.data.model.PaymentMethod
import com.example.data.model.RideStatus
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class CloudSyncStatus(val label: String) {
    CONNECTING("Connecting…"),
    CONNECTED("Firebase Live"),
    PERMISSION_DENIED("RTDB Locked (401/403)"),
    OFFLINE("Offline (Local Cache)")
}

data class CloudSyncState(
    val status: CloudSyncStatus = CloudSyncStatus.CONNECTING,
    val lastSyncedAtMs: Long? = null,
    val errorDetail: String? = null
)

data class RemoteSnapshot(
    val users: List<UserEntity>,
    val kycs: List<CaptainKycEntity>,
    val rides: List<RideEntity>,
    val fareRates: List<FareRateEntity>,
    val settings: PlatformSettingsEntity?,
    val withdrawals: List<WithdrawalEntity>
)

sealed class FetchResult<out T> {
    data class Success<T>(val data: T) : FetchResult<T>()
    data class PermissionDenied(val code: Int) : FetchResult<Nothing>()
    data class Failure(val message: String) : FetchResult<Nothing>()
}

/**
 * Firebase Realtime Database REST Client matching the exact schema:
 *  - /fares/{bike|auto|cab}    -> { baseFare, perKm, vehicleType, updatedAt }
 *  - /users/{userId}           -> { name, phone, role, vehicleNumber, isApproved, earnings, kyc: {...}, updatedAt }
 *  - /rides/{rideId}           -> { id, status (searching|accepted|ongoing|completed|cancelled),
 *                                   pickup, drop, distanceKm, fare, paymentMethod, otp,
 *                                   riderName, riderPhone, captainName, captainPhone, vehicleNumber, ... }
 */
class FirebaseRtdbClient(
    private val baseUrl: String = DEFAULT_RTDB_URL
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun endpoint(path: String): String =
        "${baseUrl.trimEnd('/')}/${path.trimStart('/')}.json"

    suspend fun fetchAll(): FetchResult<RemoteSnapshot> = withContext(Dispatchers.IO) {
        try {
            val usersResult = getJson("users")
            if (usersResult is FetchResult.PermissionDenied) return@withContext usersResult
            if (usersResult is FetchResult.Failure) return@withContext usersResult

            val ridesResult = getJson("rides")
            if (ridesResult is FetchResult.PermissionDenied) return@withContext ridesResult
            if (ridesResult is FetchResult.Failure) return@withContext ridesResult

            val faresResult = getJson("fares")
            if (faresResult is FetchResult.PermissionDenied) return@withContext faresResult
            if (faresResult is FetchResult.Failure) return@withContext faresResult

            val settingsResult = getJson("settings")
            if (settingsResult is FetchResult.PermissionDenied) return@withContext settingsResult
            if (settingsResult is FetchResult.Failure) return@withContext settingsResult

            val withdrawalsResult = getJson("withdrawals")
            if (withdrawalsResult is FetchResult.PermissionDenied) return@withContext withdrawalsResult
            if (withdrawalsResult is FetchResult.Failure) return@withContext withdrawalsResult

            val captainsResult = getJson("captains")
            val captainsObj = (captainsResult as? FetchResult.Success)?.data

            val (parsedUsers, kycs) = parseUsersAndKycs((usersResult as FetchResult.Success).data)
            val users = mergeCaptainsNode(parsedUsers, kycs, captainsObj)
            val rides = parseRides((ridesResult as FetchResult.Success).data)
            val rates = parseFareRates((faresResult as FetchResult.Success).data)
            val settings = parseSettings((settingsResult as FetchResult.Success).data)
            val withdrawals = parseWithdrawals((withdrawalsResult as FetchResult.Success).data)

            FetchResult.Success(
                RemoteSnapshot(
                    users = users,
                    kycs = kycs,
                    rides = rides,
                    fareRates = rates,
                    settings = settings,
                    withdrawals = withdrawals
                )
            )
        } catch (e: IOException) {
            FetchResult.Failure(e.message ?: "Network error")
        } catch (e: Exception) {
            FetchResult.Failure(e.message ?: "Unexpected sync error")
        }
    }

    suspend fun putUser(user: UserEntity): FetchResult<Unit> =
        // Use PATCH on /users/{phone} so nested /users/{phone}/kyc is never overwritten
        patchJson("users/${user.phone}", user.toJson())

    suspend fun putCaptainKyc(kyc: CaptainKycEntity): FetchResult<Unit> =
        putJson("users/${kyc.phone}/kyc", kyc.toJson())

    suspend fun patchCaptainApproval(phone: String, isApproved: Boolean, updatedAt: Long): FetchResult<Unit> =
        patchJson(
            "users/$phone",
            JSONObject().apply {
                put("isApproved", isApproved)
                put("updatedAt", updatedAt)
            }
        )

    suspend fun patchCaptainEarnings(phone: String, earnings: Int, updatedAt: Long): FetchResult<Unit> =
        patchJson(
            "users/$phone",
            JSONObject().apply {
                put("earnings", earnings)
                put("updatedAt", updatedAt)
            }
        )

    suspend fun putCaptainProfile(user: UserEntity, kycStatus: String): FetchResult<Unit> =
        patchJson(
            "captains/${user.phone}",
            JSONObject().apply {
                put("name", user.name)
                put("phone", user.phone)
                put("vehicleType", user.vehicleType.lowercase(Locale.US))
                put("vehicleNumber", user.vehicleNumber)
                put("profilePhotoBase64", user.profilePhotoBase64)
                put("isOnline", user.isOnline)
                put("isApproved", !user.isBlocked)
                put("kycStatus", kycStatus.lowercase(Locale.US))
                put("updatedAt", user.updatedAt)
            }
        )

    suspend fun patchCaptainOnlineStatus(phone: String, isOnline: Boolean, updatedAt: Long): FetchResult<Unit> =
        patchJson(
            "captains/$phone",
            JSONObject().apply {
                put("isOnline", isOnline)
                put("updatedAt", updatedAt)
            }
        )

    suspend fun patchCaptainLocation(
        phone: String,
        lat: Double,
        lng: Double,
        timestamp: Long,
        isOnline: Boolean
    ): FetchResult<Unit> {
        val locObj = JSONObject().apply {
            put("lat", lat)
            put("lng", lng)
            put("lastUpdated", timestamp)
        }
        return patchJson(
            "captains/$phone",
            JSONObject().apply {
                put("location", locObj)
                put("isOnline", isOnline)
                put("updatedAt", timestamp)
            }
        )
    }

    suspend fun patchRideCaptainLocation(
        rideId: String,
        lat: Double,
        lng: Double,
        timestamp: Long
    ): FetchResult<Unit> =
        putJson(
            "rides/$rideId/captainLocation",
            JSONObject().apply {
                put("lat", lat)
                put("lng", lng)
                put("lastUpdated", timestamp)
            }
        )

    suspend fun patchRideRiderLocation(
        rideId: String,
        lat: Double,
        lng: Double,
        timestamp: Long
    ): FetchResult<Unit> =
        putJson(
            "rides/$rideId/riderLocation",
            JSONObject().apply {
                put("lat", lat)
                put("lng", lng)
                put("lastUpdated", timestamp)
            }
        )

    suspend fun putRide(ride: RideEntity): FetchResult<Unit> =
        putJson("rides/${ride.id}", ride.toJson())

    suspend fun patchRidePaymentMethod(
        rideId: String,
        paymentMethod: PaymentMethod,
        updatedAt: Long
    ): FetchResult<Unit> =
        patchJson(
            "rides/$rideId",
            JSONObject().apply {
                put("paymentMethod", if (paymentMethod == PaymentMethod.CASH) "Cash" else "UPI")
                put("updatedAt", updatedAt)
            }
        )

    suspend fun putFareRate(rate: FareRateEntity): FetchResult<Unit> =
        putJson("fares/${rate.vehicleType.lowercase(Locale.US)}", rate.toJson())

    suspend fun putCommissionSettings(settings: PlatformSettingsEntity): FetchResult<Unit> =
        patchJson(
            "settings",
            JSONObject().apply {
                put("commissionPercent", settings.commissionPercent)
                put("commissionUpdatedAt", settings.updatedAt)
                put("updatedAt", settings.updatedAt)
            }
        )

    suspend fun putUpiSettings(settings: PlatformSettingsEntity): FetchResult<Unit> =
        patchJson(
            "settings",
            JSONObject().apply {
                put("adminUpiId", settings.adminUpiId)
                put("merchantName", settings.merchantName)
                put("upiUpdatedAt", settings.updatedAt)
                put("updatedAt", settings.updatedAt)
            }
        )

    suspend fun putAllSettings(settings: PlatformSettingsEntity): FetchResult<Unit> =
        patchJson(
            "settings",
            JSONObject().apply {
                put("commissionPercent", settings.commissionPercent)
                put("adminUpiId", settings.adminUpiId)
                put("merchantName", settings.merchantName)
                put("updatedAt", settings.updatedAt)
            }
        )

    suspend fun putWithdrawal(withdrawal: WithdrawalEntity): FetchResult<Unit> =
        putJson("withdrawals/${withdrawal.id}", withdrawal.toJson())

    private fun getJson(path: String): FetchResult<JSONObject?> {
        val request = Request.Builder()
            .url(endpoint(path))
            .get()
            .build()

        return client.newCall(request).execute().use { response ->
            when {
                response.code == 401 || response.code == 403 ->
                    FetchResult.PermissionDenied(response.code)
                !response.isSuccessful ->
                    FetchResult.Failure("HTTP ${response.code}")
                else -> {
                    val body = response.body?.string()?.trim().orEmpty()
                    if (body.isEmpty() || body == "null") {
                        FetchResult.Success(null)
                    } else {
                        FetchResult.Success(JSONObject(body))
                    }
                }
            }
        }
    }

    private suspend fun putJson(path: String, json: JSONObject): FetchResult<Unit> =
        writeJson(path, json, isPatch = false)

    private suspend fun patchJson(path: String, json: JSONObject): FetchResult<Unit> =
        writeJson(path, json, isPatch = true)

    private suspend fun writeJson(path: String, json: JSONObject, isPatch: Boolean): FetchResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val body = json.toString().toRequestBody(jsonMediaType)
                val builder = Request.Builder().url(endpoint(path))
                val request = if (isPatch) builder.patch(body).build() else builder.put(body).build()

                client.newCall(request).execute().use { response ->
                    when {
                        response.code == 401 || response.code == 403 ->
                            FetchResult.PermissionDenied(response.code)
                        !response.isSuccessful ->
                            FetchResult.Failure("HTTP ${response.code}")
                        else -> FetchResult.Success(Unit)
                    }
                }
            } catch (e: IOException) {
                FetchResult.Failure(e.message ?: "Network error")
            } catch (e: Exception) {
                FetchResult.Failure(e.message ?: "Write error")
            }
        }

    private fun parseUsersAndKycs(obj: JSONObject?): Pair<List<UserEntity>, List<CaptainKycEntity>> {
        if (obj == null) return emptyList<UserEntity>() to emptyList()
        val users = mutableListOf<UserEntity>()
        val kycs = mutableListOf<CaptainKycEntity>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = obj.optJSONObject(key) ?: continue
            val phone = item.optString("phone", key).ifBlank { key }
            val rawRole = item.optString("role", "rider").uppercase(Locale.US)
            val normalizedRole = runCatching { UserRole.valueOf(rawRole).name }.getOrDefault(UserRole.RIDER.name)

            val isBlocked = when {
                item.has("isApproved") -> !item.optBoolean("isApproved", true)
                item.has("isBlocked") -> item.optBoolean("isBlocked", false)
                else -> false
            }

            val locObj = item.optJSONObject("location")
            val liveLat = locObj?.let { if (it.has("lat") && !it.isNull("lat")) it.optDouble("lat") else null }
            val liveLng = locObj?.let { if (it.has("lng") && !it.isNull("lng")) it.optDouble("lng") else null }
            val locUpdated = locObj?.optLong("lastUpdated", 0L) ?: 0L

            users.add(
                UserEntity(
                    phone = phone,
                    name = item.optString("name", "Hepi User"),
                    role = normalizedRole,
                    defaultPayment = item.optString("defaultPayment", "UPI").uppercase(Locale.US),
                    vehicleNumber = item.optString("vehicleNumber", ""),
                    vehicleType = item.optString("vehicleType", "").uppercase(Locale.US),
                    profilePhotoBase64 = item.optString("profilePhotoBase64", ""),
                    isOnline = item.optBoolean("isOnline", false),
                    liveLat = liveLat,
                    liveLng = liveLng,
                    locationUpdatedAt = locUpdated,
                    isBlocked = isBlocked,
                    earnings = item.optInt("earnings", 0),
                    updatedAt = item.optLong("updatedAt", 0L)
                )
            )

            item.optJSONObject("kyc")?.let { kycObj ->
                kycs.add(parseKyc(phone, kycObj))
            }
        }
        return users to kycs
    }

    private fun mergeCaptainsNode(
        users: List<UserEntity>,
        kycs: List<CaptainKycEntity>,
        captainsObj: JSONObject?
    ): List<UserEntity> {
        val kycByPhone = kycs.associateBy { it.phone }
        val userMap = users.associateBy { it.phone }.toMutableMap()

        if (captainsObj != null) {
            val keys = captainsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val cap = captainsObj.optJSONObject(key) ?: continue
                val phone = cap.optString("phone", key).ifBlank { key }
                val existing = userMap[phone]
                val capVeh = cap.optString("vehicleType", "").uppercase(Locale.US)
                val capVehNum = cap.optString("vehicleNumber", "")
                val capPhoto = cap.optString("profilePhotoBase64", "")
                val capOnline = if (cap.has("isOnline")) cap.optBoolean("isOnline", false) else (existing?.isOnline ?: false)
                val locObj = cap.optJSONObject("location")
                val capLat = locObj?.let { if (it.has("lat") && !it.isNull("lat")) it.optDouble("lat") else null }
                val capLng = locObj?.let { if (it.has("lng") && !it.isNull("lng")) it.optDouble("lng") else null }
                val capLocTs = locObj?.optLong("lastUpdated", 0L) ?: 0L
                val capUpdatedAt = cap.optLong("updatedAt", 0L)

                if (existing != null) {
                    val useCapLoc = capLat != null && capLng != null && capLocTs >= existing.locationUpdatedAt
                    userMap[phone] = existing.copy(
                        vehicleType = capVeh.ifBlank { existing.vehicleType },
                        vehicleNumber = capVehNum.ifBlank { existing.vehicleNumber },
                        profilePhotoBase64 = capPhoto.ifBlank { existing.profilePhotoBase64 },
                        isOnline = capOnline,
                        liveLat = if (useCapLoc) capLat else existing.liveLat,
                        liveLng = if (useCapLoc) capLng else existing.liveLng,
                        locationUpdatedAt = if (useCapLoc) capLocTs else existing.locationUpdatedAt,
                        updatedAt = maxOf(existing.updatedAt, capUpdatedAt)
                    )
                }
            }
        }

        // Fill missing vehicleType from KYC if captain node didn't have it yet
        return userMap.values.map { u ->
            if (u.userRole() == UserRole.CAPTAIN && u.vehicleType.isBlank()) {
                val kyc = kycByPhone[u.phone]
                if (kyc != null && kyc.vehicleType.isNotBlank()) {
                    u.copy(vehicleType = kyc.vehicleType.uppercase(Locale.US))
                } else u
            } else u
        }
    }

    private fun parseKyc(phone: String, obj: JSONObject): CaptainKycEntity {
        val rawVehicle = obj.optString("vehicleType", "BIKE").uppercase(Locale.US)
        val vehicleName = runCatching { VehicleType.valueOf(rawVehicle).name }
            .getOrDefault(VehicleType.BIKE.name)
        return CaptainKycEntity(
            phone = phone,
            fullName = obj.optString("fullName", ""),
            vehicleType = vehicleName,
            vehicleNumber = obj.optString("vehicleNumber", ""),
            aadhaarNumber = obj.optString("aadhaarNumber", ""),
            aadhaarFrontBase64 = obj.optString("aadhaarFrontBase64", ""),
            aadhaarBackBase64 = obj.optString("aadhaarBackBase64", ""),
            dlNumber = obj.optString("dlNumber", ""),
            dlPhotoBase64 = obj.optString("dlPhotoBase64", ""),
            rcNumber = obj.optString("rcNumber", ""),
            rcPhotoBase64 = obj.optString("rcPhotoBase64", ""),
            selfieBase64 = obj.optString("selfieBase64", ""),
            personalDone = obj.optBoolean("personalDone", false),
            aadhaarDone = obj.optBoolean("aadhaarDone", false),
            dlDone = obj.optBoolean("dlDone", false),
            rcDone = obj.optBoolean("rcDone", false),
            selfieDone = obj.optBoolean("selfieDone", false),
            kycStatus = obj.optString("kycStatus", CaptainKycEntity.STATUS_NOT_SUBMITTED).lowercase(Locale.US),
            rejectionReason = obj.optString("rejectionReason", ""),
            updatedAt = obj.optLong("updatedAt", 0L)
        )
    }

    private fun parseRides(obj: JSONObject?): List<RideEntity> {
        if (obj == null) return emptyList()
        val list = mutableListOf<RideEntity>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = obj.optJSONObject(key) ?: continue
            val id = item.optString("id", key).ifBlank { key }
            val rawStatus = item.optString("status", "searching").lowercase(Locale.US)
            val statusEnum = when (rawStatus) {
                "searching" -> RideStatus.SEARCHING
                "accepted" -> RideStatus.ACCEPTED
                "ongoing", "in_progress", "started" -> RideStatus.IN_PROGRESS
                "completed" -> RideStatus.COMPLETED
                "cancelled", "canceled" -> RideStatus.CANCELLED
                else -> RideStatus.SEARCHING
            }
            val rawVehicle = item.optString("vehicleType", "BIKE").uppercase(Locale.US)
            val vehicleEnum = runCatching { VehicleType.valueOf(rawVehicle) }.getOrDefault(VehicleType.BIKE)

            val pickup = item.optString("pickup").ifBlank { item.optString("pickupName", "") }
            val drop = item.optString("drop").ifBlank { item.optString("dropoffName", "") }
            val fare = when {
                item.has("fare") -> item.optInt("fare", 0)
                else -> item.optInt("fareAmount", 0)
            }

            val capLoc = item.optJSONObject("captainLocation")
            val riderLoc = item.optJSONObject("riderLocation")

            val parsedRiderPhone = item.optString("riderPhone", "")
                .trim()
                .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                ?: item.optString("riderId", "")
                    .trim()
                    .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                    .orEmpty()
            val parsedCaptainPhone = item.optString("captainPhone", "")
                .trim()
                .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                ?: item.optString("captainId", "")
                    .trim()
                    .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            val parsedRiderName = item.optString("riderName", "")
                .trim()
                .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                ?: "Rider"

            list.add(
                RideEntity(
                    id = id,
                    riderName = parsedRiderName,
                    riderPhone = parsedRiderPhone,
                    captainName = item.optString("captainName")
                        .trim()
                        .ifBlank { null }
                        ?.takeIf { !it.equals("null", ignoreCase = true) },
                    captainPhone = parsedCaptainPhone,
                    captainRating = item.optDouble("captainRating", 4.9),
                    vehicleNumber = item.optString("vehicleNumber").ifBlank { null }
                        ?.takeIf { it != "null" },
                    pickupName = pickup,
                    dropoffName = drop,
                    pickupX = item.optDouble("pickupX", 0.24).toFloat(),
                    pickupY = item.optDouble("pickupY", 0.36).toFloat(),
                    dropoffX = item.optDouble("dropoffX", 0.56).toFloat(),
                    dropoffY = item.optDouble("dropoffY", 0.72).toFloat(),
                    pickupLat = item.optDouble("pickupLat", 12.9756),
                    pickupLng = item.optDouble("pickupLng", 77.6066),
                    dropoffLat = item.optDouble("dropoffLat", 12.9352),
                    dropoffLng = item.optDouble("dropoffLng", 77.6245),
                    vehicleType = vehicleEnum.name,
                    distanceKm = item.optDouble("distanceKm", 1.5),
                    fareAmount = fare,
                    baseFare = item.optInt("baseFare", vehicleEnum.baseFare),
                    distanceCharge = item.optInt("distanceCharge", (fare - vehicleEnum.baseFare).coerceAtLeast(0)),
                    paymentMethod = item.optString("paymentMethod", "CASH").uppercase(Locale.US),
                    otp = item.optString("otp", "0000"),
                    status = statusEnum.name,
                    createdByRole = item.optString("createdByRole", "RIDER").uppercase(Locale.US),
                    isSimulated = item.optBoolean("isSimulated", false),
                    commissionPercentApplied = item.optDouble("commissionPercentApplied", 0.0),
                    commissionAmount = item.optDouble("commissionAmount", 0.0),
                    netEarning = item.optDouble("netEarning", 0.0),
                    upiUtrNumber = item.optString("upiUtrNumber", ""),
                    paymentStatus = item.optString("paymentStatus", RideEntity.PAYMENT_STATUS_PENDING)
                        .ifBlank { RideEntity.PAYMENT_STATUS_PENDING },
                    captainLiveLat = capLoc?.let { if (it.has("lat") && !it.isNull("lat")) it.optDouble("lat") else null },
                    captainLiveLng = capLoc?.let { if (it.has("lng") && !it.isNull("lng")) it.optDouble("lng") else null },
                    captainLocUpdatedAt = capLoc?.optLong("lastUpdated", 0L) ?: 0L,
                    riderLiveLat = riderLoc?.let { if (it.has("lat") && !it.isNull("lat")) it.optDouble("lat") else null },
                    riderLiveLng = riderLoc?.let { if (it.has("lng") && !it.isNull("lng")) it.optDouble("lng") else null },
                    riderLocUpdatedAt = riderLoc?.optLong("lastUpdated", 0L) ?: 0L,
                    createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = item.optLong("updatedAt", System.currentTimeMillis()),
                    completedAt = if (item.has("completedAt") && !item.isNull("completedAt")) {
                        item.optLong("completedAt")
                    } else {
                        null
                    }
                )
            )
        }
        return list
    }

    private fun parseFareRates(obj: JSONObject?): List<FareRateEntity> {
        if (obj == null) return emptyList()
        val list = mutableListOf<FareRateEntity>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = obj.optJSONObject(key) ?: continue
            val normalizedType = key.uppercase(Locale.US).let {
                runCatching { VehicleType.valueOf(it).name }.getOrNull()
                    ?: item.optString("vehicleType", "BIKE").uppercase(Locale.US)
            }
            val perKm = when {
                item.has("perKm") -> item.optInt("perKm", 7)
                else -> item.optInt("perKmRate", 7)
            }
            list.add(
                FareRateEntity(
                    vehicleType = normalizedType,
                    baseFare = item.optInt("baseFare", 20),
                    perKmRate = perKm,
                    updatedAt = item.optLong("updatedAt", 0L)
                )
            )
        }
        return list
    }

    private fun parseSettings(obj: JSONObject?): PlatformSettingsEntity? {
        if (obj == null) return null
        val hasAny = obj.has("commissionPercent") || obj.has("adminUpiId") || obj.has("merchantName")
        if (!hasAny) return null
        val pct = if (obj.has("commissionPercent")) {
            obj.optDouble("commissionPercent", DEFAULT_COMMISSION_PERCENT)
                .takeIf { !it.isNaN() }?.coerceIn(0.0, 90.0) ?: DEFAULT_COMMISSION_PERCENT
        } else {
            DEFAULT_COMMISSION_PERCENT
        }
        val adminUpi = obj.optString("adminUpiId", DEFAULT_ADMIN_UPI_ID)
            .trim()
            .ifBlank { DEFAULT_ADMIN_UPI_ID }
        val merchant = obj.optString("merchantName", DEFAULT_MERCHANT_NAME)
            .trim()
            .ifBlank { DEFAULT_MERCHANT_NAME }
        val updated = maxOf(
            obj.optLong("commissionUpdatedAt", 0L),
            obj.optLong("upiUpdatedAt", 0L),
            obj.optLong("updatedAt", 1L)
        )
        return PlatformSettingsEntity(
            id = 1,
            commissionPercent = pct,
            adminUpiId = adminUpi,
            merchantName = merchant,
            updatedAt = updated
        )
    }

    private fun parseWithdrawals(obj: JSONObject?): List<WithdrawalEntity> {
        if (obj == null) return emptyList()
        val list = mutableListOf<WithdrawalEntity>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = obj.optJSONObject(key) ?: continue
            val id = item.optString("id", key).ifBlank { key }
            val phone = item.optString("captainPhone", item.optString("captainId", ""))
            val upiFallback = item.optString("upiId", "")
            val payoutMethod = item.optString("payoutMethod", WithdrawalEntity.METHOD_UPI)
            val payoutDetails = item.optString("payoutDetails", upiFallback).ifBlank { upiFallback }
            val timestamp = item.optLong("timestamp", item.optLong("requestedAt", System.currentTimeMillis()))
            list.add(
                WithdrawalEntity(
                    id = id,
                    captainPhone = phone,
                    captainName = item.optString("captainName", "Captain"),
                    amount = item.optDouble("amount", 0.0),
                    upiId = upiFallback,
                    payoutMethod = payoutMethod,
                    payoutDetails = payoutDetails,
                    status = item.optString("status", WithdrawalEntity.STATUS_PENDING).lowercase(Locale.US),
                    adminCommissionDeducted = item.optDouble("adminCommissionDeducted", 0.0),
                    upiNetEarnedSnapshot = item.optDouble("upiNetEarnedSnapshot", 0.0),
                    cashCommissionSnapshot = item.optDouble("cashCommissionSnapshot", 0.0),
                    requestedAt = timestamp,
                    processedAt = if (item.has("processedAt") && !item.isNull("processedAt")) {
                        item.optLong("processedAt")
                    } else {
                        null
                    },
                    updatedAt = item.optLong("updatedAt", timestamp)
                )
            )
        }
        return list
    }

    private fun RideStatus.toRtdbStatus(): String = when (this) {
        RideStatus.SEARCHING -> "searching"
        RideStatus.ACCEPTED -> "accepted"
        RideStatus.IN_PROGRESS -> "ongoing"
        RideStatus.COMPLETED -> "completed"
        RideStatus.CANCELLED -> "cancelled"
    }

    private fun UserEntity.toJson(): JSONObject = JSONObject().apply {
        put("name", name)
        put("phone", phone)
        put("role", role.lowercase(Locale.US))
        put("vehicleNumber", vehicleNumber)
        if (vehicleType.isNotBlank()) put("vehicleType", vehicleType.lowercase(Locale.US))
        if (profilePhotoBase64.isNotBlank()) put("profilePhotoBase64", profilePhotoBase64)
        put("isOnline", isOnline)
        put("isApproved", !isBlocked)
        put("earnings", earnings)
        put("defaultPayment", defaultPayment)
        put("updatedAt", updatedAt)
    }

    private fun CaptainKycEntity.toJson(): JSONObject = JSONObject().apply {
        put("fullName", fullName)
        put("phone", phone)
        put("vehicleType", vehicleType.lowercase(Locale.US))
        put("vehicleNumber", vehicleNumber)
        put("aadhaarNumber", aadhaarNumber)
        put("aadhaarFrontBase64", aadhaarFrontBase64)
        put("aadhaarBackBase64", aadhaarBackBase64)
        put("dlNumber", dlNumber)
        put("dlPhotoBase64", dlPhotoBase64)
        put("rcNumber", rcNumber)
        put("rcPhotoBase64", rcPhotoBase64)
        put("selfieBase64", selfieBase64)
        put("personalDone", personalDone)
        put("aadhaarDone", aadhaarDone)
        put("dlDone", dlDone)
        put("rcDone", rcDone)
        put("selfieDone", selfieDone)
        put("kycStatus", kycStatus.lowercase(Locale.US))
        put("rejectionReason", rejectionReason)
        put("updatedAt", updatedAt)
    }

    private fun RideEntity.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("status", rideStatus().toRtdbStatus())
        put("pickup", pickupName)
        put("drop", dropoffName)
        put("distanceKm", distanceKm)
        put("fare", fareAmount)
        put("baseFare", baseFare)
        put("distanceCharge", distanceCharge)
        put("paymentMethod", if (payment() == PaymentMethod.CASH) "Cash" else "UPI")
        put("otp", otp)
        put("riderName", riderName)
        put("riderPhone", riderPhone)
        put("captainName", captainName ?: JSONObject.NULL)
        put("captainPhone", captainPhone ?: JSONObject.NULL)
        put("captainRating", captainRating)
        put("vehicleNumber", vehicleNumber ?: JSONObject.NULL)
        put("vehicleType", vehicleType.lowercase(Locale.US))
        put("pickupX", pickupX.toDouble())
        put("pickupY", pickupY.toDouble())
        put("dropoffX", dropoffX.toDouble())
        put("dropoffY", dropoffY.toDouble())
        put("pickupLat", pickupLat)
        put("pickupLng", pickupLng)
        put("dropoffLat", dropoffLat)
        put("dropoffLng", dropoffLng)
        put("createdByRole", createdByRole.lowercase(Locale.US))
        put("isSimulated", isSimulated)
        put("commissionPercentApplied", commissionPercentApplied)
        put("commissionAmount", commissionAmount)
        put("netEarning", netEarning)
        put("upiUtrNumber", upiUtrNumber)
        put("paymentStatus", paymentStatus.ifBlank { RideEntity.PAYMENT_STATUS_PENDING })
        if (captainLiveLat != null && captainLiveLng != null) {
            put(
                "captainLocation",
                JSONObject().apply {
                    put("lat", captainLiveLat)
                    put("lng", captainLiveLng)
                    put("lastUpdated", captainLocUpdatedAt)
                }
            )
        }
        if (riderLiveLat != null && riderLiveLng != null) {
            put(
                "riderLocation",
                JSONObject().apply {
                    put("lat", riderLiveLat)
                    put("lng", riderLiveLng)
                    put("lastUpdated", riderLocUpdatedAt)
                }
            )
        }
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
        put("completedAt", completedAt ?: JSONObject.NULL)
    }

    private fun FareRateEntity.toJson(): JSONObject = JSONObject().apply {
        put("vehicleType", vehicleType.lowercase(Locale.US))
        put("baseFare", baseFare)
        put("perKm", perKmRate)
        put("updatedAt", updatedAt)
    }

    private fun WithdrawalEntity.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("captainId", captainPhone)
        put("captainPhone", captainPhone)
        put("captainName", captainName)
        put("amount", amount)
        put("upiId", upiId)
        put("payoutMethod", payoutMethod)
        put("payoutDetails", payoutDetails.ifBlank { upiId })
        put("status", status.lowercase(Locale.US))
        put("adminCommissionDeducted", adminCommissionDeducted)
        put("upiNetEarnedSnapshot", upiNetEarnedSnapshot)
        put("cashCommissionSnapshot", cashCommissionSnapshot)
        put("timestamp", requestedAt)
        put("requestedAt", requestedAt)
        put("processedAt", processedAt ?: JSONObject.NULL)
        put("updatedAt", updatedAt)
    }

    companion object {
        const val DEFAULT_RTDB_URL =
            "https://hepi-terabel-default-rtdb.asia-southeast1.firebasedatabase.app"
    }
}
