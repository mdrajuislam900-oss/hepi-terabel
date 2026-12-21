package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsMotorsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CaptainKycEntity
import com.example.data.local.DistributorEntity
import com.example.data.local.DistributorWithdrawalEntity
import com.example.data.local.ReportEntity
import com.example.data.local.RideEntity
import com.example.data.local.UserEntity
import com.example.data.local.WithdrawalEntity
import com.example.data.model.AppUpdateConfig
import com.example.data.model.CaptainWalletBreakdown
import com.example.data.model.FareRate
import com.example.data.model.PaymentMethod
import com.example.data.model.RideStatus
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import com.example.data.remote.CloudSyncState
import com.example.data.remote.CloudSyncStatus
import com.example.data.remote.DistributorApplication
import com.example.data.remote.DistributorApplicationsState
import com.example.ui.AdminCaptainsSubTab
import com.example.ui.AdminKycFilter
import com.example.ui.AdminOverviewStats
import com.example.ui.AdminRideFilter
import com.example.ui.AdminTab
import com.example.ui.components.BrandLogoImage
import com.example.ui.components.MonoBadge
import com.example.ui.components.RouteTimelineSummary
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.components.icon
import com.example.ui.computeCaptainWalletBreakdown
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandBlackElevated
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowSoft
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedSoft
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePage
import com.example.ui.theme.SurfaceVariantLight
import java.util.Locale

