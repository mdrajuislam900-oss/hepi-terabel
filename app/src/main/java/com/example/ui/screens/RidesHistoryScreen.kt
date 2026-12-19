package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.RideEntity
import com.example.data.model.DEFAULT_COMMISSION_PERCENT
import com.example.data.model.RideStatus
import com.example.data.model.formatPercent
import com.example.data.model.formatRupee
import com.example.ui.RideFilter
import com.example.ui.components.MonoBadge
import com.example.ui.components.PaymentMethodBadge
import com.example.ui.components.RouteTimelineSummary
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.components.icon
import com.example.ui.effectiveRideCommission
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowSoft
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePage
import com.example.ui.theme.SurfaceVariantLight
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RidesHistoryScreen(
    rides: List<RideEntity>,
    filter: RideFilter,
    selectedReceiptRide: RideEntity?,
    commissionPercent: Double = DEFAULT_COMMISSION_PERCENT,
    isCaptain: Boolean = false,
    onFilterSelect: (RideFilter) -> Unit,
    onRideClick: (RideEntity) -> Unit,
    onDismissReceipt: () -> Unit,
    onPrimaryEmptyAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredRides = when (filter) {
        RideFilter.ALL -> rides
        RideFilter.COMPLETED -> rides.filter { it.rideStatus() == RideStatus.COMPLETED }
        RideFilter.CANCELLED -> rides.filter { it.rideStatus() == RideStatus.CANCELLED }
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
                text = "Ride History",
                style = MaterialTheme.typography.headlineLarge,
                color = BrandBlack
            )
            Text(
                text = "${rides.size} total trip${if (rides.size == 1) "" else "s"} recorded locally",
                style = MaterialTheme.typography.bodySmall,
                color = BrandMuted
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Filter Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RideFilter.entries.forEach { option ->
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
                            .testTag("rides_filter_${option.name.lowercase()}")
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) BrandYellow else BrandBlack,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (filteredRides.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_rides),
                            contentDescription = "No rides illustration",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        Text(
                            text = stringResource(R.string.empty_rides_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = BrandBlack
                        )
                        Text(
                            text = stringResource(R.string.empty_rides_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandMuted,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onPrimaryEmptyAction,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandYellow,
                                contentColor = BrandBlack
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("empty_rides_primary_button")
                        ) {
                            Text(
                                text = if (isCaptain) "Go to Captain Dashboard" else "Book a Ride",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(filteredRides, key = { it.id }) { ride ->
                        RideHistoryCard(
                            ride = ride,
                            onClick = { onRideClick(ride) }
                        )
                    }
                }
            }
        }
    }

    selectedReceiptRide?.let { receipt ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissReceipt,
            sheetState = sheetState,
            containerColor = SurfaceCard
        ) {
            RideReceiptSheetContent(
                ride = receipt,
                commissionPercent = commissionPercent,
                onClose = onDismissReceipt
            )
        }
    }
}

@Composable
private fun RideHistoryCard(
    ride: RideEntity,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("ride_history_card_${ride.id}"),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandYellowSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ride.vehicle().icon(),
                            contentDescription = ride.vehicle().displayName,
                            tint = BrandBlack,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = ride.vehicle().displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = BrandBlack
                        )
                        Text(
                            text = formatTimestamp(ride.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                    }
                }
                StatusPill(status = ride.rideStatus())
            }

            RouteTimelineSummary(
                pickup = ride.pickupName,
                dropoff = ride.dropoffName
            )

            HorizontalDivider(color = OutlineLight)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PaymentMethodBadge(paymentMethod = ride.payment())
                    MonoBadge(
                        text = ride.id,
                        backgroundColor = SurfaceVariantLight,
                        textColor = BrandBlack
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f km", ride.distanceKm),
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandMuted
                    )
                }
                Text(
                    text = "₹${ride.fareAmount}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandBlack
                )
            }
        }
    }
}

@Composable
private fun RideReceiptSheetContent(
    ride: RideEntity,
    commissionPercent: Double,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Ride Receipt",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrandBlack
                )
                Text(
                    text = "${ride.id} · ${formatTimestamp(ride.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandMuted
                )
            }
            StatusPill(status = ride.rideStatus())
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceVariantLight.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
        ) {
            RouteTimelineSummary(
                pickup = ride.pickupName,
                dropoff = ride.dropoffName,
                modifier = Modifier.padding(14.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ReceiptRow("Vehicle", ride.vehicle().displayName)
            ReceiptRow("Distance", String.format(Locale.US, "%.1f km", ride.distanceKm))
            ReceiptRow("Base Fare", "₹${ride.baseFare}")
            ReceiptRow("Distance Charge", "₹${ride.distanceCharge}")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Payment Method", style = MaterialTheme.typography.bodyMedium, color = BrandMuted)
                PaymentMethodBadge(paymentMethod = ride.payment())
            }
            ReceiptRow(
                "Payment Status",
                if (ride.isPaymentPaid()) "Payment Successful ✓" else "Payment Pending Confirmation",
                valueColor = if (ride.isPaymentPaid()) StatusGreen else BrandMuted
            )
            if (ride.upiUtrNumber.isNotBlank()) {
                ReceiptRow("UTR / Ref No.", ride.upiUtrNumber)
            }
            if (ride.rideStatus() == RideStatus.COMPLETED && ride.isPaymentPaid()) {
                val comm = effectiveRideCommission(ride, commissionPercent)
                ReceiptRow(
                    "Admin Commission (${formatPercent(comm.commissionPercent)})",
                    "-${formatRupee(comm.commissionAmount)}",
                    valueColor = StatusRed
                )
                ReceiptRow(
                    "Captain Net Earning",
                    formatRupee(comm.netEarning),
                    valueColor = StatusGreen
                )
            }
            ride.captainName?.let { ReceiptRow("Captain", it) }
            ride.vehicleNumber?.let { ReceiptRow("Vehicle Number", it) }
            ReceiptRow("Start OTP", ride.otp)
        }

        HorizontalDivider(color = OutlineLight)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Total Fare",
                style = MaterialTheme.typography.titleLarge,
                color = BrandBlack
            )
            Text(
                text = "₹${ride.fareAmount}",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = BrandBlack
            )
        }

        Button(
            onClick = onClose,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandYellow,
                contentColor = BrandBlack
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Done", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, valueColor: Color = BrandBlack) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = BrandMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}
