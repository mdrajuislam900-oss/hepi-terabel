package com.example.ui

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CaptainKycEntity
import com.example.data.local.CaptainSessionEntity
import com.example.data.local.DistributorEarningEntity
import com.example.data.local.DistributorEntity
import com.example.data.local.DistributorWithdrawalEntity
import com.example.data.local.ReportEntity
import com.example.data.local.RideEntity
import com.example.data.local.UserEntity
import com.example.BuildConfig
import com.example.data.local.WithdrawalEntity
import com.example.data.model.AppUpdateConfig
import com.example.data.model.CaptainWalletBreakdown
import com.example.data.model.DEFAULT_ADMIN_UPI_ID
import com.example.data.model.isUpdateAvailable
import com.example.data.model.DEFAULT_COMMISSION_PERCENT
import com.example.data.model.DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT
import com.example.data.model.DEFAULT_FARE_RATES
import com.example.data.model.DEFAULT_LANDMARKS
import com.example.data.model.DEFAULT_MERCHANT_NAME
import com.example.data.model.FareRate
import com.example.data.model.Landmark
import com.example.data.model.PaymentMethod
import com.example.data.model.RideChatMessage
import com.example.data.model.RideCommissionBreakdown
import com.example.data.model.RideStatus
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import com.example.data.model.calculateRideCommission
import com.example.data.model.computeDistanceKm
import com.example.data.model.formatPercent
import com.example.data.model.formatRupee
import com.example.data.model.haversineDistanceKm
import com.example.data.model.resolveLandmark
import com.example.data.model.roundToTwoDecimals
import com.example.data.remote.CloudSyncState
import com.example.data.remote.DistributorApplication
import com.example.data.remote.DistributorApplicationDocuments
import com.example.data.remote.DistributorApplicationsRepository
import com.example.data.remote.DistributorApplicationsState
import com.example.data.remote.EmailAuthResult
import com.example.data.remote.FetchResult
import com.example.data.remote.FirebaseEmailAuthManager
import com.example.data.remote.FirebaseFirestoreUsersRepository
import com.example.data.remote.FirestoreLookupResult
import com.example.data.remote.NominatimGeocodingClient
import com.example.data.remote.PasswordResetResult
import com.example.data.repository.DistributorAuthResult
import com.example.data.repository.RideRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MainTab {
    HOME,
    RIDES,
    PROFILE
}

enum class AdminTab {
    OVERVIEW,
    FARES,
    KYC,
    CAPTAINS,
    RIDES,
    REPORTS,
    DISTRIBUTOR_APPS,
    APP_UPDATES
}

enum class AdminKycFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected")
}

