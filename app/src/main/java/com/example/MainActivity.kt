package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SportsMotorsports
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SportsMotorsports
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppDatabase
import com.example.data.local.CaptainKycEntity
import com.example.data.model.UserRole
import com.example.data.repository.LocalRoomRideRepository
import com.example.ui.AdminTab
import com.example.ui.HepiTerabelViewModel
import com.example.ui.MainTab
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminSecurityVerificationScreen
import com.example.ui.screens.CaptainDashboardScreen
import com.example.ui.screens.CaptainKycScreen
import com.example.ui.screens.DistributorDashboardScreen
import com.example.ui.screens.DistributorKycStatusScreen
import com.example.ui.screens.DistributorLoginScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RiderDashboardScreen
import com.example.ui.screens.RidesHistoryScreen
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.HepiTerabelTheme
import com.example.data.local.RideEntity
import com.example.data.model.RideStatus
import com.example.data.model.isUpdateAvailable
import com.example.ui.components.InAppUpdateBanner
import com.example.ui.components.InAppUpdateDialog
import com.example.ui.components.RideQuickChatSheet
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePage

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        runCatching { HepiTerabelApplication.ensureFirebaseInitialized(this) }

        val db = AppDatabase.getInstance(applicationContext)
        val repository = LocalRoomRideRepository(applicationContext, db.hepiTerabelDao())

        setContent {
            HepiTerabelTheme {
                val vm: HepiTerabelViewModel = viewModel(
                    factory = HepiTerabelViewModel.Factory(repository)
                )
                HepiTerabelApp(viewModel = vm)
            }
        }
    }
}