@Composable
fun AdminDashboardScreen(
    currentTab: AdminTab,
    captainsSubTab: AdminCaptainsSubTab,
    stats: AdminOverviewStats,
    fareRates: Map<VehicleType, FareRate>,
    commissionPercent: Double,
    defaultDistributorCommissionPercent: Double,
    adminUpiId: String,
    merchantName: String,
    allUsers: List<UserEntity>,
    allKycs: Map<String, CaptainKycEntity>,
    allWithdrawals: List<WithdrawalEntity>,
    allDistributors: List<DistributorEntity>,
    allDistributorWithdrawals: List<DistributorWithdrawalEntity>,
    adminReports: List<ReportEntity>,
    allRides: List<RideEntity>,
    rideSearchQuery: String,
    rideFilter: AdminRideFilter,
    kycFilter: AdminKycFilter,
    cloudSyncState: CloudSyncState,
    onSelectAdminTab: (AdminTab) -> Unit,
    onSelectCaptainsSubTab: (AdminCaptainsSubTab) -> Unit,
    onOpenWithdrawals: () -> Unit,
    onOpenDistributors: () -> Unit,
    onUpdateDefaultDistributorCommissionPercent: (Double) -> String?,
    onCreateDistributor: (String, String, String, String, String, Double?) -> String?,
    onUpdateDistributorCommissionRate: (DistributorEntity, Double?) -> String?,
    onToggleDistributorStatus: (DistributorEntity) -> Unit,
    onDeleteDistributor: (DistributorEntity) -> Unit,
    onMarkDistributorWithdrawalPaid: (DistributorWithdrawalEntity) -> Unit,
    onRejectDistributorWithdrawal: (DistributorWithdrawalEntity) -> Unit,
    onMarkReportResolved: (String, String) -> Unit,
    onUpdateFareRate: (VehicleType, Int, Int) -> Unit,
    onResetFareRates: () -> Unit,
    onUpdateCommissionPercent: (Double) -> Unit,
    onUpdateUpiSettings: (String, String) -> String?,
    onVerifyRidePayment: (String) -> Unit,
    onToggleCaptainBlocked: (String, String, Boolean) -> Unit,
    onMarkWithdrawalPaid: (WithdrawalEntity) -> Unit,
    onRejectWithdrawal: (WithdrawalEntity) -> Unit,
    onKycFilterSelect: (AdminKycFilter) -> Unit,
    onApproveCaptainKyc: (String, String) -> Unit,
    onRejectCaptainKyc: (String, String, String) -> Unit,
    onRideSearchChange: (String) -> Unit,
    onRideFilterSelect: (AdminRideFilter) -> Unit,
    onCancelRide: (String) -> Unit,
    onSyncNow: () -> Unit,
    onLogout: () -> Unit,
    latestUpdateConfig: AppUpdateConfig? = null,
    isSavingUpdateConfig: Boolean = false,
    onRefreshUpdateConfig: () -> Unit = {},
    onSaveUpdateConfig: (Int, String, String, String, Boolean, (String?) -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    distributorApplicationsState: DistributorApplicationsState = DistributorApplicationsState.Loading,
    updatingApplicationIds: Set<String> = emptySet(),
    onUpdateApplicationStatus: (String, String) -> Unit = { _, _ -> },
    onVerifyAndActivateApplication: (String, String, String, (String?) -> Unit) -> Unit = { _, _, _, _ -> },
    onRejectApplicationDocument: (String, String, String) -> Unit = { _, _, _ -> },
    onApproveApplicationDocument: (String, String) -> Unit = { _, _ -> },
    onRetryApplications: () -> Unit = {},
    onUpdateDistributorDetails: (DistributorEntity, String, String, String, String, String, Double?) -> String? = { dist, _, _, _, _, _, rate ->
        onUpdateDistributorCommissionRate(dist, rate)
    },
    modifier: Modifier = Modifier
) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    var cancelRideTarget by remember { mutableStateOf<RideEntity?>(null) }

    when (currentTab) {
        AdminTab.OVERVIEW -> AdminOverviewContent(
            stats = stats,
            commissionPercent = commissionPercent,
            allRides = allRides,
            pendingKycCount = allKycs.values.count { it.kycStatus == CaptainKycEntity.STATUS_PENDING },
            distributorsCount = allDistributors.size,
            pendingDistributorWithdrawalsCount = stats.pendingDistributorWithdrawalsCount,
            pendingDistributorAppsCount = (distributorApplicationsState as? DistributorApplicationsState.Success)
                ?.applications
                ?.count { it.status == DistributorApplication.STATUS_PENDING } ?: 0,
            latestUpdateConfig = latestUpdateConfig,
            cloudSyncState = cloudSyncState,
            onNavigateTab = onSelectAdminTab,
            onOpenWithdrawals = onOpenWithdrawals,
            onOpenDistributors = onOpenDistributors,
            onCancelRideRequest = { cancelRideTarget = it },
            onVerifyRidePayment = onVerifyRidePayment,
            onSyncNow = onSyncNow,
            onLogoutClick = { showLogoutDialog = true },
            modifier = modifier
        )

        AdminTab.FARES -> AdminFareControlContent(
            fareRates = fareRates,
            commissionPercent = commissionPercent,
            adminUpiId = adminUpiId,
            merchantName = merchantName,
            onUpdateFareRate = onUpdateFareRate,
            onResetFareRates = onResetFareRates,
            onUpdateCommissionPercent = onUpdateCommissionPercent,
            onUpdateUpiSettings = onUpdateUpiSettings,
            modifier = modifier
        )

        AdminTab.KYC -> AdminKycVerificationContent(
            users = allUsers,
            kycMap = allKycs,
            filter = kycFilter,
            onFilterSelect = onKycFilterSelect,
            onApproveCaptain = onApproveCaptainKyc,
            onRejectCaptain = onRejectCaptainKyc,
            modifier = modifier
        )

        AdminTab.CAPTAINS -> AdminCaptainsContent(
            subTab = captainsSubTab,
            users = allUsers,
            rides = allRides,
            withdrawals = allWithdrawals,
            distributors = allDistributors,
            distributorWithdrawals = allDistributorWithdrawals,
            defaultDistributorCommissionPercent = defaultDistributorCommissionPercent,
            commissionPercent = commissionPercent,
            onSubTabSelect = onSelectCaptainsSubTab,
            onToggleBlocked = onToggleCaptainBlocked,
            onMarkWithdrawalPaid = onMarkWithdrawalPaid,
            onRejectWithdrawal = onRejectWithdrawal,
            onUpdateDefaultDistributorCommissionPercent = onUpdateDefaultDistributorCommissionPercent,
            onCreateDistributor = onCreateDistributor,
            onUpdateDistributorCommissionRate = onUpdateDistributorCommissionRate,
            onUpdateDistributorDetails = onUpdateDistributorDetails,
            onToggleDistributorStatus = onToggleDistributorStatus,
            onDeleteDistributor = onDeleteDistributor,
            onMarkDistributorWithdrawalPaid = onMarkDistributorWithdrawalPaid,
            onRejectDistributorWithdrawal = onRejectDistributorWithdrawal,
            modifier = modifier
        )

        AdminTab.RIDES -> AdminRidesMonitorContent(
            rides = allRides,
            searchQuery = rideSearchQuery,
            filter = rideFilter,
            onSearchChange = onRideSearchChange,
            onFilterSelect = onRideFilterSelect,
            onCancelRideRequest = { cancelRideTarget = it },
            onVerifyRidePayment = onVerifyRidePayment,
            modifier = modifier
        )

        AdminTab.REPORTS -> AdminReportsContent(
            reports = adminReports,
            stats = stats,
            onMarkResolved = onMarkReportResolved,
            modifier = modifier
        )

        AdminTab.DISTRIBUTOR_APPS -> AdminDistributorApplicationsContent(
            state = distributorApplicationsState,
            updatingApplicationIds = updatingApplicationIds,
            onUpdateStatus = onUpdateApplicationStatus,
            onVerifyAndActivate = onVerifyAndActivateApplication,
            onRejectDocument = onRejectApplicationDocument,
            onApproveDocument = onApproveApplicationDocument,
            onRetry = onRetryApplications,
            onBack = { onSelectAdminTab(AdminTab.OVERVIEW) },
            modifier = modifier
        )

        AdminTab.APP_UPDATES -> AdminAppUpdateSettingsContent(
            currentConfig = latestUpdateConfig,
            isSaving = isSavingUpdateConfig,
            onRefresh = onRefreshUpdateConfig,
            onSave = onSaveUpdateConfig,
            onBack = { onSelectAdminTab(AdminTab.OVERVIEW) },
            modifier = modifier
        )
    }

    cancelRideTarget?.let { ride ->
        AlertDialog(
            onDismissRequest = { cancelRideTarget = null },
            containerColor = SurfaceCard,
            title = {
                Text("Cancel ride ${ride.id}?", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    "This will immediately cancel the ride between ${ride.pickupName} and ${ride.dropoffName}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        cancelRideTarget = null
                        onCancelRide(ride.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("admin_confirm_cancel_ride")
                ) {
                    Text("Cancel Ride")
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelRideTarget = null }) {
                    Text("Keep Active", color = BrandBlack)
                }
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Sign out of Admin?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Fare rates, captain approvals, and ride logs stay saved locally.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlack,
                        contentColor = BrandYellow
                    ),
                    modifier = Modifier.testTag("admin_confirm_logout")
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Stay", color = BrandBlack)
                }
            }
        )
    }
}

