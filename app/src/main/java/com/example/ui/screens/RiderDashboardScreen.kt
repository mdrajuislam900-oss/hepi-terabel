package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SportsMotorsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.RideEntity
import com.example.data.model.DEFAULT_LANDMARKS
import com.example.data.model.FareRate
import com.example.data.model.Landmark
import com.example.data.model.PaymentMethod
import com.example.data.model.RideStatus
import com.example.data.model.VehicleType
import com.example.ui.BookingDraft
import com.example.ui.LocationField
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.InteractiveMockMap
import com.example.ui.components.MonoBadge
import com.example.ui.components.OtpDigitDisplay
import com.example.ui.components.RouteTimelineSummary
import com.example.ui.components.StatusPill
import com.example.ui.components.icon
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowDeep
import com.example.ui.theme.BrandYellowSoft
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePage
import com.example.ui.theme.SurfaceVariantLight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.model.haversineDistanceKm
import com.example.util.GpsLocationResult
import com.example.util.hasLocationPermission
import com.example.util.observeLiveLocationUpdates
import com.example.util.openGoogleMapsNavigation
import com.example.util.requestFreshCurrentLocation
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun RiderDashboardScreen(
    bookingDraft: BookingDraft,
    fareRates: Map<VehicleType, FareRate>,
    activeRide: RideEntity?,
    adminUpiId: String = "",
    merchantName: String = "Hepi Terabel",
    placeSuggestions: List<Landmark> = emptyList(),
    isSearchingPlaces: Boolean = false,
    isFetchingGps: Boolean = false,
    onPickupChange: (String) -> Unit,
    onDropoffChange: (String) -> Unit,
    onActiveFieldChange: (LocationField) -> Unit,
    onPickLandmark: (Landmark) -> Unit,
    onUseGpsLocation: (Double, Double) -> Unit = { _, _ -> },
    onSetFetchingGps: (Boolean) -> Unit = {},
    onUpdateRiderLiveLocation: (String, Double, Double) -> Unit = { _, _, _ -> },
    onLocationMessage: (String) -> Unit = {},
    onSwapLocations: () -> Unit,
    onSelectVehicle: (VehicleType) -> Unit,
    onSelectPayment: (PaymentMethod) -> Unit,
    onUpdateRidePaymentMethod: (String, PaymentMethod) -> Unit = { _, _ -> },
    onBookRide: () -> Unit,
    onSubmitUtr: (String, String) -> String? = { _, _ -> null },
    onMatchDemoCaptain: (String) -> Unit,
    onCancelRide: (String) -> Unit,
    onCompleteRide: (String, Int) -> Unit,
    onCallCaptain: (String, String) -> Unit,
    onLogoSecretTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCancelConfirm by remember { mutableStateOf(false) }

    val triggerFreshGpsFix: () -> Unit = {
        scope.launch {
            onSetFetchingGps(true)
            when (val result = requestFreshCurrentLocation(context)) {
                is GpsLocationResult.Success -> {
                    onUseGpsLocation(result.location.latitude, result.location.longitude)
                }
                GpsLocationResult.PermissionDenied -> {
                    onSetFetchingGps(false)
                    onLocationMessage("Location permission denied. You can search any place manually.")
                }
                GpsLocationResult.GpsDisabled -> {
                    onSetFetchingGps(false)
                    onLocationMessage("GPS / Location is turned off. Enable Location in device settings and retry.")
                }
                GpsLocationResult.Timeout -> {
                    onSetFetchingGps(false)
                    onLocationMessage("Timed out getting GPS signal. Move outdoors or search manually.")
                }
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            triggerFreshGpsFix()
        } else {
            onLocationMessage("Location permission denied. You can search any place manually.")
        }
    }

    val handleUseGpsClick: () -> Unit = {
        if (hasLocationPermission(context)) {
            triggerFreshGpsFix()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Continuous real-time Rider GPS streaming during active ride
    val trackedRideId = activeRide?.takeIf {
        it.rideStatus() == RideStatus.ACCEPTED || it.rideStatus() == RideStatus.IN_PROGRESS
    }?.id
    LaunchedEffect(trackedRideId) {
        if (trackedRideId != null && hasLocationPermission(context)) {
            observeLiveLocationUpdates(context, minTimeMs = 4000L, minDistanceM = 8f).collect { loc ->
                onUpdateRiderLiveLocation(trackedRideId, loc.latitude, loc.longitude)
            }
        }
    }

    val mapPickup = if (activeRide != null) {
        Landmark(
            id = "active_p",
            name = activeRide.pickupName,
            area = "",
            mapX = activeRide.pickupX,
            mapY = activeRide.pickupY,
            lat = activeRide.pickupLat,
            lng = activeRide.pickupLng
        )
    } else bookingDraft.pickupLandmark

    val mapDropoff = if (activeRide != null) {
        Landmark(
            id = "active_d",
            name = activeRide.dropoffName,
            area = "",
            mapX = activeRide.dropoffX,
            mapY = activeRide.dropoffY,
            lat = activeRide.dropoffLat,
            lng = activeRide.dropoffLng
        )
    } else bookingDraft.dropoffLandmark

    val isLiveTrackingActive = activeRide != null &&
        (activeRide.rideStatus() == RideStatus.ACCEPTED || activeRide.rideStatus() == RideStatus.IN_PROGRESS) &&
        ((activeRide.captainLiveLat != null && activeRide.captainLiveLng != null) ||
            (activeRide.riderLiveLat != null && activeRide.riderLiveLng != null))

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SurfacePage)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Interactive Live Map with Floating Brand & Rider Role Pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(265.dp)
        ) {
            InteractiveMockMap(
                pickup = mapPickup,
                dropoff = mapDropoff,
                rideStatus = activeRide?.rideStatus(),
                onLandmarkTap = { lm ->
                    if (activeRide == null) onPickLandmark(lm)
                },
                captainLiveLat = activeRide?.captainLiveLat,
                captainLiveLng = activeRide?.captainLiveLng,
                riderLiveLat = activeRide?.riderLiveLat,
                riderLiveLng = activeRide?.riderLiveLng,
                vehicleType = activeRide?.vehicle() ?: bookingDraft.selectedVehicle,
                isLiveGpsActive = isLiveTrackingActive,
                modifier = Modifier.fillMaxSize()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard.copy(alpha = 0.95f),
                    shadowElevation = 4.dp
                ) {
                    BrandLogoMark(
                        compact = true,
                        onSecretMultiTap = onLogoSecretTap,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = BrandBlack,
                    shadowElevation = 4.dp,
                    modifier = Modifier.testTag("rider_role_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TripOrigin,
                            contentDescription = "Rider Account",
                            tint = BrandYellow,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "RIDER",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }

            // Floating distance pill on map bottom-left
            val displayDistance = activeRide?.distanceKm ?: bookingDraft.distanceKm
            Surface(
                shape = RoundedCornerShape(50),
                color = BrandBlack.copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 36.dp)
            ) {
                Text(
                    text = String.format(Locale.US, "%.1f km trip", displayDistance),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandYellow,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Overlapping Rounded Sheet Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .offset(y = (-24).dp),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = SurfacePage
        ) {
            AnimatedContent(
                targetState = activeRide?.rideStatus(),
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                },
                label = "rider_state"
            ) { status ->
                when (status) {
                    null -> BookingFormContent(
                        draft = bookingDraft,
                        fareRates = fareRates,
                        adminUpiId = adminUpiId,
                        merchantName = merchantName,
                        placeSuggestions = placeSuggestions,
                        isSearchingPlaces = isSearchingPlaces,
                        isFetchingGps = isFetchingGps,
                        onPickupChange = onPickupChange,
                        onDropoffChange = onDropoffChange,
                        onActiveFieldChange = onActiveFieldChange,
                        onPickLandmark = onPickLandmark,
                        onUseGpsClick = handleUseGpsClick,
                        onSwapLocations = onSwapLocations,
                        onSelectVehicle = onSelectVehicle,
                        onSelectPayment = onSelectPayment,
                        onBookRide = onBookRide
                    )

                    RideStatus.SEARCHING -> activeRide?.let { ride ->
                        SearchingCaptainCard(
                            ride = ride,
                            adminUpiId = adminUpiId,
                            merchantName = merchantName,
                            onSelectPayment = { method -> onUpdateRidePaymentMethod(ride.id, method) },
                            onSubmitUtr = { utr -> onSubmitUtr(ride.id, utr) },
                            onMatchNow = { onMatchDemoCaptain(ride.id) },
                            onCancel = { showCancelConfirm = true }
                        )
                    }

                    RideStatus.ACCEPTED, RideStatus.IN_PROGRESS -> activeRide?.let { ride ->
                        ConfirmedRideCard(
                            ride = ride,
                            adminUpiId = adminUpiId,
                            merchantName = merchantName,
                            onSubmitUtr = { utr -> onSubmitUtr(ride.id, utr) },
                            onCallCaptain = {
                                onCallCaptain(
                                    ride.captainName ?: "Captain",
                                    ride.captainPhone.orEmpty()
                                )
                            },
                            onCancel = { showCancelConfirm = true },
                            onComplete = { onCompleteRide(ride.id, ride.fareAmount) }
                        )
                    }

                    else -> BookingFormContent(
                        draft = bookingDraft,
                        fareRates = fareRates,
                        adminUpiId = adminUpiId,
                        merchantName = merchantName,
                        placeSuggestions = placeSuggestions,
                        isSearchingPlaces = isSearchingPlaces,
                        isFetchingGps = isFetchingGps,
                        onPickupChange = onPickupChange,
                        onDropoffChange = onDropoffChange,
                        onActiveFieldChange = onActiveFieldChange,
                        onPickLandmark = onPickLandmark,
                        onUseGpsClick = handleUseGpsClick,
                        onSwapLocations = onSwapLocations,
                        onSelectVehicle = onSelectVehicle,
                        onSelectPayment = onSelectPayment,
                        onBookRide = onBookRide
                    )
                }
            }
        }
    }

    if (showCancelConfirm && activeRide != null) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            containerColor = SurfaceCard,
            title = {
                Text(
                    text = "Cancel this ride?",
                    style = MaterialTheme.typography.titleLarge,
                    color = BrandBlack
                )
            },
            text = {
                Text(
                    text = "No cancellation fee applies in demo mode. Your ride request will be marked Cancelled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelConfirm = false
                        onCancelRide(activeRide.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_cancel_ride_button")
                ) {
                    Text("Yes, Cancel")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) {
                    Text("Keep Ride", color = BrandBlack)
                }
            }
        )
    }
}

@Composable
private fun BookingFormContent(
    draft: BookingDraft,
    fareRates: Map<VehicleType, FareRate>,
    adminUpiId: String,
    merchantName: String,
    placeSuggestions: List<Landmark>,
    isSearchingPlaces: Boolean,
    isFetchingGps: Boolean,
    onPickupChange: (String) -> Unit,
    onDropoffChange: (String) -> Unit,
    onActiveFieldChange: (LocationField) -> Unit,
    onPickLandmark: (Landmark) -> Unit,
    onUseGpsClick: () -> Unit,
    onSwapLocations: () -> Unit,
    onSelectVehicle: (VehicleType) -> Unit,
    onSelectPayment: (PaymentMethod) -> Unit,
    onBookRide: () -> Unit
) {
    val distanceKm = draft.distanceKm
    val selectedRate = fareRates[draft.selectedVehicle] ?: draft.selectedVehicle.defaultFareRate()
    val selectedFare = draft.selectedVehicle.calculateFare(distanceKm, selectedRate)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Pickup & Drop-off Card with Swap Button
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = SurfaceCard,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = draft.pickupText,
                            onValueChange = onPickupChange,
                            label = { Text(stringResource(R.string.pickup_label)) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.TripOrigin,
                                    contentDescription = "Pickup icon",
                                    tint = BrandYellowDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandBlack,
                                unfocusedBorderColor = OutlineLight,
                                focusedContainerColor = SurfaceVariantLight.copy(alpha = 0.45f),
                                unfocusedContainerColor = SurfaceVariantLight.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) onActiveFieldChange(LocationField.PICKUP) }
                                .testTag("pickup_input")
                        )

                        OutlinedTextField(
                            value = draft.dropoffText,
                            onValueChange = onDropoffChange,
                            label = { Text(stringResource(R.string.dropoff_label)) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = "Drop-off icon",
                                    tint = BrandBlack,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandBlack,
                                unfocusedBorderColor = OutlineLight,
                                focusedContainerColor = SurfaceVariantLight.copy(alpha = 0.45f),
                                unfocusedContainerColor = SurfaceVariantLight.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) onActiveFieldChange(LocationField.DROPOFF) }
                                .testTag("dropoff_input")
                        )
                    }

                    // 48dp accessible Swap button
                    IconButton(
                        onClick = onSwapLocations,
                        modifier = Modifier
                            .shadow(2.dp, CircleShape)
                            .clip(CircleShape)
                            .background(BrandYellow)
                            .testTag("swap_locations_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = stringResource(R.string.swap_locations_desc),
                            tint = BrandBlack,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Use My Current GPS Location Button
                Surface(
                    onClick = { if (!isFetchingGps) onUseGpsClick() },
                    shape = RoundedCornerShape(14.dp),
                    color = BrandYellowSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .border(1.dp, BrandYellowDeep, RoundedCornerShape(14.dp))
                        .testTag("use_gps_location_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isFetchingGps) {
                            CircularProgressIndicator(
                                color = BrandBlack,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = "Use current GPS location",
                                tint = BrandBlack,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isFetchingGps) "Getting GPS location…" else "Use My Current GPS Location",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrandBlack
                        )
                    }
                }

                // Nominatim OpenStreetMap Place Search Suggestions Dropdown
                if (isSearchingPlaces || placeSuggestions.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, OutlineLight, RoundedCornerShape(14.dp))
                            .testTag("place_suggestions_list")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SurfaceVariantLight.copy(alpha = 0.6f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (draft.activeField == LocationField.PICKUP) {
                                        "Suggestions for Pickup"
                                    } else {
                                        "Suggestions for Drop-off"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandMuted
                                )
                                if (isSearchingPlaces) {
                                    CircularProgressIndicator(
                                        color = BrandBlack,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            placeSuggestions.forEachIndexed { idx, lm ->
                                if (idx > 0) HorizontalDivider(color = OutlineLight)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onPickLandmark(lm) }
                                        .padding(horizontal = 12.dp, vertical = 12.dp)
                                        .testTag("place_suggestion_$idx"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = BrandYellowDeep,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = lm.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = BrandBlack,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (lm.area.isNotBlank()) {
                                            Text(
                                                text = lm.area,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BrandMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Suggested Landmarks Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DEFAULT_LANDMARKS.forEach { landmark ->
                        val isUsed = draft.pickupText.equals(landmark.name, ignoreCase = true) ||
                            draft.dropoffText.equals(landmark.name, ignoreCase = true)
                        Surface(
                            onClick = { onPickLandmark(landmark) },
                            shape = RoundedCornerShape(50),
                            color = if (isUsed) BrandYellowSoft else SurfaceVariantLight,
                            modifier = Modifier
                                .border(
                                    width = 1.dp,
                                    color = if (isUsed) BrandYellowDeep else OutlineLight,
                                    shape = RoundedCornerShape(50)
                                )
                        ) {
                            Text(
                                text = landmark.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = BrandBlack,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Vehicle Selection Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Choose your ride",
                    style = MaterialTheme.typography.titleMedium,
                    color = BrandBlack
                )
                Text(
                    text = String.format(Locale.US, "Est. %.1f km", distanceKm),
                    style = MaterialTheme.typography.labelMedium,
                    color = BrandMuted
                )
            }

            VehicleType.entries.forEach { vehicle ->
                val rate = fareRates[vehicle] ?: vehicle.defaultFareRate()
                val fare = vehicle.calculateFare(distanceKm, rate)
                val eta = vehicle.estimateEtaMinutes(distanceKm)
                val selected = draft.selectedVehicle == vehicle

                VehicleOptionCard(
                    vehicle = vehicle,
                    fareRate = rate,
                    distanceKm = distanceKm,
                    fare = fare,
                    etaMinutes = eta,
                    selected = selected,
                    onClick = { onSelectVehicle(vehicle) },
                    modifier = Modifier.testTag("vehicle_card_${vehicle.name.lowercase()}")
                )
            }
        }

        // Payment Method Selector (Cash or UPI)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Payment Method",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = BrandBlack
            )
            PaymentMethodToggleRow(
                selectedMethod = draft.paymentMethod,
                onSelect = onSelectPayment,
                testTagPrefix = "payment"
            )
            if (draft.paymentMethod == PaymentMethod.CASH) {
                CashPaymentInfoBanner(fareAmount = selectedFare)
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandYellowSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BrandYellow, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "UPI payment selected",
                            tint = BrandBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "UPI selected · Scan QR & pay ₹$selectedFare after tapping Book Ride",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandBlack
                        )
                    }
                }
            }
        }

        // Primary Book Ride CTA
        Button(
            onClick = onBookRide,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandYellow,
                contentColor = BrandBlack
            ),
            contentPadding = PaddingValues(vertical = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .shadow(4.dp, RoundedCornerShape(18.dp))
                .testTag("book_ride_button")
        ) {
            Text(
                text = "Book ${draft.selectedVehicle.displayName}  ·  ₹$selectedFare",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = BrandBlack
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun VehicleOptionCard(
    vehicle: VehicleType,
    fareRate: FareRate,
    distanceKm: Double,
    fare: Int,
    etaMinutes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) BrandBlack else OutlineLight,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick),
        color = if (selected) BrandYellowSoft else SurfaceCard,
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) BrandYellow else SurfaceVariantLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = vehicle.icon(),
                    contentDescription = vehicle.displayName,
                    tint = BrandBlack,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = vehicle.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandBlack
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) BrandBlack else SurfaceVariantLight
                    ) {
                        Text(
                            text = "${etaMinutes}m away",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) BrandYellow else BrandMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${vehicle.formulaText(fareRate)} · ${String.format(Locale.US, "%.1f km", distanceKm)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₹$fare",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandBlack
                )
                Text(
                    text = vehicle.seats,
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandMuted
                )
            }
        }
    }
}

