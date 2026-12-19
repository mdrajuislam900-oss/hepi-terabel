package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.RideEntity
import com.example.data.model.RideStatus
import com.example.data.local.WithdrawalEntity
import com.example.data.model.CaptainWalletBreakdown
import com.example.data.model.PaymentMethod
import com.example.ui.CaptainDashboardStats
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.MonoBadge
import com.example.ui.components.RouteTimelineSummary
import com.example.ui.components.StatusPill
import com.example.ui.components.formatOnlineDuration
import com.example.ui.components.icon
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandBlackElevated
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedSoft
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePage
import com.example.ui.theme.SurfaceVariantLight
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import com.example.data.model.Landmark
import com.example.data.model.VehicleType
import com.example.data.model.haversineDistanceKm
import com.example.ui.IncomingRideRequest
import com.example.ui.components.InteractiveMockMap
import com.example.util.hasLocationPermission
import com.example.util.observeLiveLocationUpdates
import com.example.util.openGoogleMapsNavigation
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CaptainDashboardScreen(
    isOnline: Boolean,
    isBlocked: Boolean,
    vehicleType: VehicleType = VehicleType.BIKE,
    stats: CaptainDashboardStats,
    wallet: CaptainWalletBreakdown,
    commissionPercent: Double,
    recentWithdrawals: List<WithdrawalEntity>,
    activeRide: RideEntity?,
    incomingRequests: List<IncomingRideRequest>,
    otpInput: String,
    otpError: String?,
    onToggleOnline: (Boolean) -> Unit,
    onUpdateCaptainLiveLocation: (Double, Double) -> Unit = { _, _ -> },
    onUpdateRideLiveLocation: (String, Double, Double) -> Unit = { _, _, _ -> },
    onRequestWithdrawal: (
        amount: Double,
        payoutMethod: String,
        upiId: String,
        bankAccount: String,
        bankIfsc: String,
        bankHolder: String
    ) -> String?,
    onAcceptRide: (String) -> Unit,
    onRejectRide: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onStartRideWithOtp: (String) -> Unit,
    onCompleteRide: (String, Int) -> Unit,
    onCancelRide: (String) -> Unit,
    onVerifyRidePayment: (String) -> Unit = {},
    onCreateDemoRequest: () -> Unit,
    onCallRider: (String, String) -> Unit,
    onLogoSecretTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var cancelTargetId by remember { mutableStateOf<String?>(null) }

    val statusDotColor by animateColorAsState(
        targetValue = if (isOnline) StatusGreen else BrandMuted,
        animationSpec = tween(250),
        label = "online_dot"
    )

    val captainActiveRide = activeRide?.takeIf {
        it.rideStatus() == RideStatus.ACCEPTED || it.rideStatus() == RideStatus.IN_PROGRESS
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(isOnline, isBlocked) {
        if (isOnline && !isBlocked && !hasLocationPermission(context)) {
            gpsPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Continuous live GPS tracking while Captain is Online or on an active ride
    val trackedRideId = captainActiveRide?.id
    LaunchedEffect(isOnline, isBlocked, trackedRideId) {
        if ((isOnline && !isBlocked) || trackedRideId != null) {
            if (hasLocationPermission(context)) {
                observeLiveLocationUpdates(context, minTimeMs = 4000L, minDistanceM = 8f).collect { loc ->
                    if (trackedRideId != null) {
                        onUpdateRideLiveLocation(trackedRideId, loc.latitude, loc.longitude)
                    } else {
                        onUpdateCaptainLiveLocation(loc.latitude, loc.longitude)
                    }
                }
            }
        }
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
            // Bold Black Header with Prominent Online / Offline Toggle
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = BrandBlack
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BrandLogoMark(
                            darkText = false,
                            compact = true,
                            onSecretMultiTap = onLogoSecretTap
                        )

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BrandBlackElevated,
                            modifier = Modifier.testTag("captain_vehicle_type_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = vehicleType.icon(),
                                    contentDescription = vehicleType.displayName,
                                    tint = BrandYellow,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = vehicleType.displayName.substringBefore(" ").uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandYellow
                                )
                            }
                        }
                    }

                    // Prominent Online / Offline Switch Row
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = BrandBlackElevated
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(statusDotColor)
                                )
                                Column {
                                    Text(
                                        text = if (isOnline) "You are ONLINE" else "You are OFFLINE",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isOnline) BrandYellow else Color.White
                                    )
                                    Text(
                                        text = if (isOnline) "Accepting nearby rides" else "Switch on to earn today",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                }
                            }
                            Switch(
                                checked = isOnline && !isBlocked,
                                enabled = !isBlocked,
                                onCheckedChange = onToggleOnline,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = BrandBlack,
                                    checkedTrackColor = BrandYellow,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = BrandMuted
                                ),
                                modifier = Modifier.testTag("captain_online_switch")
                            )
                        }
                    }
                }
            }

            // Today's Summary Cards Row
            Text(
                text = "Today's Summary",
                style = MaterialTheme.typography.titleMedium,
                color = BrandBlack
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatCard(
                    label = "Earnings",
                    value = "₹${stats.totalEarningsToday}",
                    icon = Icons.Rounded.CurrencyRupee,
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatCard(
                    label = "Rides",
                    value = "${stats.completedRidesToday}",
                    icon = Icons.Rounded.Route,
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatCard(
                    label = "Online",
                    value = formatOnlineDuration(stats.onlineMillisToday),
                    icon = Icons.Rounded.Schedule,
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
            }

            // Cash vs UPI Earnings Breakdown & Withdraw Money Wallet
            CaptainWalletBreakdownCard(
                wallet = wallet,
                commissionPercent = commissionPercent,
                recentWithdrawals = recentWithdrawals,
                onRequestWithdrawal = onRequestWithdrawal
            )

            // Body Content based on Blocked / Online / Active Ride / Incoming Requests
            when {
                isBlocked -> {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, StatusRed.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
                        shape = RoundedCornerShape(24.dp),
                        color = StatusRedSoft
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(StatusRed.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = "Captain account blocked",
                                    tint = StatusRed,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = "Account Blocked by Admin",
                                style = MaterialTheme.typography.titleLarge,
                                color = StatusRed,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "You cannot go Online or accept rides until an Admin approves your account again.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BrandBlack.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                captainActiveRide != null -> {
                    CaptainActiveRideCard(
                        ride = captainActiveRide,
                        otpInput = otpInput,
                        otpError = otpError,
                        onOtpChange = onOtpChange,
                        onStartRide = { onStartRideWithOtp(captainActiveRide.id) },
                        onCompleteRide = {
                            onCompleteRide(captainActiveRide.id, captainActiveRide.fareAmount)
                        },
                        onCancelRide = { cancelTargetId = captainActiveRide.id },
                        onVerifyPayment = { onVerifyRidePayment(captainActiveRide.id) },
                        onCallRider = {
                            onCallRider(captainActiveRide.riderName, captainActiveRide.riderPhone)
                        }
                    )
                }

                !isOnline -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = SurfaceCard,
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceVariantLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PowerSettingsNew,
                                    contentDescription = "Offline status",
                                    tint = BrandMuted,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.captain_offline_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = BrandBlack,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.captain_offline_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = BrandMuted,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { onToggleOnline(true) },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandYellow,
                                    contentColor = BrandBlack
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("go_online_button")
                            ) {
                                Text(
                                    text = "Go Online Now",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                incomingRequests.isNotEmpty() -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Nearby ${vehicleType.displayName.substringBefore(" ")} Requests (${incomingRequests.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandBlack
                        )
                    }

                    incomingRequests.forEach { matched ->
                        IncomingRequestCard(
                            ride = matched.ride,
                            pickupDistanceKm = matched.pickupDistanceKm,
                            onAccept = { onAcceptRide(matched.ride.id) },
                            onReject = { onRejectRide(matched.ride.id) }
                        )
                    }
                }

                else -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = SurfaceCard,
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(BrandYellowSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TwoWheeler,
                                    contentDescription = "Scanning for requests",
                                    tint = BrandBlack,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.captain_waiting_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = BrandBlack,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.captain_waiting_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = BrandMuted,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = onCreateDemoRequest,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("simulate_request_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddCircleOutline,
                                    contentDescription = null,
                                    tint = BrandBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Simulate Incoming Request",
                                    color = BrandBlack,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    cancelTargetId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { cancelTargetId = null },
            containerColor = SurfaceCard,
            title = { Text("Cancel active ride?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "The ride will be moved to Ride History as Cancelled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        cancelTargetId = null
                        onCancelRide(targetId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Cancel Ride")
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTargetId = null }) {
                    Text("Keep", color = BrandBlack)
                }
            }
        )
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = if (highlight) BrandYellow else SurfaceCard,
        shadowElevation = if (highlight) 3.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (highlight) BrandBlack else SurfaceVariantLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (highlight) BrandYellow else BrandBlack,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = BrandBlack,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) BrandBlack.copy(alpha = 0.78f) else BrandMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun IncomingRequestCard(
    ride: RideEntity,
    pickupDistanceKm: Double?,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, BrandYellow, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BrandYellow
                    ) {
                        Text(
                            text = if (ride.isSimulated) "NEARBY REQUEST" else "LIVE REQUEST",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    if (pickupDistanceKm != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BrandBlack
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f km away", pickupDistanceKm),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrandYellow,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "₹${ride.fareAmount}",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandBlack
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceVariantLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ride.vehicle().icon(),
                        contentDescription = ride.vehicle().displayName,
                        tint = BrandBlack,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${ride.vehicle().displayName} · ${String.format(Locale.US, "%.1f km", ride.distanceKm)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = BrandBlack
                    )
                    Text(
                        text = "Rider: ${ride.riderName} · ${ride.payment().label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted
                    )
                }
            }

            RouteTimelineSummary(
                pickup = ride.pickupName,
                dropoff = ride.dropoffName
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("reject_ride_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = StatusRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_reject_ride),
                        color = StatusRed,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Button(
                    onClick = onAccept,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlack,
                        contentColor = BrandYellow
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("accept_ride_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_accept_ride),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CaptainActiveRideCard(
    ride: RideEntity,
    otpInput: String,
    otpError: String?,
    onOtpChange: (String) -> Unit,
    onStartRide: () -> Unit,
    onCompleteRide: () -> Unit,
    onCancelRide: () -> Unit,
    onVerifyPayment: () -> Unit,
    onCallRider: () -> Unit
) {
    val isInProgress = ride.rideStatus() == RideStatus.IN_PROGRESS

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceCard,
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(status = ride.rideStatus())
                Text(
                    text = "₹${ride.fareAmount} · ${ride.payment().label}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandBlack
                )
            }

            // Rider Contact Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(BrandYellow),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ride.riderName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = BrandBlack
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ride.riderName,
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandBlack
                    )
                    Text(
                        text = buildString {
                            append(ride.vehicle().displayName)
                            append(" · ")
                            append(String.format(Locale.US, "%.1f km", ride.distanceKm))
                            if (ride.riderPhone.isNotBlank()) {
                                append(" · ")
                                append(ride.riderPhone)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted
                    )
                }
                IconButton(
                    onClick = onCallRider,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(StatusGreenSoft)
                        .testTag("captain_call_rider_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Call ${ride.riderName}",
                        tint = StatusGreen
                    )
                }
            }

            RouteTimelineSummary(
                pickup = ride.pickupName,
                dropoff = ride.dropoffName
            )

            // Compact Live GPS Tracking Map Card
            val hasLiveTracking = (ride.captainLiveLat != null && ride.captainLiveLng != null) ||
                (ride.riderLiveLat != null && ride.riderLiveLng != null)
            val pickupLm = Landmark("cap_p", ride.pickupName, "", ride.pickupX, ride.pickupY, ride.pickupLat, ride.pickupLng)
            val dropLm = Landmark("cap_d", ride.dropoffName, "", ride.dropoffX, ride.dropoffY, ride.dropoffLat, ride.dropoffLng)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, OutlineLight, RoundedCornerShape(18.dp))
            ) {
                InteractiveMockMap(
                    pickup = pickupLm,
                    dropoff = dropLm,
                    rideStatus = ride.rideStatus(),
                    onLandmarkTap = {},
                    captainLiveLat = ride.captainLiveLat,
                    captainLiveLng = ride.captainLiveLng,
                    riderLiveLat = ride.riderLiveLat,
                    riderLiveLng = ride.riderLiveLng,
                    vehicleType = ride.vehicle(),
                    isLiveGpsActive = hasLiveTracking,
                    modifier = Modifier.fillMaxSize()
                )
                if (ride.captainLiveLat != null && ride.captainLiveLng != null) {
                    val targetLat = if (isInProgress) ride.dropoffLat else ride.pickupLat
                    val targetLng = if (isInProgress) ride.dropoffLng else ride.pickupLng
                    val distKm = haversineDistanceKm(ride.captainLiveLat, ride.captainLiveLng, targetLat, targetLng)
                    val etaMin = (distKm * 2.6).roundToInt().coerceAtLeast(1)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BrandBlack.copy(alpha = 0.88f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, bottom = 10.dp)
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f km · ~%d min", distKm, etaMin),
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandYellow,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Prominent Google Maps Navigation Button (pickup when accepted, drop-off when ongoing)
            val navContext = LocalContext.current
            Button(
                onClick = {
                    val destLat = if (isInProgress) ride.dropoffLat else ride.pickupLat
                    val destLng = if (isInProgress) ride.dropoffLng else ride.pickupLng
                    openGoogleMapsNavigation(
                        context = navContext,
                        destLat = destLat,
                        destLng = destLng
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isInProgress) BrandBlack else BrandYellow,
                    contentColor = if (isInProgress) BrandYellow else BrandBlack
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("captain_navigate_maps_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = "Navigate in Google Maps",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isInProgress) {
                        "Navigate in Google Maps"
                    } else {
                        "Navigate to Pickup · Google Maps"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // One-click Payment Confirmation (CASH & UPI) — shows UTR if submitted
            PaymentVerificationBadgeRow(
                ride = ride,
                onVerifyPayment = onVerifyPayment,
                testTagPrefix = "captain_verify_payment"
            )

            if (!isInProgress) {
                // Ask Captain for Rider's 4-digit OTP to Start Ride
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = BrandYellowSoft
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Enter Rider's 4-digit Start OTP",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrandBlack
                            )
                            if (ride.isSimulated) {
                                MonoBadge(
                                    text = "OTP: ${ride.otp}",
                                    backgroundColor = BrandBlack,
                                    textColor = BrandYellow
                                )
                            }
                        }

                        OutlinedTextField(
                            value = otpInput,
                            onValueChange = onOtpChange,
                            placeholder = {
                                Text(
                                    text = "● ● ● ●",
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center,
                                    color = OutlineLight
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                letterSpacing = 12.sp,
                                textAlign = TextAlign.Center,
                                color = BrandBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandBlack,
                                unfocusedBorderColor = OutlineLight,
                                focusedContainerColor = SurfaceCard,
                                unfocusedContainerColor = SurfaceCard
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("captain_otp_input")
                        )

                        otpError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusRed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = onStartRide,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandBlack,
                                contentColor = BrandYellow
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("captain_start_ride_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.btn_start_ride),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            } else {
                // Ride Started -> Complete Ride only after paymentStatus is marked "paid"
                val isPaid = ride.isPaymentPaid()
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onCompleteRide,
                        enabled = isPaid,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandYellow,
                            contentColor = BrandBlack,
                            disabledContainerColor = SurfaceVariantLight,
                            disabledContentColor = BrandMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("captain_complete_ride_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isPaid) {
                                "${stringResource(R.string.btn_complete_ride)}  ·  +₹${ride.fareAmount}"
                            } else {
                                "Confirm Payment First to Complete"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (!isPaid) {
                        Text(
                            text = "Tap \"Confirm ${if (ride.payment() == PaymentMethod.CASH) "Cash" else "UPI"} Received ✓\" above to update earnings & commission.",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            TextButton(
                onClick = onCancelRide,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("captain_cancel_ride_button")
            ) {
                Text(
                    text = stringResource(R.string.btn_cancel_ride),
                    color = StatusRed,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
