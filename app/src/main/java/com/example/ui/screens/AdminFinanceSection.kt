package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.RideEntity
import com.example.data.local.WithdrawalEntity
import com.example.data.model.CaptainWalletBreakdown
import com.example.data.model.calculateRideCommission
import com.example.data.model.formatPercent
import com.example.data.model.formatRupee
import com.example.ui.AdminOverviewStats
import com.example.ui.components.MonoBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.computeCaptainWalletBreakdown
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandBlackElevated
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowSoft
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueSoft
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedSoft
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceVariantLight

@Composable
fun AdminCommissionSettingCard(
    commissionPercent: Double,
    onSaveCommission: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var percentText by remember(commissionPercent) {
        mutableStateOf(formatPercent(commissionPercent).removeSuffix("%"))
    }
    LaunchedEffect(commissionPercent) {
        percentText = formatPercent(commissionPercent).removeSuffix("%")
    }

    val parsedPct = (percentText.toDoubleOrNull() ?: commissionPercent).coerceIn(0.0, 90.0)
    val preview = calculateRideCommission(200, parsedPct)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.5.dp, BrandYellow, RoundedCornerShape(22.dp))
            .testTag("admin_commission_card"),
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Percent,
                            contentDescription = "Platform commission",
                            tint = BrandYellow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Platform Commission (%)",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandBlack
                        )
                        Text(
                            text = "Synced to /settings/commissionPercent",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = BrandYellow) {
                    Text(
                        text = formatPercent(commissionPercent),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandBlack,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(10.0, 12.0, 15.0, 20.0).forEach { preset ->
                    val selected = kotlin.math.abs(parsedPct - preset) < 0.01
                    Surface(
                        onClick = { percentText = preset.toInt().toString() },
                        shape = RoundedCornerShape(50),
                        color = if (selected) BrandBlack else SurfaceVariantLight,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${preset.toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) BrandYellow else BrandBlack
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = percentText,
                    onValueChange = { percentText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = { Text("Commission %") },
                    suffix = { Text("%", fontWeight = FontWeight.Bold, color = BrandBlack) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight,
                        cursorColor = BrandBlack
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_commission_input")
                )

                Button(
                    onClick = {
                        val value = percentText.toDoubleOrNull() ?: return@Button
                        onSaveCommission(value)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlack,
                        contentColor = BrandYellow
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .testTag("admin_save_commission_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save", style = MaterialTheme.typography.labelLarge)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BrandYellowSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Example on ₹200 ride: Admin ${formatRupee(preview.commissionAmount)} · Captain Net ${formatRupee(preview.netEarning)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandBlack,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun AdminOverviewFinanceCard(
    stats: AdminOverviewStats,
    commissionPercent: Double,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = BrandBlack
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
                Column {
                    Text(
                        text = "COMMISSION EARNED (${formatPercent(commissionPercent)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandYellow,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = formatRupee(stats.totalCommissionEarned),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                if (stats.pendingWithdrawalsCount > 0) {
                    Surface(shape = RoundedCornerShape(50), color = BrandYellow) {
                        Text(
                            text = "${stats.pendingWithdrawalsCount} pending payout${if (stats.pendingWithdrawalsCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandBlackElevated,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "CASH COLLECTED",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusGreen
                        )
                        Text(
                            text = formatRupee(stats.totalCashCollected),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandBlackElevated,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "UPI COLLECTED",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF93C5FD)
                        )
                        Text(
                            text = formatRupee(stats.totalUpiCollected),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCaptainFinanceBreakdownGrid(
    breakdown: CaptainWalletBreakdown,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceVariantLight.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FinanceMetricCell(
                    label = "Cash Collected",
                    value = formatRupee(breakdown.cashCollected),
                    valueColor = StatusGreen,
                    modifier = Modifier.weight(1f)
                )
                FinanceMetricCell(
                    label = "UPI Collected",
                    value = formatRupee(breakdown.upiCollected),
                    valueColor = StatusBlue,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = OutlineLight)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FinanceMetricCell(
                    label = "Commission Earned",
                    value = formatRupee(breakdown.totalCommission),
                    valueColor = StatusRed,
                    modifier = Modifier.weight(1f)
                )
                FinanceMetricCell(
                    label = "Net Payable",
                    value = formatRupee(breakdown.netAvailableBalance),
                    valueColor = BrandBlack,
                    highlight = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FinanceMetricCell(
    label: String,
    value: String,
    valueColor: Color,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = BrandMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor
        )
    }
}

@Composable
fun AdminWithdrawalsListContent(
    withdrawals: List<WithdrawalEntity>,
    allRides: List<RideEntity>,
    commissionPercent: Double,
    onMarkPaid: (WithdrawalEntity) -> Unit,
    onReject: (WithdrawalEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (withdrawals.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = "No withdrawals",
                    tint = BrandMuted,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "No withdrawal requests yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = BrandBlack
                )
                Text(
                    text = "When Captains request payouts, their Cash vs UPI & commission breakdown appears here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandMuted
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        items(withdrawals, key = { it.id }) { wd ->
            val breakdown = computeCaptainWalletBreakdown(
                captainPhone = wd.captainPhone,
                allRides = allRides,
                withdrawals = withdrawals,
                fallbackCommissionPercent = commissionPercent
            )
            val (badgeBg, badgeFg, badgeLabel) = when (wd.status) {
                WithdrawalEntity.STATUS_PAID -> Triple(StatusGreenSoft, StatusGreen, "PAID")
                WithdrawalEntity.STATUS_REJECTED -> Triple(StatusRedSoft, StatusRed, "REJECTED")
                else -> Triple(StatusAmberSoft, StatusAmber, "PENDING")
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (wd.status == WithdrawalEntity.STATUS_PENDING) 1.5.dp else 1.dp,
                        color = if (wd.status == WithdrawalEntity.STATUS_PENDING) BrandYellow else OutlineLight,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .testTag("admin_withdrawal_card_${wd.id}"),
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
                        verticalAlignment = Alignment.Top
                    ) {
                        val isBank = wd.payoutMethod.equals(WithdrawalEntity.METHOD_BANK, ignoreCase = true)
                        val displayDetails = wd.payoutDetails.ifBlank { wd.upiId }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = wd.captainName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrandBlack
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isBank) BrandYellowSoft else StatusBlueSoft
                                ) {
                                    Text(
                                        text = if (isBank) "BANK" else "UPI",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isBank) BrandBlack else StatusBlue,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                MonoBadge(
                                    text = wd.id,
                                    backgroundColor = SurfaceVariantLight,
                                    textColor = BrandMuted
                                )
                            }
                            Text(
                                text = "+91 ${wd.captainPhone} · $displayDetails",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandBlack.copy(alpha = 0.8f)
                            )
                            Text(
                                text = "Requested ${formatTimestamp(wd.requestedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandMuted
                            )
                        }

                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = formatRupee(wd.amount),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandBlack
                            )
                            Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Per-Captain Cash vs UPI & Commission Verification Grid
                    AdminCaptainFinanceBreakdownGrid(breakdown = breakdown)

                    if (wd.status == WithdrawalEntity.STATUS_PENDING) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onReject(wd) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_reject_withdrawal_${wd.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = StatusRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reject", color = StatusRed, style = MaterialTheme.typography.labelMedium)
                                }
                                Button(
                                    onClick = { onMarkPaid(wd) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BrandBlack,
                                        contentColor = BrandYellow
                                    ),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(48.dp)
                                        .testTag("admin_mark_paid_${wd.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Mark as Paid", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Text(
                                text = "Rejecting automatically refunds ${formatRupee(wd.amount)} back to the Captain's Available Balance.",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