enum class AdminRideFilter(val label: String) {
    ALL("All"),
    SEARCHING("Searching"),
    ONGOING("Ongoing"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

enum class AdminCaptainsSubTab(val label: String) {
    CAPTAINS("Captains"),
    WITHDRAWALS("Withdrawals"),
    DISTRIBUTORS("Distributors")
}

enum class DistributorTab(val label: String) {
    ONLINE("Online Users"),
    TEAM("My Team"),
    WALLET("Wallet"),
    REPORTS("Reports / Help")
}

data class DistributorLoginDraft(
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

enum class LocationField {
    PICKUP,
    DROPOFF
}

enum class RideFilter(val label: String) {
    ALL("All"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

sealed class DistributorKycLookupState {
    data object Idle : DistributorKycLookupState()
    data object Loading : DistributorKycLookupState()
    data class Found(val application: DistributorApplication) : DistributorKycLookupState()
    data class NotFound(val query: String) : DistributorKycLookupState()
    data class Error(val message: String) : DistributorKycLookupState()
}

data class BookingDraft(
    val pickupText: String = DEFAULT_LANDMARKS[0].name,
    val dropoffText: String = DEFAULT_LANDMARKS[2].name,
    val activeField: LocationField = LocationField.DROPOFF,
    val selectedVehicle: VehicleType = VehicleType.BIKE,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val customPickupLandmark: Landmark? = null,
    val customDropoffLandmark: Landmark? = null
) {
    val pickupLandmark: Landmark
        get() = customPickupLandmark ?: resolveLandmark(pickupText, fallbackIndex = 0)

    val dropoffLandmark: Landmark
        get() = customDropoffLandmark ?: resolveLandmark(dropoffText, fallbackIndex = 2)

    val distanceKm: Double
        get() = computeDistanceKm(pickupLandmark, dropoffLandmark)
}

enum class StaffAuthTab {
    ADMIN,
    DISTRIBUTOR
}

data class LoginDraft(
    val isCreateAccount: Boolean = false,
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val password: String = "",
    val role: UserRole = UserRole.RIDER,
    val isLoading: Boolean = false,
    val isAdminModalOpen: Boolean = false,
    val isAdminVerificationStep: Boolean = false,
    val pendingAdminUid: String = "",
    val pendingAdminEmail: String = "",
    val adminId: String = "",
    val adminPassword: String = "",
    val isAdminLoading: Boolean = false,
    val adminErrorMessage: String? = null,
    val isStaffAuthModalOpen: Boolean = false,
    val staffAuthTab: StaffAuthTab = StaffAuthTab.ADMIN,
    val staffEmail: String = "",
    val staffPhone: String = "",
    val staffPassword: String = "",
    val isStaffAuthLoading: Boolean = false,
    val staffAuthError: String? = null,
    val isForgotPasswordOpen: Boolean = false,
    val forgotPasswordPhone: String = "",
    val isForgotPasswordLoading: Boolean = false,
    val forgotPasswordError: String? = null,
    val forgotPasswordSuccessMessage: String? = null,
    val errorMessage: String? = null
)

data class CaptainDashboardStats(
    val totalEarningsToday: Int = 0,
    val completedRidesToday: Int = 0,
    val onlineMillisToday: Long = 0L
)

data class AdminOverviewStats(
    val totalRides: Int = 0,
    val activeOrSearchingRides: Int = 0,
    val totalCaptains: Int = 0,
    val totalRiders: Int = 0,
    val totalPlatformRevenue: Int = 0,
    val totalCashCollected: Double = 0.0,
    val totalUpiCollected: Double = 0.0,
    val totalCommissionEarned: Double = 0.0,
    val pendingWithdrawalsCount: Int = 0,
    val pendingDistributorWithdrawalsCount: Int = 0,
    val totalDistributors: Int = 0,
    val totalReportsCount: Int = 0,
    val resolvedReportsCount: Int = 0,
    val pendingReportsCount: Int = 0
)

data class IncomingRideRequest(
    val ride: RideEntity,
    val pickupDistanceKm: Double? = null,
    val isWithinDispatchRadius: Boolean = true
)

data class MainUiState(
    val isInitialized: Boolean = false,
    val currentUser: UserEntity? = null,
    val currentTab: MainTab = MainTab.HOME,
    val adminTab: AdminTab = AdminTab.OVERVIEW,
    val adminCaptainsSubTab: AdminCaptainsSubTab = AdminCaptainsSubTab.CAPTAINS,
    val loginDraft: LoginDraft = LoginDraft(),
    val bookingDraft: BookingDraft = BookingDraft(),
    val fareRates: Map<VehicleType, FareRate> = DEFAULT_FARE_RATES,
    val commissionPercent: Double = DEFAULT_COMMISSION_PERCENT,
    val defaultDistributorCommissionPercent: Double = DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT,
    val adminUpiId: String = DEFAULT_ADMIN_UPI_ID,
    val merchantName: String = DEFAULT_MERCHANT_NAME,
    val activeRide: RideEntity? = null,
    val searchingRides: List<RideEntity> = emptyList(),
    val matchedIncomingRequests: List<IncomingRideRequest> = emptyList(),
    val captainVehicleType: VehicleType = VehicleType.BIKE,
    val allRides: List<RideEntity> = emptyList(),
    val scopedRides: List<RideEntity> = emptyList(),
    val allUsers: List<UserEntity> = emptyList(),
    val allKycs: Map<String, CaptainKycEntity> = emptyMap(),
    val allWithdrawals: List<WithdrawalEntity> = emptyList(),
    val rideFilter: RideFilter = RideFilter.ALL,
    val adminRideSearchQuery: String = "",
    val adminRideFilter: AdminRideFilter = AdminRideFilter.ALL,
    val adminKycFilter: AdminKycFilter = AdminKycFilter.ALL,
    val captainSession: CaptainSessionEntity = CaptainSessionEntity(),
    val captainStats: CaptainDashboardStats = CaptainDashboardStats(),
    val adminStats: AdminOverviewStats = AdminOverviewStats(),
    val captainOtpInput: String = "",
    val captainOtpError: String? = null,
    val selectedReceiptRide: RideEntity? = null,
    val cloudSyncState: CloudSyncState = CloudSyncState(),
    val placeSuggestions: List<Landmark> = emptyList(),
    val isSearchingPlaces: Boolean = false,
    val isFetchingGps: Boolean = false,
    val allDistributors: List<DistributorEntity> = emptyList(),
    val allDistributorEarnings: List<DistributorEarningEntity> = emptyList(),
    val allDistributorWithdrawals: List<DistributorWithdrawalEntity> = emptyList(),
    val allReports: List<ReportEntity> = emptyList(),
    val activeDistributor: DistributorEntity? = null,
    val isDistributorLoginOpen: Boolean = false,
    val distributorLoginDraft: DistributorLoginDraft = DistributorLoginDraft(),
    val distributorTab: DistributorTab = DistributorTab.ONLINE,
    val isLoggedOut: Boolean = false
) {
    val distributorTeamUsers: List<UserEntity>
        get() {
            val distId = activeDistributor?.id ?: return emptyList()
            return allUsers.filter { it.distributorId.equals(distId, ignoreCase = true) }
        }

    val distributorOnlineUsers: List<UserEntity>
        get() = distributorTeamUsers.filter { it.isOnline }

    val currentDistributorEarnings: List<DistributorEarningEntity>
        get() {
            val distId = activeDistributor?.id ?: return emptyList()
            return allDistributorEarnings
                .filter { it.distributorId.equals(distId, ignoreCase = true) }
                .sortedByDescending { it.timestamp }
        }

    val currentDistributorWithdrawals: List<DistributorWithdrawalEntity>
        get() {
            val distId = activeDistributor?.id ?: return emptyList()
            return allDistributorWithdrawals
                .filter { it.distributorId.equals(distId, ignoreCase = true) }
                .sortedByDescending { it.requestedAt }
        }

    val currentUserReports: List<ReportEntity>
        get() {
            val phone = currentUser?.phone ?: return emptyList()
            return allReports
                .filter { it.reporterPhone == phone || it.reporterId == phone }
                .sortedByDescending { it.createdAt }
        }

    val currentDistributorReports: List<ReportEntity>
        get() {
            val distId = activeDistributor?.id ?: return emptyList()
            return allReports.filter { r ->
                r.distributorId.equals(distId, ignoreCase = true) ||
                    (r.distributorId.isBlank() && r.targetRole.equals(ReportEntity.ROLE_DISTRIBUTOR, ignoreCase = true))
            }.sortedByDescending { it.createdAt }
        }

    val adminAssignedReports: List<ReportEntity>
        get() = allReports.filter { r ->
            r.assignedTo.equals(ReportEntity.ROLE_ADMIN, ignoreCase = true) ||
                r.targetRole.equals(ReportEntity.ROLE_ADMIN, ignoreCase = true) ||
                r.isForwarded
        }.sortedByDescending { it.createdAt }

    val currentCaptainKyc: CaptainKycEntity?
        get() = currentUser?.phone?.let { allKycs[it] }

    val currentCaptainWallet: CaptainWalletBreakdown
        get() = computeCaptainWalletBreakdown(
            captainPhone = currentUser?.phone.orEmpty(),
            allRides = allRides,
            withdrawals = allWithdrawals,
            fallbackCommissionPercent = commissionPercent
        )
}

fun effectiveRideCommission(
    ride: RideEntity,
    fallbackCommissionPercent: Double
): RideCommissionBreakdown {
    return if (ride.commissionAmount > 0.0 || ride.netEarning > 0.0) {
        RideCommissionBreakdown(
            commissionPercent = if (ride.commissionPercentApplied > 0.0) ride.commissionPercentApplied else fallbackCommissionPercent,
            commissionAmount = roundToTwoDecimals(ride.commissionAmount),
            netEarning = roundToTwoDecimals(ride.netEarning)
        )
    } else {
        calculateRideCommission(ride.fareAmount, fallbackCommissionPercent)
    }
}

fun computeCaptainWalletBreakdown(
    captainPhone: String,
    allRides: List<RideEntity>,
    withdrawals: List<WithdrawalEntity>,
    fallbackCommissionPercent: Double
): CaptainWalletBreakdown {
    if (captainPhone.isBlank()) return CaptainWalletBreakdown(captainPhone = "")
    val completed = allRides.filter {
        it.rideStatus() == RideStatus.COMPLETED && it.isPaymentPaid() && it.captainPhone == captainPhone
    }
    var cashCount = 0
    var cashCollected = 0.0
    var cashComm = 0.0
    var upiCount = 0
    var upiCollected = 0.0
    var upiComm = 0.0

    completed.forEach { ride ->
        val comm = effectiveRideCommission(ride, fallbackCommissionPercent)
        if (ride.payment() == PaymentMethod.CASH) {
            cashCount++
            cashCollected += ride.fareAmount
            cashComm += comm.commissionAmount
        } else {
            upiCount++
            upiCollected += ride.fareAmount
            upiComm += comm.commissionAmount
        }
    }

    val captainWithdrawals = withdrawals.filter { it.captainPhone == captainPhone }
    val paidTotal = captainWithdrawals
        .filter { it.status == WithdrawalEntity.STATUS_PAID }
        .sumOf { it.amount }
    val pendingTotal = captainWithdrawals
        .filter { it.status == WithdrawalEntity.STATUS_PENDING }
        .sumOf { it.amount }

    return CaptainWalletBreakdown(
        captainPhone = captainPhone,
        cashRideCount = cashCount,
        cashCollected = roundToTwoDecimals(cashCollected),
        cashCommission = roundToTwoDecimals(cashComm),
        upiRideCount = upiCount,
        upiCollected = roundToTwoDecimals(upiCollected),
        upiCommission = roundToTwoDecimals(upiComm),
        alreadyWithdrawnPaid = roundToTwoDecimals(paidTotal),
        pendingWithdrawalAmount = roundToTwoDecimals(pendingTotal)
    )
}

class HepiTerabelViewModel(
    private val repository: RideRepository
) : ViewModel() {

    private val _sessionPhone = MutableStateFlow(repository.getActiveSessionPhone())
    private val _isLoggedOut = MutableStateFlow(repository.getActiveSessionPhone().isNullOrBlank())
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    private val _isInitialized = MutableStateFlow(false)
    private var userObserverJob: Job? = null

    private val _currentTab = MutableStateFlow(MainTab.HOME)
    private val _adminTab = MutableStateFlow(AdminTab.OVERVIEW)
    private val _adminCaptainsSubTab = MutableStateFlow(AdminCaptainsSubTab.CAPTAINS)
    private val _loginDraft = MutableStateFlow(LoginDraft())
    private val _bookingDraft = MutableStateFlow(BookingDraft())
    private val _rideFilter = MutableStateFlow(RideFilter.ALL)
    private val _adminRideSearchQuery = MutableStateFlow("")
    private val _adminRideFilter = MutableStateFlow(AdminRideFilter.ALL)
    private val _adminKycFilter = MutableStateFlow(AdminKycFilter.ALL)
    private val _captainOtpInput = MutableStateFlow("")
    private val _captainOtpError = MutableStateFlow<String?>(null)
    private val _selectedReceiptRide = MutableStateFlow<RideEntity?>(null)
    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())

    private val geocodingClient = NominatimGeocodingClient()
    private val emailAuthManager = FirebaseEmailAuthManager()
    private val firestoreUsersRepo = FirebaseFirestoreUsersRepository()
    private val _placeSuggestions = MutableStateFlow<List<Landmark>>(emptyList())
    private val _isSearchingPlaces = MutableStateFlow(false)
    private val _isFetchingGps = MutableStateFlow(false)
    private var placeSearchJob: Job? = null

    private val _activeRideMessages = MutableStateFlow<List<RideChatMessage>>(emptyList())
    val activeRideMessages: StateFlow<List<RideChatMessage>> = _activeRideMessages
    private val _isChatSheetOpen = MutableStateFlow(false)
    val isChatSheetOpen: StateFlow<Boolean> = _isChatSheetOpen
    private val _unreadChatCount = MutableStateFlow(0)
    val unreadChatCount: StateFlow<Int> = _unreadChatCount
    private val _seenPartnerMessageIds = mutableSetOf<String>()
    private var trackedChatRideId: String? = null
    private var chatPollingJob: Job? = null

    private val _activeDistributorId = MutableStateFlow(repository.getActiveDistributorId())
    private val _isDistributorLoginOpen = MutableStateFlow(false)
    private val _distributorLoginDraft = MutableStateFlow(DistributorLoginDraft())
    private val _distributorTab = MutableStateFlow(DistributorTab.ONLINE)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    // Automatic In-App Update Config (/app_config/latest_update)
    private val _latestUpdateConfig = MutableStateFlow<AppUpdateConfig?>(null)
    val latestUpdateConfig: StateFlow<AppUpdateConfig?> = _latestUpdateConfig
    private val _isUpdateDialogDismissed = MutableStateFlow(false)
    val isUpdateDialogDismissed: StateFlow<Boolean> = _isUpdateDialogDismissed
    private val _isSavingUpdateConfig = MutableStateFlow(false)
    val isSavingUpdateConfig: StateFlow<Boolean> = _isSavingUpdateConfig

    // Firebase RTDB Distributor Applications (live polling scoped to Admin Panel)
    private val distributorApplicationsRepo = DistributorApplicationsRepository()
    private val _distributorApplicationsState = MutableStateFlow<DistributorApplicationsState>(
        DistributorApplicationsState.Loading
    )
    val distributorApplicationsState: StateFlow<DistributorApplicationsState> = _distributorApplicationsState
    private val _updatingApplicationIds = MutableStateFlow<Set<String>>(emptySet())
    val updatingApplicationIds: StateFlow<Set<String>> = _updatingApplicationIds
    private val _distributorKycLookupState = MutableStateFlow<DistributorKycLookupState>(
        DistributorKycLookupState.Idle
    )
    val distributorKycLookupState: StateFlow<DistributorKycLookupState> = _distributorKycLookupState
    private val _isReuploadingDistributorDocKey = MutableStateFlow<String?>(null)
    val isReuploadingDistributorDocKey: StateFlow<String?> = _isReuploadingDistributorDocKey
    private val _isDistributorKycStatusOpen = MutableStateFlow(false)
    val isDistributorKycStatusOpen: StateFlow<Boolean> = _isDistributorKycStatusOpen
    private var distributorAppsJob: Job? = null

    init {
        viewModelScope.launch {
            checkForAppUpdate()
        }
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
            // Live two-way Firebase Realtime Database polling every 2.5s
            while (true) {
                delay(2500L)
                repository.syncWithCloud()
            }
        }

        viewModelScope.launch {
            // Tick every second for accurate live Captain online timer
            while (true) {
                delay(1000L)
                _nowMillis.value = System.currentTimeMillis()
            }
        }

        viewModelScope.launch {
            _sessionPhone.collectLatest { phone ->
                userObserverJob?.cancel()
                if (phone.isNullOrBlank() || _isLoggedOut.value) {
                    _currentUser.value = null
                    _isInitialized.value = true
                } else {
                    userObserverJob = launch {
                        repository.observeUser(phone).collect { user ->
                            // Guard against background Room/Firebase updates re-authenticating a logged-out user
                            if (_isLoggedOut.value || _sessionPhone.value != phone) {
                                _currentUser.value = null
                                return@collect
                            }
                            _currentUser.value = user
                            _isInitialized.value = true
                            user?.let { u ->
                                _bookingDraft.update { draft ->
                                    draft.copy(paymentMethod = u.paymentPref())
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private val primaryDataFlow = combine(
        _isInitialized,
        _currentUser,
        _currentTab,
        _loginDraft,
        _bookingDraft
    ) { initialized, user, tab, login, booking ->
        PrimaryUiSlice(initialized, user, tab, login, booking)
    }

    private val ridesDataFlow = combine(
        repository.allRides,
        repository.activeRide,
        repository.searchingRides,
        repository.captainSession,
        _nowMillis
    ) { all, active, searching, session, nowMs ->
        RidesUiSlice(all, active, searching, session ?: CaptainSessionEntity(), nowMs)
    }

    private val adminDataFlow = combine(
        repository.allUsers,
        repository.fareRates,
        _adminTab,
        _adminRideSearchQuery,
        _adminRideFilter
    ) { users, rates, tab, search, filter ->
        AdminUiSlice(users, rates, tab, search, filter)
    }

    private val extrasFlow = combine(
        _rideFilter,
        _captainOtpInput,
        _captainOtpError,
        _selectedReceiptRide,
        repository.cloudSyncState
    ) { filter, otp, otpErr, receipt, cloud ->
        ExtrasUiSlice(filter, otp, otpErr, receipt, cloud)
    }

    private val kycFlow = combine(
        repository.allKycs,
        _adminKycFilter,
        repository.platformSettings,
        repository.allWithdrawals,
        _adminCaptainsSubTab
    ) { kycs, kycFilter, settings, withdrawals, captainsSubTab ->
        FinanceAndKycSlice(
            kycs = kycs.associateBy { it.phone },
            kycFilter = kycFilter,
            commissionPercent = settings?.commissionPercent ?: DEFAULT_COMMISSION_PERCENT,
            defaultDistributorCommissionPercent = settings?.defaultDistributorCommissionPercent
                ?: DEFAULT_DISTRIBUTOR_COMMISSION_PERCENT,
            adminUpiId = settings?.adminUpiId ?: DEFAULT_ADMIN_UPI_ID,
            merchantName = settings?.merchantName?.ifBlank { DEFAULT_MERCHANT_NAME } ?: DEFAULT_MERCHANT_NAME,
            withdrawals = withdrawals,
            adminCaptainsSubTab = captainsSubTab
        )
    }

    private val locationSearchFlow = combine(
        _placeSuggestions,
        _isSearchingPlaces,
        _isFetchingGps
    ) { suggestions, searching, fetchingGps ->
        LocationSearchSlice(suggestions, searching, fetchingGps)
    }

    private val distributorCoreFlow = combine(
        repository.allDistributors,
        _activeDistributorId,
        _isDistributorLoginOpen,
        _distributorLoginDraft,
        _distributorTab
    ) { list, activeId, loginOpen, draft, tab ->
        DistributorUiSlice(list, activeId, loginOpen, draft, tab)
    }

    private val distributorFlow = combine(
        distributorCoreFlow,
        repository.allDistributorEarnings,
        repository.allDistributorWithdrawals,
        repository.allReports,
        _isLoggedOut
    ) { core, earnings, withdrawals, reports, loggedOut ->
        core.copy(
            earnings = earnings,
            withdrawals = withdrawals,
            reports = reports,
            isLoggedOut = loggedOut
        )
    }

    private val financeAndLocationFlow = combine(
        kycFlow,
        locationSearchFlow,
        distributorFlow
    ) { finance, location, dist ->
        Triple(finance, location, dist)
    }

    val uiState: StateFlow<MainUiState> = combine(
        primaryDataFlow,
        ridesDataFlow,
        adminDataFlow,
        extrasFlow,
        financeAndLocationFlow
    ) { primary, rides, admin, extras, (finance, location, dist) ->
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(rides.nowMs))
        val user = if (dist.isLoggedOut) null else primary.currentUser
        val userRole = user?.userRole()

        // Strict Role & Profile Isolation: Users only see their own rides
        val scopedRides = when (userRole) {
            UserRole.RIDER -> rides.allRides.filter { it.riderPhone == user.phone }
            UserRole.CAPTAIN -> rides.allRides.filter { it.captainPhone == user.phone }
            UserRole.ADMIN -> rides.allRides
            null -> emptyList()
        }

        val scopedActiveRide = when (userRole) {
            UserRole.RIDER -> scopedRides.firstOrNull {
                val s = it.rideStatus()
                s == RideStatus.SEARCHING || s == RideStatus.ACCEPTED || s == RideStatus.IN_PROGRESS
            }
            UserRole.CAPTAIN -> scopedRides.firstOrNull {
                val s = it.rideStatus()
                s == RideStatus.ACCEPTED || s == RideStatus.IN_PROGRESS
            }
            UserRole.ADMIN -> rides.activeRide
            null -> null
        }

        // Strict Vehicle-Type Matching & Nearest-Captain Proximity Dispatch
        val captainVehicle = if (userRole == UserRole.CAPTAIN && user != null) {
            finance.kycs[user.phone]?.vehicle()
                ?: user.vehicleTypeEnum()
                ?: VehicleType.BIKE
        } else {
            VehicleType.BIKE
        }

        val captainLat = user?.liveLat
        val captainLng = user?.liveLng
        val matchedIncomingRequests = if (userRole == UserRole.CAPTAIN && user != null) {
            rides.searchingRides
                .filter { it.vehicleType.equals(captainVehicle.name, ignoreCase = true) }
                .map { ride ->
                    val rawDist = if (captainLat != null && captainLng != null) {
                        val km = haversineDistanceKm(captainLat, captainLng, ride.pickupLat, ride.pickupLng)
                        roundToTwoDecimals((km * 10.0).toInt() / 10.0)
                    } else {
                        null
                    }
                    IncomingRideRequest(
                        ride = ride,
                        pickupDistanceKm = rawDist,
                        isWithinDispatchRadius = rawDist == null || rawDist <= DISPATCH_RADIUS_KM
                    )
                }
                .sortedWith(
                    compareBy<IncomingRideRequest> { it.pickupDistanceKm ?: Double.MAX_VALUE }
                        .thenByDescending { it.ride.createdAt }
                )
        } else {
            emptyList()
        }

        val completedToday = scopedRides.filter { ride ->
            ride.rideStatus() == RideStatus.COMPLETED &&
                ride.isPaymentPaid() &&
                ride.completedAt != null &&
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ride.completedAt)) == today
        }
        val earningsToday = completedToday.sumOf { it.fareAmount }
        val baseOnline = if (rides.captainSession.dayKey == today) {
            rides.captainSession.accumulatedOnlineMsToday
        } else {
            0L
        }
        val currentOnlineSession = if (
            rides.captainSession.isOnline &&
            rides.captainSession.lastOnlineStartMs != null &&
            rides.captainSession.dayKey == today
        ) {
            (rides.nowMs - rides.captainSession.lastOnlineStartMs).coerceAtLeast(0L)
        } else {
            0L
        }

        val activeOrSearching = rides.allRides.count {
            val s = it.rideStatus()
            s == RideStatus.SEARCHING || s == RideStatus.ACCEPTED || s == RideStatus.IN_PROGRESS
        }
        val allCompleted = rides.allRides.filter {
            it.rideStatus() == RideStatus.COMPLETED && it.isPaymentPaid()
        }
        val totalPlatformRevenue = allCompleted.sumOf { it.fareAmount }
        val totalCashCollected = allCompleted
            .filter { it.payment() == PaymentMethod.CASH }
            .sumOf { it.fareAmount.toDouble() }
        val totalUpiCollected = allCompleted
            .filter { it.payment() == PaymentMethod.UPI }
            .sumOf { it.fareAmount.toDouble() }
        val totalCommissionEarned = allCompleted.sumOf {
            effectiveRideCommission(it, finance.commissionPercent).commissionAmount
        }
        val pendingWithdrawals = finance.withdrawals.count {
            it.status == WithdrawalEntity.STATUS_PENDING
        }
        val pendingDistributorWithdrawals = dist.withdrawals.count {
            it.status.equals(DistributorWithdrawalEntity.STATUS_PENDING, ignoreCase = true)
        }
        val totalCaptains = admin.allUsers.count { it.userRole() == UserRole.CAPTAIN }
        val totalRiders = admin.allUsers.count { it.userRole() == UserRole.RIDER }
        val adminReportsList = dist.reports.filter {
            it.assignedTo.equals(ReportEntity.ROLE_ADMIN, ignoreCase = true) ||
                it.targetRole.equals(ReportEntity.ROLE_ADMIN, ignoreCase = true) ||
                it.isForwarded
        }
        val resolvedReportsCount = dist.reports.count { it.isResolved }
        val pendingReportsCount = adminReportsList.count { !it.isResolved }

        MainUiState(
            isInitialized = primary.isInitialized,
            currentUser = user,
            currentTab = primary.currentTab,
            adminTab = admin.adminTab,
            adminCaptainsSubTab = finance.adminCaptainsSubTab,
            loginDraft = primary.loginDraft,
            bookingDraft = primary.bookingDraft,
            fareRates = admin.fareRates,
            commissionPercent = finance.commissionPercent,
            defaultDistributorCommissionPercent = finance.defaultDistributorCommissionPercent,
            adminUpiId = finance.adminUpiId,
            merchantName = finance.merchantName,
            activeRide = scopedActiveRide,
            searchingRides = matchedIncomingRequests.map { it.ride },
            matchedIncomingRequests = matchedIncomingRequests,
            captainVehicleType = captainVehicle,
            allRides = rides.allRides,
            scopedRides = scopedRides,
            allUsers = admin.allUsers,
            allKycs = finance.kycs,
            allWithdrawals = finance.withdrawals,
            rideFilter = extras.rideFilter,
            adminRideSearchQuery = admin.searchQuery,
            adminRideFilter = admin.rideFilter,
            adminKycFilter = finance.kycFilter,
            captainSession = rides.captainSession,
            captainStats = CaptainDashboardStats(
                totalEarningsToday = earningsToday,
                completedRidesToday = completedToday.size,
                onlineMillisToday = baseOnline + currentOnlineSession
            ),
            adminStats = AdminOverviewStats(
                totalRides = rides.allRides.size,
                activeOrSearchingRides = activeOrSearching,
                totalCaptains = totalCaptains,
                totalRiders = totalRiders,
                totalPlatformRevenue = totalPlatformRevenue,
                totalCashCollected = roundToTwoDecimals(totalCashCollected),
                totalUpiCollected = roundToTwoDecimals(totalUpiCollected),
                totalCommissionEarned = roundToTwoDecimals(totalCommissionEarned),
                pendingWithdrawalsCount = pendingWithdrawals,
                pendingDistributorWithdrawalsCount = pendingDistributorWithdrawals,
                totalDistributors = dist.distributors.size,
                totalReportsCount = dist.reports.size,
                resolvedReportsCount = resolvedReportsCount,
                pendingReportsCount = pendingReportsCount
            ),
            captainOtpInput = extras.captainOtpInput,
            captainOtpError = extras.captainOtpError,
            selectedReceiptRide = extras.selectedReceiptRide,
            cloudSyncState = extras.cloudSyncState,
            placeSuggestions = location.suggestions,
            isSearchingPlaces = location.isSearchingPlaces,
            isFetchingGps = location.isFetchingGps,
            allDistributors = dist.distributors,
            allDistributorEarnings = dist.earnings,
            allDistributorWithdrawals = dist.withdrawals,
            allReports = dist.reports,
            activeDistributor = dist.activeDistributorId?.let { id ->
                dist.distributors.firstOrNull { it.id == id && it.isActive }
            },
            isLoggedOut = dist.isLoggedOut,
            isDistributorLoginOpen = dist.isLoginOpen,
            distributorLoginDraft = dist.loginDraft,
            distributorTab = dist.tab
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    // --- Navigation ---
    fun selectTab(tab: MainTab) {
        _currentTab.value = tab
    }

    fun selectAdminTab(tab: AdminTab) {
        _adminTab.value = tab
    }

    fun selectAdminCaptainsSubTab(subTab: AdminCaptainsSubTab) {
        _adminCaptainsSubTab.value = subTab
        if (subTab == AdminCaptainsSubTab.DISTRIBUTORS) {
            viewModelScope.launch { repository.syncWithCloud() }
        }
    }

    // --- Automatic In-App Update Config (/app_config/latest_update, fallback /appConfig/latestVersion) ---
    fun checkForAppUpdate(notifyIfUpToDate: Boolean = false) {
        viewModelScope.launch {
            when (val result = repository.fetchLatestUpdateConfig()) {
                is FetchResult.Success -> {
                    val config = result.data
                    _latestUpdateConfig.value = config
                    if (config != null && config.forceUpdate) {
                        _isUpdateDialogDismissed.value = false
                    }
                    if (notifyIfUpToDate) {
                        if (config == null) {
                            emitMessage("No update config found at /app_config/latest_update or /appConfig/latestVersion")
                        } else if (isUpdateAvailable(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME, config)) {
                            emitMessage("Update v${config.versionName} (code ${config.versionCode}) is live")
                        } else {
                            emitMessage("Up to date · Config v${config.versionName} (code ${config.versionCode})")
                        }
                    }
                }
                is FetchResult.PermissionDenied -> {
                    if (notifyIfUpToDate) emitMessage("RTDB permission denied reading update config")
                }
                is FetchResult.Failure -> {
                    if (notifyIfUpToDate) emitMessage("Could not load update config: ${result.message}")
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        val current = _latestUpdateConfig.value
        if (current?.forceUpdate == true) return
        _isUpdateDialogDismissed.value = true
    }

    fun reopenUpdateDialog() {
        _isUpdateDialogDismissed.value = false
    }

    fun saveAppUpdateConfig(
        versionCode: Int,
        versionName: String,
        updateUrl: String,
        releaseNotes: String,
        forceUpdate: Boolean,
        onError: (String?) -> Unit
    ) {
        if (_isSavingUpdateConfig.value) return
        _isSavingUpdateConfig.value = true
        val config = AppUpdateConfig(
            versionCode = versionCode,
            versionName = versionName.trim(),
            updateUrl = updateUrl.trim(),
            releaseNotes = releaseNotes.trim(),
            forceUpdate = forceUpdate,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            val result = repository.saveLatestUpdateConfig(config)
            _isSavingUpdateConfig.value = false
            when (result) {
                is FetchResult.Success -> {
                    _latestUpdateConfig.value = config
                    if (isUpdateAvailable(BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME, config)) {
                        _isUpdateDialogDismissed.value = false
                    }
                    onError(null)
                    emitMessage("Saved update config v${config.versionName} (code ${config.versionCode})")
                }
                is FetchResult.PermissionDenied -> {
                    onError("Firebase RTDB denied write to /app_config/latest_update.")
                }
                is FetchResult.Failure -> {
                    onError("Failed to save: ${result.message}")
                }
            }
        }
    }

    // --- Firebase RTDB Distributor Applications (Admin Only) ---
    fun startObservingDistributorApplications(forceRestart: Boolean = false) {
        if (!forceRestart && distributorAppsJob?.isActive == true) return
        distributorAppsJob?.cancel()
        distributorAppsJob = viewModelScope.launch {
            distributorApplicationsRepo.observeApplications().collect { state ->
                _distributorApplicationsState.value = state
            }
        }
    }

    fun stopObservingDistributorApplications() {
        distributorAppsJob?.cancel()
        distributorAppsJob = null
        _distributorApplicationsState.value = DistributorApplicationsState.Loading
    }

    fun updateDistributorApplicationStatus(applicationId: String, newStatus: String) {
        val normalized = DistributorApplication.normalizeStatus(newStatus)
        if (_updatingApplicationIds.value.contains(applicationId)) return
        _updatingApplicationIds.value = _updatingApplicationIds.value + applicationId
        viewModelScope.launch {
            val result = distributorApplicationsRepo.updateApplicationStatus(applicationId, normalized)
            _updatingApplicationIds.value = _updatingApplicationIds.value - applicationId
            result
                .onSuccess {
                    val isRejected = normalized.equals(DistributorApplication.STATUS_REJECTED, ignoreCase = true)
                    val currentState = _distributorApplicationsState.value
                    if (currentState is DistributorApplicationsState.Success) {
                        val now = System.currentTimeMillis()
                        _distributorApplicationsState.value = currentState.copy(
                            applications = currentState.applications.map { app ->
                                if (app.id == applicationId) {
                                    app.copy(
                                        status = normalized,
                                        distributorId = if (isRejected) "" else app.distributorId,
                                        distributorPassword = if (isRejected) "" else app.distributorPassword,
                                        updatedAtMillis = now
                                    )
                                } else app
                            }
                        )
                    }
                    startObservingDistributorApplications(forceRestart = true)
                    if (isRejected ||
                        normalized.equals(DistributorApplication.STATUS_APPROVED, ignoreCase = true)
                    ) {
                        viewModelScope.launch { repository.syncWithCloud() }
                    }
                    emitMessage("Application marked as $normalized")
                }
                .onFailure { err ->
                    emitMessage(err.localizedMessage ?: "Failed to update application status")
                }
        }
    }

    fun verifyAndActivateDistributorApplication(
        applicationId: String,
        distributorId: String,
        distributorPassword: String,
        onError: (String?) -> Unit
    ) {
        val cleanDistId = distributorId.trim()
        val cleanPassword = distributorPassword.trim()
        if (cleanDistId.isBlank()) {
            onError("Enter Distributor ID (e.g., HT-D1024)")
            return
        }
        if (cleanPassword.isBlank()) {
            onError("Enter a Password for the distributor")
            return
        }
        if (_updatingApplicationIds.value.contains(applicationId)) return
        _updatingApplicationIds.value = _updatingApplicationIds.value + applicationId
        viewModelScope.launch {
            val result = distributorApplicationsRepo.verifyAndActivateAccount(
                applicationId = applicationId,
                distributorId = cleanDistId,
                distributorPassword = cleanPassword
            )
            _updatingApplicationIds.value = _updatingApplicationIds.value - applicationId
            result
                .onSuccess {
                    onError(null)
                    val currentState = _distributorApplicationsState.value
                    if (currentState is DistributorApplicationsState.Success) {
                        val now = System.currentTimeMillis()
                        _distributorApplicationsState.value = currentState.copy(
                            applications = currentState.applications.map { app ->
                                if (app.id == applicationId) {
                                    app.copy(
                                        status = DistributorApplication.STATUS_APPROVED,
                                        kycStatus = DistributorApplication.KYC_VERIFIED,
                                        distributorId = cleanDistId,
                                        distributorPassword = cleanPassword,
                                        updatedAtMillis = now
                                    )
                                } else app
                            }
                        )
                    }
                    startObservingDistributorApplications(forceRestart = true)
                    viewModelScope.launch { repository.syncWithCloud() }
                    emitMessage("Account verified & activated ($cleanDistId)")
                }
                .onFailure { err ->
                    val message = err.localizedMessage ?: "Failed to verify & activate account"
                    onError(message)
                    emitMessage(message)
                }
        }
    }

    fun rejectDistributorApplicationDocument(
        applicationId: String,
        docKey: String,
        reason: String
    ) {
        if (_updatingApplicationIds.value.contains(applicationId)) return
        _updatingApplicationIds.value = _updatingApplicationIds.value + applicationId
        viewModelScope.launch {
            val result = distributorApplicationsRepo.rejectDocument(applicationId, docKey, reason)
            _updatingApplicationIds.value = _updatingApplicationIds.value - applicationId
            result
                .onSuccess { updated ->
                    startObservingDistributorApplications(forceRestart = true)
                    viewModelScope.launch { repository.syncWithCloud() }
                    val currentLookup = _distributorKycLookupState.value
                    if (currentLookup is DistributorKycLookupState.Found && currentLookup.application.id == applicationId) {
                        _distributorKycLookupState.value = DistributorKycLookupState.Found(updated)
                    }
                    emitMessage("${DistributorApplicationDocuments.displayName(docKey)} marked Rejected")
                }
                .onFailure { err ->
                    emitMessage(err.localizedMessage ?: "Failed to reject document")
                }
        }
    }

    fun approveDistributorApplicationDocument(
        applicationId: String,
        docKey: String
    ) {
        if (_updatingApplicationIds.value.contains(applicationId)) return
        _updatingApplicationIds.value = _updatingApplicationIds.value + applicationId
        viewModelScope.launch {
            val result = distributorApplicationsRepo.approveDocument(applicationId, docKey)
            _updatingApplicationIds.value = _updatingApplicationIds.value - applicationId
            result
                .onSuccess { updated ->
                    startObservingDistributorApplications(forceRestart = true)
                    val currentLookup = _distributorKycLookupState.value
                    if (currentLookup is DistributorKycLookupState.Found && currentLookup.application.id == applicationId) {
                        _distributorKycLookupState.value = DistributorKycLookupState.Found(updated)
                    }
                    emitMessage("${DistributorApplicationDocuments.displayName(docKey)} marked Approved")
                }
                .onFailure { err ->
                    emitMessage(err.localizedMessage ?: "Failed to approve document")
                }
        }
    }

    fun openDistributorKycStatus() {
        _distributorKycLookupState.value = DistributorKycLookupState.Idle
        _isDistributorKycStatusOpen.value = true
    }

    fun dismissDistributorKycStatus() {
        _isDistributorKycStatusOpen.value = false
    }

    fun lookupDistributorApplication(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) {
            _distributorKycLookupState.value = DistributorKycLookupState.Error(
                "Enter your Reference Number (e.g., HT-DIST-12345) or 10-digit Mobile Number."
            )
            return
        }
        _distributorKycLookupState.value = DistributorKycLookupState.Loading
        viewModelScope.launch {
            val result = distributorApplicationsRepo.findApplicationByReferenceOrPhone(clean)
            result
                .onSuccess { app ->
                    _distributorKycLookupState.value = if (app != null) {
                        DistributorKycLookupState.Found(app)
                    } else {
                        DistributorKycLookupState.NotFound(clean)
                    }
                }
                .onFailure { err ->
                    _distributorKycLookupState.value = DistributorKycLookupState.Error(
                        err.localizedMessage ?: "Could not load application status."
                    )
                }
        }
    }

    fun reuploadDistributorDocument(
        applicationId: String,
        docKey: String,
        dataUrl: String
    ) {
        if (_isReuploadingDistributorDocKey.value != null) return
        _isReuploadingDistributorDocKey.value = docKey
        viewModelScope.launch {
            val result = distributorApplicationsRepo.reuploadRejectedDocument(
                applicationId = applicationId,
                docKey = docKey,
                newDataUrl = dataUrl
            )
            _isReuploadingDistributorDocKey.value = null
            result
                .onSuccess { updated ->
                    _distributorKycLookupState.value = DistributorKycLookupState.Found(updated)
                    emitMessage("${DistributorApplicationDocuments.displayName(docKey)} re-uploaded for Admin review")
                }
                .onFailure { err ->
                    emitMessage(err.localizedMessage ?: "Could not re-upload document")
                }
        }
    }

    override fun onCleared() {
        stopObservingDistributorApplications()
        super.onCleared()
    }

    fun openAdminDistributors() {
        _adminTab.value = AdminTab.CAPTAINS
        _adminCaptainsSubTab.value = AdminCaptainsSubTab.DISTRIBUTORS
        viewModelScope.launch { repository.syncWithCloud() }
    }

    // --- Distributor Hidden Entry & Auth ---
    fun openDistributorLogin() {
        _distributorLoginDraft.value = DistributorLoginDraft()
        _isDistributorLoginOpen.value = true
    }

    fun dismissDistributorLogin() {
        _isDistributorLoginOpen.value = false
        _distributorLoginDraft.value = DistributorLoginDraft()
    }

    fun updateDistributorLoginUsername(value: String) {
        _distributorLoginDraft.update { it.copy(username = value, errorMessage = null) }
    }

    fun updateDistributorLoginPassword(value: String) {
        _distributorLoginDraft.update { it.copy(password = value, errorMessage = null) }
    }

    fun loginAsDistributor() {
        val draft = _distributorLoginDraft.value
        val username = draft.username.trim()
        val password = draft.password
        if (username.isEmpty() || password.isEmpty()) {
            _distributorLoginDraft.update {
                it.copy(errorMessage = "Enter both Distributor ID and Password")
            }
            return
        }
        viewModelScope.launch {
            _distributorLoginDraft.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = repository.authenticateDistributor(username, password)) {
                is DistributorAuthResult.Success -> {
                    _activeDistributorId.value = result.distributor.id
                    _distributorTab.value = DistributorTab.ONLINE
                    _isDistributorLoginOpen.value = false
                    _distributorLoginDraft.value = DistributorLoginDraft()
                    emitMessage("Welcome, ${result.distributor.name} (${result.distributor.area})")
                }
                DistributorAuthResult.InvalidCredentials -> {
                    _distributorLoginDraft.update {
                        it.copy(isLoading = false, errorMessage = "Invalid Distributor ID or Password")
                    }
                }
                DistributorAuthResult.Inactive -> {
                    _distributorLoginDraft.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "This Distributor ID is deactivated. Contact Admin."
                        )
                    }
                }
            }
        }
    }

    fun logoutDistributor() {
        repository.saveActiveDistributorId(null)
        _activeDistributorId.value = null
        _isDistributorLoginOpen.value = false
        _distributorLoginDraft.value = DistributorLoginDraft()
        _distributorTab.value = DistributorTab.ONLINE
        emitMessage("Logged out of Distributor Panel")
    }

    fun selectDistributorTab(tab: DistributorTab) {
        _distributorTab.value = tab
    }

    // --- Admin Distributor Management ---
    fun createDistributor(
        name: String,
        phone: String,
        area: String,
        username: String,
        password: String,
        commissionRate: Double? = null
    ): String? {
        val cleanName = name.trim()
        val cleanPhone = phone.filter { it.isDigit() }
        val cleanArea = area.trim()
        val cleanUsername = username.trim()
        when {
            cleanName.length < 2 -> return "Enter Distributor Name"
            cleanPhone.length < 10 -> return "Enter a valid 10-digit Phone Number"
            cleanArea.length < 2 -> return "Enter Area / Zone"
            cleanUsername.length < 3 -> return "Distributor ID (Username) must be at least 3 characters"
            password.length < 4 -> return "Password must be at least 4 characters"
            commissionRate != null && (commissionRate.isNaN() || commissionRate < 0.0 || commissionRate > 50.0) ->
                return "Commission rate must be between 0% and 50%"
        }
        val sanitizedId = cleanUsername.lowercase(Locale.US).replace(Regex("[^a-z0-9_-]"), "")
        if (sanitizedId.length < 3) {
            return "Distributor ID can use letters, numbers, - or _"
        }
        if (uiState.value.allDistributors.any { it.id == sanitizedId }) {
            return "Distributor ID '$sanitizedId' already exists"
        }
        viewModelScope.launch {
            repository.createDistributor(
                name = cleanName,
                phone = cleanPhone,
                area = cleanArea,
                username = cleanUsername,
                password = password,
                commissionRate = commissionRate
            )
            emitMessage("Distributor '$cleanName' created & synced to Firebase!")
        }
        return null
    }

    fun updateDefaultDistributorCommissionPercent(percent: Double): String? {
        if (percent.isNaN() || percent < 0.0 || percent > 50.0) {
            return "Default commission must be between 0% and 50%"
        }
        viewModelScope.launch {
            repository.updateDefaultDistributorCommissionPercent(percent)
            emitMessage("Default Distributor Commission updated to ${formatPercent(percent)}")
        }
        return null
    }

    fun updateDistributorCommissionRate(distributor: DistributorEntity, rate: Double?): String? {
        if (rate != null && (rate.isNaN() || rate < 0.0 || rate > 50.0)) {
            return "Commission rate must be between 0% and 50%"
        }
        viewModelScope.launch {
            repository.updateDistributorCommissionRate(distributor.id, rate)
            emitMessage(
                if (rate == null) "${distributor.name} reset to global default commission"
                else "${distributor.name} commission set to ${formatPercent(rate)}"
            )
        }
        return null
    }

    fun updateDistributorDetails(
        distributor: DistributorEntity,
        name: String,
        phone: String,
        area: String,
        username: String,
        password: String,
        commissionRate: Double?
    ): String? {
        val cleanName = name.trim()
        val cleanPhone = phone.filter { it.isDigit() }
        val cleanArea = area.trim()
        val cleanUsername = username.trim()
        val cleanPassword = password.trim()
        when {
            cleanName.length < 2 -> return "Enter Distributor Name"
            cleanPhone.isNotEmpty() && cleanPhone.length < 10 -> return "Phone must be 10 digits or left blank"
            cleanUsername.length < 3 -> return "Distributor ID must be at least 3 characters"
            cleanPassword.length < 4 -> return "Password must be at least 4 characters"
            commissionRate != null && (commissionRate.isNaN() || commissionRate < 0.0 || commissionRate > 50.0) ->
                return "Commission rate must be between 0% and 50%"
        }
        val duplicate = uiState.value.allDistributors.any {
            it.id != distributor.id &&
                (it.username.equals(cleanUsername, ignoreCase = true) ||
                    it.id.equals(cleanUsername, ignoreCase = true))
        }
        if (duplicate) {
            return "Distributor ID '$cleanUsername' is already used by another account"
        }
        viewModelScope.launch {
            repository.updateDistributorDetails(
                id = distributor.id,
                name = cleanName,
                phone = cleanPhone,
                area = cleanArea,
                username = cleanUsername,
                password = cleanPassword,
                commissionRate = commissionRate
            )
            emitMessage("Updated '$cleanName' ($cleanUsername) & synced to Firebase!")
        }
        return null
    }

    fun requestDistributorWithdrawal(amount: Double, upiId: String): String? {
        val dist = uiState.value.activeDistributor ?: return "Distributor session expired"
        val cleanUpi = upiId.trim()
        when {
            amount.isNaN() || amount <= 0.0 -> return "Enter a valid amount greater than ₹0"
            amount > dist.walletBalance + 0.001 ->
                return "Amount exceeds available wallet balance (${formatRupee(dist.walletBalance)})"
            !cleanUpi.contains("@") || cleanUpi.length < 5 ->
                return "Enter a valid UPI ID (e.g., name@ybl or name@oksbi)"
        }
        viewModelScope.launch {
            val created = repository.requestDistributorWithdrawal(
                distributorId = dist.id,
                distributorName = dist.name,
                amount = amount,
                upiId = cleanUpi
            )
            if (created != null) {
                emitMessage("Withdrawal request of ${formatRupee(amount)} submitted!")
            } else {
                emitMessage("Insufficient wallet balance for withdrawal.")
            }
        }
        return null
    }

    fun markDistributorWithdrawalPaid(withdrawal: DistributorWithdrawalEntity) {
        viewModelScope.launch {
            repository.markDistributorWithdrawalPaid(withdrawal.id)
            emitMessage("Marked ${withdrawal.distributorName}'s payout (${formatRupee(withdrawal.amount)}) as Paid")
        }
    }

    fun rejectDistributorWithdrawal(withdrawal: DistributorWithdrawalEntity) {
        viewModelScope.launch {
            repository.rejectDistributorWithdrawal(withdrawal.id)
            emitMessage("Rejected payout & refunded ${formatRupee(withdrawal.amount)} to ${withdrawal.distributorName}'s wallet")
        }
    }

    fun toggleDistributorStatus(distributor: DistributorEntity) {
        val nextActive = !distributor.isActive
        viewModelScope.launch {
            repository.setDistributorStatus(distributor.id, nextActive)
            emitMessage(
                if (nextActive) "${distributor.name} activated"
                else "${distributor.name} deactivated"
            )
        }
    }

    fun deleteDistributor(distributor: DistributorEntity) {
        viewModelScope.launch {
            repository.deleteDistributor(distributor.id)
            if (_activeDistributorId.value == distributor.id) {
                _activeDistributorId.value = null
            }
            emitMessage("Distributor '${distributor.name}' deleted")
        }
    }

    // --- Distributor Team Captain Registration ---
    fun registerCaptainByDistributor(
        context: Context,
        name: String,
        phone: String,
        email: String,
        vehicleType: VehicleType,
        vehicleNumber: String,
        documentIdNumber: String,
        loginPin: String,
        aadhaarFrontBase64: String,
        aadhaarBackBase64: String,
        dlPhotoBase64: String,
        rcPhotoBase64: String,
        onResult: (String?) -> Unit
    ) {
        val dist = uiState.value.activeDistributor
        if (dist == null) {
            onResult("Distributor session expired")
            return
        }
        val cleanName = name.trim()
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        val cleanEmail = email.trim().lowercase()
        val cleanPlate = vehicleNumber.trim()
        val cleanDoc = documentIdNumber.trim()
        val cleanPin = loginPin

        val validationError = when {
            cleanName.length < 2 -> "Enter Captain Full Name"
            cleanPhone.length != 10 -> "Enter a valid 10-digit Phone Number"
            !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() ->
                "Enter a valid Email Address for Captain login"
            cleanEmail.equals(ADMIN_EMAIL, ignoreCase = true) ->
                "This email address is reserved and cannot be used"
            cleanPlate.length < 4 -> "Enter Vehicle Number"
            cleanDoc.length < 6 -> "Enter Aadhaar (12 digits) or Driving Licence No"
            cleanPin.length < 6 -> "Login Password must be at least 6 characters"
            aadhaarFrontBase64.isBlank() -> "Upload Aadhaar Card Front Photo"
            aadhaarBackBase64.isBlank() -> "Upload Aadhaar Card Back Photo"
            dlPhotoBase64.isBlank() -> "Upload Driving Licence Photo"
            rcPhotoBase64.isBlank() -> "Upload Vehicle RC / Number Plate Photo"
            else -> null
        }
        if (validationError != null) {
            onResult(validationError)
            return
        }

        viewModelScope.launch {
            val availabilityError = repository.checkCaptainRegistrationAvailability(cleanPhone, cleanEmail)
            if (availabilityError != null) {
                onResult(availabilityError)
                return@launch
            }

            emailAuthManager.provisionAccountInSecondaryApp(
                context = context,
                rawName = cleanName,
                rawEmail = cleanEmail,
                rawPassword = cleanPin
            ) { authResult ->
                when (authResult) {
                    is EmailAuthResult.Error -> onResult(authResult.message)
                    is EmailAuthResult.Success -> {
                        viewModelScope.launch {
                            try {
                                repository.registerCaptainUnderDistributor(
                                    distributorId = dist.id,
                                    name = cleanName,
                                    phone = cleanPhone,
                                    email = authResult.user.email,
                                    uid = authResult.user.uid,
                                    vehicleType = vehicleType,
                                    vehicleNumber = cleanPlate,
                                    documentIdNumber = cleanDoc,
                                    loginPin = cleanPin,
                                    aadhaarFrontBase64 = aadhaarFrontBase64,
                                    aadhaarBackBase64 = aadhaarBackBase64,
                                    dlPhotoBase64 = dlPhotoBase64,
                                    rcPhotoBase64 = rcPhotoBase64
                                )
                                firestoreUsersRepo.saveUserProfile(
                                    context = context,
                                    uid = authResult.user.uid,
                                    rawMobile = cleanPhone,
                                    rawEmail = authResult.user.email,
                                    role = UserRole.CAPTAIN
                                )
                                emitMessage("Captain '$cleanName' registered (Pending Admin Verification)")
                                onResult(null)
                            } catch (e: Exception) {
                                onResult(
                                    e.localizedMessage?.takeIf { it.isNotBlank() }
                                        ?: "Captain login created, but saving KYC failed. Please check internet connection."
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun openAdminWithdrawals() {
        _adminCaptainsSubTab.value = AdminCaptainsSubTab.WITHDRAWALS
        _adminTab.value = AdminTab.CAPTAINS
    }

    fun selectRideFilter(filter: RideFilter) {
        _rideFilter.value = filter
    }

    fun updateAdminRideSearch(query: String) {
        _adminRideSearchQuery.value = query
    }

    fun selectAdminRideFilter(filter: AdminRideFilter) {
        _adminRideFilter.value = filter
    }

    fun selectAdminKycFilter(filter: AdminKycFilter) {
        _adminKycFilter.value = filter
    }

    fun openReceipt(ride: RideEntity?) {
        _selectedReceiptRide.value = ride
    }

    // --- Login, Create Account & Role Selection ---
    private fun matchesAdminTrigger(nameOrEmail: String, idOrPassword: String): Boolean {
        return nameOrEmail.trim().equals(ADMIN_TRIGGER_NAME, ignoreCase = true) &&
            idOrPassword.trim() == ADMIN_TRIGGER_PHONE
    }

    fun selectAuthMode(isCreateAccount: Boolean) {
        _loginDraft.update {
            it.copy(
                isCreateAccount = isCreateAccount,
                role = if (it.role == UserRole.ADMIN) UserRole.RIDER else it.role,
                errorMessage = null,
                isLoading = false
            )
        }
    }

    fun updateLoginName(name: String) {
        _loginDraft.update { current ->
            val wasMatching = matchesAdminTrigger(current.name, current.phone) ||
                matchesAdminTrigger(current.name, current.email)
            val nowMatching = matchesAdminTrigger(name, current.phone) ||
                matchesAdminTrigger(name, current.email)
            val shouldOpenModal = !wasMatching && nowMatching
            current.copy(
                name = name,
                errorMessage = null,
                isAdminModalOpen = if (shouldOpenModal) true else current.isAdminModalOpen,
                adminId = if (shouldOpenModal) "" else current.adminId,
                adminPassword = if (shouldOpenModal) "" else current.adminPassword,
                adminErrorMessage = if (shouldOpenModal) null else current.adminErrorMessage
            )
        }
    }

    fun updateLoginPhone(phone: String) {
        val digitsOnly = phone.filter { it.isDigit() }.take(10)
        _loginDraft.update { current ->
            val wasMatching = matchesAdminTrigger(current.name, current.phone)
            val nowMatching = matchesAdminTrigger(current.name, digitsOnly)
            val shouldOpenModal = !wasMatching && nowMatching
            current.copy(
                phone = digitsOnly,
                errorMessage = null,
                isAdminModalOpen = if (shouldOpenModal) true else current.isAdminModalOpen,
                adminId = if (shouldOpenModal) "" else current.adminId,
                adminPassword = if (shouldOpenModal) "" else current.adminPassword,
                adminErrorMessage = if (shouldOpenModal) null else current.adminErrorMessage
            )
        }
    }

    fun updateLoginEmail(email: String) {
        _loginDraft.update { current ->
            val wasMatching = matchesAdminTrigger(current.name, current.email) ||
                matchesAdminTrigger(current.email, current.password)
            val nowMatching = matchesAdminTrigger(current.name, email) ||
                matchesAdminTrigger(email, current.password)
            val shouldOpenModal = !wasMatching && nowMatching
            current.copy(
                email = email,
                errorMessage = null,
                isAdminModalOpen = if (shouldOpenModal) true else current.isAdminModalOpen,
                adminId = if (shouldOpenModal) "" else current.adminId,
                adminPassword = if (shouldOpenModal) "" else current.adminPassword,
                adminErrorMessage = if (shouldOpenModal) null else current.adminErrorMessage
            )
        }
    }

    fun updateLoginPassword(password: String) {
        _loginDraft.update { current ->
            val wasMatching = matchesAdminTrigger(current.email, current.password)
            val nowMatching = matchesAdminTrigger(current.email, password)
            val shouldOpenModal = !wasMatching && nowMatching
            current.copy(
                password = password,
                errorMessage = null,
                isAdminModalOpen = if (shouldOpenModal) true else current.isAdminModalOpen,
                adminId = if (shouldOpenModal) "" else current.adminId,
                adminPassword = if (shouldOpenModal) "" else current.adminPassword,
                adminErrorMessage = if (shouldOpenModal) null else current.adminErrorMessage
            )
        }
    }

    fun updateLoginRole(role: UserRole) {
        _loginDraft.update { current ->
            val safeRole = if (role == UserRole.ADMIN) UserRole.RIDER else role
            current.copy(
                role = safeRole,
                errorMessage = null
            )
        }
    }

    // --- Hidden 5-Tap Logo Trigger -> Restricted Access Modal (#staffAuthModal) ---
    fun openStaffAuthModal(initialTab: StaffAuthTab = StaffAuthTab.ADMIN) {
        _loginDraft.update { current ->
            current.copy(
                isStaffAuthModalOpen = true,
                staffAuthTab = initialTab,
                staffEmail = "",
                staffPhone = "",
                staffPassword = "",
                isStaffAuthLoading = false,
                staffAuthError = null
            )
        }
    }

    fun dismissStaffAuthModal() {
        _loginDraft.update { current ->
            current.copy(
                isStaffAuthModalOpen = false,
                staffEmail = "",
                staffPhone = "",
                staffPassword = "",
                isStaffAuthLoading = false,
                staffAuthError = null
            )
        }
    }

    fun selectStaffAuthTab(tab: StaffAuthTab) {
        _loginDraft.update { current ->
            current.copy(
                staffAuthTab = tab,
                staffAuthError = null
            )
        }
    }

    fun updateStaffEmail(email: String) {
        _loginDraft.update { current ->
            current.copy(
                staffEmail = email,
                staffAuthError = null
            )
        }
    }

    fun updateStaffPhone(phone: String) {
        val digitsOnly = phone.filter { it.isDigit() }.take(10)
        _loginDraft.update { current ->
            current.copy(
                staffPhone = digitsOnly,
                staffAuthError = null
            )
        }
    }

    fun updateStaffPassword(password: String) {
        _loginDraft.update { current ->
            current.copy(
                staffPassword = password,
                staffAuthError = null
            )
        }
    }

    fun openDistributorKycFromStaffModal() {
        _loginDraft.update {
            it.copy(
                isStaffAuthModalOpen = false,
                staffEmail = "",
                staffPhone = "",
                staffPassword = "",
                isStaffAuthLoading = false,
                staffAuthError = null
            )
        }
        _isDistributorLoginOpen.value = true
        _isDistributorKycStatusOpen.value = true
    }

    fun submitStaffAuth(context: Context) {
        val draft = _loginDraft.value
        if (draft.isStaffAuthLoading) return

        val tab = draft.staffAuthTab
        val cleanPassword = draft.staffPassword.trim()

        // Admin Login: check RTDB /app_config/admin_auth (and built-in defaults) FIRST so valid Admin
        // credentials never trigger a failing Firebase signInWithPassword / reCAPTCHA request.
        if (tab == StaffAuthTab.ADMIN) {
            val cleanEmail = draft.staffEmail.trim().lowercase(Locale.US)
            if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                _loginDraft.update {
                    it.copy(staffAuthError = "Please enter a valid Admin email address.")
                }
                return
            }
            if (cleanPassword.isBlank()) {
                _loginDraft.update {
                    it.copy(staffAuthError = "Please enter your password.")
                }
                return
            }

            _loginDraft.update { it.copy(isStaffAuthLoading = true, staffAuthError = null) }
            viewModelScope.launch {
                val rtdbAdmin = repository.loginAsAdmin(cleanEmail, cleanPassword)
                if (rtdbAdmin != null) {
                    completeAdminSignIn(rtdbAdmin, "Welcome back, Admin!")
                    return@launch
                }

                // Secondary path: Firebase Auth email/password -> verify Firestore users/{uid}.role === "admin"
                emailAuthManager.signIn(
                    context = context,
                    rawEmail = cleanEmail,
                    rawPassword = cleanPassword
                ) { result ->
                    when (result) {
                        is EmailAuthResult.Success -> {
                            viewModelScope.launch {
                                val roleCheck = firestoreUsersRepo.getUserRoleByUid(
                                    context = context,
                                    uid = result.user.uid
                                )
                                val rawRole = roleCheck.getOrElse { err ->
                                    // If Firestore profile is missing for an authorized RTDB admin email, allow it
                                    val rtdbVerified = repository.loginAsAdminByEmail(
                                        uid = result.user.uid,
                                        email = result.user.email.ifBlank { cleanEmail }
                                    )
                                    if (rtdbVerified != null) {
                                        completeAdminSignIn(rtdbVerified, "Welcome back, Admin!")
                                        return@launch
                                    }
                                    emailAuthManager.signOut()
                                    _loginDraft.update {
                                        it.copy(
                                            isStaffAuthLoading = false,
                                            staffAuthError = err.localizedMessage
                                                ?: "Unable to verify account role in Firestore."
                                        )
                                    }
                                    return@launch
                                }.trim().lowercase(Locale.US)

                                if (rawRole != "admin") {
                                    emailAuthManager.signOut()
                                    _loginDraft.update {
                                        it.copy(
                                            isStaffAuthLoading = false,
                                            staffAuthError = "Access denied. This account does not have Admin permission."
                                        )
                                    }
                                    return@launch
                                }
                                val adminResult = repository.loginOrRegisterEmailUser(
                                    uid = result.user.uid,
                                    email = result.user.email.ifBlank { cleanEmail },
                                    name = result.user.displayName,
                                    mobilePhone = "",
                                    role = UserRole.ADMIN,
                                    isCreateAccount = false
                                )
                                adminResult.onSuccess { adminUser ->
                                    completeAdminSignIn(adminUser, "Welcome back, Admin!")
                                }.onFailure { err ->
                                    emailAuthManager.signOut()
                                    _loginDraft.update {
                                        it.copy(
                                            isStaffAuthLoading = false,
                                            staffAuthError = err.localizedMessage
                                                ?: "Could not open Admin Panel right now."
                                        )
                                    }
                                }
                            }
                        }
                        is EmailAuthResult.Error -> {
                            val message = if (isCredentialAuthError(result)) {
                                "Incorrect email or password. Ensure the password matches Firebase Authentication (or your RTDB /app_config/admin_auth credentials)."
                            } else {
                                result.message
                            }
                            _loginDraft.update {
                                it.copy(
                                    isStaffAuthLoading = false,
                                    staffAuthError = message
                                )
                            }
                        }
                    }
                }
            }
            return
        }

        // Distributor Login: 10-digit Mobile -> Firestore users lookup -> signInWithEmailAndPassword -> role === "distributor"
        val cleanedMobile = FirebaseFirestoreUsersRepository.cleanMobileNumber(draft.staffPhone)

        if (cleanedMobile.length != 10) {
            _loginDraft.update {
                it.copy(staffAuthError = "Please enter a valid 10-digit mobile number.")
            }
            return
        }
        if (cleanPassword.isBlank()) {
            _loginDraft.update {
                it.copy(staffAuthError = "Please enter your password.")
            }
            return
        }

        _loginDraft.update { it.copy(isStaffAuthLoading = true, staffAuthError = null) }
        viewModelScope.launch {
            // Check RTDB /distributors credentials FIRST so Admin-provisioned Distributor accounts
            // sign in without firing a failing Firebase signInWithPassword / reCAPTCHA request.
            when (val rtdbDist = repository.authenticateDistributor(cleanedMobile, cleanPassword)) {
                is DistributorAuthResult.Success -> {
                    _activeDistributorId.value = rtdbDist.distributor.id
                    _distributorTab.value = DistributorTab.ONLINE
                    _isDistributorLoginOpen.value = false
                    _isDistributorKycStatusOpen.value = false
                    _loginDraft.value = LoginDraft()
                    emitMessage("Welcome, ${rtdbDist.distributor.name}!")
                    return@launch
                }
                DistributorAuthResult.Inactive -> {
                    _loginDraft.update {
                        it.copy(
                            isStaffAuthLoading = false,
                            staffAuthError = "This Distributor account is deactivated. Contact Admin."
                        )
                    }
                    return@launch
                }
                DistributorAuthResult.InvalidCredentials -> Unit
            }

            when (val lookup = resolveUserByMobileUnified(context, cleanedMobile).first) {
                is FirestoreLookupResult.NotFound -> {
                    _loginDraft.update {
                        it.copy(
                            isStaffAuthLoading = false,
                            staffAuthError = "No staff account found for +91 $cleanedMobile."
                        )
                    }
                }
                is FirestoreLookupResult.MissingEmail -> {
                    _loginDraft.update {
                        it.copy(
                            isStaffAuthLoading = false,
                            staffAuthError = missingEmailMessage(lookup, isForgotPassword = false)
                        )
                    }
                }
                is FirestoreLookupResult.Error -> {
                    _loginDraft.update {
                        it.copy(
                            isStaffAuthLoading = false,
                            staffAuthError = lookup.message
                        )
                    }
                }
                is FirestoreLookupResult.Found -> {
                    val record = lookup.record
                    emailAuthManager.signIn(
                        context = context,
                        rawEmail = record.email,
                        rawPassword = cleanPassword
                    ) { result ->
                        when (result) {
                            is EmailAuthResult.Success -> {
                                viewModelScope.launch {
                                    val roleCheck = firestoreUsersRepo.getUserRoleByUid(
                                        context = context,
                                        uid = result.user.uid
                                    )
                                    val rawRole = roleCheck.getOrElse { err ->
                                        emailAuthManager.signOut()
                                        _loginDraft.update {
                                            it.copy(
                                                isStaffAuthLoading = false,
                                                staffAuthError = err.localizedMessage
                                                    ?: "Unable to verify account role in Firestore."
                                            )
                                        }
                                        return@launch
                                    }.trim().lowercase(Locale.US)

                                    when (tab) {
                                        StaffAuthTab.ADMIN -> {
                                            if (rawRole != "admin") {
                                                emailAuthManager.signOut()
                                                _loginDraft.update {
                                                    it.copy(
                                                        isStaffAuthLoading = false,
                                                        staffAuthError = "Access denied. This account does not have Admin permission."
                                                    )
                                                }
                                                return@launch
                                            }
                                            val adminResult = repository.loginOrRegisterEmailUser(
                                                uid = result.user.uid,
                                                email = record.email,
                                                name = result.user.displayName,
                                                mobilePhone = cleanedMobile,
                                                role = UserRole.ADMIN,
                                                isCreateAccount = false
                                            )
                                            adminResult.onSuccess { adminUser ->
                                                completeAdminSignIn(adminUser, "Welcome back, Admin!")
                                            }.onFailure { err ->
                                                emailAuthManager.signOut()
                                                _loginDraft.update {
                                                    it.copy(
                                                        isStaffAuthLoading = false,
                                                        staffAuthError = err.localizedMessage
                                                            ?: "Could not open Admin Panel right now."
                                                    )
                                                }
                                            }
                                        }
                                        StaffAuthTab.DISTRIBUTOR -> {
                                            if (rawRole != "distributor") {
                                                emailAuthManager.signOut()
                                                _loginDraft.update {
                                                    it.copy(
                                                        isStaffAuthLoading = false,
                                                        staffAuthError = "Access denied. This account does not have Distributor permission."
                                                    )
                                                }
                                                return@launch
                                            }
                                            when (val distResult = repository.resolveDistributorSessionForAuth(
                                                uid = result.user.uid,
                                                mobile = cleanedMobile,
                                                email = record.email,
                                                displayName = result.user.displayName
                                            )) {
                                                is DistributorAuthResult.Success -> {
                                                    _activeDistributorId.value = distResult.distributor.id
                                                    _distributorTab.value = DistributorTab.ONLINE
                                                    _isDistributorLoginOpen.value = false
                                                    _isDistributorKycStatusOpen.value = false
                                                    _loginDraft.value = LoginDraft()
                                                    emitMessage("Welcome, ${distResult.distributor.name}!")
                                                }
                                                DistributorAuthResult.Inactive -> {
                                                    emailAuthManager.signOut()
                                                    _loginDraft.update {
                                                        it.copy(
                                                            isStaffAuthLoading = false,
                                                            staffAuthError = "This Distributor account is deactivated. Contact Admin."
                                                        )
                                                    }
                                                }
                                                DistributorAuthResult.InvalidCredentials -> {
                                                    emailAuthManager.signOut()
                                                    _loginDraft.update {
                                                        it.copy(
                                                            isStaffAuthLoading = false,
                                                            staffAuthError = "Could not load your Distributor account. Contact Admin."
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            is EmailAuthResult.Error -> {
                                val maskedEmail = FirebaseFirestoreUsersRepository.maskEmail(record.email)
                                val message = when {
                                    result.code == "ERROR_USER_NOT_FOUND" ->
                                        "Found your profile ($maskedEmail), but no Firebase Auth account exists yet. Please create/link your account or check Firebase Authentication."
                                    isCredentialAuthError(result) ->
                                        "Incorrect password for $maskedEmail, or no Firebase Auth account exists yet. Please check your password or Firebase Authentication."
                                    else -> result.message
                                }
                                _loginDraft.update {
                                    it.copy(
                                        isStaffAuthLoading = false,
                                        staffAuthError = message
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun openForgotPassword() {
        _loginDraft.update { current ->
            current.copy(
                isForgotPasswordOpen = true,
                forgotPasswordPhone = FirebaseFirestoreUsersRepository.cleanMobileNumber(current.phone),
                isForgotPasswordLoading = false,
                forgotPasswordError = null,
                forgotPasswordSuccessMessage = null
            )
        }
    }

    fun dismissForgotPassword() {
        _loginDraft.update { current ->
            current.copy(
                isForgotPasswordOpen = false,
                isForgotPasswordLoading = false,
                forgotPasswordError = null,
                forgotPasswordSuccessMessage = null
            )
        }
    }

    fun updateForgotPasswordPhone(phone: String) {
        val digitsOnly = phone.filter { it.isDigit() }.take(10)
        _loginDraft.update { current ->
            current.copy(
                forgotPasswordPhone = digitsOnly,
                forgotPasswordError = null,
                forgotPasswordSuccessMessage = null
            )
        }
    }

    private suspend fun resolveUserByMobileUnified(
        context: Context,
        rawMobile: String,
        preferredRole: UserRole? = null
    ): Pair<FirestoreLookupResult, Boolean> {
        val cleanedMobile = FirebaseFirestoreUsersRepository.cleanMobileNumber(rawMobile)
        if (cleanedMobile.length != 10) {
            return FirestoreLookupResult.Error("Please enter a valid 10-digit mobile number.") to false
        }
        val fsResult = firestoreUsersRepo.findUserByMobile(context, cleanedMobile, preferredRole)
        if (fsResult is FirestoreLookupResult.Found) {
            return fsResult to true
        }
        val fsMissing = fsResult as? FirestoreLookupResult.MissingEmail
        val rtdbMatch = repository.findRtdbUserByMobile(cleanedMobile, preferredRole)
        if (rtdbMatch != null) {
            if (rtdbMatch.email.isNotBlank()) {
                return FirestoreLookupResult.Found(rtdbMatch) to false
            }
            val bestMissing = if (fsMissing != null && fsMissing.record.name.isNotBlank() && rtdbMatch.name.isBlank()) {
                fsMissing
            } else {
                FirestoreLookupResult.MissingEmail(rtdbMatch)
            }
            return bestMissing to (bestMissing === fsMissing)
        }
        if (fsMissing != null) {
            return fsMissing to true
        }
        return fsResult to false
    }

    private fun missingEmailMessage(
        lookup: FirestoreLookupResult.MissingEmail,
        isForgotPassword: Boolean
    ): String {
        val record = lookup.record
        val roleLabel = when {
            record.source in setOf("captains", "captain_applications", "captain_kyc", "drivers", "kyc", "kycs") -> "Captain"
            record.role.equals("DISTRIBUTOR", ignoreCase = true) || record.source.startsWith("distributor") -> "Distributor"
            record.role.equals("CAPTAIN", ignoreCase = true) || record.role.equals("DRIVER", ignoreCase = true) -> "Captain"
            record.role.equals("ADMIN", ignoreCase = true) -> "Admin"
            else -> "account"
        }
        val label = buildString {
            if (record.name.isNotBlank()) append(record.name).append(", ")
            append("+91 ").append(record.mobile)
        }
        return if (isForgotPassword) {
            "Found your $roleLabel profile ($label), but no email is linked yet so a reset link cannot be sent. Switch to Create Account with this mobile number and an email to link your login."
        } else {
            "Found your $roleLabel profile ($label), but no email/password login is linked yet. Switch to Create Account with this mobile number and an email to link your login."
        }
    }

    fun submitForgotPassword(context: Context) {
        val draft = _loginDraft.value
        if (draft.isForgotPasswordLoading) return

        val cleanedMobile = FirebaseFirestoreUsersRepository.cleanMobileNumber(draft.forgotPasswordPhone)
        if (cleanedMobile.length != 10) {
            _loginDraft.update {
                it.copy(forgotPasswordError = "Please enter your registered 10-digit mobile number.")
            }
            return
        }

        _loginDraft.update {
            it.copy(
                isForgotPasswordLoading = true,
                forgotPasswordError = null,
                forgotPasswordSuccessMessage = null
            )
        }

        viewModelScope.launch {
            when (val lookup = resolveUserByMobileUnified(context, cleanedMobile, draft.role).first) {
                is FirestoreLookupResult.NotFound -> {
                    _loginDraft.update {
                        it.copy(
                            isForgotPasswordLoading = false,
                            forgotPasswordError = "No account found for +91 $cleanedMobile. Please check the number or create an account."
                        )
                    }
                }
                is FirestoreLookupResult.MissingEmail -> {
                    _loginDraft.update {
                        it.copy(
                            isForgotPasswordLoading = false,
                            forgotPasswordError = missingEmailMessage(lookup, isForgotPassword = true)
                        )
                    }
                }
                is FirestoreLookupResult.Error -> {
                    _loginDraft.update {
                        it.copy(
                            isForgotPasswordLoading = false,
                            forgotPasswordError = lookup.message
                        )
                    }
                }
                is FirestoreLookupResult.Found -> {
                    val recoveryEmail = lookup.record.email
                    val maskedEmail = FirebaseFirestoreUsersRepository.maskEmail(recoveryEmail)
                    emailAuthManager.sendPasswordResetEmail(
                        context = context,
                        rawEmail = recoveryEmail
                    ) { resetResult ->
                        when (resetResult) {
                            is PasswordResetResult.Success -> {
                                _loginDraft.update {
                                    it.copy(
                                        isForgotPasswordLoading = false,
                                        forgotPasswordError = null,
                                        forgotPasswordSuccessMessage =
                                            "Password reset link sent to $maskedEmail. Please check your Inbox or Spam folder."
                                    )
                                }
                            }
                            is PasswordResetResult.Error -> {
                                val message = if (resetResult.code == "ERROR_USER_NOT_FOUND") {
                                    "Found your profile ($maskedEmail), but no Firebase Auth login exists for it yet. Please create/link your account or check Firebase Authentication."
                                } else {
                                    resetResult.message
                                }
                                _loginDraft.update {
                                    it.copy(
                                        isForgotPasswordLoading = false,
                                        forgotPasswordError = message
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun dismissAdminModal() {
        _loginDraft.update {
            it.copy(
                isAdminModalOpen = false,
                adminId = "",
                adminPassword = "",
                isAdminLoading = false,
                adminErrorMessage = null
            )
        }
    }

    fun updateAdminId(id: String) {
        _loginDraft.update { it.copy(adminId = id, adminErrorMessage = null) }
    }

    fun updateAdminPassword(password: String) {
        _loginDraft.update { it.copy(adminPassword = password, adminErrorMessage = null) }
    }

    private fun isCredentialAuthError(result: EmailAuthResult.Error): Boolean {
        if (result.code == "ERROR_WRONG_PASSWORD" ||
            result.code == "ERROR_INVALID_CREDENTIAL" ||
            result.code == "ERROR_USER_NOT_FOUND"
        ) return true
        val msg = result.message.lowercase(Locale.US)
        return msg.contains("incorrect, malformed or has expired") ||
            msg.contains("incorrect email or password") ||
            msg.contains("no account found")
    }

    private fun completeAdminSignIn(admin: UserEntity, message: String) {
        _isLoggedOut.value = false
        _sessionPhone.value = admin.phone
        _currentUser.value = admin
        _loginDraft.value = LoginDraft()
        _adminTab.value = AdminTab.OVERVIEW
        emitMessage(message)
    }

    fun loginAsAdmin(context: android.content.Context) {
        val draft = _loginDraft.value
        if (draft.isAdminLoading) return
        val cleanId = draft.adminId.trim()
        val cleanPassword = draft.adminPassword.trim()
        if (cleanId.isBlank() || cleanPassword.isBlank()) {
            _loginDraft.update { it.copy(adminErrorMessage = "Enter Admin ID/Email and Password") }
            return
        }

        // Check RTDB /app_config/admin_auth (and default admin credentials) FIRST so valid Admin logins
        // never fire an unnecessary failing Firebase signInWithPassword / reCAPTCHA request.
        _loginDraft.update { it.copy(isAdminLoading = true, adminErrorMessage = null) }
        viewModelScope.launch {
            val rtdbAdmin = repository.loginAsAdmin(cleanId, cleanPassword)
            if (rtdbAdmin != null) {
                completeAdminSignIn(rtdbAdmin, "Signed in to Admin Panel")
                return@launch
            }

            if (!cleanId.contains("@")) {
                _loginDraft.update {
                    it.copy(
                        isAdminLoading = false,
                        adminErrorMessage = "Invalid Admin ID or Password. Check your credentials in Firebase Realtime Database."
                    )
                }
                return@launch
            }

            // Secondary path: Firebase Auth Email/Password admin accounts with role=ADMIN in RTDB
            emailAuthManager.signIn(
                context = context,
                rawEmail = cleanId,
                rawPassword = cleanPassword
            ) { result ->
                when (result) {
                    is EmailAuthResult.Success -> {
                        viewModelScope.launch {
                            val admin = repository.loginAsAdminByEmail(
                                uid = result.user.uid,
                                email = result.user.email
                            )
                            if (admin == null) {
                                emailAuthManager.signOut()
                                _loginDraft.update {
                                    it.copy(
                                        isAdminLoading = false,
                                        adminErrorMessage = "Signed in to Firebase Auth, but this account does not have Admin permission."
                                    )
                                }
                            } else {
                                completeAdminSignIn(admin, "Signed in to Admin Panel")
                            }
                        }
                    }
                    is EmailAuthResult.Error -> {
                        _loginDraft.update {
                            it.copy(
                                isAdminLoading = false,
                                adminErrorMessage = "Firebase Auth sign-in failed: ${result.message}"
                            )
                        }
                    }
                }
            }
        }
    }



    fun verifyAdminSecondFactor() {
        val draft = _loginDraft.value
        if (draft.isAdminLoading) return
        val pendingEmail = draft.pendingAdminEmail.trim()
        if (!draft.isAdminVerificationStep || pendingEmail.isBlank()) {
            cancelAdminVerification()
            return
        }
        val cleanId = draft.adminId.trim()
        val cleanPassword = draft.adminPassword.trim()
        if (cleanId.isBlank() || cleanPassword.isBlank()) {
            _loginDraft.update {
                it.copy(adminErrorMessage = "Please enter both Admin ID and Admin Password.")
            }
            return
        }
        _loginDraft.update { it.copy(isAdminLoading = true, adminErrorMessage = null) }
        viewModelScope.launch {
            val verified = repository.loginAsAdmin(cleanId, cleanPassword)
            if (verified == null) {
                _loginDraft.update {
                    it.copy(
                        isAdminLoading = false,
                        adminErrorMessage = "Invalid Admin ID or Password. Please try again."
                    )
                }
            } else {
                val admin = repository.loginAsAdminByEmail(
                    uid = draft.pendingAdminUid,
                    email = pendingEmail
                ) ?: verified
                completeAdminSignIn(admin, "Admin verification complete. Welcome to Admin Panel.")
            }
        }
    }

    fun cancelAdminVerification() {
        emailAuthManager.signOut()
        _loginDraft.value = LoginDraft()
    }

    fun submitEmailAuth(context: Context) {
        val draft = _loginDraft.value
        if (draft.isLoading) return

        // Preserve secret Admin trigger ("Raju Islam" + "6294363152")
        if (matchesAdminTrigger(draft.name, draft.phone) ||
            matchesAdminTrigger(draft.name, draft.email) ||
            matchesAdminTrigger(draft.email, draft.password)
        ) {
            _loginDraft.update {
                it.copy(
                    isAdminModalOpen = true,
                    adminId = "",
                    adminPassword = "",
                    adminErrorMessage = null,
                    errorMessage = null
                )
            }
            return
        }

        val cleanedMobile = FirebaseFirestoreUsersRepository.cleanMobileNumber(draft.phone)
        val cleanEmail = draft.email.trim().lowercase(Locale.US)
        val cleanPassword = draft.password.trim()

        if (draft.isCreateAccount) {
            if (cleanedMobile.length != 10) {
                _loginDraft.update {
                    it.copy(errorMessage = "Please enter a valid 10-digit mobile number.")
                }
                return
            }
            if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
                _loginDraft.update {
                    it.copy(errorMessage = "Please enter a valid recovery email address.")
                }
                return
            }
            if (cleanPassword.length < 6) {
                _loginDraft.update {
                    it.copy(errorMessage = "Password must be at least 6 characters.")
                }
                return
            }

            _loginDraft.update { it.copy(isLoading = true, errorMessage = null) }
            viewModelScope.launch {
                val mobileCheck = firestoreUsersRepo.isMobileRegistered(context, cleanedMobile)
                val alreadyInFirestore = mobileCheck.getOrElse { err ->
                    _loginDraft.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage
                                ?: "Could not check mobile number right now. Please try again."
                        )
                    }
                    return@launch
                }
                if (alreadyInFirestore) {
                    _loginDraft.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "This mobile number is already registered. Switch to Login to sign in."
                        )
                    }
                    return@launch
                }

                val selectedRole = draft.role
                emailAuthManager.createAccount(
                    context = context,
                    rawName = draft.name,
                    rawEmail = cleanEmail,
                    rawPassword = cleanPassword
                ) { result ->
                    when (result) {
                        is EmailAuthResult.Success -> {
                            viewModelScope.launch {
                                val firestoreSave = firestoreUsersRepo.saveUserProfile(
                                    context = context,
                                    uid = result.user.uid,
                                    rawMobile = cleanedMobile,
                                    rawEmail = result.user.email.ifBlank { cleanEmail },
                                    role = selectedRole
                                )
                                if (firestoreSave.isFailure) {
                                    emailAuthManager.signOut()
                                    _loginDraft.update {
                                        it.copy(
                                            isLoading = false,
                                            errorMessage = firestoreSave.exceptionOrNull()?.localizedMessage
                                                ?: "Account created, but saving mobile profile in Firestore failed."
                                        )
                                    }
                                    return@launch
                                }

                                val userResult = repository.loginOrRegisterEmailUser(
                                    uid = result.user.uid,
                                    email = result.user.email.ifBlank { cleanEmail },
                                    name = draft.name,
                                    mobilePhone = cleanedMobile,
                                    role = selectedRole,
                                    isCreateAccount = true
                                )
                                userResult.onSuccess { user ->
                                    if (user.userRole() == UserRole.ADMIN) {
                                        completeAdminSignIn(user, "Admin account created! Welcome to Admin Panel.")
                                    } else {
                                        _isLoggedOut.value = false
                                        _sessionPhone.value = user.phone
                                        _currentUser.value = user
                                        _loginDraft.value = LoginDraft()
                                        _currentTab.value = MainTab.HOME
                                        emitMessage("Account created, ${user.name}! Signed in as ${user.userRole().label}.")
                                    }
                                }.onFailure { err ->
                                    emailAuthManager.signOut()
                                    _loginDraft.update {
                                        it.copy(
                                            isLoading = false,
                                            errorMessage = err.localizedMessage ?: "Could not complete account setup."
                                        )
                                    }
                                }
                            }
                        }
                        is EmailAuthResult.Error -> {
                            _loginDraft.update { it.copy(isLoading = false, errorMessage = result.message) }
                        }
                    }
                }
            }
            return
        }

        // Login Mode: clean 10-digit mobile number -> Firestore lookup -> Firebase signInWithEmailAndPassword
        if (cleanedMobile.length != 10) {
            _loginDraft.update {
                it.copy(errorMessage = "Please enter a valid 10-digit mobile number.")
            }
            return
        }
        if (cleanPassword.isBlank()) {
            _loginDraft.update {
                it.copy(errorMessage = "Please enter your password.")
            }
            return
        }

        _loginDraft.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val (lookup, fromFirestore) = resolveUserByMobileUnified(context, cleanedMobile, draft.role)
            when (lookup) {
                is FirestoreLookupResult.NotFound -> {
                    if (draft.role == UserRole.ADMIN) {
                        val rtdbAdmin = repository.loginAsAdmin(cleanedMobile, cleanPassword)
                        if (rtdbAdmin != null) {
                            completeAdminSignIn(rtdbAdmin, "Signed in to Admin Panel")
                            return@launch
                        }
                    }
                    _loginDraft.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Mobile number not found. Switch to Create Account to sign up."
                        )
                    }
                }
                is FirestoreLookupResult.MissingEmail -> {
                    _loginDraft.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = missingEmailMessage(lookup, isForgotPassword = false)
                        )
                    }
                }
                is FirestoreLookupResult.Error -> {
                    if (draft.role == UserRole.ADMIN) {
                        val rtdbAdmin = repository.loginAsAdmin(cleanedMobile, cleanPassword)
                        if (rtdbAdmin != null) {
                            completeAdminSignIn(rtdbAdmin, "Signed in to Admin Panel")
                            return@launch
                        }
                    }
                    _loginDraft.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = lookup.message
                        )
                    }
                }
                is FirestoreLookupResult.Found -> {
                    val record = lookup.record
                    emailAuthManager.signIn(
                        context = context,
                        rawEmail = record.email,
                        rawPassword = cleanPassword
                    ) { result ->
                        when (result) {
                            is EmailAuthResult.Success -> {
                                viewModelScope.launch {
                                    val resolvedRole = if (record.userRole() == UserRole.ADMIN) {
                                        UserRole.ADMIN
                                    } else {
                                        record.userRole()
                                    }
                                    val userResult = repository.loginOrRegisterEmailUser(
                                        uid = result.user.uid,
                                        email = record.email,
                                        name = result.user.displayName,
                                        mobilePhone = cleanedMobile,
                                        role = resolvedRole,
                                        isCreateAccount = false
                                    )
                                    userResult.onSuccess { user ->
                                        if (!fromFirestore) {
                                            viewModelScope.launch {
                                                firestoreUsersRepo.saveUserProfile(
                                                    context = context,
                                                    uid = result.user.uid,
                                                    rawMobile = cleanedMobile,
                                                    rawEmail = record.email,
                                                    role = resolvedRole
                                                )
                                            }
                                        }
                                        if (user.userRole() == UserRole.ADMIN) {
                                            completeAdminSignIn(user, "Welcome back, Admin!")
                                        } else {
                                            _isLoggedOut.value = false
                                            _sessionPhone.value = user.phone
                                            _currentUser.value = user
                                            _loginDraft.value = LoginDraft()
                                            _currentTab.value = MainTab.HOME
                                            emitMessage("Welcome back, ${user.name}! Signed in as ${user.userRole().label}.")
                                        }
                                    }.onFailure { err ->
                                        emailAuthManager.signOut()
                                        _loginDraft.update {
                                            it.copy(
                                                isLoading = false,
                                                errorMessage = err.localizedMessage ?: "Could not sign in right now."
                                            )
                                        }
                                    }
                                }
                            }
                            is EmailAuthResult.Error -> {
                                val maskedEmail = FirebaseFirestoreUsersRepository.maskEmail(record.email)
                                val message = when {
                                    result.code == "ERROR_USER_NOT_FOUND" ->
                                        "Found your profile ($maskedEmail), but no Firebase Auth account exists yet. Switch to Create Account with this email to link your login, or check Firebase Authentication."
                                    isCredentialAuthError(result) ->
                                        "Incorrect password for $maskedEmail, or no Firebase Auth account exists yet. Tap \"Forgot Password?\" to reset or check Firebase Authentication."
                                    else -> result.message
                                }
                                _loginDraft.update {
                                    it.copy(
                                        isLoading = false,
                                        errorMessage = message
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun updateUserProfile(
        name: String,
        profilePhotoBase64: String,
        vehicleType: VehicleType? = null,
        vehicleNumber: String? = null
    ): String? {
        val user = _currentUser.value ?: return "Not signed in"
        val cleanName = name.trim()
        if (cleanName.length < 2) return "Enter a valid full name"
        if (user.userRole() == UserRole.CAPTAIN && vehicleNumber != null && vehicleNumber.trim().length < 4) {
            return "Enter a valid vehicle number"
        }
        viewModelScope.launch {
            val ok = repository.updateUserProfile(
                phone = user.phone,
                name = cleanName,
                profilePhotoBase64 = profilePhotoBase64,
                vehicleType = vehicleType,
                vehicleNumber = vehicleNumber
            )
            if (ok) {
                emitMessage("Profile updated & synced to Firebase!")
            } else {
                emitMessage("Could not update profile right now.")
            }
        }
        return null
    }

    fun updateCaptainLiveLocation(lat: Double, lng: Double) {
        val user = _currentUser.value ?: return
        if (user.userRole() != UserRole.CAPTAIN) return
        val isOnline = uiState.value.captainSession.isOnline
        viewModelScope.launch {
            repository.updateCaptainLiveLocation(user.phone, lat, lng, isOnline)
        }
    }

    // --- In-App Masked Quick Chat (rides/{rideId}/messages) ---
    fun syncChatForActiveRide(rideId: String?, currentRole: UserRole?) {
        if (rideId.isNullOrBlank() || currentRole == null || _isLoggedOut.value) {
            stopRideChatPolling()
            return
        }
        if (trackedChatRideId == rideId && chatPollingJob?.isActive == true) return
        trackedChatRideId = rideId
        _activeRideMessages.value = emptyList()
        _seenPartnerMessageIds.clear()
        _unreadChatCount.value = 0
        chatPollingJob?.cancel()
        val myRole = if (currentRole == UserRole.CAPTAIN) "captain" else "rider"
        chatPollingJob = viewModelScope.launch {
            while (trackedChatRideId == rideId && !_isLoggedOut.value) {
                val fetched = repository.fetchRideMessages(rideId)
                if (fetched != null && trackedChatRideId == rideId) {
                    mergeRideMessages(fetched, myRole)
                }
                delay(1800L)
            }
        }
    }

    private fun mergeRideMessages(remote: List<RideChatMessage>, myRole: String) {
        val current = _activeRideMessages.value
        val byId = LinkedHashMap<String, RideChatMessage>()
        remote.forEach { byId[it.id] = it }
        // Keep optimistic local sends briefly until reflected in RTDB
        val now = System.currentTimeMillis()
        current.forEach { msg ->
            if (!byId.containsKey(msg.id) && (now - msg.timestamp) < 10_000L) {
                byId[msg.id] = msg
            }
        }
        val merged = byId.values.sortedBy { it.timestamp }
        _activeRideMessages.value = merged
        val partnerMsgs = merged.filter { !it.senderRole.equals(myRole, ignoreCase = true) }
        if (_isChatSheetOpen.value) {
            partnerMsgs.forEach { _seenPartnerMessageIds.add(it.id) }
            _unreadChatCount.value = 0
        } else {
            _unreadChatCount.value = partnerMsgs.count { it.id !in _seenPartnerMessageIds }
        }
    }

    fun openRideChat(rideId: String, currentRole: UserRole) {
        syncChatForActiveRide(rideId, currentRole)
        _isChatSheetOpen.value = true
        val myRole = if (currentRole == UserRole.CAPTAIN) "captain" else "rider"
        _activeRideMessages.value
            .filter { !it.senderRole.equals(myRole, ignoreCase = true) }
            .forEach { _seenPartnerMessageIds.add(it.id) }
        _unreadChatCount.value = 0
        viewModelScope.launch {
            val fetched = repository.fetchRideMessages(rideId)
            if (fetched != null && trackedChatRideId == rideId) {
                mergeRideMessages(fetched, myRole)
            }
        }
    }

    fun closeRideChat(currentRole: UserRole?) {
        _isChatSheetOpen.value = false
        if (currentRole != null) {
            val myRole = if (currentRole == UserRole.CAPTAIN) "captain" else "rider"
            _activeRideMessages.value
                .filter { !it.senderRole.equals(myRole, ignoreCase = true) }
                .forEach { _seenPartnerMessageIds.add(it.id) }
        }
        _unreadChatCount.value = 0
    }

    fun sendRideChatMessage(rideId: String, currentRole: UserRole, rawText: String) {
        val clean = rawText.trim().take(200)
        if (clean.isEmpty() || rideId.isBlank()) return
        val senderRole = if (currentRole == UserRole.CAPTAIN) "captain" else "rider"
        viewModelScope.launch {
            val msg = repository.sendRideMessage(rideId, senderRole, clean)
            if (trackedChatRideId == rideId) {
                val updated = (_activeRideMessages.value + msg).distinctBy { it.id }.sortedBy { it.timestamp }
                _activeRideMessages.value = updated
            }
        }
    }

    private fun stopRideChatPolling() {
        chatPollingJob?.cancel()
        chatPollingJob = null
        trackedChatRideId = null
        _isChatSheetOpen.value = false
        _activeRideMessages.value = emptyList()
        _seenPartnerMessageIds.clear()
        _unreadChatCount.value = 0
    }

    fun updateActiveRideLiveLocation(rideId: String, isCaptain: Boolean, lat: Double, lng: Double) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.updateRideLiveLocation(
                rideId = rideId,
                isCaptain = isCaptain,
                captainPhone = if (isCaptain) user.phone else null,
                lat = lat,
                lng = lng
            )
        }
    }

    fun setFetchingGps(fetching: Boolean) {
        _isFetchingGps.value = fetching
    }

    fun logout() {
        val phoneToClear = _currentUser.value?.phone ?: _sessionPhone.value
        // 1. Flip explicit guard immediately so no background observer or sync can re-login
        _isLoggedOut.value = true
        // 2. Detach active observers, chat polling & background search jobs
        stopRideChatPolling()
        emailAuthManager.signOut()
        userObserverJob?.cancel()
        userObserverJob = null
        placeSearchJob?.cancel()
        placeSearchJob = null
        // 3. Synchronously clear persisted active session keys before UI transition
        repository.saveActiveSessionPhone(null)
        repository.saveActiveDistributorId(null)
        // 4. Reset all in-memory user/session/ride UI state cleanly
        _sessionPhone.value = null
        _currentUser.value = null
        _activeDistributorId.value = null
        _isDistributorLoginOpen.value = false
        _distributorLoginDraft.value = DistributorLoginDraft()
        _loginDraft.value = LoginDraft()
        _bookingDraft.value = BookingDraft()
        _rideFilter.value = RideFilter.ALL
        _currentTab.value = MainTab.HOME
        _adminTab.value = AdminTab.OVERVIEW
        _captainOtpInput.value = ""
        _captainOtpError.value = null
        _selectedReceiptRide.value = null
        _placeSuggestions.value = emptyList()
        _isSearchingPlaces.value = false
        _isFetchingGps.value = false
        viewModelScope.launch {
            repository.clearSessionOnLogout(phoneToClear)
        }
        emitMessage("Logged out cleanly")
    }

    // --- Reports / Help Support Tickets ---
    fun submitReport(
        subject: String,
        message: String,
        targetRoleForCaptain: String = ReportEntity.ROLE_DISTRIBUTOR
    ): String? {
        val user = if (_isLoggedOut.value) null else _currentUser.value
        if (user == null) return "Please sign in first"
        val cleanSubject = subject.trim()
        val cleanMessage = message.trim()
        when {
            cleanSubject.length < 3 -> return "Enter a short subject (at least 3 characters)"
            cleanMessage.length < 5 -> return "Describe your issue (at least 5 characters)"
        }
        val isCaptain = user.userRole() == UserRole.CAPTAIN
        val reporterRole = if (isCaptain) ReportEntity.ROLE_CAPTAIN else ReportEntity.ROLE_RIDER
        // Riders always route to Distributor; Captains choose Distributor or Admin
        val targetRole = if (isCaptain && targetRoleForCaptain.equals(ReportEntity.ROLE_ADMIN, ignoreCase = true)) {
            ReportEntity.ROLE_ADMIN
        } else {
            ReportEntity.ROLE_DISTRIBUTOR
        }
        viewModelScope.launch {
            repository.submitReport(
                reporterRole = reporterRole,
                reporterId = user.phone,
                reporterName = user.name,
                reporterPhone = user.phone,
                targetRole = targetRole,
                distributorId = user.distributorId,
                subject = cleanSubject,
                message = cleanMessage
            )
            emitMessage(
                if (targetRole == ReportEntity.ROLE_ADMIN) "Report sent to Admin!"
                else "Report sent to Distributor!"
            )
        }
        return null
    }

    fun markReportResolved(reportId: String, resolutionNote: String = "") {
        viewModelScope.launch {
            repository.markReportResolved(reportId, resolutionNote)
            emitMessage("Report marked as Resolved ✓")
        }
    }

    fun forwardReportToAdmin(reportId: String) {
        val distId = uiState.value.activeDistributor?.id.orEmpty()
        viewModelScope.launch {
            repository.forwardReportToAdmin(reportId, distId)
            emitMessage("Report forwarded to Admin!")
        }
    }

    // --- Admin Actions ---
    fun updateFareRate(vehicleType: VehicleType, baseFare: Int, perKmRate: Int) {
        if (baseFare <= 0 || perKmRate <= 0) {
            emitMessage("Base fare and per-KM rate must be greater than ₹0")
            return
        }
        viewModelScope.launch {
            repository.updateFareRate(vehicleType, baseFare, perKmRate)
            emitMessage("${vehicleType.displayName} fare updated: ₹$baseFare base + ₹$perKmRate/km")
        }
    }

    fun resetFareRates() {
        viewModelScope.launch {
            repository.resetFareRatesToDefault()
            emitMessage("All fare rates reset to defaults")
        }
    }

    fun updateCommissionPercent(percent: Double) {
        if (percent < 0.0 || percent > 90.0 || percent.isNaN()) {
            emitMessage("Commission must be between 0% and 90%")
            return
        }
        viewModelScope.launch {
            repository.updateCommissionPercent(percent)
            emitMessage("Platform commission updated to ${formatPercent(percent)}")
        }
    }

    fun updateUpiSettings(adminUpiId: String, merchantName: String): String? {
        val cleanUpi = adminUpiId.trim()
        val cleanMerchant = merchantName.trim().ifBlank { DEFAULT_MERCHANT_NAME }
        if (cleanUpi.isNotBlank() && (!cleanUpi.contains("@") || cleanUpi.length < 5)) {
            return "Enter a valid UPI ID (e.g., name@upi)"
        }
        viewModelScope.launch {
            repository.updateUpiSettings(cleanUpi, cleanMerchant)
            emitMessage(
                if (cleanUpi.isBlank()) "UPI ID cleared"
                else "UPI settings saved & synced to Firebase!"
            )
        }
        return null
    }

    fun submitRideUpiUtr(rideId: String, utr: String): String? {
        val digits = utr.filter { it.isDigit() }
        if (digits.length != 12) {
            return "Enter a valid 12-digit UTR / Reference number"
        }
        viewModelScope.launch {
            repository.submitRideUpiUtr(rideId, digits)
            emitMessage("UTR submitted! Payment Pending Confirmation.")
        }
        return null
    }

    fun verifyRidePayment(rideId: String) {
        viewModelScope.launch {
            repository.verifyRidePayment(rideId)
            emitMessage("Payment Successful ✓ — marked as Paid!")
        }
    }

    fun requestCaptainWithdrawal(
        amount: Double,
        payoutMethod: String,
        upiId: String,
        bankAccount: String,
        bankIfsc: String,
        bankHolder: String
    ): String? {
        val user = _currentUser.value ?: return "Not signed in"
        val wallet = uiState.value.currentCaptainWallet
        if (amount <= 0.0 || amount.isNaN()) return "Enter a valid amount greater than ₹0"
        if (amount > wallet.netAvailableBalance + 0.009) {
            return "Amount exceeds available balance (${formatRupee(wallet.netAvailableBalance)})"
        }

        val resolvedMethod: String
        val resolvedDetails: String
        val resolvedUpi: String
        if (payoutMethod == WithdrawalEntity.METHOD_BANK) {
            val cleanHolder = bankHolder.trim()
            val cleanAccount = bankAccount.filter { it.isDigit() }
            val cleanIfsc = bankIfsc.trim().uppercase()
            when {
                cleanHolder.length < 2 -> return "Enter the Account Holder Name"
                cleanAccount.length < 9 -> return "Enter a valid Bank Account Number"
                cleanIfsc.length < 8 -> return "Enter a valid IFSC Code (e.g., SBIN0001234)"
            }
            resolvedMethod = WithdrawalEntity.METHOD_BANK
            resolvedDetails = "$cleanHolder · A/C $cleanAccount · IFSC $cleanIfsc"
            resolvedUpi = ""
        } else {
            val cleanUpi = upiId.trim()
            if (!cleanUpi.contains("@") || cleanUpi.length < 5) {
                return "Enter a valid UPI ID (e.g., name@upi)"
            }
            resolvedMethod = WithdrawalEntity.METHOD_UPI
            resolvedDetails = cleanUpi
            resolvedUpi = cleanUpi
        }

        viewModelScope.launch {
            repository.requestWithdrawal(
                captainPhone = user.phone,
                captainName = user.name,
                amount = amount,
                payoutMethod = resolvedMethod,
                payoutDetails = resolvedDetails,
                upiId = resolvedUpi,
                adminCommissionDeducted = wallet.totalCommission,
                upiNetEarnedSnapshot = wallet.upiNetEarned,
                cashCommissionSnapshot = wallet.cashCommission
            )
            emitMessage("Withdrawal request of ${formatRupee(amount)} submitted via $resolvedMethod!")
        }
        return null
    }

    fun markWithdrawalPaid(withdrawal: WithdrawalEntity) {
        viewModelScope.launch {
            repository.markWithdrawalPaid(withdrawal.id)
            emitMessage("Marked ${withdrawal.id} (${formatRupee(withdrawal.amount)}) as Paid")
        }
    }

    fun rejectWithdrawal(withdrawal: WithdrawalEntity) {
        viewModelScope.launch {
            repository.rejectWithdrawal(withdrawal.id)
            emitMessage("Withdrawal ${withdrawal.id} rejected & refunded to Available Balance")
        }
    }

    fun toggleCaptainBlocked(phone: String, name: String, blocked: Boolean) {
        viewModelScope.launch {
            repository.setCaptainBlocked(phone, blocked)
            emitMessage(
                if (blocked) "$name has been Blocked"
                else "$name has been Approved"
            )
        }
    }

    fun saveCaptainKycDraft(kyc: CaptainKycEntity) {
        viewModelScope.launch {
            repository.saveCaptainKyc(kyc)
        }
    }

    fun submitCaptainKyc(kyc: CaptainKycEntity) {
        viewModelScope.launch {
            repository.saveCaptainKyc(
                kyc.copy(
                    kycStatus = CaptainKycEntity.STATUS_PENDING,
                    rejectionReason = ""
                )
            )
            emitMessage("KYC submitted! Waiting for Admin approval.")
        }
    }

    fun approveCaptainKyc(phone: String, name: String) {
        viewModelScope.launch {
            repository.approveCaptainKyc(phone)
            emitMessage("$name KYC approved! Captain can now go Online.")
        }
    }

    fun rejectCaptainKyc(phone: String, name: String, reason: String) {
        viewModelScope.launch {
            repository.rejectCaptainKyc(phone, reason)
            emitMessage("$name KYC rejected.")
        }
    }

    fun adminCancelRide(rideId: String) {
        viewModelScope.launch {
            repository.cancelRide(rideId)
            emitMessage("Ride $rideId cancelled by Admin")
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            val ok = repository.syncWithCloud()
            if (ok) {
                emitMessage("Synced with Firebase Realtime Database")
            } else {
                val detail = repository.cloudSyncState.value.errorDetail ?: "Check network or RTDB rules"
                emitMessage("Sync paused: $detail")
            }
        }
    }

    // --- Rider Booking ---
    fun setActiveLocationField(field: LocationField) {
        _bookingDraft.update { it.copy(activeField = field) }
    }

    fun updatePickup(value: String) {
        _bookingDraft.update {
            it.copy(
                pickupText = value,
                customPickupLandmark = null,
                activeField = LocationField.PICKUP
            )
        }
        triggerPlaceSearch(value)
    }

    fun updateDropoff(value: String) {
        _bookingDraft.update {
            it.copy(
                dropoffText = value,
                customDropoffLandmark = null,
                activeField = LocationField.DROPOFF
            )
        }
        triggerPlaceSearch(value)
    }

    private fun triggerPlaceSearch(query: String) {
        placeSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 3) {
            _placeSuggestions.value = emptyList()
            _isSearchingPlaces.value = false
            return
        }
        placeSearchJob = viewModelScope.launch {
            _isSearchingPlaces.value = true
            delay(400L)
            val results = geocodingClient.searchPlaces(trimmed)
            _placeSuggestions.value = results
            _isSearchingPlaces.value = false
        }
    }

    fun clearPlaceSuggestions() {
        placeSearchJob?.cancel()
        _placeSuggestions.value = emptyList()
        _isSearchingPlaces.value = false
    }

    fun pickLandmark(landmark: Landmark) {
        _bookingDraft.update { draft ->
            if (draft.activeField == LocationField.PICKUP) {
                draft.copy(
                    pickupText = landmark.name,
                    customPickupLandmark = landmark,
                    activeField = LocationField.DROPOFF
                )
            } else {
                draft.copy(
                    dropoffText = landmark.name,
                    customDropoffLandmark = landmark
                )
            }
        }
        clearPlaceSuggestions()
    }

    fun useCurrentGpsLocation(lat: Double, lng: Double) {
        clearPlaceSuggestions()
        viewModelScope.launch {
            _isFetchingGps.value = true
            val resolved = geocodingClient.reverseGeocode(lat, lng)
            _bookingDraft.update { draft ->
                draft.copy(
                    pickupText = resolved.name,
                    customPickupLandmark = resolved,
                    activeField = LocationField.DROPOFF
                )
            }
            _isFetchingGps.value = false
            emitMessage("Pickup set to your current GPS location")
        }
    }

    fun notifyMessage(text: String) {
        emitMessage(text)
    }

    fun swapLocations() {
        _bookingDraft.update { draft ->
            draft.copy(
                pickupText = draft.dropoffText,
                dropoffText = draft.pickupText,
                customPickupLandmark = draft.customDropoffLandmark,
                customDropoffLandmark = draft.customPickupLandmark
            )
        }
        clearPlaceSuggestions()
    }

    fun selectVehicle(vehicleType: VehicleType) {
        _bookingDraft.update { it.copy(selectedVehicle = vehicleType) }
    }

    fun selectPaymentMethod(method: PaymentMethod) {
        _bookingDraft.update { it.copy(paymentMethod = method) }
        val user = _currentUser.value
        if (user != null) {
            viewModelScope.launch {
                repository.updatePaymentPreference(user.phone, method)
            }
        }
    }

    fun updateRidePaymentMethod(rideId: String, method: PaymentMethod) {
        _bookingDraft.update { it.copy(paymentMethod = method) }
        val user = _currentUser.value
        viewModelScope.launch {
            if (user != null) {
                repository.updatePaymentPreference(user.phone, method)
            }
            repository.updateRidePaymentMethod(rideId, method)
        }
    }

    fun bookRide() {
        val user = _currentUser.value ?: return
        val draft = _bookingDraft.value
        if (draft.pickupText.isBlank() || draft.dropoffText.isBlank()) {
            emitMessage("Please enter both pickup and drop-off locations")
            return
        }
        if (draft.pickupText.trim().equals(draft.dropoffText.trim(), ignoreCase = true)) {
            emitMessage("Pickup and drop-off must be different")
            return
        }
        viewModelScope.launch {
            val ride = repository.bookRide(
                rider = user,
                pickup = draft.pickupLandmark,
                dropoff = draft.dropoffLandmark,
                vehicleType = draft.selectedVehicle,
                paymentMethod = draft.paymentMethod
            )
            emitMessage("${ride.vehicle().displayName} requested for ₹${ride.fareAmount}!")
        }
    }

    fun matchDemoCaptainNow(rideId: String) {
        viewModelScope.launch {
            repository.assignDemoCaptain(rideId)
            emitMessage("Captain confirmed! Share the 4-digit OTP to start.")
        }
    }

    fun cancelRide(rideId: String) {
        viewModelScope.launch {
            repository.cancelRide(rideId)
            _captainOtpInput.value = ""
            _captainOtpError.value = null
            emitMessage("Ride cancelled")
        }
    }

    fun completeRide(rideId: String, fare: Int, isCaptain: Boolean) {
        viewModelScope.launch {
            val completed = repository.completeRide(rideId)
            if (!completed) {
                emitMessage("Confirm payment received first before completing the ride.")
                return@launch
            }
            _captainOtpInput.value = ""
            _captainOtpError.value = null
            if (isCaptain) {
                emitMessage("Ride completed! +₹$fare added to earnings & commission updated.")
            } else {
                emitMessage("Ride completed! Thanks for riding with Hepi Terabel.")
            }
        }
    }

    // --- Captain Controls ---
    fun toggleCaptainOnline(online: Boolean) {
        val phone = _currentUser.value?.phone
        viewModelScope.launch {
            val success = repository.setCaptainOnline(online, requesterPhone = phone)
            if (!success) {
                emitMessage("Your Captain account is blocked by Admin and cannot go Online.")
            } else {
                emitMessage(
                    if (online) "You're Online! Ready for ride requests."
                    else "You're now Offline."
                )
            }
        }
    }

    fun simulateIncomingRequest() {
        val capVeh = uiState.value.captainVehicleType
        viewModelScope.launch {
            repository.createSampleIncomingRequest(preferredVehicleType = capVeh)
            emitMessage("New ${capVeh.displayName} request received nearby!")
        }
    }

    fun acceptRide(rideId: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val accepted = repository.acceptRide(rideId, user.name, user.phone)
            if (!accepted) {
                emitMessage("Cannot accept ride — check account approval or matching vehicle type.")
                return@launch
            }
            _captainOtpInput.value = ""
            _captainOtpError.value = null
            emitMessage("Ride accepted! Ask Rider for the 4-digit Start OTP.")
        }
    }

    fun rejectRide(rideId: String) {
        viewModelScope.launch {
            repository.rejectRide(rideId)
            emitMessage("Ride request rejected")
        }
    }

    fun updateCaptainOtpInput(value: String) {
        _captainOtpInput.value = value.filter { it.isDigit() }.take(4)
        _captainOtpError.value = null
    }

    fun verifyOtpAndStartRide(rideId: String) {
        val entered = _captainOtpInput.value
        if (entered.length != 4) {
            _captainOtpError.value = "Enter all 4 digits of the Rider's OTP"
            return
        }
        viewModelScope.launch {
            val matched = repository.startRideWithOtp(rideId, entered)
            if (matched) {
                _captainOtpError.value = null
                _captainOtpInput.value = ""
                emitMessage("OTP verified! Ride started — drive safely.")
            } else {
                _captainOtpError.value = "Incorrect OTP. Check the Rider's 4-digit Start OTP."
            }
        }
    }

    fun notifyPhoneAction(contactName: String, phone: String) {
        if (phone.filter { it.isDigit() }.length < 7) {
            emitMessage("Phone number not available")
        }
    }

    private fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    private data class PrimaryUiSlice(
        val isInitialized: Boolean,
        val currentUser: UserEntity?,
        val currentTab: MainTab,
        val loginDraft: LoginDraft,
        val bookingDraft: BookingDraft
    )

    private data class RidesUiSlice(
        val allRides: List<RideEntity>,
        val activeRide: RideEntity?,
        val searchingRides: List<RideEntity>,
        val captainSession: CaptainSessionEntity,
        val nowMs: Long
    )

    private data class AdminUiSlice(
        val allUsers: List<UserEntity>,
        val fareRates: Map<VehicleType, FareRate>,
        val adminTab: AdminTab,
        val searchQuery: String,
        val rideFilter: AdminRideFilter
    )

    private data class ExtrasUiSlice(
        val rideFilter: RideFilter,
        val captainOtpInput: String,
        val captainOtpError: String?,
        val selectedReceiptRide: RideEntity?,
        val cloudSyncState: CloudSyncState
    )

    private data class FinanceAndKycSlice(
        val kycs: Map<String, CaptainKycEntity>,
        val kycFilter: AdminKycFilter,
        val commissionPercent: Double,
        val defaultDistributorCommissionPercent: Double,
        val adminUpiId: String,
        val merchantName: String,
        val withdrawals: List<WithdrawalEntity>,
        val adminCaptainsSubTab: AdminCaptainsSubTab
    )

    private data class LocationSearchSlice(
        val suggestions: List<Landmark>,
        val isSearchingPlaces: Boolean,
        val isFetchingGps: Boolean
    )

    private data class DistributorUiSlice(
        val distributors: List<DistributorEntity>,
        val activeDistributorId: String?,
        val isLoginOpen: Boolean,
        val loginDraft: DistributorLoginDraft,
        val tab: DistributorTab,
        val earnings: List<DistributorEarningEntity> = emptyList(),
        val withdrawals: List<DistributorWithdrawalEntity> = emptyList(),
        val reports: List<ReportEntity> = emptyList(),
        val isLoggedOut: Boolean = false
    )

    companion object {
        private const val ADMIN_TRIGGER_NAME = "Raju Islam"
        private const val ADMIN_TRIGGER_PHONE = "6294363152"
        private const val ADMIN_EMAIL = "mdrajuislam900@gmail.com"
        const val DISPATCH_RADIUS_KM = 10.0
    }

    class Factory(private val repository: RideRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HepiTerabelViewModel(repository) as T
        }
    }
}
