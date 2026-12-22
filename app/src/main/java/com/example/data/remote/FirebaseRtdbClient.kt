package com.example.data.remote

import com.example.data.local.CaptainKycEntity
import com.example.data.local.DistributorEarningEntity
import com.example.data.local.DistributorEntity
import com.example.data.local.DistributorWithdrawalEntity
import com.example.data.local.FareRateEntity
import com.example.data.local.PlatformSettingsEntity
import com.example.data.local.ReportEntity
import com.example.data.local.RideEntity
import com.example.data.local.UserEntity
import com.example.data.local.WithdrawalEntity
import com.example.data.model.AppUpdateConfig
import com.example.data.model.DEFAULT_ADMIN_UPI_ID
import com.example.data.model.DEFAULT_COMMISSION_PERCENT
import com.example.data.model.DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT
import com.example.data.model.DEFAULT_MERCHANT_NAME
import com.example.data.model.DEFAULT_UPDATE_APK_URL
import com.example.data.model.DEFAULT_UPDATE_RELEASE_NOTES
import com.example.data.model.PaymentMethod
import com.example.data.model.ADMIN_AUTH_RTDB_PATH
import com.example.data.model.UPDATE_CONFIG_FALLBACK_RTDB_PATH
import com.example.data.model.UPDATE_CONFIG_RTDB_PATH
import com.example.data.model.UPDATE_FORCE_RTDB_PATH
import com.example.data.model.UPDATE_VERSION_CODE_RTDB_PATH
import com.example.data.model.RideChatMessage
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
    val withdrawals: List<WithdrawalEntity>,
    val distributors: List<DistributorEntity> = emptyList(),
    val distributorEarnings: List<DistributorEarningEntity> = emptyList(),
    val distributorWithdrawals: List<DistributorWithdrawalEntity> = emptyList(),
    val reports: List<ReportEntity> = emptyList(),
    val distributorsLoaded: Boolean = true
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

            val distributorsResult = getJson("distributors")
            val distributorsObj = (distributorsResult as? FetchResult.Success)?.data

            val distStatusResult = getJson("distributor_status")
            val distStatusObj = (distStatusResult as? FetchResult.Success)?.data

            val distWithdrawalsResult = getJson("distributorWithdrawals")
            val distWithdrawalsObj = (distWithdrawalsResult as? FetchResult.Success)?.data

            val reportsResult = getJson("reports")
            val reportsObj = (reportsResult as? FetchResult.Success)?.data

            val (parsedUsers, kycs) = parseUsersAndKycs((usersResult as FetchResult.Success).data)
            val users = mergeCaptainsNode(parsedUsers, kycs, captainsObj)
            val rides = parseRides((ridesResult as FetchResult.Success).data)
            val rates = parseFareRates((faresResult as FetchResult.Success).data)
            val settings = parseSettings((settingsResult as FetchResult.Success).data)
            val withdrawals = parseWithdrawals((withdrawalsResult as FetchResult.Success).data)
            val (distributors, distEarnings) = parseDistributorsAndEarnings(distributorsObj, distStatusObj)
            val distWithdrawals = parseDistributorWithdrawals(distWithdrawalsObj)
            val reports = parseReports(reportsObj)
            val distributorsLoaded =
                distributorsResult is FetchResult.Success || distStatusResult is FetchResult.Success

            FetchResult.Success(
                RemoteSnapshot(
                    users = users,
                    kycs = kycs,
                    rides = rides,
                    fareRates = rates,
                    settings = settings,
                    withdrawals = withdrawals,
                    distributors = distributors,
                    distributorEarnings = distEarnings,
                    distributorWithdrawals = distWithdrawals,
                    reports = reports,
                    distributorsLoaded = distributorsLoaded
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

    suspend fun putCaptainProfile(
        user: UserEntity,
        kycStatus: String,
        kyc: CaptainKycEntity? = null
    ): FetchResult<Unit> =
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
                if (user.distributorId.isNotBlank()) put("distributorId", user.distributorId)
                if (user.loginPin.isNotBlank()) put("loginPin", user.loginPin)
                if (user.uid.isNotBlank()) put("uid", user.uid)
                if (user.email.isNotBlank()) put("email", user.email)
                if (user.phone.length == 10 && user.phone.all { it.isDigit() }) {
                    put("authPhone", "+91${user.phone}")
                }
                if (kyc != null) {
                    put("kyc", kyc.toJson())
                }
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

    suspend fun putDistributorCommissionDefault(settings: PlatformSettingsEntity): FetchResult<Unit> =
        patchJson(
            "settings",
            JSONObject().apply {
                put("defaultDistributorCommissionPercent", settings.defaultDistributorCommissionPercent)
                put("updatedAt", settings.updatedAt)
            }
        )

    suspend fun putAllSettings(settings: PlatformSettingsEntity): FetchResult<Unit> =
        patchJson(
            "settings",
            JSONObject().apply {
                put("commissionPercent", settings.commissionPercent)
                put("defaultDistributorCommissionPercent", settings.defaultDistributorCommissionPercent)
                put("adminUpiId", settings.adminUpiId)
                put("merchantName", settings.merchantName)
                put("updatedAt", settings.updatedAt)
            }
        )

    suspend fun putWithdrawal(withdrawal: WithdrawalEntity): FetchResult<Unit> =
        putJson("withdrawals/${withdrawal.id}", withdrawal.toJson())

    suspend fun fetchLatestUpdateConfig(): FetchResult<AppUpdateConfig?> =
        withContext(Dispatchers.IO) {
            try {
                var lastFailure: FetchResult<Nothing>? = null
                var primaryConfig: AppUpdateConfig? = null

                when (val primary = getJson(UPDATE_CONFIG_RTDB_PATH)) {
                    is FetchResult.Success -> {
                        primary.data?.let { obj ->
                            primaryConfig = parseUpdateConfigObject(obj, UPDATE_CONFIG_RTDB_PATH)
                        }
                    }
                    is FetchResult.PermissionDenied -> lastFailure = primary
                    is FetchResult.Failure -> lastFailure = primary
                }

                // Also read direct /app_config/latest_version_code (integer or string)
                var directVersionCode: Int? = null
                when (val codeResult = getRawText(UPDATE_VERSION_CODE_RTDB_PATH)) {
                    is FetchResult.Success -> {
                        val rawCode = codeResult.data?.trim()?.removeSurrounding("\"")?.trim().orEmpty()
                        if (rawCode.isNotEmpty() && rawCode != "null") {
                            directVersionCode = rawCode.toIntOrNull()
                        }
                    }
                    is FetchResult.PermissionDenied -> if (lastFailure == null) lastFailure = codeResult
                    is FetchResult.Failure -> if (lastFailure == null) lastFailure = codeResult
                }

                // Also read direct /app_config/force_update boolean
                var directForceUpdate: Boolean? = null
                when (val forceResult = getRawText(UPDATE_FORCE_RTDB_PATH)) {
                    is FetchResult.Success -> {
                        val rawForce = forceResult.data?.trim()?.removeSurrounding("\"")?.trim().orEmpty()
                        if (rawForce.equals("true", ignoreCase = true)) {
                            directForceUpdate = true
                        } else if (rawForce.equals("false", ignoreCase = true)) {
                            directForceUpdate = false
                        }
                    }
                    is FetchResult.PermissionDenied -> Unit
                    is FetchResult.Failure -> Unit
                }

                if (primaryConfig != null) {
                    val base = primaryConfig!!
                    val effectiveCode = if (directVersionCode != null && directVersionCode > base.versionCode) {
                        directVersionCode
                    } else {
                        base.versionCode
                    }
                    val effectiveForce = directForceUpdate ?: base.forceUpdate
                    val effective = base.copy(
                        versionCode = effectiveCode,
                        versionName = if (base.versionName.isBlank()) effectiveCode.toString() else base.versionName,
                        forceUpdate = effectiveForce,
                        sourcePath = if (directVersionCode != null && directVersionCode > base.versionCode) {
                            "$UPDATE_CONFIG_RTDB_PATH + $UPDATE_VERSION_CODE_RTDB_PATH"
                        } else {
                            UPDATE_CONFIG_RTDB_PATH
                        }
                    )
                    return@withContext FetchResult.Success(effective)
                }

                if (directVersionCode != null && directVersionCode > 0) {
                    return@withContext FetchResult.Success(
                        AppUpdateConfig(
                            versionCode = directVersionCode,
                            versionName = directVersionCode.toString(),
                            updateUrl = DEFAULT_UPDATE_APK_URL,
                            releaseNotes = DEFAULT_UPDATE_RELEASE_NOTES,
                            forceUpdate = directForceUpdate ?: false,
                            sourcePath = UPDATE_VERSION_CODE_RTDB_PATH
                        )
                    )
                }

                // Fallback path: /appConfig/latestVersion (supports object, string "1.1", or int 2)
                when (val fallback = getRawText(UPDATE_CONFIG_FALLBACK_RTDB_PATH)) {
                    is FetchResult.Success -> {
                        val raw = fallback.data?.trim().orEmpty()
                        if (raw.isEmpty() || raw == "null") {
                            return@withContext lastFailure ?: FetchResult.Success(null)
                        }
                        val parsed = parseFallbackUpdateConfig(raw)
                        return@withContext FetchResult.Success(
                            if (directForceUpdate != null) parsed.copy(forceUpdate = directForceUpdate) else parsed
                        )
                    }
                    is FetchResult.PermissionDenied -> {
                        return@withContext lastFailure ?: fallback
                    }
                    is FetchResult.Failure -> {
                        return@withContext lastFailure ?: fallback
                    }
                }
            } catch (e: IOException) {
                FetchResult.Failure(e.message ?: "Network error")
            } catch (e: Exception) {
                FetchResult.Failure(e.message ?: "Parse error")
            }
        }

    private fun parseUpdateConfigObject(obj: JSONObject, sourcePath: String): AppUpdateConfig {
        val candidates = listOf(
            obj.optInt("latestVersionCode", 0),
            obj.optInt("latest_version_code", 0),
            obj.optInt("versionCode", 0),
            obj.optInt("buildNumber", 0)
        )
        val versionCode = candidates.maxOrNull() ?: 0
        val versionName = obj.optString(
            "versionName",
            obj.optString("latestVersion", obj.optString("version", ""))
        ).trim().removePrefix("v").removePrefix("V")
            .ifBlank { if (versionCode > 0) versionCode.toString() else "1.0" }
        val updateUrl = obj.optString("updateUrl", obj.optString("downloadUrl", DEFAULT_UPDATE_APK_URL))
            .trim()
            .ifBlank { DEFAULT_UPDATE_APK_URL }
        val releaseNotes = obj.optString("releaseNotes", obj.optString("message", DEFAULT_UPDATE_RELEASE_NOTES))
            .trim()
            .ifBlank { DEFAULT_UPDATE_RELEASE_NOTES }
        val forceUpdate = obj.optBoolean("forceUpdate", false)
        val updatedAt = obj.optLong("updatedAt", 0L)
        return AppUpdateConfig(
            versionCode = versionCode,
            versionName = versionName,
            updateUrl = updateUrl,
            releaseNotes = releaseNotes,
            forceUpdate = forceUpdate,
            updatedAt = updatedAt,
            sourcePath = sourcePath
        )
    }

    private fun parseFallbackUpdateConfig(raw: String): AppUpdateConfig {
        if (raw.startsWith("{")) {
            return parseUpdateConfigObject(JSONObject(raw), UPDATE_CONFIG_FALLBACK_RTDB_PATH)
        }
        val unquoted = raw.removeSurrounding("\"").trim()
        val numericCode = unquoted.toIntOrNull()
        return if (numericCode != null) {
            AppUpdateConfig(
                versionCode = numericCode,
                versionName = unquoted,
                updateUrl = DEFAULT_UPDATE_APK_URL,
                releaseNotes = DEFAULT_UPDATE_RELEASE_NOTES,
                forceUpdate = false,
                sourcePath = UPDATE_CONFIG_FALLBACK_RTDB_PATH
            )
        } else {
            val cleanVersion = unquoted.removePrefix("v").removePrefix("V").ifBlank { "1.0" }
            AppUpdateConfig(
                versionCode = 0,
                versionName = cleanVersion,
                updateUrl = DEFAULT_UPDATE_APK_URL,
                releaseNotes = DEFAULT_UPDATE_RELEASE_NOTES,
                forceUpdate = false,
                sourcePath = UPDATE_CONFIG_FALLBACK_RTDB_PATH
            )
        }
    }

    suspend fun putLatestUpdateConfig(config: AppUpdateConfig): FetchResult<Unit> {
        val objectResult = putJson(
            UPDATE_CONFIG_RTDB_PATH,
            JSONObject().apply {
                put("versionCode", config.versionCode)
                put("latestVersionCode", config.versionCode)
                put("latest_version_code", config.versionCode)
                put("versionName", config.versionName)
                put("updateUrl", config.updateUrl)
                put("releaseNotes", config.releaseNotes)
                put("forceUpdate", config.forceUpdate)
                put("updatedAt", config.updatedAt)
            }
        )
        if (objectResult !is FetchResult.Success) return objectResult
        // Mirror integer directly to /app_config/latest_version_code and boolean to /app_config/force_update
        putRawValue(UPDATE_VERSION_CODE_RTDB_PATH, config.versionCode.toString())
        putRawValue(UPDATE_FORCE_RTDB_PATH, config.forceUpdate.toString())
        return objectResult
    }

    data class AdminAuthConfig(
        val adminId: String,
        val adminPassword: String,
        val adminEmail: String,
        val updatedAt: Long
    )

    suspend fun fetchAdminAuthConfig(): FetchResult<AdminAuthConfig?> =
        withContext(Dispatchers.IO) {
            try {
                when (val result = getJson(ADMIN_AUTH_RTDB_PATH)) {
                    is FetchResult.Success -> {
                        val obj = result.data ?: return@withContext FetchResult.Success(null)
                        val adminId = optFirstNonBlank(obj, "adminId", "id", "username")
                        val adminPassword = optFirstNonBlank(obj, "adminPassword", "password")
                        val adminEmail = optFirstNonBlank(obj, "adminEmail", "email")
                        val updatedAt = obj.optLong("updatedAt", 0L)
                        if (adminPassword.isBlank() || (adminId.isBlank() && adminEmail.isBlank())) {
                            FetchResult.Success(null)
                        } else {
                            FetchResult.Success(
                                AdminAuthConfig(
                                    adminId = adminId,
                                    adminPassword = adminPassword,
                                    adminEmail = adminEmail,
                                    updatedAt = updatedAt
                                )
                            )
                        }
                    }
                    is FetchResult.PermissionDenied -> result
                    is FetchResult.Failure -> result
                }
            } catch (e: IOException) {
                FetchResult.Failure(e.message ?: "Network error")
            } catch (e: Exception) {
                FetchResult.Failure(e.message ?: "Parse error")
            }
        }

    suspend fun putAdminAuthConfig(
        adminId: String,
        adminPassword: String,
        adminEmail: String
    ): FetchResult<Unit> =
        putJson(
            ADMIN_AUTH_RTDB_PATH,
            JSONObject().apply {
                put("adminId", adminId.trim())
                put("adminPassword", adminPassword.trim())
                put("adminEmail", adminEmail.trim())
                put("updatedAt", System.currentTimeMillis())
            }
        )

    /**
     * Searches Firebase Realtime Database user, captain, KYC, driver, rider, and distributor nodes
     * for a matching normalized 10-digit mobile number (handling `+91`, `91`, and node-key IDs).
     * When [preferredRole] is [UserRole.CAPTAIN], Captain/KYC nodes are checked first.
     * If a matching profile exists without an email yet, returns it with a blank email so the UI
     * can tell the user to link an email/password instead of falsely reporting "not found".
     */
    suspend fun findUserRecordByMobile(
        rawMobile: String,
        preferredRole: UserRole? = null
    ): FetchResult<FirestoreUserRecord?> =
        withContext(Dispatchers.IO) {
            val cleanedMobile = FirebaseFirestoreUsersRepository.cleanMobileNumber(rawMobile)
            if (cleanedMobile.length != 10) {
                return@withContext FetchResult.Success(null)
            }
            val candidatePaths = if (preferredRole == UserRole.CAPTAIN) {
                listOf(
                    "captains" to "CAPTAIN",
                    "captain_applications" to "CAPTAIN",
                    "captain_kyc" to "CAPTAIN",
                    "drivers" to "CAPTAIN",
                    "kyc" to "CAPTAIN",
                    "kycs" to "CAPTAIN",
                    "users" to "RIDER",
                    "riders" to "RIDER",
                    "distributors" to "DISTRIBUTOR",
                    "distributor_status" to "DISTRIBUTOR",
                    "distributor_applications" to "DISTRIBUTOR"
                )
            } else {
                listOf(
                    "users" to "RIDER",
                    "captains" to "CAPTAIN",
                    "captain_applications" to "CAPTAIN",
                    "captain_kyc" to "CAPTAIN",
                    "drivers" to "CAPTAIN",
                    "riders" to "RIDER",
                    "kyc" to "CAPTAIN",
                    "kycs" to "CAPTAIN",
                    "distributors" to "DISTRIBUTOR",
                    "distributor_status" to "DISTRIBUTOR",
                    "distributor_applications" to "DISTRIBUTOR"
                )
            }
            val mobileFields = arrayOf(
                "mobile", "phone", "phoneNumber", "mobileNumber",
                "contact", "contactNumber", "userId", "id",
                "driverPhone", "captainPhone"
            )
            val emailFields = arrayOf("email", "recoveryEmail", "emailId", "mail", "userEmail", "gmail")
            val nameFields = arrayOf("name", "fullName", "displayName", "captainName", "driverName")

            try {
                var fallbackWithoutEmail: FirestoreUserRecord? = null

                for ((path, defaultRole) in candidatePaths) {
                    val result = getJson(path)
                    if (result !is FetchResult.Success) continue
                    val root = result.data ?: continue
                    val keys = root.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val entry = root.optJSONObject(key) ?: continue
                        val nestedKyc = entry.optJSONObject("kyc")
                        val nestedProfile = entry.optJSONObject("profile")

                        val keyDigits = FirebaseFirestoreUsersRepository.cleanMobileNumber(key)
                        val entryMatches = (keyDigits.length == 10 && keyDigits == cleanedMobile) ||
                            mobileFields.any { field ->
                                val raw = entry.optString(field, "").trim()
                                raw.isNotBlank() &&
                                    !raw.equals("null", ignoreCase = true) &&
                                    FirebaseFirestoreUsersRepository.cleanMobileNumber(raw) == cleanedMobile
                            } ||
                            (nestedKyc != null && mobileFields.any { field ->
                                val raw = nestedKyc.optString(field, "").trim()
                                raw.isNotBlank() &&
                                    !raw.equals("null", ignoreCase = true) &&
                                    FirebaseFirestoreUsersRepository.cleanMobileNumber(raw) == cleanedMobile
                            }) ||
                            (nestedProfile != null && mobileFields.any { field ->
                                val raw = nestedProfile.optString(field, "").trim()
                                raw.isNotBlank() &&
                                    !raw.equals("null", ignoreCase = true) &&
                                    FirebaseFirestoreUsersRepository.cleanMobileNumber(raw) == cleanedMobile
                            })

                        if (!entryMatches) continue

                        val email = listOfNotNull(
                            optFirstNonBlank(entry, *emailFields).takeIf { it.contains("@") },
                            nestedKyc?.let { optFirstNonBlank(it, *emailFields) }?.takeIf { it.contains("@") },
                            nestedProfile?.let { optFirstNonBlank(it, *emailFields) }?.takeIf { it.contains("@") }
                        ).firstOrNull()?.lowercase(Locale.US).orEmpty()

                        val uid = optFirstNonBlank(entry, "uid", "userId", "authUid").ifBlank { key }
                        val rawRole = optFirstNonBlank(entry, "role", "userRole", "accountType")
                            .ifBlank {
                                if (preferredRole == UserRole.CAPTAIN && nestedKyc != null) "CAPTAIN"
                                else defaultRole
                            }
                        val name = listOfNotNull(
                            optFirstNonBlank(entry, *nameFields).takeIf { it.isNotBlank() },
                            nestedKyc?.let { optFirstNonBlank(it, *nameFields) }?.takeIf { it.isNotBlank() },
                            nestedProfile?.let { optFirstNonBlank(it, *nameFields) }?.takeIf { it.isNotBlank() }
                        ).firstOrNull().orEmpty()

                        val record = FirestoreUserRecord(
                            uid = uid,
                            mobile = cleanedMobile,
                            email = email,
                            role = rawRole,
                            name = name,
                            source = path
                        )

                        if (email.isNotBlank()) {
                            return@withContext FetchResult.Success(record)
                        }
                        if (fallbackWithoutEmail == null ||
                            (fallbackWithoutEmail.name.isBlank() && name.isNotBlank())
                        ) {
                            fallbackWithoutEmail = record
                        }
                    }
                }
                FetchResult.Success(fallbackWithoutEmail)
            } catch (e: IOException) {
                FetchResult.Failure(e.message ?: "Network error while checking Realtime Database")
            } catch (e: Exception) {
                FetchResult.Failure(e.message ?: "Error while checking Realtime Database")
            }
        }

    suspend fun fetchDistributors(): FetchResult<List<DistributorEntity>> =
        withContext(Dispatchers.IO) {
            try {
                val distributorsResult = getJson("distributors")
                val statusResult = getJson("distributor_status")
                if (distributorsResult !is FetchResult.Success && statusResult !is FetchResult.Success) {
                    return@withContext when {
                        distributorsResult is FetchResult.PermissionDenied && statusResult is FetchResult.PermissionDenied ->
                            distributorsResult
                        distributorsResult is FetchResult.Failure -> distributorsResult
                        statusResult is FetchResult.Failure -> statusResult
                        distributorsResult is FetchResult.PermissionDenied -> distributorsResult
                        statusResult is FetchResult.PermissionDenied -> statusResult
                        else -> FetchResult.Failure("Unable to load distributors")
                    }
                }
                val distObj = (distributorsResult as? FetchResult.Success)?.data
                val statusObj = (statusResult as? FetchResult.Success)?.data
                FetchResult.Success(parseDistributorsAndEarnings(distObj, statusObj).first)
            } catch (e: IOException) {
                FetchResult.Failure(e.message ?: "Network error")
            } catch (e: Exception) {
                FetchResult.Failure(e.message ?: "Parse error")
            }
        }

    suspend fun putDistributor(distributor: DistributorEntity): FetchResult<Unit> =
        patchJson("distributors/${distributor.id}", distributor.toJson())

    suspend fun patchDistributorDetails(
        id: String,
        name: String,
        phone: String,
        area: String,
        username: String,
        password: String,
        commissionRate: Double?,
        updatedAt: Long
    ): FetchResult<Unit> =
        patchJson(
            "distributors/$id",
            JSONObject().apply {
                put("id", id)
                put("name", name.trim())
                put("phone", phone.trim())
                put("area", area.trim())
                put("username", username.trim())
                put("distributorId", username.trim())
                put("password", password.trim())
                if (commissionRate != null) {
                    put("commissionRate", commissionRate)
                } else {
                    put("commissionRate", JSONObject.NULL)
                }
                put("updatedAt", updatedAt)
            }
        )

    suspend fun syncDistributorCredentialsToStatusNodes(
        oldId: String,
        oldUsername: String,
        newUsername: String,
        newPassword: String
    ) {
        val cleanOldId = oldId.trim()
        val cleanOldUser = oldUsername.trim()
        val cleanNewUser = newUsername.trim()
        val cleanNewPass = newPassword.trim()
        if (cleanNewUser.isBlank() || cleanNewPass.isBlank()) return
        val now = System.currentTimeMillis()
        val appsResult = getJson("distributor_applications")
        val statusResult = getJson("distributor_status")
        val payload = JSONObject().apply {
            put("distributorId", cleanNewUser)
            put("distributorPassword", cleanNewPass)
            put("username", cleanNewUser)
            put("password", cleanNewPass)
            put("updatedAt", now)
        }

        fun matches(key: String, item: JSONObject): Boolean {
            val dId = optFirstNonBlank(item, "distributorId", "distributor_id", "username", "id")
            return listOf(cleanOldId, cleanOldUser, cleanNewUser).any { candidate ->
                candidate.isNotBlank() &&
                    (key.equals(candidate, ignoreCase = true) || dId.equals(candidate, ignoreCase = true))
            }
        }

        (appsResult as? FetchResult.Success)?.data?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = obj.optJSONObject(key) ?: continue
                if (isSafeRtdbKey(key) && matches(key, item)) {
                    patchJson("distributor_applications/$key", payload)
                }
            }
        }
        (statusResult as? FetchResult.Success)?.data?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = obj.optJSONObject(key) ?: continue
                if (isSafeRtdbKey(key) && matches(key, item)) {
                    patchJson("distributor_status/$key", payload)
                }
            }
        }
    }

    suspend fun patchDistributorCommissionRate(
        id: String,
        commissionRate: Double?,
        updatedAt: Long
    ): FetchResult<Unit> =
        patchJson(
            "distributors/$id",
            JSONObject().apply {
                if (commissionRate != null) {
                    put("commissionRate", commissionRate)
                } else {
                    put("commissionRate", JSONObject.NULL)
                }
                put("updatedAt", updatedAt)
            }
        )

    suspend fun patchDistributorWallet(
        id: String,
        walletBalance: Double,
        totalEarned: Double,
        updatedAt: Long
    ): FetchResult<Unit> =
        patchJson(
            "distributors/$id",
            JSONObject().apply {
                put("walletBalance", walletBalance)
                put("totalEarned", totalEarned)
                put("updatedAt", updatedAt)
            }
        )

    suspend fun putDistributorEarning(earning: DistributorEarningEntity): FetchResult<Unit> =
        putJson("distributors/${earning.distributorId}/earnings/${earning.rideId}", earning.toJson())

    suspend fun putDistributorWithdrawal(withdrawal: DistributorWithdrawalEntity): FetchResult<Unit> =
        putJson("distributorWithdrawals/${withdrawal.id}", withdrawal.toJson())

    suspend fun putReport(report: ReportEntity): FetchResult<Unit> =
        putJson("reports/${report.id}", report.toJson())

    suspend fun fetchRideMessages(rideId: String): FetchResult<List<RideChatMessage>> =
        withContext(Dispatchers.IO) {
            try {
                when (val result = getJson("rides/$rideId/messages")) {
                    is FetchResult.Success -> FetchResult.Success(parseRideMessages(rideId, result.data))
                    is FetchResult.PermissionDenied -> result
                    is FetchResult.Failure -> result
                }
            } catch (e: IOException) {
                FetchResult.Failure(e.message ?: "Network error")
            } catch (e: Exception) {
                FetchResult.Failure(e.message ?: "Message sync error")
            }
        }

    suspend fun putRideMessage(rideId: String, message: RideChatMessage): FetchResult<Unit> =
        putJson(
            "rides/$rideId/messages/${message.id}",
            JSONObject().apply {
                put("senderRole", message.senderRole.lowercase(Locale.US))
                put("text", message.text)
                put("timestamp", message.timestamp)
            }
        )

    private fun parseRideMessages(rideId: String, obj: JSONObject?): List<RideChatMessage> {
        if (obj == null) return emptyList()
        val list = mutableListOf<RideChatMessage>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = obj.optJSONObject(key) ?: continue
            val text = item.optString("text", "").trim()
            if (text.isEmpty()) continue
            val role = item.optString("senderRole", "rider").lowercase(Locale.US).let {
                if (it == "captain") "captain" else "rider"
            }
            list.add(
                RideChatMessage(
                    id = key,
                    rideId = rideId,
                    senderRole = role,
                    text = text,
                    timestamp = item.optLong("timestamp", System.currentTimeMillis())
                )
            )
        }
        return list.sortedBy { it.timestamp }
    }

    suspend fun patchDistributorStatus(
        id: String,
        status: String,
        updatedAt: Long
    ): FetchResult<Unit> {
        val normalized = status.trim().lowercase(Locale.US)
        val isActive = normalized == DistributorEntity.STATUS_ACTIVE ||
            normalized == "approved" ||
            normalized == "enabled" ||
            normalized == "true"
        return patchJson(
            "distributors/$id",
            JSONObject().apply {
                put("status", if (isActive) DistributorEntity.STATUS_ACTIVE else DistributorEntity.STATUS_INACTIVE)
                put("isActive", isActive)
                put("updatedAt", updatedAt)
            }
        )
    }

    suspend fun deleteDistributor(id: String): FetchResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(endpoint("distributors/$id"))
                    .delete()
                    .build()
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
                FetchResult.Failure(e.message ?: "Delete error")
            }
        }

    private fun getRawText(path: String): FetchResult<String?> {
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
                        FetchResult.Success(body)
                    }
                }
            }
        }
    }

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
                    when {
                        body.isEmpty() || body == "null" -> FetchResult.Success(null)
                        body.startsWith("[") -> {
                            val arr = org.json.JSONArray(body)
                            val obj = JSONObject()
                            for (i in 0 until arr.length()) {
                                if (!arr.isNull(i)) {
                                    obj.put(i.toString(), arr.get(i))
                                }
                            }
                            FetchResult.Success(obj)
                        }
                        else -> FetchResult.Success(JSONObject(body))
                    }
                }
            }
        }
    }

    private suspend fun putJson(path: String, json: JSONObject): FetchResult<Unit> =
        writeJson(path, json, isPatch = false)

    private suspend fun patchJson(path: String, json: JSONObject): FetchResult<Unit> =
        writeJson(path, json, isPatch = true)

    private suspend fun putRawValue(path: String, rawJson: String): FetchResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val body = rawJson.toRequestBody(jsonMediaType)
                val request = Request.Builder().url(endpoint(path)).put(body).build()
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
            val rawRole = item.optString("role", "rider").trim().uppercase(Locale.US)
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
                    distributorId = item.optString("distributorId", "").trim(),
                    loginPin = item.optString("loginPin", "").trim(),
                    uid = item.optString("uid", "").trim(),
                    email = item.optString("email", "").trim(),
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

                val capDistributorId = cap.optString("distributorId", "").trim()
                val capLoginPin = cap.optString("loginPin", "").trim()
                val capUid = cap.optString("uid", "").trim()
                val capEmail = cap.optString("email", "").trim()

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
                        distributorId = capDistributorId.ifBlank { existing.distributorId },
                        loginPin = capLoginPin.ifBlank { existing.loginPin },
                        uid = capUid.ifBlank { existing.uid },
                        email = capEmail.ifBlank { existing.email },
                        updatedAt = maxOf(existing.updatedAt, capUpdatedAt)
                    )
                } else {
                    userMap[phone] = UserEntity(
                        phone = phone,
                        name = cap.optString("name", "Captain"),
                        role = UserRole.CAPTAIN.name,
                        vehicleNumber = capVehNum,
                        vehicleType = capVeh,
                        profilePhotoBase64 = capPhoto,
                        isOnline = capOnline,
                        liveLat = capLat,
                        liveLng = capLng,
                        locationUpdatedAt = capLocTs,
                        isBlocked = if (cap.has("isApproved")) !cap.optBoolean("isApproved", true) else false,
                        distributorId = capDistributorId,
                        loginPin = capLoginPin,
                        uid = capUid,
                        email = capEmail,
                        updatedAt = capUpdatedAt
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
        val distRateKeys = arrayOf(
            "defaultDistributorCommissionPercent",
            "defaultDistributorCommission",
            "distributorDefaultCommission",
            "distributorCommissionPercent",
            "distributor_commission_percent",
            "default_distributor_commission_percent"
        )
        val hasAny = obj.has("commissionPercent") ||
            distRateKeys.any { obj.has(it) } ||
            obj.has("adminUpiId") ||
            obj.has("merchantName")
        if (!hasAny) return null
        val pct = optNullableDouble(obj, "commissionPercent")
            ?.coerceIn(0.0, 90.0) ?: DEFAULT_COMMISSION_PERCENT
        val distDefaultPct = optNullableDouble(obj, *distRateKeys)
            ?.coerceIn(0.0, 50.0) ?: DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT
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
            defaultDistributorCommissionPercent = distDefaultPct,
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
        if (distributorId.isNotBlank()) put("distributorId", distributorId)
        if (loginPin.isNotBlank()) put("loginPin", loginPin)
        if (uid.isNotBlank()) put("uid", uid)
        if (email.isNotBlank()) put("email", email)
        if (phone.length == 10 && phone.all { it.isDigit() }) {
            put("authPhone", "+91$phone")
        }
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

    private fun parseDistributorsAndEarnings(
        obj: JSONObject?,
        statusObj: JSONObject? = null
    ): Pair<List<DistributorEntity>, List<DistributorEarningEntity>> {
        val list = mutableListOf<DistributorEntity>()
        val earnings = mutableListOf<DistributorEarningEntity>()
        val indexByKey = mutableMapOf<String, Int>()
        val indexByAlias = mutableMapOf<String, Int>()

        fun registerAliases(idx: Int, vararg aliases: String) {
            aliases.forEach { raw ->
                val clean = raw.trim().lowercase(Locale.US)
                if (clean.isNotBlank() && clean != "null") {
                    indexByAlias.putIfAbsent(clean, idx)
                }
            }
        }

        if (obj != null) {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = obj.optJSONObject(key) ?: continue
                val rawStatusLower = optFirstNonBlank(item, "status", "accountStatus", "account_status")
                    .lowercase(Locale.US)
                if (rawStatusLower in setOf("deleted", "removed", "rejected", "pending", "under_review", "under review")) {
                    continue // Exclude deleted, pending, or rejected entries from active/approved Distributors list
                }
                val parsedStatus = parseDistributorActiveStatus(item, defaultActive = true)
                    ?: continue // Skip explicitly deleted/removed entries

                val internalId = optFirstNonBlank(item, "id", "distributorId", "distributor_id")
                val safeId = key.trim().ifBlank { internalId }
                if (safeId.isBlank()) continue

                val username = optFirstNonBlank(
                    item,
                    "username",
                    "userName",
                    "user_name",
                    "loginId",
                    "login_id",
                    "distributorId",
                    "distributor_id",
                    "email"
                ).ifBlank { internalId.ifBlank { safeId } }

                val name = optFirstNonBlank(
                    item,
                    "name",
                    "fullName",
                    "full_name",
                    "distributorName",
                    "distributor_name"
                ).ifBlank { username.ifBlank { safeId } }

                val phone = optFirstNonBlank(
                    item,
                    "phone",
                    "phoneNumber",
                    "phone_number",
                    "mobile",
                    "mobileNumber",
                    "contact"
                )
                val area = parseDistributorArea(item)
                val password = optFirstNonBlank(
                    item,
                    "password",
                    "distributorPassword",
                    "distributor_password",
                    "loginPassword",
                    "pass"
                )
                val customRate = optNullableDouble(
                    item,
                    "commissionRate",
                    "commission_rate",
                    "customCommission",
                    "custom_commission",
                    "commissionPercent",
                    "commission_percent",
                    "commission"
                )?.takeIf { it >= 0.0 }
                val walletBalance = optNullableDouble(
                    item,
                    "walletBalance",
                    "wallet_balance",
                    "wallet",
                    "balance"
                ) ?: 0.0
                val totalEarned = optNullableDouble(
                    item,
                    "totalEarned",
                    "total_earned",
                    "earned",
                    "totalEarnings",
                    "total_earnings"
                ) ?: 0.0
                val createdAt = parseRtdbTimestampMillis(
                    item,
                    "createdAt",
                    "created_at",
                    "submittedAt",
                    "timestamp"
                ).takeIf { it > 0L } ?: System.currentTimeMillis()
                val updatedAt = parseRtdbTimestampMillis(
                    item,
                    "updatedAt",
                    "updated_at"
                ).takeIf { it > 0L } ?: createdAt

                val entity = DistributorEntity(
                    id = safeId,
                    name = name,
                    phone = phone,
                    area = area,
                    username = username,
                    password = password,
                    status = parsedStatus,
                    commissionRate = customRate,
                    walletBalance = walletBalance,
                    totalEarned = totalEarned,
                    createdAt = createdAt,
                    updatedAt = updatedAt
                )
                val idx = list.size
                list.add(entity)
                indexByKey[safeId.lowercase(Locale.US)] = idx
                registerAliases(idx, safeId, internalId, username)

                item.optJSONObject("earnings")?.let { earningsObj ->
                    val eKeys = earningsObj.keys()
                    while (eKeys.hasNext()) {
                        val rideKey = eKeys.next()
                        val e = earningsObj.optJSONObject(rideKey) ?: continue
                        val rideId = optFirstNonBlank(e, "rideId", "ride_id").ifBlank { rideKey }
                        earnings.add(
                            DistributorEarningEntity(
                                id = "${safeId}_$rideId",
                                distributorId = safeId,
                                rideId = rideId,
                                captainName = optFirstNonBlank(e, "captainName", "captain_name").ifBlank { "Captain" },
                                rideFare = (optNullableDouble(e, "rideFare", "ride_fare", "fare") ?: 0.0).toInt(),
                                commissionRate = optNullableDouble(e, "commissionRate", "commission_rate") ?: 0.0,
                                commissionAmount = optNullableDouble(e, "commissionAmount", "commission_amount") ?: 0.0,
                                timestamp = parseRtdbTimestampMillis(e, "timestamp", "createdAt", "created_at")
                                    .takeIf { it > 0L } ?: createdAt
                            )
                        )
                    }
                }
            }
        }

        // Merge web admin portal /distributor_status records so all distributors appear in the app
        if (statusObj != null) {
            val keys = statusObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = statusObj.optJSONObject(key) ?: continue
                val explicitStatus = parseDistributorActiveStatus(item, defaultActive = true)
                    ?: continue // Skip deleted/removed entries
                val hasExplicitStatusField = hasDistributorStatusField(item)

                val distIdField = optFirstNonBlank(item, "distributorId", "distributor_id", "id")
                val usernameField = optFirstNonBlank(
                    item,
                    "username",
                    "userName",
                    "user_name",
                    "loginId",
                    "login_id",
                    "distributorId",
                    "distributor_id"
                )
                val emailField = optFirstNonBlank(item, "email", "emailAddress", "email_address")
                val nameField = optFirstNonBlank(
                    item,
                    "name",
                    "fullName",
                    "full_name",
                    "distributorName",
                    "distributor_name"
                )
                val phoneField = optFirstNonBlank(
                    item,
                    "phone",
                    "phoneNumber",
                    "phone_number",
                    "mobile",
                    "mobileNumber",
                    "contact"
                )
                val areaField = parseDistributorArea(item)
                val passwordField = optFirstNonBlank(
                    item,
                    "password",
                    "distributorPassword",
                    "distributor_password",
                    "loginPassword",
                    "pass"
                )
                val customRate = optNullableDouble(
                    item,
                    "commissionRate",
                    "commission_rate",
                    "customCommission",
                    "custom_commission",
                    "commissionPercent",
                    "commission_percent",
                    "commission"
                )?.takeIf { it >= 0.0 }
                val walletBalance = optNullableDouble(
                    item,
                    "walletBalance",
                    "wallet_balance",
                    "wallet",
                    "balance"
                )
                val totalEarned = optNullableDouble(
                    item,
                    "totalEarned",
                    "total_earned",
                    "earned",
                    "totalEarnings",
                    "total_earnings"
                )
                val createdAt = parseRtdbTimestampMillis(
                    item,
                    "createdAt",
                    "created_at",
                    "submittedAt",
                    "timestamp"
                )
                val updatedAt = parseRtdbTimestampMillis(
                    item,
                    "updatedAt",
                    "updated_at"
                ).takeIf { it > 0L } ?: createdAt

                val matchIndex = indexByKey[key.trim().lowercase(Locale.US)]
                    ?: distIdField.takeIf { it.isNotBlank() }?.let { indexByAlias[it.lowercase(Locale.US)] }
                    ?: usernameField.takeIf { it.isNotBlank() }?.let { indexByAlias[it.lowercase(Locale.US)] }
                    ?: indexByAlias[key.trim().lowercase(Locale.US)]

                if (matchIndex != null) {
                    val existing = list[matchIndex]
                    val preferStatusNode = hasExplicitStatusField && updatedAt > existing.updatedAt
                    list[matchIndex] = existing.copy(
                        name = if (existing.name.isBlank() || existing.name == existing.id) {
                            nameField.ifBlank { existing.name }
                        } else existing.name,
                        phone = existing.phone.ifBlank { phoneField },
                        area = existing.area.ifBlank { areaField },
                        username = existing.username.ifBlank { usernameField.ifBlank { distIdField.ifBlank { existing.id } } },
                        password = existing.password.ifBlank { passwordField },
                        status = if (preferStatusNode) explicitStatus else existing.status,
                        commissionRate = existing.commissionRate ?: customRate,
                        walletBalance = if (existing.walletBalance == 0.0 && walletBalance != null) walletBalance else existing.walletBalance,
                        totalEarned = if (existing.totalEarned == 0.0 && totalEarned != null) totalEarned else existing.totalEarned,
                        createdAt = if (existing.createdAt > 0L) existing.createdAt else createdAt.takeIf { it > 0L } ?: existing.createdAt,
                        updatedAt = maxOf(existing.updatedAt, updatedAt)
                    )
                    registerAliases(matchIndex, key, distIdField, usernameField)
                } else {
                    // Only promote standalone /distributor_status entries that are approved/active (or disabled after provisioning)
                    // AND already have BOTH Distributor ID/username AND password provisioned.
                    val rawStatusLower = optFirstNonBlank(item, "status", "accountStatus", "account_status")
                        .lowercase(Locale.US)
                    if (rawStatusLower in setOf("deleted", "removed", "pending", "rejected", "under_review", "under review")) {
                        continue
                    }
                    val hasProvisionedId = distIdField.isNotBlank() || usernameField.isNotBlank()
                    val hasProvisionedPassword = passwordField.isNotBlank()
                    if (!hasProvisionedId || !hasProvisionedPassword) continue

                    val candidateId = distIdField.takeIf { isSafeRtdbKey(it) }
                        ?: key.trim().takeIf { isSafeRtdbKey(it) }
                        ?: continue
                    if (indexByKey.containsKey(candidateId.lowercase(Locale.US))) continue

                    val resolvedUsername = usernameField.ifBlank {
                        distIdField.ifBlank { emailField.ifBlank { candidateId } }
                    }
                    val resolvedName = nameField.ifBlank { resolvedUsername.ifBlank { candidateId } }
                    val resolvedCreated = createdAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    val entity = DistributorEntity(
                        id = candidateId,
                        name = resolvedName,
                        phone = phoneField,
                        area = areaField,
                        username = resolvedUsername,
                        password = passwordField,
                        status = explicitStatus,
                        commissionRate = customRate,
                        walletBalance = walletBalance ?: 0.0,
                        totalEarned = totalEarned ?: 0.0,
                        createdAt = resolvedCreated,
                        updatedAt = updatedAt.takeIf { it > 0L } ?: resolvedCreated
                    )
                    val idx = list.size
                    list.add(entity)
                    indexByKey[candidateId.lowercase(Locale.US)] = idx
                    registerAliases(idx, key, candidateId, distIdField, resolvedUsername)
                }
            }
        }

        // Only expose provisioned distributor accounts (ID/username AND password ready)
        val provisioned = list.filter { dist ->
            dist.id.isNotBlank() &&
                dist.username.isNotBlank() &&
                dist.password.isNotBlank()
        }

        return provisioned.sortedByDescending { maxOf(it.createdAt, it.updatedAt) } to
            earnings.sortedByDescending { it.timestamp }
    }

    private fun parseDistributorArea(obj: JSONObject): String {
        val base = optFirstNonBlank(obj, "area", "cityArea", "city_area", "zone", "location", "city")
        val district = optFirstNonBlank(obj, "district")
        return buildString {
            if (base.isNotBlank()) append(base)
            if (district.isNotBlank() && !base.contains(district, ignoreCase = true)) {
                if (isNotEmpty()) append(", ")
                append(district)
            }
        }
    }

    private fun hasDistributorStatusField(obj: JSONObject): Boolean =
        listOf("status", "accountStatus", "account_status", "isActive", "active", "enabled", "isEnabled", "isApproved", "approved")
            .any { obj.has(it) && !obj.isNull(it) }

    /**
     * Parses active/inactive state across string and boolean representations.
     * Returns null when the record is explicitly marked deleted/removed.
     */
    private fun parseDistributorActiveStatus(obj: JSONObject, defaultActive: Boolean = true): String? {
        val rawStatus = optFirstNonBlank(obj, "status", "accountStatus", "account_status")
            .lowercase(Locale.US)
        if (rawStatus == "deleted" || rawStatus == "removed") return null
        if (rawStatus.isNotBlank()) {
            return when (rawStatus) {
                "active", "approved", "enabled", "verified", "live", "true", "1", "yes", "on" ->
                    DistributorEntity.STATUS_ACTIVE
                "inactive", "disabled", "suspended", "blocked", "deactivated", "rejected",
                "pending", "under_review", "under review", "false", "0", "no", "off", "revoked", "closed" ->
                    DistributorEntity.STATUS_INACTIVE
                else -> if (defaultActive) DistributorEntity.STATUS_ACTIVE else DistributorEntity.STATUS_INACTIVE
            }
        }
        val boolKeys = listOf("isActive", "active", "enabled", "isEnabled", "isApproved", "approved")
        for (k in boolKeys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            when (val raw = obj.opt(k)) {
                is Boolean -> return if (raw) DistributorEntity.STATUS_ACTIVE else DistributorEntity.STATUS_INACTIVE
                is Number -> return if (raw.toInt() != 0) DistributorEntity.STATUS_ACTIVE else DistributorEntity.STATUS_INACTIVE
                is String -> {
                    val v = raw.trim().lowercase(Locale.US)
                    if (v == "true" || v == "1" || v == "yes" || v == "active" || v == "enabled" || v == "approved") {
                        return DistributorEntity.STATUS_ACTIVE
                    }
                    if (v == "false" || v == "0" || v == "no" || v == "inactive" || v == "disabled" || v == "blocked") {
                        return DistributorEntity.STATUS_INACTIVE
                    }
                }
            }
        }
        return if (defaultActive) DistributorEntity.STATUS_ACTIVE else DistributorEntity.STATUS_INACTIVE
    }

    private fun optNullableDouble(obj: JSONObject, vararg keys: String): Double? {
        for (k in keys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val raw = obj.opt(k)
            val parsed = when (raw) {
                is Number -> raw.toDouble()
                is String -> raw.trim().removeSuffix("%").trim().toDoubleOrNull()
                else -> null
            }
            if (parsed != null && !parsed.isNaN() && !parsed.isInfinite()) {
                return parsed
            }
        }
        return null
    }

    private fun parseDistributorWithdrawals(obj: JSONObject?): List<DistributorWithdrawalEntity> {
        if (obj == null) return emptyList()
        val list = mutableListOf<DistributorWithdrawalEntity>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = obj.optJSONObject(key) ?: continue
            val id = item.optString("id", key).ifBlank { key }
            val requestedAt = item.optLong("requestedAt", System.currentTimeMillis())
            val rawStatus = item.optString("status", DistributorWithdrawalEntity.STATUS_PENDING).lowercase(Locale.US)
            val normalizedStatus = when (rawStatus) {
                "paid" -> DistributorWithdrawalEntity.STATUS_PAID
                "rejected" -> DistributorWithdrawalEntity.STATUS_REJECTED
                else -> DistributorWithdrawalEntity.STATUS_PENDING
            }
            list.add(
                DistributorWithdrawalEntity(
                    id = id,
                    distributorId = item.optString("distributorId", ""),
                    distributorName = item.optString("distributorName", "Distributor"),
                    amount = item.optDouble("amount", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                    upiId = item.optString("upiId", ""),
                    status = normalizedStatus,
                    requestedAt = requestedAt,
                    paidAt = if (item.has("paidAt") && !item.isNull("paidAt")) item.optLong("paidAt") else null,
                    updatedAt = item.optLong("updatedAt", requestedAt)
                )
            )
        }
        return list.sortedByDescending { it.requestedAt }
    }

    private fun DistributorEntity.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("phone", phone)
        put("area", area)
        put("username", username)
        put("password", password)
        put("status", if (isActive) DistributorEntity.STATUS_ACTIVE else DistributorEntity.STATUS_INACTIVE)
        put("isActive", isActive)
        if (commissionRate != null) {
            put("commissionRate", commissionRate)
        } else {
            put("commissionRate", JSONObject.NULL)
        }
        put("walletBalance", walletBalance)
        put("totalEarned", totalEarned)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
    }

    private fun DistributorEarningEntity.toJson(): JSONObject = JSONObject().apply {
        put("rideId", rideId)
        put("captainName", captainName)
        put("rideFare", rideFare)
        put("commissionRate", commissionRate)
        put("commissionAmount", commissionAmount)
        put("timestamp", timestamp)
    }

    private fun DistributorWithdrawalEntity.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("distributorId", distributorId)
        put("distributorName", distributorName)
        put("amount", amount)
        put("upiId", upiId)
        put("status", status)
        put("requestedAt", requestedAt)
        put("paidAt", paidAt ?: JSONObject.NULL)
        put("updatedAt", updatedAt)
    }

    private fun parseReports(obj: JSONObject?): List<ReportEntity> {
        if (obj == null) return emptyList()
        val list = mutableListOf<ReportEntity>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = obj.optJSONObject(key) ?: continue
            val id = item.optString("id", key).ifBlank { key }
            val createdAt = item.optLong("createdAt", System.currentTimeMillis())
            val rawStatus = item.optString("status", ReportEntity.STATUS_OPEN).lowercase(Locale.US)
            val normalizedStatus = when (rawStatus) {
                "forwarded" -> ReportEntity.STATUS_FORWARDED
                "resolved", "completed" -> ReportEntity.STATUS_RESOLVED
                else -> ReportEntity.STATUS_OPEN
            }
            val rawTarget = item.optString("targetRole", ReportEntity.ROLE_DISTRIBUTOR)
            val normalizedTarget = if (rawTarget.equals("admin", ignoreCase = true)) {
                ReportEntity.ROLE_ADMIN
            } else {
                ReportEntity.ROLE_DISTRIBUTOR
            }
            val rawAssigned = item.optString("assignedTo", normalizedTarget)
            val normalizedAssigned = if (rawAssigned.equals("admin", ignoreCase = true)) {
                ReportEntity.ROLE_ADMIN
            } else {
                ReportEntity.ROLE_DISTRIBUTOR
            }
            val rawReporterRole = item.optString("reporterRole", ReportEntity.ROLE_RIDER)
            val normalizedReporterRole = if (rawReporterRole.equals("captain", ignoreCase = true)) {
                ReportEntity.ROLE_CAPTAIN
            } else {
                ReportEntity.ROLE_RIDER
            }
            list.add(
                ReportEntity(
                    id = id,
                    reporterRole = normalizedReporterRole,
                    reporterId = item.optString("reporterId", item.optString("reporterPhone", "")),
                    reporterName = item.optString("reporterName", "User"),
                    reporterPhone = item.optString("reporterPhone", ""),
                    targetRole = normalizedTarget,
                    distributorId = item.optString("distributorId", ""),
                    subject = item.optString("subject", "Support Issue"),
                    message = item.optString("message", ""),
                    status = normalizedStatus,
                    assignedTo = normalizedAssigned,
                    resolutionNote = item.optString("resolutionNote", ""),
                    forwardedByDistributorId = item.optString("forwardedByDistributorId", ""),
                    createdAt = createdAt,
                    updatedAt = item.optLong("updatedAt", createdAt)
                )
            )
        }
        return list.sortedByDescending { it.createdAt }
    }

    private fun ReportEntity.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("reporterRole", reporterRole)
        put("reporterId", reporterId)
        put("reporterName", reporterName)
        put("reporterPhone", reporterPhone)
        put("targetRole", targetRole)
        put("distributorId", distributorId)
        put("subject", subject)
        put("message", message)
        put("status", status)
        put("assignedTo", assignedTo)
        put("resolutionNote", resolutionNote)
        put("forwardedByDistributorId", forwardedByDistributorId)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
    }

    // --- Distributor Applications (RTDB: distributor_applications & distributor_status) ---
    suspend fun fetchDistributorApplications(): FetchResult<List<DistributorApplication>> =
        withContext(Dispatchers.IO) {
            try {
                val appsResult = getJson("distributor_applications")
                val statusResult = getJson("distributor_status")

                if (appsResult !is FetchResult.Success && statusResult !is FetchResult.Success) {
                    return@withContext when {
                        appsResult is FetchResult.PermissionDenied && statusResult is FetchResult.PermissionDenied -> appsResult
                        appsResult is FetchResult.Failure -> appsResult
                        statusResult is FetchResult.Failure -> statusResult
                        appsResult is FetchResult.PermissionDenied -> appsResult
                        statusResult is FetchResult.PermissionDenied -> statusResult
                        else -> FetchResult.Failure("Unable to load distributor applications")
                    }
                }

                val appsObj = (appsResult as? FetchResult.Success)?.data
                val statusObj = (statusResult as? FetchResult.Success)?.data
                FetchResult.Success(parseDistributorApplications(appsObj, statusObj))
            } catch (e: IOException) {
                FetchResult.Failure(e.message ?: "Network error")
            } catch (e: Exception) {
                FetchResult.Failure(e.message ?: "Parse error")
            }
        }

    suspend fun patchDistributorApplicationStatus(
        application: DistributorApplication,
        newStatus: String
    ): FetchResult<Unit> {
        val now = System.currentTimeMillis()
        val isRejected = newStatus.equals(DistributorApplication.STATUS_REJECTED, ignoreCase = true)
        val isApproved = newStatus.equals(DistributorApplication.STATUS_APPROVED, ignoreCase = true)
        val payload = JSONObject().apply {
            put("status", newStatus)
            if (isRejected) {
                put("isActive", false)
                put("distributorId", JSONObject.NULL)
                put("distributorPassword", JSONObject.NULL)
            } else if (isApproved) {
                put("isActive", true)
            }
            put("updatedAt", now)
        }
        val res = patchApplicationNodes(application, payload)
        if (isRejected && application.distributorId.isNotBlank()) {
            val sanitizedId = application.distributorId.trim()
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9_-]"), "")
            if (sanitizedId.isNotBlank()) deleteDistributor(sanitizedId)
            val exactId = application.distributorId.trim()
            if (isSafeRtdbKey(exactId) && exactId != sanitizedId) deleteDistributor(exactId)
        }
        return res
    }

    suspend fun patchDistributorApplicationCredentials(
        application: DistributorApplication,
        distributorId: String,
        distributorPassword: String,
        approvedDocStatuses: Map<String, KycDocReview> = emptyMap()
    ): FetchResult<Unit> {
        val now = System.currentTimeMillis()
        val payload = JSONObject().apply {
            put("status", DistributorApplication.STATUS_APPROVED)
            put("kycStatus", DistributorApplication.KYC_VERIFIED)
            put("distributorId", distributorId)
            put("distributorPassword", distributorPassword)
            put("isActive", true)
            put("rejectionReasons", JSONObject.NULL)
            if (approvedDocStatuses.isNotEmpty()) {
                put("documentStatus", encodeDocStatusesJson(approvedDocStatuses))
            }
            put("updatedAt", now)
        }
        val res = patchApplicationNodes(application, payload)
        if (res is FetchResult.Success) {
            // Ensure approved & provisioned distributor immediately exists and is active in /distributors/{id}
            val safeDistId = distributorId.trim()
                .takeIf { isSafeRtdbKey(it) }
                ?: distributorId.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_-]"), "")
            if (safeDistId.isNotBlank()) {
                val existingObj = (getJson("distributors/$safeDistId") as? FetchResult.Success)?.data
                val existingRate = existingObj?.let { optNullableDouble(it, "commissionRate", "commission_rate") }
                val existingWallet = existingObj?.let { optNullableDouble(it, "walletBalance", "wallet_balance") } ?: 0.0
                val existingEarned = existingObj?.let { optNullableDouble(it, "totalEarned", "total_earned") } ?: 0.0
                val existingCreated = existingObj?.let { parseRtdbTimestampMillis(it, "createdAt", "created_at") }
                    ?.takeIf { it > 0L } ?: now
                patchDistributorDetails(
                    id = safeDistId,
                    name = application.fullName.ifBlank { distributorId },
                    phone = application.phone.filter { it.isDigit() }.takeLast(10),
                    area = application.cityArea,
                    username = distributorId,
                    password = distributorPassword,
                    commissionRate = existingRate,
                    updatedAt = now
                )
                patchJson(
                    "distributors/$safeDistId",
                    JSONObject().apply {
                        put("status", DistributorEntity.STATUS_ACTIVE)
                        put("isActive", true)
                        put("walletBalance", existingWallet)
                        put("totalEarned", existingEarned)
                        put("createdAt", existingCreated)
                        put("updatedAt", now)
                    }
                )
            }
        }
        return res
    }

    suspend fun patchDistributorDocumentRejection(
        application: DistributorApplication,
        docKey: String,
        reason: String,
        mergedDocStatuses: Map<String, KycDocReview>
    ): FetchResult<Unit> {
        val now = System.currentTimeMillis()
        val reasonsObj = JSONObject().apply {
            mergedDocStatuses.forEach { (k, review) ->
                if (review.isRejected && review.reason.isNotBlank()) {
                    put(k, review.reason)
                }
            }
            put(docKey, reason)
        }
        val payload = JSONObject().apply {
            put("status", DistributorApplication.STATUS_REJECTED)
            put("kycStatus", DistributorApplication.KYC_REJECTED)
            put("isActive", false)
            put("distributorId", JSONObject.NULL)
            put("distributorPassword", JSONObject.NULL)
            put("documentStatus", encodeDocStatusesJson(mergedDocStatuses))
            put("rejectionReasons", reasonsObj)
            put("updatedAt", now)
        }
        val res = patchApplicationNodes(application, payload)
        if (application.distributorId.isNotBlank()) {
            val sanitizedId = application.distributorId.trim()
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9_-]"), "")
            if (sanitizedId.isNotBlank()) deleteDistributor(sanitizedId)
            val exactId = application.distributorId.trim()
            if (isSafeRtdbKey(exactId) && exactId != sanitizedId) deleteDistributor(exactId)
        }
        return res
    }

    suspend fun patchDistributorDocumentApproval(
        application: DistributorApplication,
        docKey: String
    ): FetchResult<Unit> {
        val now = System.currentTimeMillis()
        val docStatusEntry = JSONObject().apply {
            put("status", KycDocReview.STATUS_APPROVED)
            put("reason", "")
            put("updatedAt", now)
        }
        val res = patchApplicationNodes(
            application,
            JSONObject().apply {
                put("updatedAt", now)
            }
        )
        // Patch the nested documentStatus/{docKey} and clear rejectionReasons/{docKey}
        patchNestedOnTargets(
            application = application,
            suffixPath = "documentStatus/$docKey",
            payload = docStatusEntry
        )
        patchNestedOnTargets(
            application = application,
            suffixPath = "rejectionReasons/$docKey",
            payload = null
        )
        return res
    }

    suspend fun patchDistributorDocumentReupload(
        application: DistributorApplication,
        docKey: String,
        newDataUrl: String,
        nextAppStatus: String
    ): FetchResult<Unit> {
        val now = System.currentTimeMillis()
        val urlField = DistributorApplicationDocuments.rtdbUrlField(docKey)
        val statusRes = patchApplicationNodes(
            application,
            JSONObject().apply {
                put("status", nextAppStatus)
                put("kycStatus", DistributorApplication.KYC_SUBMITTED)
                put("updatedAt", now)
            }
        )
        if (statusRes !is FetchResult.Success) return statusRes

        // Update only the re-uploaded document URL and reset only its status/reason
        val docUpdateRes = patchNestedOnTargets(
            application = application,
            suffixPath = "documents/$urlField",
            rawJson = JSONObject.quote(newDataUrl)
        )
        patchNestedOnTargets(
            application = application,
            suffixPath = "documentStatus/$docKey",
            payload = JSONObject().apply {
                put("status", KycDocReview.STATUS_PENDING)
                put("reason", "")
                put("reuploadedAt", now)
            }
        )
        patchNestedOnTargets(
            application = application,
            suffixPath = "rejectionReasons/$docKey",
            payload = null
        )
        return if (docUpdateRes is FetchResult.Success) FetchResult.Success(Unit) else statusRes
    }

    private fun encodeDocStatusesJson(docStatuses: Map<String, KycDocReview>): JSONObject =
        JSONObject().apply {
            docStatuses.forEach { (key, review) ->
                put(
                    key,
                    JSONObject().apply {
                        put("status", review.status)
                        put("reason", review.reason)
                    }
                )
            }
        }

    private suspend fun patchNestedOnTargets(
        application: DistributorApplication,
        suffixPath: String,
        payload: JSONObject? = null,
        rawJson: String? = null
    ): FetchResult<Unit> {
        val targets = buildApplicationTargets(application)
        var anySuccess = false
        var lastError: FetchResult<Unit> = FetchResult.Failure("No valid RTDB path for application")
        for (base in targets) {
            val fullPath = "$base/$suffixPath"
            val res = when {
                rawJson != null -> putRawValue(fullPath, rawJson)
                payload != null -> putJson(fullPath, payload)
                else -> putRawValue(fullPath, "null")
            }
            when (res) {
                is FetchResult.Success -> anySuccess = true
                is FetchResult.PermissionDenied -> lastError = res
                is FetchResult.Failure -> lastError = res
            }
        }
        return if (anySuccess) FetchResult.Success(Unit) else lastError
    }

    private fun buildApplicationTargets(application: DistributorApplication): Set<String> {
        val targets = linkedSetOf<String>()
        if (application.existsInApplicationsNode && isSafeRtdbKey(application.id)) {
            targets.add("distributor_applications/${application.id}")
        }
        val statusKey = application.statusNodeKey.ifBlank { application.referenceNumber.ifBlank { application.id } }
        if (isSafeRtdbKey(statusKey) && (application.existsInStatusNode || application.referenceNumber.isNotBlank())) {
            targets.add("distributor_status/$statusKey")
        }
        if (targets.isEmpty() && isSafeRtdbKey(application.id)) {
            targets.add("distributor_applications/${application.id}")
        }
        return targets
    }

    private suspend fun patchApplicationNodes(
        application: DistributorApplication,
        payload: JSONObject
    ): FetchResult<Unit> {
        val targets = linkedSetOf<String>()
        if (application.existsInApplicationsNode && isSafeRtdbKey(application.id)) {
            targets.add("distributor_applications/${application.id}")
        }
        val statusKey = application.statusNodeKey.ifBlank { application.referenceNumber.ifBlank { application.id } }
        if (isSafeRtdbKey(statusKey) && (application.existsInStatusNode || application.referenceNumber.isNotBlank())) {
            targets.add("distributor_status/$statusKey")
        }
        if (targets.isEmpty() && isSafeRtdbKey(application.id)) {
            targets.add("distributor_applications/${application.id}")
        }

        var anySuccess = false
        var lastError: FetchResult<Unit> = FetchResult.Failure("No valid RTDB path for application")
        for (path in targets) {
            when (val res = patchJson(path, payload)) {
                is FetchResult.Success -> anySuccess = true
                is FetchResult.PermissionDenied -> lastError = res
                is FetchResult.Failure -> lastError = res
            }
        }
        return if (anySuccess) FetchResult.Success(Unit) else lastError
    }

    private fun isSafeRtdbKey(key: String): Boolean {
        if (key.isBlank()) return false
        return key.none { it == '.' || it == '#' || it == '$' || it == '[' || it == ']' || it == '/' }
    }

    private fun parseDistributorApplications(
        appsObj: JSONObject?,
        statusObj: JSONObject?
    ): List<DistributorApplication> {
        val results = mutableListOf<DistributorApplication>()
        val byId = mutableMapOf<String, Int>()
        val byRef = mutableMapOf<String, Int>()

        if (appsObj != null) {
            val keys = appsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = appsObj.optJSONObject(key) ?: continue
                val parsed = parseSingleDistributorApplication(
                    key = key,
                    obj = item,
                    fromAppsNode = true,
                    fromStatusNode = false
                )
                val idx = results.size
                results.add(parsed)
                byId[key] = idx
                if (parsed.referenceNumber.isNotBlank()) {
                    byRef[parsed.referenceNumber.uppercase(Locale.US)] = idx
                }
            }
        }

        if (statusObj != null) {
            val keys = statusObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = statusObj.optJSONObject(key) ?: continue
                val parsedStatus = parseSingleDistributorApplication(
                    key = key,
                    obj = item,
                    fromAppsNode = false,
                    fromStatusNode = true
                )
                val matchIndex = byRef[key.uppercase(Locale.US)]
                    ?: byRef[parsedStatus.referenceNumber.uppercase(Locale.US)]
                    ?: byId[key]

                if (matchIndex != null) {
                    val existing = results[matchIndex]
                    val preferStatusNode = parsedStatus.updatedAtMillis >= existing.updatedAtMillis &&
                        parsedStatus.updatedAtMillis > 0L
                    val mergedDocs = DistributorApplicationDocuments(
                        aadhaarUrl = existing.documents.aadhaarUrl.ifBlank { parsedStatus.documents.aadhaarUrl },
                        panUrl = existing.documents.panUrl.ifBlank { parsedStatus.documents.panUrl },
                        voterUrl = existing.documents.voterUrl.ifBlank { parsedStatus.documents.voterUrl },
                        educationUrl = existing.documents.educationUrl.ifBlank { parsedStatus.documents.educationUrl }
                    )
                    val mergedDocStatuses = if (preferStatusNode && parsedStatus.docStatuses.isNotEmpty()) {
                        existing.docStatuses + parsedStatus.docStatuses
                    } else {
                        parsedStatus.docStatuses + existing.docStatuses
                    }
                    results[matchIndex] = existing.copy(
                        referenceNumber = existing.referenceNumber.ifBlank { parsedStatus.referenceNumber },
                        fullName = if (existing.fullName == "Unnamed Applicant") {
                            parsedStatus.fullName
                        } else existing.fullName,
                        phone = existing.phone.ifBlank { parsedStatus.phone },
                        email = existing.email.ifBlank { parsedStatus.email },
                        cityArea = existing.cityArea.ifBlank { parsedStatus.cityArea },
                        experience = existing.experience.ifBlank { parsedStatus.experience },
                        status = if (preferStatusNode && parsedStatus.rawStatusPresent) {
                            parsedStatus.status
                        } else existing.status,
                        kycStatus = if (preferStatusNode && parsedStatus.kycStatus.isNotBlank()) {
                            parsedStatus.kycStatus
                        } else existing.kycStatus.ifBlank { parsedStatus.kycStatus },
                        distributorId = existing.distributorId.ifBlank { parsedStatus.distributorId },
                        distributorPassword = existing.distributorPassword.ifBlank { parsedStatus.distributorPassword },
                        documents = mergedDocs,
                        docStatuses = mergedDocStatuses,
                        createdAtMillis = if (existing.createdAtMillis > 0L) existing.createdAtMillis else parsedStatus.createdAtMillis,
                        updatedAtMillis = maxOf(existing.updatedAtMillis, parsedStatus.updatedAtMillis),
                        existsInStatusNode = true,
                        statusNodeKey = key
                    )
                } else {
                    val idx = results.size
                    results.add(parsedStatus)
                    byId[key] = idx
                    if (parsedStatus.referenceNumber.isNotBlank()) {
                        byRef[parsedStatus.referenceNumber.uppercase(Locale.US)] = idx
                    }
                }
            }
        }

        return results.sortedByDescending { maxOf(it.createdAtMillis, it.updatedAtMillis) }
    }

    private fun parseSingleDistributorApplication(
        key: String,
        obj: JSONObject,
        fromAppsNode: Boolean,
        fromStatusNode: Boolean
    ): DistributorApplication {
        val rawRef = optFirstNonBlank(
            obj,
            "referenceNumber",
            "reference_number",
            "refNumber",
            "refNo",
            "applicationNumber"
        )
        val referenceNumber = rawRef.ifBlank {
            if (key.startsWith("HT-", ignoreCase = true) || fromStatusNode) key else ""
        }
        val fullName = optFirstNonBlank(obj, "fullName", "full_name", "name")
        val phone = optFirstNonBlank(obj, "phone", "phoneNumber", "phone_number", "mobile")
        val email = optFirstNonBlank(obj, "email", "emailAddress", "email_address")
        val cityAreaRaw = optFirstNonBlank(obj, "cityArea", "city_area", "city", "area", "location")
        val districtRaw = optFirstNonBlank(obj, "district")
        val combinedLocation = buildString {
            if (cityAreaRaw.isNotBlank()) append(cityAreaRaw)
            if (districtRaw.isNotBlank() && !cityAreaRaw.contains(districtRaw, ignoreCase = true)) {
                if (isNotEmpty()) append(", ")
                append(districtRaw)
            }
        }
        val experience = optFirstNonBlank(
            obj,
            "experience",
            "currentBusiness",
            "current_business",
            "business",
            "experienceBusiness"
        )
        val rawStatus = optFirstNonBlank(obj, "status")
        val kycStatus = optFirstNonBlank(obj, "kycStatus", "kyc_status")
        val distributorId = optFirstNonBlank(obj, "distributorId", "distributor_id")
        val distributorPassword = optFirstNonBlank(obj, "distributorPassword", "distributor_password", "password")
        val docsObj = obj.optJSONObject("documents") ?: obj.optJSONObject("kycDocuments")
        val documents = DistributorApplicationDocuments(
            aadhaarUrl = optDocUrl(docsObj, obj, "aadhaarUrl", "aadhaar_url", "aadhaar", "aadhaarPhoto", "aadhaarBase64"),
            panUrl = optDocUrl(docsObj, obj, "panUrl", "pan_url", "pan", "panPhoto", "panBase64"),
            voterUrl = optDocUrl(docsObj, obj, "voterUrl", "voter_url", "voter", "voterIdUrl", "voterId", "voterPhoto", "voterBase64"),
            educationUrl = optDocUrl(docsObj, obj, "educationUrl", "education_url", "education", "educationPhoto", "educationBase64")
        )
        val docStatuses = parseDocStatuses(obj)
        val createdAtMs = parseRtdbTimestampMillis(obj, "createdAt", "created_at", "submittedAt", "timestamp")
        val updatedAtMs = parseRtdbTimestampMillis(obj, "updatedAt", "updated_at")
        return DistributorApplication(
            id = key,
            referenceNumber = referenceNumber,
            fullName = fullName.ifBlank { "Unnamed Applicant" },
            phone = phone,
            email = email,
            cityArea = combinedLocation,
            experience = experience,
            status = DistributorApplication.normalizeStatus(rawStatus),
            rawStatusPresent = rawStatus.isNotBlank(),
            kycStatus = kycStatus,
            distributorId = distributorId,
            distributorPassword = distributorPassword,
            documents = documents,
            docStatuses = docStatuses,
            createdAtMillis = createdAtMs,
            updatedAtMillis = updatedAtMs,
            existsInApplicationsNode = fromAppsNode,
            existsInStatusNode = fromStatusNode,
            statusNodeKey = if (fromStatusNode) key else referenceNumber
        )
    }

    private fun parseDocStatuses(obj: JSONObject): Map<String, KycDocReview> {
        val map = mutableMapOf<String, KycDocReview>()
        val statusObj = obj.optJSONObject("documentStatus")
            ?: obj.optJSONObject("document_status")
            ?: obj.optJSONObject("docStatuses")
            ?: obj.optJSONObject("doc_status")
        if (statusObj != null) {
            val keys = statusObj.keys()
            while (keys.hasNext()) {
                val rawKey = keys.next()
                val normalizedKey = normalizeDocKey(rawKey)
                val nested = statusObj.optJSONObject(rawKey)
                if (nested != null) {
                    val status = KycDocReview.normalize(nested.optString("status"))
                    val reason = nested.optString("reason", nested.optString("rejectionReason", "")).trim()
                    map[normalizedKey] = KycDocReview(status = status, reason = reason)
                } else {
                    val rawVal = statusObj.optString(rawKey).trim()
                    if (rawVal.isNotBlank() && !rawVal.equals("null", ignoreCase = true)) {
                        map[normalizedKey] = KycDocReview(status = KycDocReview.normalize(rawVal), reason = "")
                    }
                }
            }
        }
        val reasonsObj = obj.optJSONObject("rejectionReasons")
            ?: obj.optJSONObject("documentRejectionReasons")
            ?: obj.optJSONObject("rejectedDocuments")
        if (reasonsObj != null) {
            val keys = reasonsObj.keys()
            while (keys.hasNext()) {
                val rawKey = keys.next()
                val normalizedKey = normalizeDocKey(rawKey)
                val reason = reasonsObj.optString(rawKey).trim()
                if (reason.isNotBlank() && !reason.equals("null", ignoreCase = true)) {
                    map[normalizedKey] = KycDocReview(
                        status = KycDocReview.STATUS_REJECTED,
                        reason = reason
                    )
                }
            }
        }
        return map
    }

    private fun normalizeDocKey(rawKey: String): String {
        val lower = rawKey.trim().lowercase(Locale.US)
        return when {
            lower.contains("aadhaar") || lower.contains("aadhar") -> DistributorApplicationDocuments.DOC_KEY_AADHAAR
            lower.contains("pan") -> DistributorApplicationDocuments.DOC_KEY_PAN
            lower.contains("voter") -> DistributorApplicationDocuments.DOC_KEY_VOTER
            lower.contains("edu") -> DistributorApplicationDocuments.DOC_KEY_EDUCATION
            else -> lower
        }
    }

    private fun optFirstNonBlank(obj: JSONObject, vararg keys: String): String {
        for (k in keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                val value = obj.optString(k, "").trim()
                if (value.isNotBlank() && !value.equals("null", ignoreCase = true)) {
                    return value
                }
            }
        }
        return ""
    }

    private fun optDocUrl(docsObj: JSONObject?, rootObj: JSONObject, vararg keys: String): String {
        if (docsObj != null) {
            val nested = optFirstNonBlank(docsObj, *keys)
            if (nested.isNotBlank()) return nested
        }
        return optFirstNonBlank(rootObj, *keys)
    }

    private fun parseRtdbTimestampMillis(obj: JSONObject, vararg keys: String): Long {
        for (k in keys) {
            if (!obj.has(k) || obj.isNull(k)) continue
            val raw = obj.opt(k)
            val parsed = when (raw) {
                is Number -> raw.toLong()
                is String -> raw.toLongOrNull() ?: 0L
                else -> 0L
            }
            if (parsed > 0L) {
                // Convert seconds timestamps to milliseconds if needed
                return if (parsed < 10_000_000_000L) parsed * 1000L else parsed
            }
        }
        return 0L
    }

    companion object {
        const val DEFAULT_RTDB_URL =
            "https://hepi-terabel-default-rtdb.asia-southeast1.firebasedatabase.app"
    }
}
