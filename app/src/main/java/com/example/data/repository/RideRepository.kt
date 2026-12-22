package com.example.data.repository

import android.content.Context
import com.example.data.local.CaptainKycEntity
import com.example.data.local.CaptainSessionEntity
import com.example.data.local.DistributorEarningEntity
import com.example.data.local.DistributorEntity
import com.example.data.local.DistributorWithdrawalEntity
import com.example.data.local.FareRateEntity
import com.example.data.local.HepiTerabelDao
import com.example.data.local.PlatformSettingsEntity
import com.example.data.local.ReportEntity
import com.example.data.local.RideEntity
import com.example.data.local.UserEntity
import com.example.data.local.WithdrawalEntity
import com.example.data.model.AppUpdateConfig
import com.example.data.model.DEFAULT_ADMIN_UPI_ID
import com.example.data.model.DEFAULT_COMMISSION_PERCENT
import com.example.data.model.DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT
import com.example.data.model.DEFAULT_FARE_RATES
import com.example.data.model.DEFAULT_MERCHANT_NAME
import com.example.data.model.DEMO_CAPTAINS
import com.example.data.model.FareRate
import com.example.data.model.Landmark
import com.example.data.model.PaymentMethod
import com.example.data.model.RideChatMessage
import com.example.data.model.RideStatus
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import com.example.data.model.calculateRideCommission
import com.example.data.model.computeDistanceKm
import com.example.data.model.generateRideOtp
import com.example.data.model.generateVehicleNumber
import com.example.data.model.roundToTwoDecimals
import com.example.data.remote.CloudSyncState
import com.example.data.remote.CloudSyncStatus
import com.example.data.remote.FetchResult
import com.example.data.remote.FirebaseRtdbClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed class DistributorAuthResult {
    data class Success(val distributor: DistributorEntity) : DistributorAuthResult()
    data object InvalidCredentials : DistributorAuthResult()
    data object Inactive : DistributorAuthResult()
}

interface RideRepository {
    val allRides: Flow<List<RideEntity>>
    val activeRide: Flow<RideEntity?>
    val searchingRides: Flow<List<RideEntity>>
    val captainSession: Flow<CaptainSessionEntity?>
    val allUsers: Flow<List<UserEntity>>
    val allKycs: Flow<List<CaptainKycEntity>>
    val allWithdrawals: Flow<List<WithdrawalEntity>>
    val allDistributors: Flow<List<DistributorEntity>>
    val allDistributorEarnings: Flow<List<DistributorEarningEntity>>
    val allDistributorWithdrawals: Flow<List<DistributorWithdrawalEntity>>
    val allReports: Flow<List<ReportEntity>>
    val fareRates: Flow<Map<VehicleType, FareRate>>
    val commissionPercent: Flow<Double>
    val platformSettings: Flow<PlatformSettingsEntity?>
    val cloudSyncState: StateFlow<CloudSyncState>

    suspend fun ensureDefaultsSeeded()
    suspend fun syncWithCloud(): Boolean

    fun getActiveSessionPhone(): String?
    fun saveActiveSessionPhone(phone: String?)
    fun observeUser(phone: String): Flow<UserEntity?>
    suspend fun loginOrRegisterUser(
        name: String,
        phone: String,
        role: UserRole,
        uid: String = ""
    ): UserEntity
    suspend fun loginOrRegisterEmailUser(
        uid: String,
        email: String,
        name: String,
        mobilePhone: String,
        role: UserRole,
        isCreateAccount: Boolean
    ): Result<UserEntity>
    suspend fun isMobileAvailableForSignup(mobilePhone: String): Boolean
    suspend fun findRtdbUserByMobile(
        mobilePhone: String,
        preferredRole: UserRole? = null
    ): com.example.data.remote.FirestoreUserRecord?
    suspend fun loginAsAdmin(adminId: String, password: String): UserEntity?
    suspend fun loginAsAdminByEmail(uid: String, email: String): UserEntity?
    suspend fun switchUserRole(phone: String, newRole: UserRole)
    suspend fun updatePaymentPreference(phone: String, method: PaymentMethod)
    suspend fun setCaptainBlocked(phone: String, blocked: Boolean)
    suspend fun updateUserProfile(
        phone: String,
        name: String,
        profilePhotoBase64: String,
        vehicleType: VehicleType? = null,
        vehicleNumber: String? = null
    ): Boolean
    suspend fun updateCaptainLiveLocation(phone: String, lat: Double, lng: Double, isOnline: Boolean)
    suspend fun updateRideLiveLocation(
        rideId: String,
        isCaptain: Boolean,
        captainPhone: String?,
        lat: Double,
        lng: Double
    )
    suspend fun clearSessionOnLogout(phone: String?)

    // Captain KYC & Verification
    suspend fun saveCaptainKyc(kyc: CaptainKycEntity)
    suspend fun approveCaptainKyc(phone: String)
    suspend fun rejectCaptainKyc(phone: String, reason: String)

    suspend fun updateFareRate(vehicleType: VehicleType, baseFare: Int, perKmRate: Int)
    suspend fun resetFareRatesToDefault()
    suspend fun updateCommissionPercent(percent: Double)
    suspend fun updateDefaultDistributorCommissionPercent(percent: Double)
    suspend fun updateUpiSettings(adminUpiId: String, merchantName: String)
    suspend fun submitRideUpiUtr(rideId: String, utr: String)
    suspend fun verifyRidePayment(rideId: String)
    suspend fun updateRidePaymentMethod(rideId: String, paymentMethod: PaymentMethod)

    // Withdrawals & Payouts
    suspend fun requestWithdrawal(
        captainPhone: String,
        captainName: String,
        amount: Double,
        payoutMethod: String,
        payoutDetails: String,
        upiId: String,
        adminCommissionDeducted: Double,
        upiNetEarnedSnapshot: Double,
        cashCommissionSnapshot: Double
    ): WithdrawalEntity

    suspend fun markWithdrawalPaid(withdrawalId: String)
    suspend fun rejectWithdrawal(withdrawalId: String)

    suspend fun bookRide(
        rider: UserEntity,
        pickup: Landmark,
        dropoff: Landmark,
        vehicleType: VehicleType,
        paymentMethod: PaymentMethod
    ): RideEntity

    suspend fun createSampleIncomingRequest(preferredVehicleType: VehicleType? = null): RideEntity
    suspend fun acceptRide(rideId: String, captainName: String, captainPhone: String): Boolean
    suspend fun assignDemoCaptain(rideId: String)
    suspend fun startRideWithOtp(rideId: String, enteredOtp: String): Boolean
    suspend fun completeRide(rideId: String): Boolean
    suspend fun cancelRide(rideId: String)
    suspend fun rejectRide(rideId: String)

    suspend fun setCaptainOnline(online: Boolean, requesterPhone: String? = null): Boolean

    // Distributors
    fun getActiveDistributorId(): String?
    fun saveActiveDistributorId(distributorId: String?)
    suspend fun createDistributor(
        name: String,
        phone: String,
        area: String,
        username: String,
        password: String,
        commissionRate: Double? = null
    ): DistributorEntity
    suspend fun updateDistributorCommissionRate(id: String, commissionRate: Double?)
    suspend fun updateDistributorDetails(
        id: String,
        name: String,
        phone: String,
        area: String,
        username: String,
        password: String,
        commissionRate: Double?
    )
    suspend fun setDistributorStatus(id: String, active: Boolean)
    suspend fun deleteDistributor(id: String)
    suspend fun requestDistributorWithdrawal(
        distributorId: String,
        distributorName: String,
        amount: Double,
        upiId: String
    ): DistributorWithdrawalEntity?
    suspend fun markDistributorWithdrawalPaid(withdrawalId: String)
    suspend fun rejectDistributorWithdrawal(withdrawalId: String)
    suspend fun authenticateDistributor(usernameOrId: String, password: String): DistributorAuthResult
    suspend fun resolveDistributorSessionForAuth(
        uid: String,
        mobile: String,
        email: String,
        displayName: String
    ): DistributorAuthResult
    suspend fun checkCaptainRegistrationAvailability(phone: String, email: String): String?
    suspend fun registerCaptainUnderDistributor(
        distributorId: String,
        name: String,
        phone: String,
        email: String,
        uid: String,
        vehicleType: VehicleType,
        vehicleNumber: String,
        documentIdNumber: String,
        loginPin: String,
        aadhaarFrontBase64: String,
        aadhaarBackBase64: String,
        dlPhotoBase64: String,
        rcPhotoBase64: String
    ): UserEntity

    // Reports / Help Support Tickets
    suspend fun submitReport(
        reporterRole: String,
        reporterId: String,
        reporterName: String,
        reporterPhone: String,
        targetRole: String,
        distributorId: String,
        subject: String,
        message: String
    ): ReportEntity
    suspend fun markReportResolved(reportId: String, resolutionNote: String)
    suspend fun forwardReportToAdmin(reportId: String, distributorId: String)

    // In-App Masked Quick Chat (rides/{rideId}/messages)
    suspend fun fetchRideMessages(rideId: String): List<RideChatMessage>?
    suspend fun sendRideMessage(rideId: String, senderRole: String, text: String): RideChatMessage

    // Automatic In-App Update Config (/app_config/latest_update)
    suspend fun fetchLatestUpdateConfig(): FetchResult<AppUpdateConfig?>
    suspend fun saveLatestUpdateConfig(config: AppUpdateConfig): FetchResult<Unit>
}