@Composable
private fun PaymentMethodToggleRow(
    selectedMethod: PaymentMethod,
    onSelect: (PaymentMethod) -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PaymentMethod.entries.forEach { method ->
            val selected = selectedMethod == method
            val isCash = method == PaymentMethod.CASH
            Surface(
                onClick = { onSelect(method) },
                shape = RoundedCornerShape(16.dp),
                color = if (selected) BrandBlack else SurfaceCard,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) BrandYellow else OutlineLight,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .testTag("${testTagPrefix}_${method.name.lowercase()}_chip")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isCash) {
                            Icons.Rounded.Payments
                        } else {
                            Icons.Rounded.QrCode2
                        },
                        contentDescription = if (isCash) "Select Cash payment" else "Select UPI payment",
                        tint = if (selected) BrandYellow else BrandBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = method.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else BrandBlack
                    )
                }
            }
        }
    }
}

@Composable
private fun CashPaymentInfoBanner(
    fareAmount: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StatusGreenSoft,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, StatusGreen.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .testTag("searching_cash_info_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Payments,
                contentDescription = "Cash payment",
                tint = StatusGreen,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "Pay ₹$fareAmount in Cash to Captain after ride",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = BrandBlack
            )
        }
    }
}

@Composable
private fun SearchingCaptainCard(
    ride: RideEntity,
    adminUpiId: String,
    merchantName: String,
    onSelectPayment: (PaymentMethod) -> Unit,
    onSubmitUtr: (String) -> String?,
    onMatchNow: () -> Unit,
    onCancel: () -> Unit
) {
    var selectedPayment by remember(ride.id) { mutableStateOf(ride.payment()) }
    // Keep UPI QR, UPI ID, and UTR box hidden initially when searching begins
    var showUpiPanel by remember(ride.id) { mutableStateOf(false) }

    val pulse = rememberInfiniteTransition(label = "searching_badge")
    val scale by pulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceCard,
            shadowElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(BrandYellow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radar,
                        contentDescription = "Searching for nearby Captains",
                        tint = BrandBlack,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.searching_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = BrandBlack
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.searching_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted
                    )
                }

                RouteTimelineSummary(
                    pickup = ride.pickupName,
                    dropoff = ride.dropoffName
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = ride.vehicle().icon(),
                            contentDescription = null,
                            tint = BrandBlack,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${ride.vehicle().displayName} · ${selectedPayment.label}",
                            style = MaterialTheme.typography.titleSmall,
                            color = BrandBlack
                        )
                    }
                    Text(
                        text = "₹${ride.fareAmount}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrandBlack
                    )
                }

                // Clear Payment Method Selection Section (Cash vs UPI)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Payment Method",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack
                    )

                    PaymentMethodToggleRow(
                        selectedMethod = selectedPayment,
                        onSelect = { method ->
                            selectedPayment = method
                            showUpiPanel = (method == PaymentMethod.UPI)
                            onSelectPayment(method)
                        },
                        testTagPrefix = "searching_payment"
                    )

                    // Cash selected (default): clean message only, no QR code or UTR box
                    AnimatedVisibility(
                        visible = selectedPayment == PaymentMethod.CASH,
                        enter = fadeIn(tween(180)) + expandVertically(),
                        exit = fadeOut(tween(120)) + shrinkVertically()
                    ) {
                        CashPaymentInfoBanner(fareAmount = ride.fareAmount)
                    }

                    // If ride was booked with UPI, keep QR collapsed until user explicitly taps UPI
                    AnimatedVisibility(
                        visible = selectedPayment == PaymentMethod.UPI && !showUpiPanel,
                        enter = fadeIn(tween(180)) + expandVertically(),
                        exit = fadeOut(tween(120)) + shrinkVertically()
                    ) {
                        Surface(
                            onClick = { showUpiPanel = true },
                            shape = RoundedCornerShape(14.dp),
                            color = BrandYellowSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .border(1.dp, BrandYellow, RoundedCornerShape(14.dp))
                                .testTag("searching_upi_reveal_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = "Show UPI QR payment card",
                                    tint = BrandBlack,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Tap here or \"UPI\" above to view QR & pay ₹${ride.fareAmount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandBlack
                                )
                            }
                        }
                    }

                    // Conditional UPI panel: ONLY revealed after user taps/selects UPI
                    AnimatedVisibility(
                        visible = selectedPayment == PaymentMethod.UPI && showUpiPanel,
                        enter = fadeIn(tween(220)) + expandVertically(),
                        exit = fadeOut(tween(140)) + shrinkVertically()
                    ) {
                        RiderUpiQrPaymentCard(
                            fareAmount = ride.fareAmount,
                            adminUpiId = adminUpiId,
                            merchantName = merchantName,
                            isPaymentVerified = ride.isPaymentPaid(),
                            existingUtr = ride.upiUtrNumber,
                            showUtrInput = true,
                            onSubmitUtr = onSubmitUtr
                        )
                    }
                }

                Button(
                    onClick = onMatchNow,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandYellow,
                        contentColor = BrandBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("match_demo_captain_button")
                ) {
                    Text(
                        text = "Match Nearby Captain Now",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("cancel_searching_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = StatusRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.btn_cancel_ride),
                        color = StatusRed,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmedRideCard(
    ride: RideEntity,
    adminUpiId: String,
    merchantName: String,
    onSubmitUtr: (String) -> String?,
    onCallCaptain: () -> Unit,
    onCancel: () -> Unit,
    onComplete: () -> Unit
) {
    val isInProgress = ride.rideStatus() == RideStatus.IN_PROGRESS

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
                    val liveEtaLabel = if (ride.captainLiveLat != null && ride.captainLiveLng != null) {
                        val targetLat = if (isInProgress) ride.dropoffLat else ride.pickupLat
                        val targetLng = if (isInProgress) ride.dropoffLng else ride.pickupLng
                        val distKm = haversineDistanceKm(ride.captainLiveLat, ride.captainLiveLng, targetLat, targetLng)
                        val etaMin = (distKm * 2.6).roundToInt().coerceAtLeast(1)
                        String.format(Locale.US, "%.1f km · ~%d min away", distKm, etaMin)
                    } else if (isInProgress) {
                        "Heading to destination"
                    } else {
                        "Arriving soon"
                    }
                    Text(
                        text = liveEtaLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isInProgress) StatusGreen else BrandMuted
                    )
                }

                // Captain Details Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(BrandBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (ride.captainName ?: "C").take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = BrandYellow
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ride.captainName ?: "Assigned Captain",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandBlack
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MonoBadge(text = ride.vehicleNumber ?: "HT 05 BK 4821")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Rating",
                                    tint = BrandYellowDeep,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f", ride.captainRating),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandBlack
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onCallCaptain,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(StatusGreenSoft)
                            .testTag("call_captain_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "Call Captain",
                            tint = StatusGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Prominent 4-digit Ride Start OTP Card
                if (!isInProgress) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = BrandYellow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "RIDE START OTP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandBlack.copy(alpha = 0.7f),
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Share with Captain",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandBlack
                                )
                            }
                            OtpDigitDisplay(otp = ride.otp)
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = StatusGreenSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Ride started",
                                tint = StatusGreen
                            )
                            Text(
                                text = "OTP verified! Enjoy your ride to ${ride.dropoffName}.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusGreen
                            )
                        }
                    }
                }

                RouteTimelineSummary(
                    pickup = ride.pickupName,
                    dropoff = ride.dropoffName
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${ride.vehicle().displayName} · ${String.format(Locale.US, "%.1f km", ride.distanceKm)} · ${ride.payment().label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted
                    )
                    Text(
                        text = "₹${ride.fareAmount}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrandBlack
                    )
                }

                // Live Payment Card: Dynamic UPI QR for UPI, or clear status banner for Cash
                if (ride.payment() == PaymentMethod.UPI) {
                    RiderUpiQrPaymentCard(
                        fareAmount = ride.fareAmount,
                        adminUpiId = adminUpiId,
                        merchantName = merchantName,
                        isPaymentVerified = ride.isPaymentPaid(),
                        existingUtr = ride.upiUtrNumber,
                        showUtrInput = true,
                        onSubmitUtr = onSubmitUtr
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (ride.isPaymentPaid()) StatusGreenSoft else StatusAmberSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rider_cash_payment_status_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (ride.isPaymentPaid()) StatusGreen else StatusAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (ride.isPaymentPaid()) {
                                    "Payment Successful ✓"
                                } else {
                                    "Cash ₹${ride.fareAmount} · Payment Pending Confirmation"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (ride.isPaymentPaid()) StatusGreen else StatusAmber
                            )
                        }
                    }
                }

                // View Route in Google Maps Button
                val rideContext = LocalContext.current
                OutlinedButton(
                    onClick = {
                        openGoogleMapsNavigation(
                            context = rideContext,
                            destLat = ride.dropoffLat,
                            destLng = ride.dropoffLng,
                            originLat = ride.pickupLat,
                            originLng = ride.pickupLng
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("rider_view_route_maps_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Directions,
                        contentDescription = "View route in Google Maps",
                        tint = BrandBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "View Route in Google Maps",
                        color = BrandBlack,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cancel_confirmed_ride_button")
                    ) {
                        Text(
                            text = stringResource(R.string.btn_cancel_ride),
                            color = StatusRed,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = onComplete,
                        enabled = ride.isPaymentPaid(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlack,
                            contentColor = BrandYellow,
                            disabledContainerColor = SurfaceVariantLight,
                            disabledContentColor = BrandMuted
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("mark_ride_completed_button")
                    ) {
                        Text(
                            text = if (ride.isPaymentPaid()) {
                                stringResource(R.string.btn_mark_completed)
                            } else {
                                "Awaiting Confirmation"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