@Composable
private fun AdminOverviewContent(
    stats: AdminOverviewStats,
    commissionPercent: Double,
    allRides: List<RideEntity>,
    pendingKycCount: Int,
    distributorsCount: Int,
    pendingDistributorWithdrawalsCount: Int,
    pendingDistributorAppsCount: Int,
    latestUpdateConfig: AppUpdateConfig?,
    cloudSyncState: CloudSyncState,
    onNavigateTab: (AdminTab) -> Unit,
    onOpenWithdrawals: () -> Unit,
    onOpenDistributors: () -> Unit,
    onCancelRideRequest: (RideEntity) -> Unit,
    onVerifyRidePayment: (String) -> Unit,
    onSyncNow: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRides = allRides.filter {
        val s = it.rideStatus()
        s == RideStatus.SEARCHING || s == RideStatus.ACCEPTED || s == RideStatus.IN_PROGRESS
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfacePage),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Admin Header Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = BrandBlack
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BrandLogoImage(
                            size = 42.dp,
                            cornerRadius = 12.dp,
                            showSubtleBorder = true
                        )
                        Column {
                            Text(
                                text = "Hepi Terabel",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "ADMIN PANEL",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandYellow,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onLogoutClick,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(BrandBlackElevated)
                            .testTag("admin_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Logout from Admin Panel",
                            tint = BrandYellow
                        )
                    }
                }
            }

            // Live Firebase RTDB Connection Status Banner
            val (syncBg, syncFg, syncIcon) = when (cloudSyncState.status) {
                CloudSyncStatus.CONNECTED -> Triple(StatusGreenSoft, StatusGreen, Icons.Rounded.CloudDone)
                CloudSyncStatus.PERMISSION_DENIED -> Triple(StatusRedSoft, StatusRed, Icons.Rounded.CloudOff)
                CloudSyncStatus.OFFLINE -> Triple(SurfaceVariantLight, BrandMuted, Icons.Rounded.CloudOff)
                CloudSyncStatus.CONNECTING -> Triple(BrandYellowSoft, BrandBlack, Icons.Rounded.CloudSync)
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = syncBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = syncIcon,
                        contentDescription = cloudSyncState.status.label,
                        tint = syncFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cloudSyncState.status.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = syncFg
                        )
                        Text(
                            text = cloudSyncState.errorDetail ?: "Connected to asia-southeast1 RTDB",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandBlack.copy(alpha = 0.72f),
                            maxLines = 2
                        )
                    }
                    IconButton(
                        onClick = onSyncNow,
                        modifier = Modifier.testTag("admin_sync_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Sync now",
                            tint = syncFg
                        )
                    }
                }
            }

            // Platform Revenue Hero Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = BrandYellow,
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "TOTAL PLATFORM REVENUE",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandBlack.copy(alpha = 0.7f),
                            letterSpacing = 0.9.sp
                        )
                        Text(
                            text = "₹${stats.totalPlatformRevenue}",
                            style = MaterialTheme.typography.displayLarge,
                            color = BrandBlack,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "From completed rides across all vehicles",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandBlack.copy(alpha = 0.78f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(BrandBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CurrencyRupee,
                            contentDescription = "Platform revenue",
                            tint = BrandYellow,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            // 2x2 Summary Stat Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AdminStatCard(
                    title = "Total Rides",
                    value = "${stats.totalRides}",
                    icon = Icons.Rounded.Route,
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    title = "Active / Searching",
                    value = "${stats.activeOrSearchingRides}",
                    icon = Icons.Rounded.Radar,
                    accentYellow = stats.activeOrSearchingRides > 0,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AdminStatCard(
                    title = "Total Captains",
                    value = "${stats.totalCaptains}",
                    icon = Icons.Rounded.SportsMotorsports,
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    title = "Total Riders",
                    value = "${stats.totalRiders}",
                    icon = Icons.Rounded.Group,
                    modifier = Modifier.weight(1f)
                )
            }

            // Cash vs UPI & Commission Summary Banner
            AdminOverviewFinanceCard(
                stats = stats,
                commissionPercent = commissionPercent
            )

            // Prominent Primary Admin Controls right below Commission Earned
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = { onNavigateTab(AdminTab.DISTRIBUTOR_APPS) },
                    shape = RoundedCornerShape(18.dp),
                    color = BrandYellow,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .border(1.5.dp, BrandBlack, RoundedCornerShape(18.dp))
                        .testTag("admin_hero_distributor_apps_button")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(BrandBlack),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AssignmentInd,
                                    contentDescription = "Distributor Applications",
                                    tint = BrandYellow,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (pendingDistributorAppsCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = BrandBlack
                                ) {
                                    Text(
                                        text = "$pendingDistributorAppsCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BrandYellow,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Distributor Applications",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandBlack,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = { onNavigateTab(AdminTab.APP_UPDATES) },
                    shape = RoundedCornerShape(18.dp),
                    color = BrandBlack,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .border(1.5.dp, BrandYellow, RoundedCornerShape(18.dp))
                        .testTag("admin_hero_app_updates_button")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(BrandYellow),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = "App Update Settings",
                                    tint = BrandBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (latestUpdateConfig != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = BrandYellow.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "v${latestUpdateConfig.versionName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BrandYellow,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "App Update Settings",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandYellow,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Quick Management Shortcuts
            Text(
                text = "Quick Controls",
                style = MaterialTheme.typography.titleMedium,
                color = BrandBlack
            )
            QuickNavCard(
                title = if (stats.pendingWithdrawalsCount > 0) {
                    "Withdrawals & Payouts (${stats.pendingWithdrawalsCount} pending)"
                } else {
                    "Withdrawals & Payouts"
                },
                subtitle = "Verify Cash vs UPI, commission earned & mark paid",
                icon = Icons.Rounded.CurrencyRupee,
                onClick = onOpenWithdrawals
            )
            QuickNavCard(
                title = if (pendingKycCount > 0) "KYC Verification ($pendingKycCount pending)" else "KYC Verification",
                subtitle = "Inspect Aadhaar, DL, RC, Selfie & approve captains",
                icon = Icons.Rounded.VerifiedUser,
                onClick = { onNavigateTab(AdminTab.KYC) }
            )
            QuickNavCard(
                title = "Fare & Commission Control",
                subtitle = "Update Base, Per-KM rates & Platform Commission (%)",
                icon = Icons.Rounded.Tune,
                onClick = { onNavigateTab(AdminTab.FARES) }
            )
            QuickNavCard(
                title = "Captain Management",
                subtitle = "Approve or block captains & view total earnings",
                icon = Icons.Rounded.SportsMotorsports,
                onClick = { onNavigateTab(AdminTab.CAPTAINS) }
            )
            QuickNavCard(
                title = "Distributors",
                subtitle = when {
                    pendingDistributorWithdrawalsCount > 0 ->
                        "$distributorsCount ID(s) · $pendingDistributorWithdrawalsCount pending payout(s)"
                    distributorsCount > 0 ->
                        "$distributorsCount Distributor ID(s) · Commissions, payouts & status"
                    else ->
                        "Create & manage Distributor IDs, commissions & payouts"
                },
                icon = Icons.Rounded.Storefront,
                onClick = onOpenDistributors
            )
            QuickNavCard(
                title = "All Rides Monitor",
                subtitle = "Search, filter, or cancel any stuck ride",
                icon = Icons.Rounded.Route,
                onClick = { onNavigateTab(AdminTab.RIDES) }
            )
            QuickNavCard(
                title = "Reports & Support",
                subtitle = if (stats.pendingReportsCount > 0) {
                    "${stats.pendingReportsCount} pending · ${stats.resolvedReportsCount} resolved of ${stats.totalReportsCount}"
                } else {
                    "${stats.totalReportsCount} total report(s) · ${stats.resolvedReportsCount} resolved"
                },
                icon = Icons.Rounded.SupportAgent,
                onClick = { onNavigateTab(AdminTab.REPORTS) }
            )

            // Active / Stuck Rides Quick Cancel List
            if (activeRides.isNotEmpty()) {
                Text(
                    text = "Active Rides (${activeRides.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = BrandBlack
                )
                activeRides.take(3).forEach { ride ->
                    AdminRideMonitorCard(
                        ride = ride,
                        onCancelClick = { onCancelRideRequest(ride) },
                        onVerifyPayment = { onVerifyRidePayment(ride.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AdminStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentYellow: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = if (accentYellow) BrandYellowSoft else SurfaceCard,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (accentYellow) BrandYellow else SurfaceVariantLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = BrandBlack,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = BrandBlack
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = BrandMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickNavCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BrandBlack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = BrandYellow,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlack
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open $title",
                tint = BrandMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AdminFareControlContent(
    fareRates: Map<VehicleType, FareRate>,
    commissionPercent: Double,
    adminUpiId: String,
    merchantName: String,
    onUpdateFareRate: (VehicleType, Int, Int) -> Unit,
    onResetFareRates: () -> Unit,
    onUpdateCommissionPercent: (Double) -> Unit,
    onUpdateUpiSettings: (String, String) -> String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfacePage),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Settings, Fares & Commission",
                    style = MaterialTheme.typography.headlineLarge,
                    color = BrandBlack
                )
                Text(
                    text = "Synced live to Firebase Realtime Database. Admin UPI QR, Rider fares & Captain payouts update automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandMuted
                )
            }

            // Admin UPI ID & Merchant Name Settings Card
            AdminUpiSettingsCard(
                adminUpiId = adminUpiId,
                merchantName = merchantName,
                onSaveUpiSettings = onUpdateUpiSettings
            )

            // Platform Commission (%) Setting Card
            AdminCommissionSettingCard(
                commissionPercent = commissionPercent,
                onSaveCommission = onUpdateCommissionPercent
            )

            VehicleType.entries.forEach { vehicleType ->
                val currentRate = fareRates[vehicleType] ?: vehicleType.defaultFareRate()
                VehicleFareEditorCard(
                    vehicleType = vehicleType,
                    currentRate = currentRate,
                    onSave = { base, perKm -> onUpdateFareRate(vehicleType, base, perKm) }
                )
            }

            OutlinedButton(
                onClick = onResetFareRates,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_reset_fares_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = BrandBlack,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Reset All to Default Rates",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandBlack
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun VehicleFareEditorCard(
    vehicleType: VehicleType,
    currentRate: FareRate,
    onSave: (Int, Int) -> Unit
) {
    var baseText by remember(currentRate.baseFare) { mutableStateOf(currentRate.baseFare.toString()) }
    var perKmText by remember(currentRate.perKmRate) { mutableStateOf(currentRate.perKmRate.toString()) }

    LaunchedEffect(currentRate.baseFare, currentRate.perKmRate) {
        baseText = currentRate.baseFare.toString()
        perKmText = currentRate.perKmRate.toString()
    }

    val parsedBase = baseText.toIntOrNull() ?: currentRate.baseFare
    val parsedPerKm = perKmText.toIntOrNull() ?: currentRate.perKmRate
    val sampleFiveKm = parsedBase + (parsedPerKm * 5)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BrandYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = vehicleType.icon(),
                            contentDescription = vehicleType.displayName,
                            tint = BrandBlack,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = vehicleType.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandBlack
                        )
                        Text(
                            text = "5 km est. = ₹$sampleFiveKm",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                    }
                }
                MonoBadge(
                    text = "₹$parsedBase + ₹$parsedPerKm/km",
                    backgroundColor = BrandYellowSoft,
                    textColor = BrandBlack
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = baseText,
                    onValueChange = { baseText = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Base Fare (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fare_base_${vehicleType.name.lowercase()}")
                )
                OutlinedTextField(
                    value = perKmText,
                    onValueChange = { perKmText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Per KM (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fare_perkm_${vehicleType.name.lowercase()}")
                )
            }

            Button(
                onClick = {
                    val b = baseText.toIntOrNull() ?: currentRate.baseFare
                    val k = perKmText.toIntOrNull() ?: currentRate.perKmRate
                    onSave(b, k)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandBlack,
                    contentColor = BrandYellow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("fare_save_${vehicleType.name.lowercase()}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save ${vehicleType.displayName} Rates",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun AdminCaptainsContent(
    subTab: AdminCaptainsSubTab,
    users: List<UserEntity>,
    rides: List<RideEntity>,
    withdrawals: List<WithdrawalEntity>,
    distributors: List<DistributorEntity>,
    distributorWithdrawals: List<DistributorWithdrawalEntity>,
    defaultDistributorCommissionPercent: Double,
    commissionPercent: Double,
    onSubTabSelect: (AdminCaptainsSubTab) -> Unit,
    onToggleBlocked: (String, String, Boolean) -> Unit,
    onMarkWithdrawalPaid: (WithdrawalEntity) -> Unit,
    onRejectWithdrawal: (WithdrawalEntity) -> Unit,
    onUpdateDefaultDistributorCommissionPercent: (Double) -> String?,
    onCreateDistributor: (String, String, String, String, String, Double?) -> String?,
    onUpdateDistributorCommissionRate: (DistributorEntity, Double?) -> String?,
    onUpdateDistributorDetails: (DistributorEntity, String, String, String, String, String, Double?) -> String? = { dist, _, _, _, _, _, rate ->
        onUpdateDistributorCommissionRate(dist, rate)
    },
    onToggleDistributorStatus: (DistributorEntity) -> Unit,
    onDeleteDistributor: (DistributorEntity) -> Unit,
    onMarkDistributorWithdrawalPaid: (DistributorWithdrawalEntity) -> Unit,
    onRejectDistributorWithdrawal: (DistributorWithdrawalEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val captains = users.filter { it.userRole() == UserRole.CAPTAIN }
    val approvedCount = captains.count { !it.isBlocked }
    val blockedCount = captains.count { it.isBlocked }
    val pendingWdCount = withdrawals.count { it.status == WithdrawalEntity.STATUS_PENDING }
    val pendingDistWdCount = distributorWithdrawals.count {
        it.status.equals(DistributorWithdrawalEntity.STATUS_PENDING, ignoreCase = true)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfacePage),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = when (subTab) {
                    AdminCaptainsSubTab.CAPTAINS -> "Captain Management"
                    AdminCaptainsSubTab.WITHDRAWALS -> "Withdrawals & Payouts"
                    AdminCaptainsSubTab.DISTRIBUTORS -> "Distributors"
                },
                style = MaterialTheme.typography.headlineLarge,
                color = BrandBlack
            )
            Text(
                text = when (subTab) {
                    AdminCaptainsSubTab.CAPTAINS -> "Approve/block captains and review Cash vs UPI & commission per captain."
                    AdminCaptainsSubTab.WITHDRAWALS -> "Verify Cash Collected, UPI Collected, Commission Earned & Net Payable before marking paid."
                    AdminCaptainsSubTab.DISTRIBUTORS -> "Create Distributor IDs, track team & online counts, or activate/deactivate access."
                },
                style = MaterialTheme.typography.bodySmall,
                color = BrandMuted
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Captains | Withdrawals Sub-Tab Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceVariantLight)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AdminCaptainsSubTab.entries.forEach { tab ->
                    val selected = subTab == tab
                    val label = when {
                        tab == AdminCaptainsSubTab.WITHDRAWALS && pendingWdCount > 0 ->
                            "Withdrawals ($pendingWdCount)"
                        tab == AdminCaptainsSubTab.DISTRIBUTORS && pendingDistWdCount > 0 ->
                            "Distributors ($pendingDistWdCount)"
                        else -> tab.label
                    }
                    Surface(
                        onClick = { onSubTabSelect(tab) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) BrandBlack else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("admin_subtab_${tab.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) BrandYellow else BrandBlack,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (subTab) {
                AdminCaptainsSubTab.WITHDRAWALS -> {
                    AdminWithdrawalsListContent(
                        withdrawals = withdrawals,
                        allRides = rides,
                        commissionPercent = commissionPercent,
                        onMarkPaid = onMarkWithdrawalPaid,
                        onReject = onRejectWithdrawal,
                        modifier = Modifier.weight(1f)
                    )
                }
                AdminCaptainsSubTab.DISTRIBUTORS -> {
                    AdminDistributorsListContent(
                        distributors = distributors,
                        distributorWithdrawals = distributorWithdrawals,
                        defaultCommissionPercent = defaultDistributorCommissionPercent,
                        allUsers = users,
                        onUpdateDefaultCommissionPercent = onUpdateDefaultDistributorCommissionPercent,
                        onCreateDistributor = onCreateDistributor,
                        onUpdateDistributorCommissionRate = onUpdateDistributorCommissionRate,
                        onUpdateDistributorDetails = onUpdateDistributorDetails,
                        onToggleDistributorStatus = onToggleDistributorStatus,
                        onDeleteDistributor = onDeleteDistributor,
                        onMarkWithdrawalPaid = onMarkDistributorWithdrawalPaid,
                        onRejectWithdrawal = onRejectDistributorWithdrawal,
                        modifier = Modifier.weight(1f)
                    )
                }
                AdminCaptainsSubTab.CAPTAINS -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(50), color = BrandBlack) {
                        Text(
                            text = "${captains.size} Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandYellow,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = StatusGreenSoft) {
                        Text(
                            text = "$approvedCount Approved",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = StatusRedSoft) {
                        Text(
                            text = "$blockedCount Blocked",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusRed,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (captains.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No registered Captains yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandMuted
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        items(captains, key = { it.phone }) { captain ->
                            val captainCompleted = rides.filter {
                                it.rideStatus() == RideStatus.COMPLETED && it.captainPhone == captain.phone
                            }
                            val completedSum = captainCompleted.sumOf { it.fareAmount }
                            val earnings = maxOf(captain.earnings, completedSum)
                            val breakdown = computeCaptainWalletBreakdown(
                                captainPhone = captain.phone,
                                allRides = rides,
                                withdrawals = withdrawals,
                                fallbackCommissionPercent = commissionPercent
                            )
                            CaptainManagementCard(
                                captain = captain,
                                totalEarnings = earnings,
                                completedRides = captainCompleted.size,
                                financeBreakdown = breakdown,
                                onToggleBlocked = { blocked ->
                                    onToggleBlocked(captain.phone, captain.name, blocked)
                                }
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun CaptainManagementCard(
    captain: UserEntity,
    totalEarnings: Int,
    completedRides: Int,
    financeBreakdown: CaptainWalletBreakdown,
    onToggleBlocked: (Boolean) -> Unit
) {
    val isApproved = !captain.isBlocked
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (captain.isBlocked) 1.5.dp else 1.dp,
                color = if (captain.isBlocked) StatusRed.copy(alpha = 0.5f) else OutlineLight,
                shape = RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isApproved) BrandYellow else StatusRedSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = captain.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isApproved) BrandBlack else StatusRed
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = captain.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandBlack
                    )
                    Text(
                        text = "+91 ${captain.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MonoBadge(
                        text = captain.vehicleNumber.ifBlank { "No Vehicle Yet" },
                        backgroundColor = SurfaceVariantLight,
                        textColor = BrandBlack
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "₹$totalEarnings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandBlack
                    )
                    Text(
                        text = "$completedRides rides",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandMuted
                    )
                }
            }

            AdminCaptainFinanceBreakdownGrid(breakdown = financeBreakdown)

            HorizontalDivider(color = OutlineLight)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isApproved) StatusGreenSoft else StatusRedSoft
                ) {
                    Text(
                        text = if (isApproved) "APPROVED" else "BLOCKED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isApproved) StatusGreen else StatusRed,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isApproved) "Block" else "Approve",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isApproved) StatusRed else StatusGreen
                    )
                    Switch(
                        checked = isApproved,
                        onCheckedChange = { checked ->
                            // checked = true -> Approved (blocked = false)
                            onToggleBlocked(!checked)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BrandBlack,
                            checkedTrackColor = BrandYellow,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = StatusRed
                        ),
                        modifier = Modifier.testTag("captain_approve_switch_${captain.phone}")
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminRidesMonitorContent(
    rides: List<RideEntity>,
    searchQuery: String,
    filter: AdminRideFilter,
    onSearchChange: (String) -> Unit,
    onFilterSelect: (AdminRideFilter) -> Unit,
    onCancelRideRequest: (RideEntity) -> Unit,
    onVerifyRidePayment: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredRides = rides.filter { ride ->
        val matchesStatus = when (filter) {
            AdminRideFilter.ALL -> true
            AdminRideFilter.SEARCHING -> ride.rideStatus() == RideStatus.SEARCHING
            AdminRideFilter.ONGOING ->
                ride.rideStatus() == RideStatus.ACCEPTED || ride.rideStatus() == RideStatus.IN_PROGRESS
            AdminRideFilter.COMPLETED -> ride.rideStatus() == RideStatus.COMPLETED
            AdminRideFilter.CANCELLED -> ride.rideStatus() == RideStatus.CANCELLED
        }
        val q = searchQuery.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            ride.id.lowercase().contains(q) ||
            ride.riderName.lowercase().contains(q) ||
            (ride.captainName ?: "").lowercase().contains(q) ||
            ride.pickupName.lowercase().contains(q) ||
            ride.dropoffName.lowercase().contains(q)
        matchesStatus && matchesQuery
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfacePage),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "All Rides Monitor",
                style = MaterialTheme.typography.headlineLarge,
                color = BrandBlack
            )
            Text(
                text = "${filteredRides.size} of ${rides.size} ride${if (rides.size == 1) "" else "s"} shown",
                style = MaterialTheme.typography.bodySmall,
                color = BrandMuted
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search Rider, Captain, ID, location…") },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search rides",
                        tint = BrandBlack
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = BrandMuted
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandBlack,
                    unfocusedBorderColor = OutlineLight,
                    focusedContainerColor = SurfaceCard,
                    unfocusedContainerColor = SurfaceCard
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_rides_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Scrollable Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminRideFilter.entries.forEach { option ->
                    val selected = filter == option
                    Surface(
                        onClick = { onFilterSelect(option) },
                        shape = RoundedCornerShape(50),
                        color = if (selected) BrandBlack else SurfaceCard,
                        modifier = Modifier
                            .border(
                                width = 1.dp,
                                color = if (selected) BrandBlack else OutlineLight,
                                shape = RoundedCornerShape(50)
                            )
                            .testTag("admin_ride_filter_${option.name.lowercase()}")
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) BrandYellow else BrandBlack,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredRides.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No rides match this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BrandMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(filteredRides, key = { it.id }) { ride ->
                        AdminRideMonitorCard(
                            ride = ride,
                            onCancelClick = { onCancelRideRequest(ride) },
                            onVerifyPayment = { onVerifyRidePayment(ride.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRideMonitorCard(
    ride: RideEntity,
    onCancelClick: () -> Unit,
    onVerifyPayment: () -> Unit
) {
    val canCancel = ride.rideStatus() == RideStatus.SEARCHING ||
        ride.rideStatus() == RideStatus.ACCEPTED ||
        ride.rideStatus() == RideStatus.IN_PROGRESS

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (canCancel) 1.5.dp else 1.dp,
                color = if (canCancel) BrandYellow else OutlineLight,
                shape = RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonoBadge(
                        text = ride.id,
                        backgroundColor = BrandBlack,
                        textColor = BrandYellow
                    )
                    Text(
                        text = ride.vehicle().displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandBlack
                    )
                }
                StatusPill(status = ride.rideStatus())
            }

            RouteTimelineSummary(
                pickup = ride.pickupName,
                dropoff = ride.dropoffName
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("RIDER", style = MaterialTheme.typography.labelSmall, color = BrandMuted)
                    Text(
                        text = ride.riderName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandBlack
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("CAPTAIN", style = MaterialTheme.typography.labelSmall, color = BrandMuted)
                    Text(
                        text = ride.captainName ?: "Unassigned",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (ride.captainName != null) BrandBlack else BrandMuted
                    )
                }
            }

            if (ride.rideStatus() != RideStatus.CANCELLED) {
                PaymentVerificationBadgeRow(
                    ride = ride,
                    onVerifyPayment = onVerifyPayment,
                    testTagPrefix = "admin_verify_payment"
                )
            }

            HorizontalDivider(color = OutlineLight)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "₹${ride.fareAmount} · ${String.format(Locale.US, "%.1f km", ride.distanceKm)} · ${ride.payment().label}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandBlack
                    )
                    Text(
                        text = formatTimestamp(ride.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandMuted
                    )
                }

                if (canCancel) {
                    OutlinedButton(
                        onClick = onCancelClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_cancel_ride_${ride.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cancel,
                            contentDescription = "Cancel ride",
                            tint = StatusRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusRed
                        )
                    }
                }
            }
        }
    }
}