class LocalRoomRideRepository(
    context: Context,
    private val dao: HepiTerabelDao,
    private val rtdbClient: FirebaseRtdbClient = FirebaseRtdbClient()
) : RideRepository {

    private val prefs = context.getSharedPreferences("hepi_terabel_session", Context.MODE_PRIVATE)
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _cloudSyncState = MutableStateFlow(CloudSyncState())
    override val cloudSyncState: StateFlow<CloudSyncState> = _cloudSyncState.asStateFlow()

    override val allRides: Flow<List<RideEntity>> = dao.observeAllRides()
    override val activeRide: Flow<RideEntity?> = dao.observeActiveRide()
    override val searchingRides: Flow<List<RideEntity>> = dao.observeSearchingRides()
    override val captainSession: Flow<CaptainSessionEntity?> = dao.observeCaptainSession()
    override val allUsers: Flow<List<UserEntity>> = dao.observeAllUsers()
    override val allKycs: Flow<List<CaptainKycEntity>> = dao.observeAllKycs()
    override val allWithdrawals: Flow<List<WithdrawalEntity>> = dao.observeAllWithdrawals()
    override val allDistributors: Flow<List<DistributorEntity>> = dao.observeAllDistributors()
    override val allDistributorEarnings: Flow<List<DistributorEarningEntity>> = dao.observeAllDistributorEarnings()
    override val allDistributorWithdrawals: Flow<List<DistributorWithdrawalEntity>> = dao.observeAllDistributorWithdrawals()
    override val allReports: Flow<List<ReportEntity>> = dao.observeAllReports()
    private val deletedDistributorIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    override val platformSettings: Flow<PlatformSettingsEntity?> =
        dao.observePlatformSettings()

    override val commissionPercent: Flow<Double> =
        platformSettings.map { it?.commissionPercent ?: DEFAULT_COMMISSION_PERCENT }

    override val fareRates: Flow<Map<VehicleType, FareRate>> =
        dao.observeFareRates().map { rows ->
            val merged = DEFAULT_FARE_RATES.toMutableMap()
            rows.forEach { entity ->
                val type = entity.type()
                merged[type] = FareRate(type, entity.baseFare, entity.perKmRate)
            }
            merged
        }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    override suspend fun ensureDefaultsSeeded() {
        val defaults = VehicleType.entries.map {
            FareRateEntity(
                vehicleType = it.name,
                baseFare = it.baseFare,
                perKmRate = it.perKmRate,
                updatedAt = 1L
            )
        }
        dao.insertFareRatesIfAbsent(defaults)

        if (dao.getPlatformSettings() == null) {
            dao.upsertPlatformSettings(
                PlatformSettingsEntity(
                    id = 1,
                    commissionPercent = DEFAULT_COMMISSION_PERCENT,
                    defaultDistributorCommissionPercent = DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT,
                    updatedAt = 1L
                )
            )
        }

        DEMO_CAPTAINS.forEachIndexed { idx, profile ->
            val existing = dao.getUser(profile.phone)
            val vehicleType = VehicleType.entries[idx % 3]
            val primaryPlate = profile.plateByVehicle[vehicleType] ?: generateVehicleNumber(vehicleType)
            if (existing == null) {
                dao.upsertUser(
                    UserEntity(
                        phone = profile.phone,
                        name = profile.name,
                        role = UserRole.CAPTAIN.name,
                        defaultPayment = PaymentMethod.UPI.name,
                        vehicleNumber = primaryPlate,
                        vehicleType = vehicleType.name,
                        isBlocked = false,
                        updatedAt = 1L
                    )
                )
            }
            // Pre-seed approved KYC for demo captains so demo matching & Admin KYC list look complete
            if (dao.getKyc(profile.phone) == null) {
                dao.upsertKyc(
                    CaptainKycEntity(
                        phone = profile.phone,
                        fullName = profile.name,
                        vehicleType = vehicleType.name,
                        vehicleNumber = primaryPlate,
                        aadhaarNumber = "42105678${1000 + idx * 111}",
                        dlNumber = "KA05202000${1234 + idx}",
                        rcNumber = "RC${primaryPlate.replace(" ", "")}",
                        personalDone = true,
                        aadhaarDone = true,
                        dlDone = true,
                        rcDone = true,
                        selfieDone = true,
                        kycStatus = CaptainKycEntity.STATUS_APPROVED,
                        rejectionReason = "",
                        updatedAt = 1L
                    )
                )
            }
        }

        syncWithCloud()
    }

    override suspend fun syncWithCloud(): Boolean {
        return when (val result = rtdbClient.fetchAll()) {
            is FetchResult.PermissionDenied -> {
                _cloudSyncState.value = CloudSyncState(
                    status = CloudSyncStatus.PERMISSION_DENIED,
                    lastSyncedAtMs = _cloudSyncState.value.lastSyncedAtMs,
                    errorDetail = "HTTP ${result.code}: Enable Read/Write in Firebase RTDB Rules"
                )
                false
            }

            is FetchResult.Failure -> {
                _cloudSyncState.value = CloudSyncState(
                    status = CloudSyncStatus.OFFLINE,
                    lastSyncedAtMs = _cloudSyncState.value.lastSyncedAtMs,
                    errorDetail = result.message
                )
                false
            }

            is FetchResult.Success -> {
                val remote = result.data

                // Reconcile Fare Rates (/fares)
                val localRates = dao.getAllFareRatesList().associateBy { it.vehicleType }
                if (remote.fareRates.isEmpty()) {
                    localRates.values.forEach { rtdbClient.putFareRate(it) }
                } else {
                    val remoteRateMap = remote.fareRates.associateBy { it.vehicleType }
                    remote.fareRates.forEach { r ->
                        val l = localRates[r.vehicleType]
                        if (l == null || r.updatedAt >= l.updatedAt) {
                            dao.upsertFareRate(r)
                        }
                    }
                    localRates.values.forEach { l ->
                        val r = remoteRateMap[l.vehicleType]
                        if (r == null || l.updatedAt > r.updatedAt) {
                            rtdbClient.putFareRate(l)
                        }
                    }
                }

                // Reconcile Users (/users/{userId}) and Captains (/captains/{captainId})
                val localUsers = dao.getAllUsersList().associateBy { it.phone }
                if (remote.users.isEmpty()) {
                    localUsers.values.forEach { u ->
                        rtdbClient.putUser(u)
                        if (u.userRole() == UserRole.CAPTAIN) {
                            val kycStatus = dao.getKyc(u.phone)?.kycStatus ?: CaptainKycEntity.STATUS_NOT_SUBMITTED
                            rtdbClient.putCaptainProfile(u, kycStatus)
                        }
                    }
                } else {
                    val remoteUserMap = remote.users.associateBy { it.phone }
                    remote.users.forEach { r ->
                        val l = localUsers[r.phone]
                        if (l == null || r.updatedAt >= l.updatedAt) {
                            val keepLocalPhoto = r.profilePhotoBase64.ifBlank { l?.profilePhotoBase64.orEmpty() }
                            val keepLocalVeh = r.vehicleType.ifBlank { l?.vehicleType.orEmpty() }
                            val keepLocalDist = r.distributorId.ifBlank { l?.distributorId.orEmpty() }
                            val keepLocalPin = r.loginPin.ifBlank { l?.loginPin.orEmpty() }
                            val keepLocalUid = r.uid.ifBlank { l?.uid.orEmpty() }
                            val keepLocalEmail = r.email.ifBlank { l?.email.orEmpty() }
                            val useLocalLoc = l != null && l.locationUpdatedAt > r.locationUpdatedAt
                            dao.upsertUser(
                                r.copy(
                                    profilePhotoBase64 = keepLocalPhoto,
                                    vehicleType = keepLocalVeh,
                                    distributorId = keepLocalDist,
                                    loginPin = keepLocalPin,
                                    uid = keepLocalUid,
                                    email = keepLocalEmail,
                                    liveLat = if (useLocalLoc) l.liveLat else r.liveLat,
                                    liveLng = if (useLocalLoc) l.liveLng else r.liveLng,
                                    locationUpdatedAt = if (useLocalLoc) l.locationUpdatedAt else r.locationUpdatedAt
                                )
                            )
                        }
                    }
                    localUsers.values.forEach { l ->
                        val r = remoteUserMap[l.phone]
                        if (r == null || l.updatedAt > r.updatedAt) {
                            rtdbClient.putUser(l)
                            if (l.userRole() == UserRole.CAPTAIN) {
                                val kycStatus = dao.getKyc(l.phone)?.kycStatus ?: CaptainKycEntity.STATUS_NOT_SUBMITTED
                                rtdbClient.putCaptainProfile(l, kycStatus)
                            }
                        }
                    }
                }

                // Reconcile Captain KYC (/users/{captainId}/kyc)
                val localKycs = dao.getAllKycsList().associateBy { it.phone }
                val remoteKycMap = remote.kycs.associateBy { it.phone }
                remote.kycs.forEach { r ->
                    val l = localKycs[r.phone]
                    if (l == null || r.updatedAt >= l.updatedAt) {
                        dao.upsertKyc(r)
                    }
                }
                localKycs.values.forEach { l ->
                    val r = remoteKycMap[l.phone]
                    if (r == null || l.updatedAt > r.updatedAt) {
                        rtdbClient.putCaptainKyc(l)
                    }
                }

                // Reconcile Rides (/rides/{rideId})
                val localRides = dao.getAllRidesList().associateBy { it.id }
                val remoteRideMap = remote.rides.associateBy { it.id }
                remote.rides.forEach { r ->
                    val l = localRides[r.id]
                    if (l == null || r.updatedAt >= l.updatedAt) {
                        val useLocalCapLoc = l != null && l.captainLocUpdatedAt > r.captainLocUpdatedAt
                        val useLocalRiderLoc = l != null && l.riderLocUpdatedAt > r.riderLocUpdatedAt
                        dao.upsertRide(
                            r.copy(
                                captainLiveLat = if (useLocalCapLoc) l.captainLiveLat else r.captainLiveLat,
                                captainLiveLng = if (useLocalCapLoc) l.captainLiveLng else r.captainLiveLng,
                                captainLocUpdatedAt = if (useLocalCapLoc) l.captainLocUpdatedAt else r.captainLocUpdatedAt,
                                riderLiveLat = if (useLocalRiderLoc) l.riderLiveLat else r.riderLiveLat,
                                riderLiveLng = if (useLocalRiderLoc) l.riderLiveLng else r.riderLiveLng,
                                riderLocUpdatedAt = if (useLocalRiderLoc) l.riderLocUpdatedAt else r.riderLocUpdatedAt
                            )
                        )
                    }
                }
                localRides.values.forEach { l ->
                    val r = remoteRideMap[l.id]
                    if (r == null || l.updatedAt > r.updatedAt) {
                        rtdbClient.putRide(l)
                    }
                }

                // Reconcile Platform Settings (/settings/commissionPercent, /settings/adminUpiId, /settings/merchantName)
                val localSettings = dao.getPlatformSettings() ?: PlatformSettingsEntity(
                    id = 1,
                    commissionPercent = DEFAULT_COMMISSION_PERCENT,
                    defaultDistributorCommissionPercent = DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT,
                    adminUpiId = DEFAULT_ADMIN_UPI_ID,
                    merchantName = DEFAULT_MERCHANT_NAME,
                    updatedAt = 1L
                )
                val remoteSettings = remote.settings
                when {
                    remoteSettings == null -> rtdbClient.putAllSettings(localSettings)
                    remoteSettings.updatedAt >= localSettings.updatedAt -> dao.upsertPlatformSettings(remoteSettings)
                    else -> rtdbClient.putAllSettings(localSettings)
                }

                // Reconcile Withdrawals (/withdrawals/{id})
                val localWithdrawals = dao.getAllWithdrawalsList().associateBy { it.id }
                val remoteWithdrawalMap = remote.withdrawals.associateBy { it.id }
                remote.withdrawals.forEach { r ->
                    val l = localWithdrawals[r.id]
                    if (l == null || r.updatedAt >= l.updatedAt) {
                        dao.upsertWithdrawal(r)
                    }
                }
                localWithdrawals.values.forEach { l ->
                    val r = remoteWithdrawalMap[l.id]
                    if (r == null || l.updatedAt > r.updatedAt) {
                        rtdbClient.putWithdrawal(l)
                    }
                }

                // Reconcile Distributors (/distributors/{distributorId})
                val nowSync = System.currentTimeMillis()
                val localDistributors = dao.getAllDistributorsList().associateBy { it.id }
                val remoteDistributorMap = remote.distributors.associateBy { it.id }
                remote.distributors.forEach { r ->
                    if (deletedDistributorIds.contains(r.id)) return@forEach
                    val l = localDistributors[r.id]
                    if (l == null || r.updatedAt >= l.updatedAt) {
                        dao.upsertDistributor(r)
                    }
                }
                if (remote.distributorsLoaded) {
                    localDistributors.values.forEach { l ->
                        if (deletedDistributorIds.contains(l.id)) return@forEach
                        val r = remoteDistributorMap[l.id]
                        when {
                            r == null && (nowSync - l.updatedAt) < 15_000L -> {
                                rtdbClient.putDistributor(l)
                            }
                            r == null -> {
                                // Deleted remotely on another device
                                dao.deleteDistributorById(l.id)
                            }
                            l.updatedAt > r.updatedAt -> {
                                rtdbClient.putDistributor(l)
                            }
                        }
                    }
                }

                // Reconcile Distributor Earnings (/distributors/{distributorId}/earnings/{rideId})
                val localDistEarnings = dao.getAllDistributorEarningsList().associateBy { it.id }
                val remoteDistEarningMap = remote.distributorEarnings.associateBy { it.id }
                remote.distributorEarnings.forEach { r ->
                    if (deletedDistributorIds.contains(r.distributorId)) return@forEach
                    val l = localDistEarnings[r.id]
                    if (l == null || r.timestamp >= l.timestamp) {
                        dao.upsertDistributorEarning(r)
                    }
                }
                localDistEarnings.values.forEach { l ->
                    if (deletedDistributorIds.contains(l.distributorId)) return@forEach
                    if (!remoteDistEarningMap.containsKey(l.id)) {
                        rtdbClient.putDistributorEarning(l)
                    }
                }

                // Reconcile Distributor Withdrawals (/distributorWithdrawals/{withdrawalId})
                val localDistWithdrawals = dao.getAllDistributorWithdrawalsList().associateBy { it.id }
                val remoteDistWithdrawalMap = remote.distributorWithdrawals.associateBy { it.id }
                remote.distributorWithdrawals.forEach { r ->
                    val l = localDistWithdrawals[r.id]
                    if (l == null || r.updatedAt >= l.updatedAt) {
                        dao.upsertDistributorWithdrawal(r)
                    }
                }
                localDistWithdrawals.values.forEach { l ->
                    val r = remoteDistWithdrawalMap[l.id]
                    if (r == null || l.updatedAt > r.updatedAt) {
                        rtdbClient.putDistributorWithdrawal(l)
                    }
                }

                // Reconcile Reports / Help (/reports/{reportId})
                val localReports = dao.getAllReportsList().associateBy { it.id }
                val remoteReportMap = remote.reports.associateBy { it.id }
                remote.reports.forEach { r ->
                    val l = localReports[r.id]
                    if (l == null || r.updatedAt >= l.updatedAt) {
                        dao.upsertReport(r)
                    }
                }
                localReports.values.forEach { l ->
                    val r = remoteReportMap[l.id]
                    if (r == null || l.updatedAt > r.updatedAt) {
                        rtdbClient.putReport(l)
                    }
                }

                // Force Offline if active captain is blocked or unverified remotely
                val activePhone = getActiveSessionPhone()
                if (activePhone != null) {
                    val me = dao.getUser(activePhone)
                    val kyc = dao.getKyc(activePhone)
                    if (me?.userRole() == UserRole.CAPTAIN &&
                        (me.isBlocked || kyc?.kycStatus != CaptainKycEntity.STATUS_APPROVED)
                    ) {
                        setCaptainOnline(false)
                    }
                }

                _cloudSyncState.value = CloudSyncState(
                    status = CloudSyncStatus.CONNECTED,
                    lastSyncedAtMs = System.currentTimeMillis(),
                    errorDetail = null
                )
                true
            }
        }
    }

    private fun pushUserAsync(user: UserEntity) {
        syncScope.launch { handleWriteResult(rtdbClient.putUser(user)) }
    }

    private fun pushKycAsync(kyc: CaptainKycEntity) {
        syncScope.launch { handleWriteResult(rtdbClient.putCaptainKyc(kyc)) }
    }

    private fun pushRideAsync(ride: RideEntity) {
        syncScope.launch { handleWriteResult(rtdbClient.putRide(ride)) }
    }

    private fun pushFareRateAsync(rate: FareRateEntity) {
        syncScope.launch { handleWriteResult(rtdbClient.putFareRate(rate)) }
    }

    private fun pushSettingsAsync(settings: PlatformSettingsEntity) {
        syncScope.launch { handleWriteResult(rtdbClient.putAllSettings(settings)) }
    }

    private fun pushWithdrawalAsync(withdrawal: WithdrawalEntity) {
        syncScope.launch { handleWriteResult(rtdbClient.putWithdrawal(withdrawal)) }
    }

    private fun handleWriteResult(result: FetchResult<Unit>) {
        when (result) {
            is FetchResult.Success -> {
                _cloudSyncState.value = CloudSyncState(
                    status = CloudSyncStatus.CONNECTED,
                    lastSyncedAtMs = System.currentTimeMillis(),
                    errorDetail = null
                )
            }
            is FetchResult.PermissionDenied -> {
                _cloudSyncState.value = CloudSyncState(
                    status = CloudSyncStatus.PERMISSION_DENIED,
                    lastSyncedAtMs = _cloudSyncState.value.lastSyncedAtMs,
                    errorDetail = "HTTP ${result.code}: Enable Read/Write in Firebase RTDB Rules"
                )
            }
            is FetchResult.Failure -> {
                _cloudSyncState.value = CloudSyncState(
                    status = CloudSyncStatus.OFFLINE,
                    lastSyncedAtMs = _cloudSyncState.value.lastSyncedAtMs,
                    errorDetail = result.message
                )
            }
        }
    }

    override fun getActiveSessionPhone(): String? = prefs.getString(KEY_ACTIVE_PHONE, null)

    override fun saveActiveSessionPhone(phone: String?) {
        prefs.edit().apply {
            if (phone == null) remove(KEY_ACTIVE_PHONE) else putString(KEY_ACTIVE_PHONE, phone)
        }.apply()
    }

    override fun observeUser(phone: String): Flow<UserEntity?> = dao.observeUser(phone)

    override suspend fun loginOrRegisterUser(
        name: String,
        phone: String,
        role: UserRole,
        uid: String
    ): UserEntity {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        require(cleanPhone.length == 10) { "A valid 10-digit phone number is required." }
        val existing = dao.getUser(cleanPhone)
        val assignedPlate = existing?.vehicleNumber.orEmpty()
        val isNewCaptain = role == UserRole.CAPTAIN && existing == null
        val kycExisting = dao.getKyc(cleanPhone)
        val resolvedVehicleType = when {
            !existing?.vehicleType.isNullOrBlank() -> existing!!.vehicleType
            kycExisting != null && kycExisting.vehicleType.isNotBlank() -> kycExisting.vehicleType
            role == UserRole.CAPTAIN -> VehicleType.BIKE.name
            else -> ""
        }

        val user = UserEntity(
            phone = cleanPhone,
            name = name.trim().ifEmpty { existing?.name ?: "Hepi User" },
            role = role.name,
            defaultPayment = existing?.defaultPayment ?: PaymentMethod.UPI.name,
            vehicleNumber = assignedPlate,
            vehicleType = resolvedVehicleType,
            profilePhotoBase64 = existing?.profilePhotoBase64.orEmpty(),
            isOnline = existing?.isOnline ?: false,
            liveLat = existing?.liveLat,
            liveLng = existing?.liveLng,
            locationUpdatedAt = existing?.locationUpdatedAt ?: 0L,
            isBlocked = if (isNewCaptain) true else (existing?.isBlocked ?: false),
            earnings = existing?.earnings ?: 0,
            distributorId = existing?.distributorId.orEmpty(),
            loginPin = existing?.loginPin.orEmpty(),
            uid = uid.trim().ifBlank { existing?.uid.orEmpty() },
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertUser(user)
        saveActiveSessionPhone(cleanPhone)
        pushUserAsync(user)

        if (role == UserRole.CAPTAIN) {
            val kycStatus = if (kycExisting == null) {
                val kyc = CaptainKycEntity(
                    phone = cleanPhone,
                    fullName = user.name,
                    vehicleType = VehicleType.BIKE.name,
                    vehicleNumber = assignedPlate,
                    kycStatus = CaptainKycEntity.STATUS_NOT_SUBMITTED,
                    updatedAt = System.currentTimeMillis()
                )
                dao.upsertKyc(kyc)
                pushKycAsync(kyc)
                kyc.kycStatus
            } else {
                kycExisting.kycStatus
            }
            syncScope.launch { rtdbClient.putCaptainProfile(user, kycStatus) }
        }
        return user
    }

    override suspend fun isMobileAvailableForSignup(mobilePhone: String): Boolean {
        val cleanPhone = mobilePhone.filter { it.isDigit() }.takeLast(10)
        if (cleanPhone.length != 10) return false
        if (cleanPhone == ADMIN_ID) return false
        runCatching { syncWithCloud() }
        val existing = dao.getUser(cleanPhone)
        return existing == null || (existing.uid.isBlank() && existing.email.isBlank() && existing.userRole() != UserRole.ADMIN)
    }

    override suspend fun findRtdbUserByMobile(
        mobilePhone: String,
        preferredRole: UserRole?
    ): com.example.data.remote.FirestoreUserRecord? {
        val cleaned = com.example.data.remote.FirebaseFirestoreUsersRepository.cleanMobileNumber(mobilePhone)
        if (cleaned.length != 10) return null

        val remote = rtdbClient.findUserRecordByMobile(cleaned, preferredRole)
        val remoteRecord = (remote as? FetchResult.Success)?.data
        if (remoteRecord != null && remoteRecord.email.isNotBlank()) {
            return remoteRecord
        }

        val localUsers = dao.getAllUsersList().filter { user ->
            com.example.data.remote.FirebaseFirestoreUsersRepository.cleanMobileNumber(user.phone) == cleaned
        }
        val localWithEmail = localUsers.firstOrNull { user ->
            user.email.isNotBlank() && user.email.contains("@") &&
                (preferredRole == null || user.userRole() == preferredRole)
        } ?: localUsers.firstOrNull { it.email.isNotBlank() && it.email.contains("@") }
        if (localWithEmail != null) {
            return com.example.data.remote.FirestoreUserRecord(
                uid = localWithEmail.uid.ifBlank { localWithEmail.phone },
                mobile = cleaned,
                email = localWithEmail.email.trim().lowercase(Locale.US),
                role = localWithEmail.role,
                name = localWithEmail.name,
                source = "local_users"
            )
        }

        if (remoteRecord != null) {
            return remoteRecord
        }

        val localKyc = dao.getAllKycsList().firstOrNull { kyc ->
            com.example.data.remote.FirebaseFirestoreUsersRepository.cleanMobileNumber(kyc.phone) == cleaned
        }
        if (localKyc != null) {
            return com.example.data.remote.FirestoreUserRecord(
                uid = localKyc.phone,
                mobile = cleaned,
                email = "",
                role = UserRole.CAPTAIN.name,
                name = localKyc.fullName,
                source = "captain_kyc"
            )
        }

        val localAny = localUsers.firstOrNull() ?: return null
        return com.example.data.remote.FirestoreUserRecord(
            uid = localAny.uid.ifBlank { localAny.phone },
            mobile = cleaned,
            email = "",
            role = localAny.role,
            name = localAny.name,
            source = "local_users"
        )
    }

    override suspend fun loginOrRegisterEmailUser(
        uid: String,
        email: String,
        name: String,
        mobilePhone: String,
        role: UserRole,
        isCreateAccount: Boolean
    ): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanUid = uid.trim()
        val cleanPhone = mobilePhone.filter { it.isDigit() }.takeLast(10)

        // Preserve the existing built-in admin email from being overwritten via public signup
        if (isCreateAccount && cleanEmail.equals(ADMIN_EMAIL, ignoreCase = true)) {
            return Result.failure(IllegalStateException("This email is already reserved for the primary Admin account. Use Login instead."))
        }
        val safeRequestedRole = role

        // Pull latest cloud snapshot so returning users recover their exact profile, role & KYC
        runCatching { syncWithCloud() }

        val allUsers = dao.getAllUsersList()
        val existingByAuth = allUsers.firstOrNull { cleanUid.isNotBlank() && it.uid == cleanUid }
            ?: allUsers.firstOrNull { cleanEmail.isNotBlank() && it.email.equals(cleanEmail, ignoreCase = true) }

        if (isCreateAccount && cleanPhone.length != 10) {
            return Result.failure(IllegalArgumentException("Please enter a valid 10-digit mobile number."))
        }
        if (isCreateAccount && cleanPhone == ADMIN_ID) {
            return Result.failure(IllegalArgumentException("This mobile number is already registered."))
        }

        val existingByPhone = if (cleanPhone.length == 10) dao.getUser(cleanPhone) else null
        if (isCreateAccount && existingByPhone != null) {
            val belongsToOtherUser =
                (existingByPhone.uid.isNotBlank() && existingByPhone.uid != cleanUid) ||
                    (existingByPhone.email.isNotBlank() && !existingByPhone.email.equals(cleanEmail, ignoreCase = true)) ||
                    existingByPhone.userRole() == UserRole.ADMIN
            if (belongsToOtherUser) {
                return Result.failure(IllegalStateException("This mobile number is already registered to another account."))
            }
        }

        val existing = existingByAuth ?: existingByPhone
        if (!isCreateAccount && existing != null && existing.userRole() == UserRole.ADMIN) {
            val adminUser = existing.copy(
                uid = cleanUid.ifBlank { existing.uid },
                email = cleanEmail.ifBlank { existing.email },
                isBlocked = false,
                updatedAt = System.currentTimeMillis()
            )
            dao.upsertUser(adminUser)
            saveActiveSessionPhone(adminUser.phone)
            pushUserAsync(adminUser)
            return Result.success(adminUser)
        }
        val fallbackKey = cleanPhone.takeIf { it.length == 10 }
            ?: cleanUid.filter { it.isLetterOrDigit() }.take(24)
            ?: "usr${System.currentTimeMillis()}"
        val userKey = when {
            existing != null && existing.phone.isNotBlank() && existing.userRole() != UserRole.ADMIN -> existing.phone
            cleanPhone.length == 10 -> cleanPhone
            else -> fallbackKey
        }
        val resolvedRole = if (!isCreateAccount && existing != null) {
            if (existing.userRole() == UserRole.ADMIN || safeRequestedRole == UserRole.ADMIN) {
                UserRole.ADMIN
            } else {
                existing.userRole()
            }
        } else {
            safeRequestedRole
        }
        val assignedPlate = existing?.vehicleNumber.orEmpty()
        val isNewCaptain = resolvedRole == UserRole.CAPTAIN && existing == null
        val kycExisting = dao.getKyc(userKey)
        val resolvedVehicleType = when {
            !existing?.vehicleType.isNullOrBlank() -> existing!!.vehicleType
            kycExisting != null && kycExisting.vehicleType.isNotBlank() -> kycExisting.vehicleType
            resolvedRole == UserRole.CAPTAIN -> VehicleType.BIKE.name
            else -> ""
        }
        val emailPrefixName = cleanEmail.substringBefore("@")
            .replace('.', ' ')
            .replace('_', ' ')
            .trim()
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Hepi User" }
        val resolvedName = name.trim().ifBlank { existing?.name.orEmpty() }.ifBlank { emailPrefixName }

        val user = UserEntity(
            phone = userKey,
            name = resolvedName,
            role = resolvedRole.name,
            defaultPayment = existing?.defaultPayment ?: PaymentMethod.CASH.name,
            vehicleNumber = assignedPlate,
            vehicleType = resolvedVehicleType,
            profilePhotoBase64 = existing?.profilePhotoBase64.orEmpty(),
            isOnline = existing?.isOnline ?: false,
            liveLat = existing?.liveLat,
            liveLng = existing?.liveLng,
            locationUpdatedAt = existing?.locationUpdatedAt ?: 0L,
            isBlocked = if (isNewCaptain) true else (existing?.isBlocked ?: false),
            earnings = existing?.earnings ?: 0,
            distributorId = existing?.distributorId.orEmpty(),
            loginPin = existing?.loginPin.orEmpty(),
            uid = cleanUid.ifBlank { existing?.uid.orEmpty() },
            email = cleanEmail.ifBlank { existing?.email.orEmpty() },
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertUser(user)
        saveActiveSessionPhone(userKey)
        pushUserAsync(user)

        if (resolvedRole == UserRole.CAPTAIN) {
            val kycStatus = if (kycExisting == null) {
                val kyc = CaptainKycEntity(
                    phone = userKey,
                    fullName = user.name,
                    vehicleType = VehicleType.BIKE.name,
                    vehicleNumber = assignedPlate,
                    kycStatus = CaptainKycEntity.STATUS_NOT_SUBMITTED,
                    updatedAt = System.currentTimeMillis()
                )
                dao.upsertKyc(kyc)
                pushKycAsync(kyc)
                kyc.kycStatus
            } else {
                kycExisting.kycStatus
            }
            syncScope.launch { rtdbClient.putCaptainProfile(user, kycStatus) }
        }
        return Result.success(user)
    }

    override suspend fun loginAsAdmin(adminId: String, password: String): UserEntity? {
        val cleanId = adminId.trim()
        val cleanPassword = password.trim()
        if (cleanId.isBlank() || cleanPassword.isBlank()) {
            return null
        }
        val remoteConfig = (rtdbClient.fetchAdminAuthConfig() as? FetchResult.Success)?.data
        val remoteId = remoteConfig?.adminId?.trim().orEmpty()
        val remoteEmail = remoteConfig?.adminEmail?.trim().orEmpty()
        val remotePassword = remoteConfig?.adminPassword?.trim().orEmpty()

        val matchesRemote = remoteConfig != null &&
            remotePassword.isNotBlank() &&
            cleanPassword == remotePassword &&
            ((remoteId.isNotBlank() && cleanId.equals(remoteId, ignoreCase = true)) ||
                (remoteEmail.isNotBlank() && cleanId.equals(remoteEmail, ignoreCase = true)))

        val matchesDefault = cleanPassword == ADMIN_PASSWORD &&
            (cleanId == ADMIN_ID || cleanId.equals(ADMIN_EMAIL, ignoreCase = true))

        if (!matchesRemote && !matchesDefault) {
            return null
        }

        // Sync existing default admin credentials to RTDB if not yet present so the web Admin Panel matches
        if (remoteConfig == null && matchesDefault) {
            syncScope.launch {
                rtdbClient.putAdminAuthConfig(
                    adminId = ADMIN_ID,
                    adminPassword = ADMIN_PASSWORD,
                    adminEmail = ADMIN_EMAIL
                )
            }
        }

        val resolvedPhone = remoteId.takeIf { matchesRemote && it.isNotBlank() } ?: ADMIN_ID
        val resolvedEmail = remoteEmail.takeIf { matchesRemote && it.isNotBlank() } ?: ADMIN_EMAIL
        val existing = dao.getUser(resolvedPhone)

        val adminUser = UserEntity(
            phone = resolvedPhone,
            name = existing?.name?.takeIf { it.isNotBlank() } ?: "Platform Admin",
            role = UserRole.ADMIN.name,
            defaultPayment = existing?.defaultPayment ?: PaymentMethod.UPI.name,
            vehicleNumber = "",
            isBlocked = false,
            uid = existing?.uid.orEmpty(),
            email = resolvedEmail,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertUser(adminUser)
        saveActiveSessionPhone(resolvedPhone)
        pushUserAsync(adminUser)
        return adminUser
    }

    override suspend fun loginAsAdminByEmail(uid: String, email: String): UserEntity? {
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanUid = uid.trim()
        if (cleanEmail.isBlank() && cleanUid.isBlank()) {
            return null
        }

        runCatching { syncWithCloud() }
        val remoteConfig = (rtdbClient.fetchAdminAuthConfig() as? FetchResult.Success)?.data
        val remoteAdminEmail = remoteConfig?.adminEmail?.trim().orEmpty()

        val matchesHardcodedEmail = cleanEmail.equals(ADMIN_EMAIL, ignoreCase = true)
        val matchesRemoteConfigEmail = remoteAdminEmail.isNotBlank() &&
            cleanEmail.equals(remoteAdminEmail, ignoreCase = true)

        val existingAdminUser = dao.getAllUsersList().firstOrNull { user ->
            user.userRole() == UserRole.ADMIN &&
                ((cleanUid.isNotBlank() && user.uid == cleanUid) ||
                    (cleanEmail.isNotBlank() && user.email.equals(cleanEmail, ignoreCase = true)))
        }

        if (!matchesHardcodedEmail && !matchesRemoteConfigEmail && existingAdminUser == null) {
            return null
        }

        val resolvedPhone = existingAdminUser?.phone?.takeIf { it.isNotBlank() }
            ?: remoteConfig?.adminId?.trim()?.takeIf { it.isNotBlank() && matchesRemoteConfigEmail }
            ?: ADMIN_ID
        val resolvedName = existingAdminUser?.name?.takeIf { it.isNotBlank() } ?: "Platform Admin"
        val resolvedEmail = cleanEmail.ifBlank {
            remoteAdminEmail.ifBlank { ADMIN_EMAIL }
        }

        val adminUser = UserEntity(
            phone = resolvedPhone,
            name = resolvedName,
            role = UserRole.ADMIN.name,
            defaultPayment = existingAdminUser?.defaultPayment ?: PaymentMethod.UPI.name,
            vehicleNumber = "",
            isBlocked = false,
            uid = cleanUid.ifBlank { existingAdminUser?.uid.orEmpty() },
            email = resolvedEmail,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertUser(adminUser)
        saveActiveSessionPhone(resolvedPhone)
        pushUserAsync(adminUser)
        return adminUser
    }

    override suspend fun switchUserRole(phone: String, newRole: UserRole) {
        val existing = dao.getUser(phone) ?: return
        val updated = existing.copy(
            role = newRole.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertUser(updated)
        pushUserAsync(updated)

        if (newRole == UserRole.CAPTAIN && dao.getKyc(phone) == null) {
            val kyc = CaptainKycEntity(
                phone = phone,
                fullName = existing.name,
                vehicleType = VehicleType.BIKE.name,
                vehicleNumber = existing.vehicleNumber,
                kycStatus = CaptainKycEntity.STATUS_NOT_SUBMITTED,
                updatedAt = System.currentTimeMillis()
            )
            dao.upsertKyc(kyc)
            pushKycAsync(kyc)
        }
    }

    override suspend fun updatePaymentPreference(phone: String, method: PaymentMethod) {
        val existing = dao.getUser(phone) ?: return
        val updated = existing.copy(
            defaultPayment = method.name,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertUser(updated)
        pushUserAsync(updated)
    }

    override suspend fun setCaptainBlocked(phone: String, blocked: Boolean) {
        val now = System.currentTimeMillis()
        dao.setUserBlocked(phone, blocked, now)
        val user = dao.getUser(phone)
        val kycStatus = dao.getKyc(phone)?.kycStatus ?: CaptainKycEntity.STATUS_NOT_SUBMITTED
        syncScope.launch {
            handleWriteResult(
                rtdbClient.patchCaptainApproval(
                    phone = phone,
                    isApproved = !blocked,
                    updatedAt = now
                )
            )
            if (user != null && user.userRole() == UserRole.CAPTAIN) {
                rtdbClient.putCaptainProfile(user.copy(isBlocked = blocked, updatedAt = now), kycStatus)
            }
        }
        if (blocked && getActiveSessionPhone() == phone) {
            setCaptainOnline(false)
        }
    }

    override suspend fun updateUserProfile(
        phone: String,
        name: String,
        profilePhotoBase64: String,
        vehicleType: VehicleType?,
        vehicleNumber: String?
    ): Boolean {
        val existing = dao.getUser(phone) ?: return false
        val cleanName = name.trim().ifBlank { existing.name }
        val now = System.currentTimeMillis()
        val isCaptain = existing.userRole() == UserRole.CAPTAIN
        val resolvedVehType = if (isCaptain) {
            (vehicleType?.name ?: existing.vehicleType.ifBlank { VehicleType.BIKE.name }).uppercase(Locale.US)
        } else {
            existing.vehicleType
        }
        val resolvedVehNum = if (isCaptain) {
            vehicleNumber?.trim()?.uppercase(Locale.US) ?: existing.vehicleNumber
        } else {
            existing.vehicleNumber
        }

        val updated = existing.copy(
            name = cleanName,
            profilePhotoBase64 = profilePhotoBase64,
            vehicleType = resolvedVehType,
            vehicleNumber = resolvedVehNum,
            updatedAt = now
        )
        dao.upsertUser(updated)
        pushUserAsync(updated)

        if (isCaptain) {
            val existingKyc = dao.getKyc(phone)
            if (existingKyc != null) {
                val syncedKyc = existingKyc.copy(
                    fullName = cleanName,
                    vehicleType = resolvedVehType,
                    vehicleNumber = resolvedVehNum,
                    selfieBase64 = profilePhotoBase64.ifBlank { existingKyc.selfieBase64 },
                    updatedAt = now
                )
                dao.upsertKyc(syncedKyc)
                pushKycAsync(syncedKyc)
            }
            val kycStatus = existingKyc?.kycStatus ?: CaptainKycEntity.STATUS_NOT_SUBMITTED
            syncScope.launch {
                handleWriteResult(rtdbClient.putCaptainProfile(updated, kycStatus))
            }
        }
        return true
    }

    override suspend fun updateCaptainLiveLocation(phone: String, lat: Double, lng: Double, isOnline: Boolean) {
        val now = System.currentTimeMillis()
        dao.updateUserLiveLocation(phone = phone, lat = lat, lng = lng, isOnline = isOnline, locationUpdatedAt = now)
        syncScope.launch {
            handleWriteResult(
                rtdbClient.patchCaptainLocation(
                    phone = phone,
                    lat = lat,
                    lng = lng,
                    timestamp = now,
                    isOnline = isOnline
                )
            )
        }
    }

    override suspend fun updateRideLiveLocation(
        rideId: String,
        isCaptain: Boolean,
        captainPhone: String?,
        lat: Double,
        lng: Double
    ) {
        val now = System.currentTimeMillis()
        if (isCaptain) {
            dao.updateRideCaptainLocation(rideId = rideId, lat = lat, lng = lng, locUpdatedAt = now)
            if (!captainPhone.isNullOrBlank()) {
                dao.updateUserLiveLocation(phone = captainPhone, lat = lat, lng = lng, isOnline = true, locationUpdatedAt = now)
            }
            syncScope.launch {
                rtdbClient.patchRideCaptainLocation(rideId, lat, lng, now)
                if (!captainPhone.isNullOrBlank()) {
                    rtdbClient.patchCaptainLocation(captainPhone, lat, lng, now, isOnline = true)
                }
            }
        } else {
            dao.updateRideRiderLocation(rideId = rideId, lat = lat, lng = lng, locUpdatedAt = now)
            syncScope.launch {
                rtdbClient.patchRideRiderLocation(rideId, lat, lng, now)
            }
        }
    }

    override suspend fun clearSessionOnLogout(phone: String?) {
        // Immediately wipe ALL persisted session keys synchronously first
        prefs.edit().clear().commit()
        if (!phone.isNullOrBlank()) {
            val existing = dao.getUser(phone)
            if (existing?.userRole() == UserRole.CAPTAIN && existing.isOnline) {
                val now = System.currentTimeMillis()
                dao.setUserOnline(phone, isOnline = false, updatedAt = now)
                syncScope.launch {
                    rtdbClient.patchCaptainOnlineStatus(phone, isOnline = false, updatedAt = now)
                }
            }
        }
        setCaptainOnline(false, requesterPhone = phone)
    }

    override suspend fun saveCaptainKyc(kyc: CaptainKycEntity) {
        val now = System.currentTimeMillis()
        val stamped = kyc.copy(updatedAt = now)
        dao.upsertKyc(stamped)
        pushKycAsync(stamped)

        // Sync vehicle type, vehicle number, name, and selfie back to user & /captains record
        val existingUser = dao.getUser(kyc.phone)
        if (existingUser != null) {
            val updatedUser = existingUser.copy(
                name = kyc.fullName.ifBlank { existingUser.name },
                vehicleType = kyc.vehicleType.uppercase(Locale.US).ifBlank { existingUser.vehicleType },
                vehicleNumber = kyc.vehicleNumber.ifBlank { existingUser.vehicleNumber },
                profilePhotoBase64 = existingUser.profilePhotoBase64.ifBlank { kyc.selfieBase64 },
                updatedAt = now
            )
            dao.upsertUser(updatedUser)
            pushUserAsync(updatedUser)
            syncScope.launch {
                rtdbClient.putCaptainProfile(updatedUser, stamped.kycStatus)
            }
        }
    }

    override suspend fun approveCaptainKyc(phone: String) {
        val now = System.currentTimeMillis()
        val currentKyc = dao.getKyc(phone) ?: CaptainKycEntity(phone = phone)
        val approvedKyc = currentKyc.copy(
            kycStatus = CaptainKycEntity.STATUS_APPROVED,
            rejectionReason = "",
            updatedAt = now
        )
        dao.upsertKyc(approvedKyc)
        dao.setUserBlocked(phone, false, now)
        pushKycAsync(approvedKyc)
        val user = dao.getUser(phone)
        syncScope.launch {
            handleWriteResult(
                rtdbClient.patchCaptainApproval(
                    phone = phone,
                    isApproved = true,
                    updatedAt = now
                )
            )
            if (user != null) {
                rtdbClient.putCaptainProfile(
                    user.copy(
                        isBlocked = false,
                        vehicleType = approvedKyc.vehicleType.ifBlank { user.vehicleType },
                        vehicleNumber = approvedKyc.vehicleNumber.ifBlank { user.vehicleNumber },
                        updatedAt = now
                    ),
                    CaptainKycEntity.STATUS_APPROVED
                )
            }
        }
    }

    override suspend fun rejectCaptainKyc(phone: String, reason: String) {
        val now = System.currentTimeMillis()
        val currentKyc = dao.getKyc(phone) ?: CaptainKycEntity(phone = phone)
        val rejectedKyc = currentKyc.copy(
            kycStatus = CaptainKycEntity.STATUS_REJECTED,
            rejectionReason = reason.trim().ifBlank { "Please re-upload clear valid documents." },
            updatedAt = now
        )
        dao.upsertKyc(rejectedKyc)
        dao.setUserBlocked(phone, true, now)
        pushKycAsync(rejectedKyc)
        val user = dao.getUser(phone)
        syncScope.launch {
            handleWriteResult(
                rtdbClient.patchCaptainApproval(
                    phone = phone,
                    isApproved = false,
                    updatedAt = now
                )
            )
            if (user != null) {
                rtdbClient.putCaptainProfile(
                    user.copy(isBlocked = true, updatedAt = now),
                    CaptainKycEntity.STATUS_REJECTED
                )
            }
        }
        if (getActiveSessionPhone() == phone) {
            setCaptainOnline(false)
        }
    }

    override suspend fun updateFareRate(vehicleType: VehicleType, baseFare: Int, perKmRate: Int) {
        val rate = FareRateEntity(
            vehicleType = vehicleType.name,
            baseFare = baseFare.coerceAtLeast(1),
            perKmRate = perKmRate.coerceAtLeast(1),
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertFareRate(rate)
        pushFareRateAsync(rate)
    }

    override suspend fun resetFareRatesToDefault() {
        val now = System.currentTimeMillis()
        VehicleType.entries.forEach { type ->
            val rate = FareRateEntity(
                vehicleType = type.name,
                baseFare = type.baseFare,
                perKmRate = type.perKmRate,
                updatedAt = now
            )
            dao.upsertFareRate(rate)
            pushFareRateAsync(rate)
        }
    }

    override suspend fun updateCommissionPercent(percent: Double) {
        val safePct = roundToTwoDecimals(percent.coerceIn(0.0, 90.0))
        val existing = dao.getPlatformSettings()
        val settings = PlatformSettingsEntity(
            id = 1,
            commissionPercent = safePct,
            defaultDistributorCommissionPercent = existing?.defaultDistributorCommissionPercent
                ?: DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT,
            adminUpiId = existing?.adminUpiId ?: DEFAULT_ADMIN_UPI_ID,
            merchantName = existing?.merchantName?.ifBlank { DEFAULT_MERCHANT_NAME } ?: DEFAULT_MERCHANT_NAME,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertPlatformSettings(settings)
        syncScope.launch { handleWriteResult(rtdbClient.putCommissionSettings(settings)) }
    }

    override suspend fun updateDefaultDistributorCommissionPercent(percent: Double) {
        val safePct = roundToTwoDecimals(percent.coerceIn(0.0, 50.0))
        val existing = dao.getPlatformSettings()
        val settings = PlatformSettingsEntity(
            id = 1,
            commissionPercent = existing?.commissionPercent ?: DEFAULT_COMMISSION_PERCENT,
            defaultDistributorCommissionPercent = safePct,
            adminUpiId = existing?.adminUpiId ?: DEFAULT_ADMIN_UPI_ID,
            merchantName = existing?.merchantName?.ifBlank { DEFAULT_MERCHANT_NAME } ?: DEFAULT_MERCHANT_NAME,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertPlatformSettings(settings)
        syncScope.launch { handleWriteResult(rtdbClient.putDistributorCommissionDefault(settings)) }
    }

    override suspend fun updateUpiSettings(adminUpiId: String, merchantName: String) {
        val existing = dao.getPlatformSettings()
        val settings = PlatformSettingsEntity(
            id = 1,
            commissionPercent = existing?.commissionPercent ?: DEFAULT_COMMISSION_PERCENT,
            defaultDistributorCommissionPercent = existing?.defaultDistributorCommissionPercent
                ?: DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT,
            adminUpiId = adminUpiId.trim(),
            merchantName = merchantName.trim().ifBlank { DEFAULT_MERCHANT_NAME },
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertPlatformSettings(settings)
        syncScope.launch { handleWriteResult(rtdbClient.putUpiSettings(settings)) }
    }

    override suspend fun submitRideUpiUtr(rideId: String, utr: String) {
        val now = System.currentTimeMillis()
        dao.updateRideUpiUtr(
            rideId = rideId,
            utrNumber = utr.trim(),
            paymentStatus = RideEntity.PAYMENT_STATUS_PENDING,
            updatedAt = now
        )
        dao.getRideById(rideId)?.let { pushRideAsync(it) }
    }

    override suspend fun verifyRidePayment(rideId: String) {
        val now = System.currentTimeMillis()
        dao.updateRidePaymentStatus(
            rideId = rideId,
            paymentStatus = RideEntity.PAYMENT_STATUS_PAID,
            updatedAt = now
        )
        dao.getRideById(rideId)?.let { pushRideAsync(it) }
    }

    override suspend fun updateRidePaymentMethod(rideId: String, paymentMethod: PaymentMethod) {
        val now = System.currentTimeMillis()
        dao.updateRidePaymentMethod(
            rideId = rideId,
            paymentMethod = paymentMethod.name,
            updatedAt = now
        )
        syncScope.launch {
            handleWriteResult(
                rtdbClient.patchRidePaymentMethod(
                    rideId = rideId,
                    paymentMethod = paymentMethod,
                    updatedAt = now
                )
            )
        }
    }

    override suspend fun requestWithdrawal(
        captainPhone: String,
        captainName: String,
        amount: Double,
        payoutMethod: String,
        payoutDetails: String,
        upiId: String,
        adminCommissionDeducted: Double,
        upiNetEarnedSnapshot: Double,
        cashCommissionSnapshot: Double
    ): WithdrawalEntity {
        val now = System.currentTimeMillis()
        val withdrawal = WithdrawalEntity(
            id = "WD-${UUID.randomUUID().toString().take(6).uppercase()}",
            captainPhone = captainPhone,
            captainName = captainName,
            amount = roundToTwoDecimals(amount),
            upiId = upiId.trim(),
            payoutMethod = payoutMethod,
            payoutDetails = payoutDetails.trim(),
            status = WithdrawalEntity.STATUS_PENDING,
            adminCommissionDeducted = roundToTwoDecimals(adminCommissionDeducted),
            upiNetEarnedSnapshot = roundToTwoDecimals(upiNetEarnedSnapshot),
            cashCommissionSnapshot = roundToTwoDecimals(cashCommissionSnapshot),
            requestedAt = now,
            processedAt = null,
            updatedAt = now
        )
        dao.upsertWithdrawal(withdrawal)
        pushWithdrawalAsync(withdrawal)
        return withdrawal
    }

    override suspend fun markWithdrawalPaid(withdrawalId: String) {
        val existing = dao.getWithdrawalById(withdrawalId) ?: return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            status = WithdrawalEntity.STATUS_PAID,
            processedAt = now,
            updatedAt = now
        )
        dao.upsertWithdrawal(updated)
        pushWithdrawalAsync(updated)
    }

    override suspend fun rejectWithdrawal(withdrawalId: String) {
        val existing = dao.getWithdrawalById(withdrawalId) ?: return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            status = WithdrawalEntity.STATUS_REJECTED,
            processedAt = now,
            updatedAt = now
        )
        dao.upsertWithdrawal(updated)
        pushWithdrawalAsync(updated)
    }

    private suspend fun currentRateFor(vehicleType: VehicleType): FareRate {
        val row = dao.getFareRate(vehicleType.name)
        return if (row != null) {
            FareRate(vehicleType, row.baseFare, row.perKmRate)
        } else {
            vehicleType.defaultFareRate()
        }
    }

    override suspend fun bookRide(
        rider: UserEntity,
        pickup: Landmark,
        dropoff: Landmark,
        vehicleType: VehicleType,
        paymentMethod: PaymentMethod
    ): RideEntity {
        val distanceKm = computeDistanceKm(pickup, dropoff)
        val rate = currentRateFor(vehicleType)
        val now = System.currentTimeMillis()
        val ride = RideEntity(
            id = "HT-${UUID.randomUUID().toString().take(6).uppercase()}",
            riderName = rider.name,
            riderPhone = rider.phone,
            captainName = null,
            captainPhone = null,
            captainRating = 4.9,
            vehicleNumber = null,
            pickupName = pickup.name,
            dropoffName = dropoff.name,
            pickupX = pickup.mapX,
            pickupY = pickup.mapY,
            dropoffX = dropoff.mapX,
            dropoffY = dropoff.mapY,
            pickupLat = pickup.lat,
            pickupLng = pickup.lng,
            dropoffLat = dropoff.lat,
            dropoffLng = dropoff.lng,
            vehicleType = vehicleType.name,
            distanceKm = distanceKm,
            fareAmount = rate.calculateFare(distanceKm),
            baseFare = rate.baseFare,
            distanceCharge = rate.calculateDistanceCharge(distanceKm),
            paymentMethod = paymentMethod.name,
            otp = generateRideOtp(),
            status = RideStatus.SEARCHING.name,
            createdByRole = UserRole.RIDER.name,
            isSimulated = false,
            createdAt = now,
            updatedAt = now
        )
        dao.upsertRide(ride)
        pushRideAsync(ride)
        return ride
    }

    override suspend fun createSampleIncomingRequest(preferredVehicleType: VehicleType?): RideEntity {
        val landmarks = com.example.data.model.DEFAULT_LANDMARKS.shuffled()
        val pickup = landmarks[0]
        val dropoff = landmarks[1]
        val vehicleType = preferredVehicleType ?: VehicleType.entries.random()
        val distanceKm = computeDistanceKm(pickup, dropoff)
        val rate = currentRateFor(vehicleType)
        val riderNames = listOf("Priya Sharma", "Ananya Rao", "Siddharth Patel", "Kavya Menon", "Kabir Joshi")
        val payment = if ((0..1).random() == 0) PaymentMethod.UPI else PaymentMethod.CASH
        val now = System.currentTimeMillis()

        val ride = RideEntity(
            id = "HT-${UUID.randomUUID().toString().take(6).uppercase()}",
            riderName = riderNames.random(),
            riderPhone = "9${(100000000..999999999).random()}",
            captainName = null,
            captainPhone = null,
            captainRating = 4.9,
            vehicleNumber = null,
            pickupName = pickup.name,
            dropoffName = dropoff.name,
            pickupX = pickup.mapX,
            pickupY = pickup.mapY,
            dropoffX = dropoff.mapX,
            dropoffY = dropoff.mapY,
            pickupLat = pickup.lat,
            pickupLng = pickup.lng,
            dropoffLat = dropoff.lat,
            dropoffLng = dropoff.lng,
            vehicleType = vehicleType.name,
            distanceKm = distanceKm,
            fareAmount = rate.calculateFare(distanceKm),
            baseFare = rate.baseFare,
            distanceCharge = rate.calculateDistanceCharge(distanceKm),
            paymentMethod = payment.name,
            otp = generateRideOtp(),
            status = RideStatus.SEARCHING.name,
            createdByRole = UserRole.RIDER.name,
            isSimulated = true,
            createdAt = now,
            updatedAt = now
        )
        dao.upsertRide(ride)
        pushRideAsync(ride)
        return ride
    }

    override suspend fun acceptRide(
        rideId: String,
        captainName: String,
        captainPhone: String
    ): Boolean {
        val captain = dao.getUser(captainPhone)
        val kyc = dao.getKyc(captainPhone)
        if (captain == null || captain.isBlocked || kyc?.kycStatus != CaptainKycEntity.STATUS_APPROVED) {
            return false
        }
        val ride = dao.getRideById(rideId) ?: return false
        val captainVehicleType = kyc.vehicleType.ifBlank { captain.vehicleType }
        if (captainVehicleType.isNotBlank() &&
            !ride.vehicleType.equals(captainVehicleType, ignoreCase = true)
        ) {
            return false
        }
        val plate = captain.vehicleNumber.ifBlank { kyc.vehicleNumber }.ifBlank { generateVehicleNumber(ride.vehicle()) }
        val now = System.currentTimeMillis()
        dao.assignCaptain(
            rideId = rideId,
            status = RideStatus.ACCEPTED.name,
            captainName = captainName,
            captainPhone = captainPhone,
            captainRating = 4.9,
            vehicleNumber = plate,
            updatedAt = now
        )
        dao.getRideById(rideId)?.let { pushRideAsync(it) }
        return true
    }

    override suspend fun assignDemoCaptain(rideId: String) {
        val ride = dao.getRideById(rideId) ?: return
        if (ride.rideStatus() != RideStatus.SEARCHING) return
        val available = DEMO_CAPTAINS.filter { profile ->
            val u = dao.getUser(profile.phone)
            val k = dao.getKyc(profile.phone)
            u?.isBlocked != true && k?.kycStatus == CaptainKycEntity.STATUS_APPROVED
        }
        val profile = available.randomOrNull() ?: DEMO_CAPTAINS.first()
        val plate = profile.plateByVehicle[ride.vehicle()] ?: generateVehicleNumber(ride.vehicle())
        val now = System.currentTimeMillis()
        dao.assignCaptain(
            rideId = rideId,
            status = RideStatus.ACCEPTED.name,
            captainName = profile.name,
            captainPhone = profile.phone,
            captainRating = profile.rating,
            vehicleNumber = plate,
            updatedAt = now
        )
        dao.getRideById(rideId)?.let { pushRideAsync(it) }
    }

    override suspend fun startRideWithOtp(rideId: String, enteredOtp: String): Boolean {
        val ride = dao.getRideById(rideId) ?: return false
        if (ride.otp == enteredOtp.trim()) {
            val now = System.currentTimeMillis()
            dao.updateRideStatus(rideId, RideStatus.IN_PROGRESS.name, now)
            dao.getRideById(rideId)?.let { pushRideAsync(it) }
            return true
        }
        return false
    }

    override suspend fun completeRide(rideId: String): Boolean {
        val existing = dao.getRideById(rideId) ?: return false
        if (existing.rideStatus() == RideStatus.COMPLETED) return false
        if (!existing.isPaymentPaid()) return false
        val now = System.currentTimeMillis()
        val commissionPercent = dao.getPlatformSettings()?.commissionPercent ?: DEFAULT_COMMISSION_PERCENT
        val breakdown = calculateRideCommission(existing.fareAmount, commissionPercent)

        dao.completeRideWithCommission(
            rideId = rideId,
            commissionPercent = breakdown.commissionPercent,
            commissionAmount = breakdown.commissionAmount,
            netEarning = breakdown.netEarning,
            updatedAt = now
        )
        dao.getRideById(rideId)?.let { pushRideAsync(it) }

        val captainPhone = existing.captainPhone
        if (!captainPhone.isNullOrBlank()) {
            dao.addCaptainEarnings(captainPhone, existing.fareAmount, now)
            val updatedCaptain = dao.getUser(captainPhone)
            if (updatedCaptain != null) {
                syncScope.launch {
                    handleWriteResult(
                        rtdbClient.patchCaptainEarnings(
                            phone = captainPhone,
                            earnings = updatedCaptain.earnings,
                            updatedAt = now
                        )
                    )
                }

                // Automatic Distributor Commission Calculation & Credit on Ride Completion
                val linkedDistId = updatedCaptain.distributorId.trim()
                if (linkedDistId.isNotEmpty()) {
                    val dist = dao.getAllDistributorsList()
                        .firstOrNull { it.id.equals(linkedDistId, ignoreCase = true) }
                    if (dist != null && dao.getDistributorEarningByRide(dist.id, rideId) == null) {
                        val globalDefault = dao.getPlatformSettings()?.defaultDistributorCommissionPercent
                            ?: DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT
                        val effectiveRate = dist.effectiveCommissionRate(globalDefault)
                        val distCommission = roundToTwoDecimals(existing.fareAmount * (effectiveRate / 100.0))
                        if (distCommission > 0.0) {
                            val newBalance = roundToTwoDecimals(dist.walletBalance + distCommission)
                            val newTotal = roundToTwoDecimals(dist.totalEarned + distCommission)
                            val earning = DistributorEarningEntity(
                                id = "${dist.id}_$rideId",
                                distributorId = dist.id,
                                rideId = rideId,
                                captainName = updatedCaptain.name.ifBlank { existing.captainName.orEmpty() },
                                rideFare = existing.fareAmount,
                                commissionRate = effectiveRate,
                                commissionAmount = distCommission,
                                timestamp = now
                            )
                            dao.updateDistributorWallet(dist.id, newBalance, newTotal, now)
                            dao.upsertDistributorEarning(earning)
                            syncScope.launch {
                                rtdbClient.patchDistributorWallet(dist.id, newBalance, newTotal, now)
                                handleWriteResult(rtdbClient.putDistributorEarning(earning))
                            }
                        }
                    }
                }
            }
        }
        return true
    }

    override suspend fun cancelRide(rideId: String) {
        val now = System.currentTimeMillis()
        dao.updateRideStatus(rideId, RideStatus.CANCELLED.name, now)
        dao.getRideById(rideId)?.let { pushRideAsync(it) }
    }

    override suspend fun rejectRide(rideId: String) {
        val now = System.currentTimeMillis()
        dao.updateRideStatus(rideId, RideStatus.CANCELLED.name, now)
        dao.getRideById(rideId)?.let { pushRideAsync(it) }
    }

    override suspend fun setCaptainOnline(online: Boolean, requesterPhone: String?): Boolean {
        if (online && requesterPhone != null) {
            val captain = dao.getUser(requesterPhone)
            val kyc = dao.getKyc(requesterPhone)
            if (captain?.isBlocked == true || kyc?.kycStatus != CaptainKycEntity.STATUS_APPROVED) {
                return false
            }
        }
        val now = System.currentTimeMillis()
        val today = todayKey()
        val current = dao.getCaptainSession()
        val accumulatedToday = if (current?.dayKey == today) current.accumulatedOnlineMsToday else 0L

        if (online) {
            dao.upsertCaptainSession(
                CaptainSessionEntity(
                    id = 1,
                    isOnline = true,
                    lastOnlineStartMs = if (current?.isOnline == true && current.dayKey == today) {
                        current.lastOnlineStartMs ?: now
                    } else {
                        now
                    },
                    accumulatedOnlineMsToday = accumulatedToday,
                    dayKey = today
                )
            )
        } else {
            val elapsed = if (current?.isOnline == true && current.lastOnlineStartMs != null && current.dayKey == today) {
                (now - current.lastOnlineStartMs).coerceAtLeast(0L)
            } else {
                0L
            }
            dao.upsertCaptainSession(
                CaptainSessionEntity(
                    id = 1,
                    isOnline = false,
                    lastOnlineStartMs = null,
                    accumulatedOnlineMsToday = accumulatedToday + elapsed,
                    dayKey = today
                )
            )
        }
        val targetPhone = requesterPhone ?: getActiveSessionPhone()
        if (!targetPhone.isNullOrBlank()) {
            val u = dao.getUser(targetPhone)
            if (u?.userRole() == UserRole.CAPTAIN) {
                dao.setUserOnline(targetPhone, isOnline = online, updatedAt = now)
                syncScope.launch {
                    rtdbClient.patchCaptainOnlineStatus(targetPhone, isOnline = online, updatedAt = now)
                }
            }
        }
        return true
    }

    override fun getActiveDistributorId(): String? = prefs.getString(KEY_ACTIVE_DISTRIBUTOR_ID, null)

    override fun saveActiveDistributorId(distributorId: String?) {
        prefs.edit().apply {
            if (distributorId.isNullOrBlank()) {
                remove(KEY_ACTIVE_DISTRIBUTOR_ID)
            } else {
                putString(KEY_ACTIVE_DISTRIBUTOR_ID, distributorId)
            }
        }.commit()
    }

    override suspend fun createDistributor(
        name: String,
        phone: String,
        area: String,
        username: String,
        password: String,
        commissionRate: Double?
    ): DistributorEntity {
        val now = System.currentTimeMillis()
        val sanitizedId = username.trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_-]"), "")
            .ifBlank { "dist_${phone.filter { it.isDigit() }.takeLast(6)}" }
        val normalizedRate = commissionRate?.let { roundToTwoDecimals(it.coerceIn(0.0, 50.0)) }
        val distributor = DistributorEntity(
            id = sanitizedId,
            name = name.trim(),
            phone = phone.filter { it.isDigit() }.takeLast(10),
            area = area.trim(),
            username = username.trim(),
            password = password,
            status = DistributorEntity.STATUS_ACTIVE,
            commissionRate = normalizedRate,
            walletBalance = 0.0,
            totalEarned = 0.0,
            createdAt = now,
            updatedAt = now
        )
        deletedDistributorIds.remove(sanitizedId)
        dao.upsertDistributor(distributor)
        syncScope.launch {
            handleWriteResult(rtdbClient.putDistributor(distributor))
        }
        return distributor
    }

    override suspend fun updateDistributorCommissionRate(id: String, commissionRate: Double?) {
        val now = System.currentTimeMillis()
        val normalizedRate = commissionRate?.let { roundToTwoDecimals(it.coerceIn(0.0, 50.0)) }
        dao.updateDistributorCommissionRate(id, normalizedRate, now)
        syncScope.launch {
            handleWriteResult(rtdbClient.patchDistributorCommissionRate(id, normalizedRate, now))
        }
    }

    override suspend fun updateDistributorDetails(
        id: String,
        name: String,
        phone: String,
        area: String,
        username: String,
        password: String,
        commissionRate: Double?
    ) {
        val existing = dao.getDistributorById(id) ?: return
        val now = System.currentTimeMillis()
        val normalizedRate = commissionRate?.let { roundToTwoDecimals(it.coerceIn(0.0, 50.0)) }
        val cleanUsername = username.trim()
        val cleanPassword = password.trim()
        val cleanName = name.trim().ifBlank { cleanUsername }
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        val cleanArea = area.trim()

        val updated = existing.copy(
            name = cleanName,
            phone = cleanPhone,
            area = cleanArea,
            username = cleanUsername,
            password = cleanPassword,
            commissionRate = normalizedRate,
            updatedAt = now
        )
        dao.upsertDistributor(updated)
        syncScope.launch {
            handleWriteResult(
                rtdbClient.patchDistributorDetails(
                    id = id,
                    name = cleanName,
                    phone = cleanPhone,
                    area = cleanArea,
                    username = cleanUsername,
                    password = cleanPassword,
                    commissionRate = normalizedRate,
                    updatedAt = now
                )
            )
            rtdbClient.syncDistributorCredentialsToStatusNodes(
                oldId = existing.id,
                oldUsername = existing.username,
                newUsername = cleanUsername,
                newPassword = cleanPassword
            )
        }
    }

    override suspend fun setDistributorStatus(id: String, active: Boolean) {
        val now = System.currentTimeMillis()
        val status = if (active) DistributorEntity.STATUS_ACTIVE else DistributorEntity.STATUS_INACTIVE
        dao.updateDistributorStatus(id, status, now)
        syncScope.launch {
            handleWriteResult(rtdbClient.patchDistributorStatus(id, status, now))
        }
    }

    override suspend fun deleteDistributor(id: String) {
        deletedDistributorIds.add(id)
        dao.deleteDistributorById(id)
        if (getActiveDistributorId() == id) {
            saveActiveDistributorId(null)
        }
        syncScope.launch {
            handleWriteResult(rtdbClient.deleteDistributor(id))
        }
    }

    override suspend fun requestDistributorWithdrawal(
        distributorId: String,
        distributorName: String,
        amount: Double,
        upiId: String
    ): DistributorWithdrawalEntity? {
        val dist = dao.getDistributorById(distributorId) ?: return null
        val roundedAmount = roundToTwoDecimals(amount)
        if (roundedAmount <= 0.0 || roundedAmount > dist.walletBalance + 0.001) {
            return null
        }
        val now = System.currentTimeMillis()
        val newBalance = roundToTwoDecimals((dist.walletBalance - roundedAmount).coerceAtLeast(0.0))
        val withdrawal = DistributorWithdrawalEntity(
            id = "DWD-${UUID.randomUUID().toString().take(6).uppercase()}",
            distributorId = dist.id,
            distributorName = distributorName.ifBlank { dist.name },
            amount = roundedAmount,
            upiId = upiId.trim(),
            status = DistributorWithdrawalEntity.STATUS_PENDING,
            requestedAt = now,
            paidAt = null,
            updatedAt = now
        )
        dao.updateDistributorWallet(dist.id, newBalance, dist.totalEarned, now)
        dao.upsertDistributorWithdrawal(withdrawal)
        syncScope.launch {
            rtdbClient.patchDistributorWallet(dist.id, newBalance, dist.totalEarned, now)
            handleWriteResult(rtdbClient.putDistributorWithdrawal(withdrawal))
        }
        return withdrawal
    }

    override suspend fun markDistributorWithdrawalPaid(withdrawalId: String) {
        val existing = dao.getDistributorWithdrawalById(withdrawalId) ?: return
        if (!existing.status.equals(DistributorWithdrawalEntity.STATUS_PENDING, ignoreCase = true)) return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            status = DistributorWithdrawalEntity.STATUS_PAID,
            paidAt = now,
            updatedAt = now
        )
        dao.upsertDistributorWithdrawal(updated)
        syncScope.launch {
            handleWriteResult(rtdbClient.putDistributorWithdrawal(updated))
        }
    }

    override suspend fun rejectDistributorWithdrawal(withdrawalId: String) {
        val existing = dao.getDistributorWithdrawalById(withdrawalId) ?: return
        if (!existing.status.equals(DistributorWithdrawalEntity.STATUS_PENDING, ignoreCase = true)) return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            status = DistributorWithdrawalEntity.STATUS_REJECTED,
            updatedAt = now
        )
        dao.upsertDistributorWithdrawal(updated)

        val dist = dao.getDistributorById(existing.distributorId)
        if (dist != null) {
            val refundedBalance = roundToTwoDecimals(dist.walletBalance + existing.amount)
            dao.updateDistributorWallet(dist.id, refundedBalance, dist.totalEarned, now)
            syncScope.launch {
                rtdbClient.patchDistributorWallet(dist.id, refundedBalance, dist.totalEarned, now)
                handleWriteResult(rtdbClient.putDistributorWithdrawal(updated))
            }
        } else {
            syncScope.launch {
                handleWriteResult(rtdbClient.putDistributorWithdrawal(updated))
            }
        }
    }

    override suspend fun authenticateDistributor(
        usernameOrId: String,
        password: String
    ): DistributorAuthResult {
        val query = usernameOrId.trim()
        if (query.isEmpty() || password.isEmpty()) return DistributorAuthResult.InvalidCredentials

        // Fetch fresh records from Firebase RTDB so newly created or deactivated IDs work immediately
        val remote = rtdbClient.fetchDistributors()
        if (remote is FetchResult.Success) {
            remote.data.forEach { d ->
                if (!deletedDistributorIds.contains(d.id)) {
                    dao.upsertDistributor(d)
                }
            }
        }

        val candidates = if (remote is FetchResult.Success) {
            remote.data
        } else {
            dao.getAllDistributorsList()
        }

        val queryDigits = query.filter { it.isDigit() }.takeLast(10)
        val matched = candidates.firstOrNull {
            it.id.equals(query, ignoreCase = true) ||
                it.username.equals(query, ignoreCase = true) ||
                (queryDigits.length == 10 &&
                    it.phone.filter { c -> c.isDigit() }.takeLast(10) == queryDigits)
        } ?: return DistributorAuthResult.InvalidCredentials

        if (matched.password.trim() != password.trim()) return DistributorAuthResult.InvalidCredentials
        if (!matched.isActive) return DistributorAuthResult.Inactive

        saveActiveDistributorId(matched.id)
        return DistributorAuthResult.Success(matched)
    }

    override suspend fun resolveDistributorSessionForAuth(
        uid: String,
        mobile: String,
        email: String,
        displayName: String
    ): DistributorAuthResult {
        val cleanPhone = mobile.filter { it.isDigit() }.takeLast(10)
        val cleanEmail = email.trim().lowercase(Locale.US)

        // Refresh distributors from Firebase RTDB so active/deactivated status is up to date
        val remote = rtdbClient.fetchDistributors()
        if (remote is FetchResult.Success) {
            remote.data.forEach { d ->
                if (!deletedDistributorIds.contains(d.id)) {
                    dao.upsertDistributor(d)
                }
            }
        }

        val candidates = if (remote is FetchResult.Success) {
            remote.data
        } else {
            dao.getAllDistributorsList()
        }

        val matched = candidates.firstOrNull { d ->
            val distPhone = d.phone.filter { it.isDigit() }.takeLast(10)
            (cleanPhone.length == 10 && distPhone == cleanPhone) ||
                (cleanPhone.length == 10 && d.id.equals(cleanPhone, ignoreCase = true)) ||
                (cleanPhone.length == 10 && d.username.equals(cleanPhone, ignoreCase = true)) ||
                (uid.isNotBlank() && d.id.equals(uid, ignoreCase = true))
        }

        if (matched != null) {
            if (!matched.isActive) return DistributorAuthResult.Inactive
            dao.upsertDistributor(matched)
            saveActiveDistributorId(matched.id)
            return DistributorAuthResult.Success(matched)
        }

        // Firestore users/{uid}.role == "distributor" verified: open their Distributor panel cleanly
        val emailName = cleanEmail.substringBefore("@")
            .replace('.', ' ')
            .replace('_', ' ')
            .trim()
            .replaceFirstChar { it.uppercase() }
        val distId = cleanPhone.ifBlank { uid.filter { it.isLetterOrDigit() }.take(20) }
        val resolvedName = displayName.trim().ifBlank { emailName }.ifBlank { "Distributor" }
        val now = System.currentTimeMillis()
        val distributor = DistributorEntity(
            id = distId,
            name = resolvedName,
            phone = cleanPhone,
            area = "",
            username = cleanPhone.ifBlank { distId },
            password = "",
            status = DistributorEntity.STATUS_ACTIVE,
            commissionRate = null,
            walletBalance = 0.0,
            totalEarned = 0.0,
            createdAt = now,
            updatedAt = now
        )
        dao.upsertDistributor(distributor)
        saveActiveDistributorId(distributor.id)
        return DistributorAuthResult.Success(distributor)
    }

    override suspend fun checkCaptainRegistrationAvailability(phone: String, email: String): String? {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanPhone.length != 10) return "Enter a valid 10-digit Phone Number"
        if (cleanPhone == ADMIN_ID) return "This phone number is reserved and cannot be used."
        if (cleanEmail.equals(ADMIN_EMAIL, ignoreCase = true)) {
            return "This email address is reserved and cannot be used."
        }
        runCatching { syncWithCloud() }
        val existingByPhone = dao.getUser(cleanPhone)
        if (existingByPhone != null) {
            return "A user with phone number +91 $cleanPhone is already registered."
        }
        val existingByEmail = dao.getAllUsersList().firstOrNull {
            it.email.isNotBlank() && it.email.equals(cleanEmail, ignoreCase = true)
        }
        if (existingByEmail != null) {
            return "An account with email $cleanEmail is already registered."
        }
        return null
    }

    override suspend fun registerCaptainUnderDistributor(
        distributorId: String,
        name: String,
        phone: String,
        email: String,
        uid: String,
        vehicleType: VehicleType,
        vehicleNumber: String,
        documentIdNumber: String,
        loginPin: String,
        aadhaarFrontBase64: String,
        aadhaarBackBase64: String,
        dlPhotoBase64: String,
        rcPhotoBase64: String
    ): UserEntity {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanUid = uid.trim()
        val cleanPlate = vehicleNumber.trim().uppercase(Locale.US)
        val cleanDoc = documentIdNumber.trim()
        val now = System.currentTimeMillis()
        val existing = dao.getUser(cleanPhone)

        val user = UserEntity(
            phone = cleanPhone,
            name = name.trim(),
            role = UserRole.CAPTAIN.name,
            defaultPayment = existing?.defaultPayment ?: PaymentMethod.CASH.name,
            vehicleNumber = cleanPlate,
            vehicleType = vehicleType.name,
            profilePhotoBase64 = existing?.profilePhotoBase64.orEmpty(),
            isOnline = false,
            liveLat = existing?.liveLat,
            liveLng = existing?.liveLng,
            locationUpdatedAt = existing?.locationUpdatedAt ?: 0L,
            isBlocked = true, // Marked Pending Admin Verification until KYC approved
            earnings = existing?.earnings ?: 0,
            distributorId = distributorId,
            loginPin = loginPin.trim(),
            uid = cleanUid.ifBlank { existing?.uid.orEmpty() },
            email = cleanEmail.ifBlank { existing?.email.orEmpty() },
            updatedAt = now
        )
        dao.upsertUser(user)

        val digitsOnlyDoc = cleanDoc.filter { it.isDigit() }
        val isAadhaar = digitsOnlyDoc.length == 12
        val kyc = CaptainKycEntity(
            phone = cleanPhone,
            fullName = user.name,
            vehicleType = vehicleType.name,
            vehicleNumber = cleanPlate,
            aadhaarNumber = if (isAadhaar) digitsOnlyDoc else "",
            aadhaarFrontBase64 = aadhaarFrontBase64,
            aadhaarBackBase64 = aadhaarBackBase64,
            dlNumber = if (!isAadhaar) cleanDoc.uppercase(Locale.US) else "",
            dlPhotoBase64 = dlPhotoBase64,
            rcNumber = cleanPlate,
            rcPhotoBase64 = rcPhotoBase64,
            personalDone = true,
            aadhaarDone = aadhaarFrontBase64.isNotBlank() && aadhaarBackBase64.isNotBlank(),
            dlDone = dlPhotoBase64.isNotBlank(),
            rcDone = cleanPlate.isNotBlank() && rcPhotoBase64.isNotBlank(),
            selfieDone = false,
            kycStatus = CaptainKycEntity.STATUS_PENDING,
            rejectionReason = "",
            updatedAt = now
        )
        dao.upsertKyc(kyc)

        // Write email + KYC photos under both /users/{phone} and /captains/{phone}
        handleWriteResult(rtdbClient.putUser(user))
        handleWriteResult(rtdbClient.putCaptainKyc(kyc))
        handleWriteResult(rtdbClient.putCaptainProfile(user, kyc.kycStatus, kyc))
        return user
    }

    override suspend fun submitReport(
        reporterRole: String,
        reporterId: String,
        reporterName: String,
        reporterPhone: String,
        targetRole: String,
        distributorId: String,
        subject: String,
        message: String
    ): ReportEntity {
        val now = System.currentTimeMillis()
        val report = ReportEntity(
            id = "RPT-${UUID.randomUUID().toString().take(6).uppercase()}",
            reporterRole = reporterRole,
            reporterId = reporterId,
            reporterName = reporterName.trim(),
            reporterPhone = reporterPhone.trim(),
            targetRole = targetRole,
            distributorId = distributorId.trim(),
            subject = subject.trim(),
            message = message.trim(),
            status = ReportEntity.STATUS_OPEN,
            assignedTo = targetRole,
            resolutionNote = "",
            forwardedByDistributorId = "",
            createdAt = now,
            updatedAt = now
        )
        dao.upsertReport(report)
        syncScope.launch {
            handleWriteResult(rtdbClient.putReport(report))
        }
        return report
    }

    override suspend fun markReportResolved(reportId: String, resolutionNote: String) {
        val existing = dao.getReportById(reportId) ?: return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            status = ReportEntity.STATUS_RESOLVED,
            resolutionNote = resolutionNote.trim().ifBlank { existing.resolutionNote },
            updatedAt = now
        )
        dao.upsertReport(updated)
        syncScope.launch {
            handleWriteResult(rtdbClient.putReport(updated))
        }
    }

    override suspend fun forwardReportToAdmin(reportId: String, distributorId: String) {
        val existing = dao.getReportById(reportId) ?: return
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            targetRole = ReportEntity.ROLE_ADMIN,
            assignedTo = ReportEntity.ROLE_ADMIN,
            status = ReportEntity.STATUS_FORWARDED,
            forwardedByDistributorId = distributorId.ifBlank { existing.distributorId },
            updatedAt = now
        )
        dao.upsertReport(updated)
        syncScope.launch {
            handleWriteResult(rtdbClient.putReport(updated))
        }
    }

    override suspend fun fetchRideMessages(rideId: String): List<RideChatMessage>? {
        if (rideId.isBlank()) return emptyList()
        return when (val result = rtdbClient.fetchRideMessages(rideId)) {
            is FetchResult.Success -> result.data
            else -> null
        }
    }

    override suspend fun sendRideMessage(
        rideId: String,
        senderRole: String,
        text: String
    ): RideChatMessage {
        val cleanText = text.trim().take(200)
        val normalizedRole = if (senderRole.equals("captain", ignoreCase = true)) "captain" else "rider"
        val now = System.currentTimeMillis()
        val msg = RideChatMessage(
            id = "msg_${now}_${UUID.randomUUID().toString().take(6)}",
            rideId = rideId,
            senderRole = normalizedRole,
            text = cleanText,
            timestamp = now
        )
        syncScope.launch {
            handleWriteResult(rtdbClient.putRideMessage(rideId, msg))
        }
        return msg
    }

    override suspend fun fetchLatestUpdateConfig(): FetchResult<AppUpdateConfig?> =
        rtdbClient.fetchLatestUpdateConfig()

    override suspend fun saveLatestUpdateConfig(config: AppUpdateConfig): FetchResult<Unit> {
        val result = rtdbClient.putLatestUpdateConfig(config)
        handleWriteResult(result)
        return result
    }

    companion object {
        private const val KEY_ACTIVE_PHONE = "active_user_phone"
        private const val KEY_ACTIVE_DISTRIBUTOR_ID = "active_distributor_id"
        private const val ADMIN_ID = "6294363152"
        private const val ADMIN_PASSWORD = "Raju@7925"
        const val ADMIN_EMAIL = "mdrajuislam900@gmail.com"
    }
}