private data class NavDestination<T>(
    val tab: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val ADMIN_NAV_DESTINATIONS = listOf(
    NavDestination(
        tab = AdminTab.OVERVIEW,
        label = "Overview",
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "admin_nav_overview"
    ),
    NavDestination(
        tab = AdminTab.FARES,
        label = "Fares",
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "admin_nav_fares"
    ),
    NavDestination(
        tab = AdminTab.KYC,
        label = "KYC",
        selectedIcon = Icons.Rounded.VerifiedUser,
        unselectedIcon = Icons.Outlined.VerifiedUser,
        testTag = "admin_nav_kyc"
    ),
    NavDestination(
        tab = AdminTab.CAPTAINS,
        label = "Captains",
        selectedIcon = Icons.Rounded.SportsMotorsports,
        unselectedIcon = Icons.Outlined.SportsMotorsports,
        testTag = "admin_nav_captains"
    ),
    NavDestination(
        tab = AdminTab.RIDES,
        label = "Rides",
        selectedIcon = Icons.Rounded.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        testTag = "admin_nav_rides"
    ),
    NavDestination(
        tab = AdminTab.REPORTS,
        label = "Reports",
        selectedIcon = Icons.Rounded.SupportAgent,
        unselectedIcon = Icons.Outlined.SupportAgent,
        testTag = "admin_nav_reports"
    )
)

@Composable
private fun HepiTerabelApp(viewModel: HepiTerabelViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeRideMessages by viewModel.activeRideMessages.collectAsStateWithLifecycle()
    val isChatSheetOpen by viewModel.isChatSheetOpen.collectAsStateWithLifecycle()
    val unreadChatCount by viewModel.unreadChatCount.collectAsStateWithLifecycle()
    val latestUpdateConfig by viewModel.latestUpdateConfig.collectAsStateWithLifecycle()
    val isUpdateDialogDismissed by viewModel.isUpdateDialogDismissed.collectAsStateWithLifecycle()
    val isSavingUpdateConfig by viewModel.isSavingUpdateConfig.collectAsStateWithLifecycle()
    val distributorApplicationsState by viewModel.distributorApplicationsState.collectAsStateWithLifecycle()
    val updatingApplicationIds by viewModel.updatingApplicationIds.collectAsStateWithLifecycle()
    val isDistributorKycStatusOpen by viewModel.isDistributorKycStatusOpen.collectAsStateWithLifecycle()
    val distributorKycLookupState by viewModel.distributorKycLookupState.collectAsStateWithLifecycle()
    val isReuploadingDistributorDocKey by viewModel.isReuploadingDistributorDocKey.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingCallIntent by remember { mutableStateOf<android.content.Intent?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val intentToLaunch = pendingCallIntent
        pendingCallIntent = null
        if (granted && intentToLaunch != null) {
            context.startActivity(intentToLaunch)
        } else if (!granted) {
            viewModel.notifyMessage("Microphone permission is required for In-App Voice Calls.")
        }
    }

    val startMaskedVoiceCall: (RideEntity, UserRole, String, String) -> Unit = { ride, myRole, myUid, myName ->
        val partnerLabel = if (myRole == UserRole.CAPTAIN) {
            ride.riderName.substringBefore(" ").ifBlank { "Rider" }
        } else {
            "Captain ${(ride.captainName ?: "").substringBefore(" ")}".trim()
        }
        val safeUserId = InAppVoiceCallActivity.buildMaskedUserId(
            role = myRole,
            firebaseUid = myUid,
            fallbackSeed = "${ride.id}_${myRole.name}"
        )
        val safeUserName = InAppVoiceCallActivity.buildMaskedDisplayName(
            role = myRole,
            fullName = myName
        )
        val intent = InAppVoiceCallActivity.createIntent(
            context = context,
            rideId = ride.id,
            userId = safeUserId,
            userName = safeUserName,
            partnerLabel = partnerLabel
        )
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            context.startActivity(intent)
        } else {
            pendingCallIntent = intent
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val activeMatchedRideForChat = uiState.activeRide?.takeIf {
        it.rideStatus() == RideStatus.ACCEPTED || it.rideStatus() == RideStatus.IN_PROGRESS
    }
    LaunchedEffect(activeMatchedRideForChat?.id, uiState.currentUser?.role) {
        val role = uiState.currentUser?.userRole()
        if (role == UserRole.RIDER || role == UserRole.CAPTAIN) {
            viewModel.syncChatForActiveRide(activeMatchedRideForChat?.id, role)
        } else {
            viewModel.syncChatForActiveRide(null, null)
        }
    }

    LaunchedEffect(uiState.currentUser?.role) {
        if (uiState.currentUser?.userRole() == UserRole.ADMIN) {
            viewModel.startObservingDistributorApplications()
        } else {
            viewModel.stopObservingDistributorApplications()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val activeUpdate = latestUpdateConfig
    val isNewVersionAvailable = activeUpdate != null && isUpdateAvailable(
        installedVersionCode = BuildConfig.VERSION_CODE,
        installedVersionName = BuildConfig.VERSION_NAME,
        remote = activeUpdate
    )
    if (isNewVersionAvailable &&
        activeUpdate != null &&
        (activeUpdate.forceUpdate || !isUpdateDialogDismissed)
    ) {
        InAppUpdateDialog(
            config = activeUpdate,
            onLater = viewModel::dismissUpdateDialog,
            onOpenUrlError = viewModel::notifyMessage
        )
    }

    if (!uiState.isInitialized) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BrandYellow),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = BrandBlack)
        }
        return
    }

    // Dedicated Hidden Distributor Login Screen (opened via 5 taps on logo within 3s)
    if (uiState.isDistributorLoginOpen) {
        Scaffold(
            containerColor = BrandBlack,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            if (isDistributorKycStatusOpen) {
                DistributorKycStatusScreen(
                    lookupState = distributorKycLookupState,
                    reuploadingDocKey = isReuploadingDistributorDocKey,
                    onSearch = viewModel::lookupDistributorApplication,
                    onReuploadDocument = viewModel::reuploadDistributorDocument,
                    onMessage = viewModel::notifyMessage,
                    onBack = viewModel::dismissDistributorKycStatus,
                    modifier = Modifier.padding(innerPadding)
                )
            } else {
                DistributorLoginScreen(
                    draft = uiState.distributorLoginDraft,
                    onUsernameChange = viewModel::updateDistributorLoginUsername,
                    onPasswordChange = viewModel::updateDistributorLoginPassword,
                    onSignIn = viewModel::loginAsDistributor,
                    onCheckKycStatus = viewModel::openDistributorKycStatus,
                    onBack = viewModel::dismissDistributorLogin,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
        return
    }

    // Dedicated Distributor Panel Shell (strictly scoped to logged-in Distributor ID)
    val activeDistributor = uiState.activeDistributor
    if (activeDistributor != null) {
        Scaffold(
            containerColor = SurfacePage,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            DistributorDashboardScreen(
                distributor = activeDistributor,
                teamUsers = uiState.distributorTeamUsers,
                onlineUsers = uiState.distributorOnlineUsers,
                earnings = uiState.currentDistributorEarnings,
                withdrawals = uiState.currentDistributorWithdrawals,
                reports = uiState.currentDistributorReports,
                defaultCommissionPercent = uiState.defaultDistributorCommissionPercent,
                allKycs = uiState.allKycs,
                selectedTab = uiState.distributorTab,
                onSelectTab = viewModel::selectDistributorTab,
                onRegisterCaptain = { name, phone, email, vehicleType, vehicleNumber, docNumber, loginPin, aadhaarFront, aadhaarBack, dlPhoto, rcPhoto, onResult ->
                    viewModel.registerCaptainByDistributor(
                        context = context,
                        name = name,
                        phone = phone,
                        email = email,
                        vehicleType = vehicleType,
                        vehicleNumber = vehicleNumber,
                        documentIdNumber = docNumber,
                        loginPin = loginPin,
                        aadhaarFrontBase64 = aadhaarFront,
                        aadhaarBackBase64 = aadhaarBack,
                        dlPhotoBase64 = dlPhoto,
                        rcPhotoBase64 = rcPhoto,
                        onResult = onResult
                    )
                },
                onRequestWithdrawal = viewModel::requestDistributorWithdrawal,
                onMarkReportResolved = viewModel::markReportResolved,
                onForwardReportToAdmin = viewModel::forwardReportToAdmin,
                onSyncNow = viewModel::syncNow,
                onLogout = viewModel::logoutDistributor,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    val currentUser = uiState.currentUser
    if (currentUser == null) {
        Scaffold(
            containerColor = SurfacePage,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            if (uiState.loginDraft.isAdminVerificationStep) {
                AdminSecurityVerificationScreen(
                    draft = uiState.loginDraft,
                    onAdminIdChange = viewModel::updateAdminId,
                    onAdminPasswordChange = viewModel::updateAdminPassword,
                    onVerify = viewModel::verifyAdminSecondFactor,
                    onCancel = viewModel::cancelAdminVerification,
                    modifier = Modifier.padding(innerPadding)
                )
            } else {
                LoginScreen(
                    draft = uiState.loginDraft,
                    onSelectAuthMode = viewModel::selectAuthMode,
                    onNameChange = viewModel::updateLoginName,
                    onPhoneChange = viewModel::updateLoginPhone,
                    onEmailChange = viewModel::updateLoginEmail,
                    onPasswordChange = viewModel::updateLoginPassword,
                    onRoleSelect = viewModel::updateLoginRole,
                    onSubmitAuth = { viewModel.submitEmailAuth(context) },
                    onAdminIdChange = viewModel::updateAdminId,
                    onAdminPasswordChange = viewModel::updateAdminPassword,
                    onAdminSignIn = { viewModel.loginAsAdmin(context) },
                    onDismissAdminModal = viewModel::dismissAdminModal,
                    onLogoSecretTap = { viewModel.openStaffAuthModal() },
                    onOpenForgotPassword = viewModel::openForgotPassword,
                    onDismissForgotPassword = viewModel::dismissForgotPassword,
                    onForgotPasswordPhoneChange = viewModel::updateForgotPasswordPhone,
                    onSubmitForgotPassword = { viewModel.submitForgotPassword(context) },
                    onSelectStaffAuthTab = viewModel::selectStaffAuthTab,
                    onStaffEmailChange = viewModel::updateStaffEmail,
                    onStaffPhoneChange = viewModel::updateStaffPhone,
                    onStaffPasswordChange = viewModel::updateStaffPassword,
                    onSubmitStaffAuth = { viewModel.submitStaffAuth(context) },
                    onDismissStaffAuthModal = viewModel::dismissStaffAuthModal,
                    onOpenDistributorKycFromStaff = viewModel::openDistributorKycFromStaffModal,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
        return
    }

    // Dedicated Admin Panel Navigation Shell
    if (currentUser.userRole() == UserRole.ADMIN) {
        if (uiState.adminTab != AdminTab.OVERVIEW) {
            BackHandler { viewModel.selectAdminTab(AdminTab.OVERVIEW) }
        }
        Scaffold(
            containerColor = SurfacePage,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = SurfaceCard,
                    tonalElevation = 6.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    ADMIN_NAV_DESTINATIONS.forEach { destination ->
                        val selected = uiState.adminTab == destination.tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectAdminTab(destination.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                    contentDescription = destination.label
                                )
                            },
                            label = {
                                Text(
                                    text = destination.label,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrandBlack,
                                selectedTextColor = BrandBlack,
                                indicatorColor = BrandYellow,
                                unselectedIconColor = BrandMuted,
                                unselectedTextColor = BrandMuted
                            ),
                            modifier = Modifier.testTag(destination.testTag)
                        )
                    }
                }
            }
        ) { innerPadding ->
            AnimatedContent(
                targetState = uiState.adminTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "admin_tab_content",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) { adminTab ->
                AdminDashboardScreen(
                    currentTab = adminTab,
                    captainsSubTab = uiState.adminCaptainsSubTab,
                    stats = uiState.adminStats,
                    fareRates = uiState.fareRates,
                    commissionPercent = uiState.commissionPercent,
                    defaultDistributorCommissionPercent = uiState.defaultDistributorCommissionPercent,
                    adminUpiId = uiState.adminUpiId,
                    merchantName = uiState.merchantName,
                    allUsers = uiState.allUsers,
                    allKycs = uiState.allKycs,
                    allWithdrawals = uiState.allWithdrawals,
                    allDistributors = uiState.allDistributors,
                    allDistributorWithdrawals = uiState.allDistributorWithdrawals,
                    adminReports = uiState.adminAssignedReports,
                    allRides = uiState.allRides,
                    rideSearchQuery = uiState.adminRideSearchQuery,
                    rideFilter = uiState.adminRideFilter,
                    kycFilter = uiState.adminKycFilter,
                    cloudSyncState = uiState.cloudSyncState,
                    onSelectAdminTab = viewModel::selectAdminTab,
                    onSelectCaptainsSubTab = viewModel::selectAdminCaptainsSubTab,
                    onOpenWithdrawals = viewModel::openAdminWithdrawals,
                    onOpenDistributors = viewModel::openAdminDistributors,
                    onUpdateDefaultDistributorCommissionPercent = viewModel::updateDefaultDistributorCommissionPercent,
                    onCreateDistributor = viewModel::createDistributor,
                    onUpdateDistributorCommissionRate = viewModel::updateDistributorCommissionRate,
                    onUpdateDistributorDetails = viewModel::updateDistributorDetails,
                    onToggleDistributorStatus = viewModel::toggleDistributorStatus,
                    onDeleteDistributor = viewModel::deleteDistributor,
                    onMarkDistributorWithdrawalPaid = viewModel::markDistributorWithdrawalPaid,
                    onRejectDistributorWithdrawal = viewModel::rejectDistributorWithdrawal,
                    onMarkReportResolved = viewModel::markReportResolved,
                    onUpdateFareRate = viewModel::updateFareRate,
                    onResetFareRates = viewModel::resetFareRates,
                    onUpdateCommissionPercent = viewModel::updateCommissionPercent,
                    onUpdateUpiSettings = viewModel::updateUpiSettings,
                    onVerifyRidePayment = viewModel::verifyRidePayment,
                    onToggleCaptainBlocked = viewModel::toggleCaptainBlocked,
                    onMarkWithdrawalPaid = viewModel::markWithdrawalPaid,
                    onRejectWithdrawal = viewModel::rejectWithdrawal,
                    onKycFilterSelect = viewModel::selectAdminKycFilter,
                    onApproveCaptainKyc = viewModel::approveCaptainKyc,
                    onRejectCaptainKyc = viewModel::rejectCaptainKyc,
                    onRideSearchChange = viewModel::updateAdminRideSearch,
                    onRideFilterSelect = viewModel::selectAdminRideFilter,
                    onCancelRide = viewModel::adminCancelRide,
                    onSyncNow = viewModel::syncNow,
                    onLogout = viewModel::logout,
                    latestUpdateConfig = latestUpdateConfig,
                    isSavingUpdateConfig = isSavingUpdateConfig,
                    onRefreshUpdateConfig = { viewModel.checkForAppUpdate(notifyIfUpToDate = true) },
                    onSaveUpdateConfig = viewModel::saveAppUpdateConfig,
                    distributorApplicationsState = distributorApplicationsState,
                    updatingApplicationIds = updatingApplicationIds,
                    onUpdateApplicationStatus = viewModel::updateDistributorApplicationStatus,
                    onVerifyAndActivateApplication = viewModel::verifyAndActivateDistributorApplication,
                    onRejectApplicationDocument = viewModel::rejectDistributorApplicationDocument,
                    onApproveApplicationDocument = viewModel::approveDistributorApplicationDocument,
                    onRetryApplications = { viewModel.startObservingDistributorApplications(forceRestart = true) }
                )
            }
        }
        return
    }

    val navDestinations = listOf(
        NavDestination(
            tab = MainTab.HOME,
            label = stringResource(R.string.nav_home),
            selectedIcon = Icons.Rounded.Home,
            unselectedIcon = Icons.Outlined.Home,
            testTag = "nav_home"
        ),
        NavDestination(
            tab = MainTab.RIDES,
            label = stringResource(R.string.nav_rides),
            selectedIcon = Icons.Rounded.ReceiptLong,
            unselectedIcon = Icons.Outlined.ReceiptLong,
            testTag = "nav_rides"
        ),
        NavDestination(
            tab = MainTab.PROFILE,
            label = stringResource(R.string.nav_profile),
            selectedIcon = Icons.Rounded.Person,
            unselectedIcon = Icons.Outlined.Person,
            testTag = "nav_profile"
        )
    )

    // Back press on secondary tabs returns cleanly to Home
    if (uiState.currentTab != MainTab.HOME) {
        BackHandler { viewModel.selectTab(MainTab.HOME) }
    }

    Scaffold(
        containerColor = SurfacePage,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceCard,
                tonalElevation = 6.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                navDestinations.forEach { destination ->
                    val selected = uiState.currentTab == destination.tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(destination.tab) },
                        icon = {
                            Icon(
                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                contentDescription = destination.label
                            )
                        },
                        label = {
                            Text(
                                text = destination.label,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BrandBlack,
                            selectedTextColor = BrandBlack,
                            indicatorColor = BrandYellow,
                            unselectedIconColor = BrandMuted,
                            unselectedTextColor = BrandMuted
                        ),
                        modifier = Modifier.testTag(destination.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isNewVersionAvailable &&
                activeUpdate != null &&
                !activeUpdate.forceUpdate &&
                isUpdateDialogDismissed
            ) {
                InAppUpdateBanner(
                    config = activeUpdate,
                    onReopenDialog = viewModel::reopenUpdateDialog,
                    onOpenUrlError = viewModel::notifyMessage
                )
            }
            AnimatedContent(
                targetState = Pair(uiState.currentTab, currentUser.userRole()),
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                },
                label = "main_tab_content",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { (tab, role) ->
            when (tab) {
                MainTab.HOME -> {
                    if (role == UserRole.RIDER) {
                        RiderDashboardScreen(
                            bookingDraft = uiState.bookingDraft,
                            fareRates = uiState.fareRates,
                            activeRide = uiState.activeRide,
                            adminUpiId = uiState.adminUpiId,
                            merchantName = uiState.merchantName,
                            placeSuggestions = uiState.placeSuggestions,
                            isSearchingPlaces = uiState.isSearchingPlaces,
                            isFetchingGps = uiState.isFetchingGps,
                            onPickupChange = viewModel::updatePickup,
                            onDropoffChange = viewModel::updateDropoff,
                            onActiveFieldChange = viewModel::setActiveLocationField,
                            onPickLandmark = viewModel::pickLandmark,
                            onUseGpsLocation = viewModel::useCurrentGpsLocation,
                            onSetFetchingGps = viewModel::setFetchingGps,
                            onUpdateRiderLiveLocation = { rideId, lat, lng ->
                                viewModel.updateActiveRideLiveLocation(rideId, isCaptain = false, lat = lat, lng = lng)
                            },
                            onLocationMessage = viewModel::notifyMessage,
                            onSwapLocations = viewModel::swapLocations,
                            onSelectVehicle = viewModel::selectVehicle,
                            onSelectPayment = viewModel::selectPaymentMethod,
                            onUpdateRidePaymentMethod = viewModel::updateRidePaymentMethod,
                            onBookRide = viewModel::bookRide,
                            onSubmitUtr = viewModel::submitRideUpiUtr,
                            onMatchDemoCaptain = viewModel::matchDemoCaptainNow,
                            onCancelRide = viewModel::cancelRide,
                            onCompleteRide = { id, fare -> viewModel.completeRide(id, fare, isCaptain = false) },
                            unreadChatCount = unreadChatCount,
                            onInAppCallCaptain = { ride ->
                                startMaskedVoiceCall(ride, UserRole.RIDER, currentUser.uid, currentUser.name)
                            },
                            onOpenChatWithCaptain = { ride ->
                                viewModel.openRideChat(ride.id, UserRole.RIDER)
                            },
                            onLogoSecretTap = viewModel::openDistributorLogin
                        )
                    } else {
                        val captainKyc = uiState.currentCaptainKyc
                        val isKycApproved = captainKyc?.kycStatus == CaptainKycEntity.STATUS_APPROVED
                        if (!isKycApproved) {
                            CaptainKycScreen(
                                user = currentUser,
                                existingKyc = captainKyc,
                                onSaveDraft = viewModel::saveCaptainKycDraft,
                                onSubmitKyc = viewModel::submitCaptainKyc,
                                onSyncNow = viewModel::syncNow,
                                onLogout = viewModel::logout
                            )
                        } else {
                            CaptainDashboardScreen(
                                isOnline = uiState.captainSession.isOnline,
                                isBlocked = currentUser.isBlocked,
                                vehicleType = uiState.captainVehicleType,
                                stats = uiState.captainStats,
                                wallet = uiState.currentCaptainWallet,
                                commissionPercent = uiState.commissionPercent,
                                recentWithdrawals = uiState.allWithdrawals.filter { it.captainPhone == currentUser.phone },
                                activeRide = uiState.activeRide,
                                incomingRequests = uiState.matchedIncomingRequests,
                                otpInput = uiState.captainOtpInput,
                                otpError = uiState.captainOtpError,
                                onToggleOnline = viewModel::toggleCaptainOnline,
                                onUpdateCaptainLiveLocation = viewModel::updateCaptainLiveLocation,
                                onUpdateRideLiveLocation = { rideId, lat, lng ->
                                    viewModel.updateActiveRideLiveLocation(rideId, isCaptain = true, lat = lat, lng = lng)
                                },
                                onRequestWithdrawal = viewModel::requestCaptainWithdrawal,
                                onAcceptRide = viewModel::acceptRide,
                                onRejectRide = viewModel::rejectRide,
                                onOtpChange = viewModel::updateCaptainOtpInput,
                                onStartRideWithOtp = viewModel::verifyOtpAndStartRide,
                                onCompleteRide = { id, fare -> viewModel.completeRide(id, fare, isCaptain = true) },
                                onCancelRide = viewModel::cancelRide,
                                onVerifyRidePayment = viewModel::verifyRidePayment,
                                onCreateDemoRequest = viewModel::simulateIncomingRequest,
                                unreadChatCount = unreadChatCount,
                                onInAppCallRider = { ride ->
                                    startMaskedVoiceCall(ride, UserRole.CAPTAIN, currentUser.uid, currentUser.name)
                                },
                                onOpenChatWithRider = { ride ->
                                    viewModel.openRideChat(ride.id, UserRole.CAPTAIN)
                                },
                                onLogoSecretTap = viewModel::openDistributorLogin
                            )
                        }
                    }
                }

                MainTab.RIDES -> {
                    RidesHistoryScreen(
                        rides = uiState.scopedRides,
                        filter = uiState.rideFilter,
                        selectedReceiptRide = uiState.selectedReceiptRide,
                        commissionPercent = uiState.commissionPercent,
                        isCaptain = role == UserRole.CAPTAIN,
                        onFilterSelect = viewModel::selectRideFilter,
                        onRideClick = viewModel::openReceipt,
                        onDismissReceipt = { viewModel.openReceipt(null) },
                        onPrimaryEmptyAction = { viewModel.selectTab(MainTab.HOME) }
                    )
                }

                MainTab.PROFILE -> {
                    ProfileScreen(
                        user = currentUser,
                        userRides = uiState.scopedRides,
                        userReports = uiState.currentUserReports,
                        captainKyc = uiState.currentCaptainKyc,
                        cloudSyncState = uiState.cloudSyncState,
                        onUpdateProfile = viewModel::updateUserProfile,
                        onSelectDefaultPayment = viewModel::selectPaymentMethod,
                        onSubmitReport = viewModel::submitReport,
                        onSyncNow = viewModel::syncNow,
                        onLogout = viewModel::logout
                    )
                }
            }
        }
        }
    }

    if (isChatSheetOpen && activeMatchedRideForChat != null &&
        (currentUser.userRole() == UserRole.RIDER || currentUser.userRole() == UserRole.CAPTAIN)
    ) {
        val myRole = currentUser.userRole()
        val partnerName = if (myRole == UserRole.CAPTAIN) {
            activeMatchedRideForChat.riderName.ifBlank { "Rider" }
        } else {
            activeMatchedRideForChat.captainName?.ifBlank { null } ?: "Captain"
        }
        RideQuickChatSheet(
            partnerDisplayName = partnerName,
            isCaptainSender = myRole == UserRole.CAPTAIN,
            messages = activeRideMessages,
            onSendMessage = { text ->
                viewModel.sendRideChatMessage(activeMatchedRideForChat.id, myRole, text)
            },
            onDismiss = { viewModel.closeRideChat(myRole) }
        )
    }
}
