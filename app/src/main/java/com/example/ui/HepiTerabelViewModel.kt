package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CaptainKycEntity
import com.example.data.local.CaptainSessionEntity
import com.example.data.local.RideEntity
import com.example.data.local.UserEntity
import com.example.data.model.DEFAULT_FARE_RATES
import com.example.data.model.DEFAULT_LANDMARKS
import com.example.data.model.FareRate
import com.example.data.model.Landmark
import com.example.data.model.PaymentMethod
import com.example.data.model.RideStatus
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import com.example.data.model.computeDistanceKm
import com.example.data.model.resolveLandmark
import com.example.data.remote.CloudSyncState
import com.example.data.repository.RideRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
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
    RIDES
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

enum class LocationField {
    PICKUP,
    DROPOFF
}

enum class RideFilter(val label: String) {
    ALL("All"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled")
}

data class BookingDraft(
    val pickupText: String = DEFAULT_LANDMARKS[0].name,
    val dropoffText: String = DEFAULT_LANDMARKS[2].name,
    val activeField: LocationField = LocationField.DROPOFF,
    val selectedVehicle: VehicleType = VehicleType.BIKE,
    val paymentMethod: PaymentMethod = PaymentMethod.UPI
) {
    val pickupLandmark: Landmark
        get() = resolveLandmark(pickupText, fallbackIndex = 0)

    val dropoffLandmark: Landmark
        get() = resolveLandmark(dropoffText, fallbackIndex = 2)

    val distanceKm: Double
        get() = computeDistanceKm(pickupLandmark, dropoffLandmark)
}

data class LoginDraft(
    val name: String = "",
    val phone: String = "",
    val role: UserRole = UserRole.RIDER,
    val otpDigits: String = "",
    val isOtpStep: Boolean = false,
    val isAdminModalOpen: Boolean = false,
    val adminId: String = "",
    val adminPassword: String = "",
    val adminErrorMessage: String? = null,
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
    val totalPlatformRevenue: Int = 0
)

data class MainUiState(
    val isInitialized: Boolean = false,
    val currentUser: UserEntity? = null,
    val currentTab: MainTab = MainTab.HOME,
    val adminTab: AdminTab = AdminTab.OVERVIEW,
    val loginDraft: LoginDraft = LoginDraft(),
    val bookingDraft: BookingDraft = BookingDraft(),
    val fareRates: Map<VehicleType, FareRate> = DEFAULT_FARE_RATES,
    val activeRide: RideEntity? = null,
    val searchingRides: List<RideEntity> = emptyList(),
    val allRides: List<RideEntity> = emptyList(),
    val allUsers: List<UserEntity> = emptyList(),
    val allKycs: Map<String, CaptainKycEntity> = emptyMap(),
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
    val cloudSyncState: CloudSyncState = CloudSyncState()
) {
    val currentCaptainKyc: CaptainKycEntity?
        get() = currentUser?.phone?.let { allKycs[it] }
}

class HepiTerabelViewModel(
    private val repository: RideRepository
) : ViewModel() {

    private val _sessionPhone = MutableStateFlow(repository.getActiveSessionPhone())
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    private val _isInitialized = MutableStateFlow(false)

    private val _currentTab = MutableStateFlow(MainTab.HOME)
    private val _adminTab = MutableStateFlow(AdminTab.OVERVIEW)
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

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    init {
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
            _sessionPhone.collect { phone ->
                if (phone.isNullOrBlank()) {
                    _currentUser.value = null
                    _isInitialized.value = true
                } else {
                    repository.observeUser(phone).collect { user ->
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
        _adminKycFilter
    ) { kycs, kycFilter ->
        kycs.associateBy { it.phone } to kycFilter
    }

    val uiState: StateFlow<MainUiState> = combine(
        primaryDataFlow,
        ridesDataFlow,
        adminDataFlow,
        extrasFlow,
        kycFlow
    ) { primary, rides, admin, extras, (kycMap, kycFilter) ->
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(rides.nowMs))
        val completedToday = rides.allRides.filter { ride ->
            ride.rideStatus() == RideStatus.COMPLETED &&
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
        val totalPlatformRevenue = rides.allRides
            .filter { it.rideStatus() == RideStatus.COMPLETED }
            .sumOf { it.fareAmount }
        val totalCaptains = admin.allUsers.count { it.userRole() == UserRole.CAPTAIN }
        val totalRiders = admin.allUsers.count { it.userRole() == UserRole.RIDER }

        MainUiState(
            isInitialized = primary.isInitialized,
            currentUser = primary.currentUser,
            currentTab = primary.currentTab,
            adminTab = admin.adminTab,
            loginDraft = primary.loginDraft,
            bookingDraft = primary.bookingDraft,
            fareRates = admin.fareRates,
            activeRide = rides.activeRide,
            searchingRides = rides.searchingRides,
            allRides = rides.allRides,
            allUsers = admin.allUsers,
            allKycs = kycMap,
            rideFilter = extras.rideFilter,
            adminRideSearchQuery = admin.searchQuery,
            adminRideFilter = admin.rideFilter,
            adminKycFilter = kycFilter,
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
                totalPlatformRevenue = totalPlatformRevenue
            ),
            captainOtpInput = extras.captainOtpInput,
            captainOtpError = extras.captainOtpError,
            selectedReceiptRide = extras.selectedReceiptRide,
            cloudSyncState = extras.cloudSyncState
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

    // --- Login & Role Selection ---
    private fun matchesAdminTrigger(name: String, phone: String): Boolean {
        return name.trim().equals(ADMIN_TRIGGER_NAME, ignoreCase = true) &&
            phone.trim() == ADMIN_TRIGGER_PHONE
    }

    fun updateLoginName(name: String) {
        _loginDraft.update { current ->
            val wasMatching = matchesAdminTrigger(current.name, current.phone)
            val nowMatching = matchesAdminTrigger(name, current.phone)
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

    fun updateLoginRole(role: UserRole) {
        val safeRole = if (role == UserRole.ADMIN) UserRole.RIDER else role
        _loginDraft.update {
            it.copy(
                role = safeRole,
                isOtpStep = false,
                otpDigits = "",
                errorMessage = null
            )
        }
    }

    fun dismissAdminModal() {
        _loginDraft.update {
            it.copy(
                isAdminModalOpen = false,
                adminId = "",
                adminPassword = "",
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

    fun loginAsAdmin() {
        val draft = _loginDraft.value
        if (draft.adminId.isBlank() || draft.adminPassword.isBlank()) {
            _loginDraft.update { it.copy(adminErrorMessage = "Enter both Admin ID and Password") }
            return
        }
        viewModelScope.launch {
            val admin = repository.loginAsAdmin(draft.adminId, draft.adminPassword)
            if (admin == null) {
                _loginDraft.update {
                    it.copy(adminErrorMessage = "Invalid Admin ID or Password")
                }
            } else {
                _sessionPhone.value = admin.phone
                _currentUser.value = admin
                _loginDraft.value = LoginDraft()
                _adminTab.value = AdminTab.OVERVIEW
                emitMessage("Signed in to Admin Panel")
            }
        }
    }

    fun proceedToOtp() {
        val draft = _loginDraft.value
        when {
            matchesAdminTrigger(draft.name, draft.phone) -> {
                _loginDraft.update {
                    it.copy(
                        isAdminModalOpen = true,
                        adminId = "",
                        adminPassword = "",
                        adminErrorMessage = null,
                        errorMessage = null
                    )
                }
            }
            draft.name.trim().length < 2 ->
                _loginDraft.update { it.copy(errorMessage = "Please enter your name") }
            draft.phone.length < 10 ->
                _loginDraft.update { it.copy(errorMessage = "Enter a valid 10-digit mobile number") }
            else -> {
                _loginDraft.update { it.copy(isOtpStep = true, otpDigits = "", errorMessage = null) }
                emitMessage("Demo OTP sent to +91 ${draft.phone} (any 4 digits work)")
            }
        }
    }

    fun backToCredentials() {
        _loginDraft.update { it.copy(isOtpStep = false, otpDigits = "", errorMessage = null) }
    }

    fun updateLoginOtp(otp: String) {
        val digits = otp.filter { it.isDigit() }.take(4)
        _loginDraft.update { it.copy(otpDigits = digits, errorMessage = null) }
    }

    fun verifyOtpAndLogin() {
        val draft = _loginDraft.value
        if (draft.otpDigits.length != 4) {
            _loginDraft.update { it.copy(errorMessage = "Enter any 4-digit OTP to continue") }
            return
        }
        viewModelScope.launch {
            val user = repository.loginOrRegisterUser(draft.name, draft.phone, draft.role)
            _sessionPhone.value = user.phone
            _currentUser.value = user
            _loginDraft.value = LoginDraft()
            _currentTab.value = MainTab.HOME
            emitMessage("Welcome, ${user.name}! Signed in as ${user.userRole().label}.")
        }
    }

    fun switchRole(targetRole: UserRole) {
        val user = _currentUser.value ?: return
        if (user.userRole() == targetRole) return
        viewModelScope.launch {
            repository.switchUserRole(user.phone, targetRole)
            _captainOtpInput.value = ""
            _captainOtpError.value = null
            if (targetRole == UserRole.CAPTAIN && !uiState.value.captainSession.isOnline) {
                emitMessage("Switched to Captain mode. Go Online to accept rides!")
            } else {
                emitMessage("Switched to ${targetRole.label} mode")
            }
        }
    }

    fun switchToCaptainAndGoOnline() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.switchUserRole(user.phone, UserRole.CAPTAIN)
            val wentOnline = repository.setCaptainOnline(true, requesterPhone = user.phone)
            _currentTab.value = MainTab.HOME
            _captainOtpInput.value = ""
            _captainOtpError.value = null
            if (wentOnline) {
                emitMessage("Captain mode active & Online!")
            } else {
                emitMessage("Your Captain account is blocked by Admin.")
            }
        }
    }

    fun logout() {
        repository.saveActiveSessionPhone(null)
        _sessionPhone.value = null
        _currentUser.value = null
        _loginDraft.value = LoginDraft()
        _currentTab.value = MainTab.HOME
        _adminTab.value = AdminTab.OVERVIEW
        _captainOtpInput.value = ""
        _captainOtpError.value = null
        emitMessage("Logged out cleanly")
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
        _bookingDraft.update { it.copy(pickupText = value, activeField = LocationField.PICKUP) }
    }

    fun updateDropoff(value: String) {
        _bookingDraft.update { it.copy(dropoffText = value, activeField = LocationField.DROPOFF) }
    }

    fun pickLandmark(landmark: Landmark) {
        _bookingDraft.update { draft ->
            if (draft.activeField == LocationField.PICKUP) {
                draft.copy(pickupText = landmark.name, activeField = LocationField.DROPOFF)
            } else {
                draft.copy(dropoffText = landmark.name)
            }
        }
    }

    fun swapLocations() {
        _bookingDraft.update { draft ->
            draft.copy(
                pickupText = draft.dropoffText,
                dropoffText = draft.pickupText
            )
        }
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
            repository.completeRide(rideId)
            _captainOtpInput.value = ""
            _captainOtpError.value = null
            if (isCaptain) {
                emitMessage("Ride completed! +₹$fare added to Today's Earnings.")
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
        viewModelScope.launch {
            repository.createSampleIncomingRequest()
            emitMessage("New ride request received nearby!")
        }
    }

    fun acceptRide(rideId: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val accepted = repository.acceptRide(rideId, user.name, user.phone)
            if (!accepted) {
                emitMessage("Account blocked by Admin — cannot accept rides.")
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
        emitMessage("Calling $contactName (+91 $phone)…")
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

    companion object {
        private const val ADMIN_TRIGGER_NAME = "Raju Islam"
        private const val ADMIN_TRIGGER_PHONE = "6294363152"
    }

    class Factory(private val repository: RideRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HepiTerabelViewModel(repository) as T
        }
    }
}
