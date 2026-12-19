package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.WithdrawalEntity
import com.example.data.model.CaptainWalletBreakdown
import com.example.data.model.formatPercent
import com.example.data.model.formatRupee
import com.example.ui.components.MonoBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandBlackElevated
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowSoft
import com.example.ui.theme.JetBrainsMonoFamily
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
fun CaptainWalletBreakdownCard(
    wallet: CaptainWalletBreakdown,
    commissionPercent: Double,
    recentWithdrawals: List<WithdrawalEntity>,
    onRequestWithdrawal: (
        amount: Double,
        payoutMethod: String,
        upiId: String,
        bankAccount: String,
        bankIfsc: String,
        bankHolder: String
    ) -> String?,
    modifier: Modifier = Modifier
) {
    var showWithdrawModal by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Wallet & Earnings Breakdown",
                style = MaterialTheme.typography.titleMedium,
                color = BrandBlack
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = BrandYellowSoft
            ) {
                Text(
                    text = "${formatPercent(commissionPercent)} fee",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlack,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Cash vs UPI Summary Cards Side-by-Side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PaymentSummaryMiniCard(
                badgeText = "CASH",
                badgeBg = StatusGreenSoft,
                badgeFg = StatusGreen,
                icon = Icons.Rounded.Payments,
                rideCount = wallet.cashRideCount,
                grossLabel = "Cash Collected",
                grossAmount = formatRupee(wallet.cashCollected),
                commissionLabel = "Admin Comm.",
                commissionAmount = "-${formatRupee(wallet.cashCommission)}",
                modifier = Modifier.weight(1f)
            )
            PaymentSummaryMiniCard(
                badgeText = "UPI",
                badgeBg = StatusBlueSoft,
                badgeFg = StatusBlue,
                icon = Icons.Rounded.QrCode2,
                rideCount = wallet.upiRideCount,
                grossLabel = "UPI Earned",
                grossAmount = formatRupee(wallet.upiCollected),
                commissionLabel = "Admin Comm.",
                commissionAmount = "-${formatRupee(wallet.upiCommission)}",
                extraLine = "Net: ${formatRupee(wallet.upiNetEarned)}",
                modifier = Modifier.weight(1f)
            )
        }

        // Hero Net Available Balance Card with Transparent Formula & Withdraw Button
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("captain_wallet_balance_card"),
            shape = RoundedCornerShape(22.dp),
            color = BrandBlack
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Available Balance (₹)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandYellow,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = formatRupee(wallet.netAvailableBalance),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BrandYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = "Captain wallet",
                            tint = BrandBlack,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Transparent Formula Breakdown Box
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandBlackElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FormulaRow(
                            label = "UPI Net Earnings",
                            value = "+${formatRupee(wallet.upiNetEarned)}",
                            valueColor = StatusGreen
                        )
                        FormulaRow(
                            label = "Admin Comm. on Cash Rides",
                            value = "-${formatRupee(wallet.cashCommission)}",
                            valueColor = BrandYellow
                        )
                        FormulaRow(
                            label = "Already Withdrawn / Pending",
                            value = "-${formatRupee(wallet.withdrawnOrPending)}",
                            valueColor = Color.White.copy(alpha = 0.78f)
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                        Text(
                            text = "Formula: (${formatRupee(wallet.upiNetEarned)}) − (${formatRupee(wallet.cashCommission)}) − (${formatRupee(wallet.withdrawnOrPending)}) = ${formatRupee(wallet.rawAvailableBalance)}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            lineHeight = 15.sp
                        )
                    }
                }

                if (wallet.cashCommissionDueToAdmin > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusRed.copy(alpha = 0.18f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Cash commission due to Admin: ${formatRupee(wallet.cashCommissionDueToAdmin)}. Upcoming UPI rides will auto-adjust this balance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFCA5A5),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Button(
                    onClick = { showWithdrawModal = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandYellow,
                        contentColor = BrandBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("captain_withdraw_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Withdraw Money",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Withdrawal History List
        if (recentWithdrawals.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                shadowElevation = 1.dp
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
                            text = "Withdrawal History",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrandBlack
                        )
                        Text(
                            text = "${recentWithdrawals.size} total",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                    }
                    recentWithdrawals.take(10).forEachIndexed { idx, wd ->
                        if (idx > 0) HorizontalDivider(color = OutlineLight)
                        val (statusBg, statusFg, statusLabel) = when (wd.status) {
                            WithdrawalEntity.STATUS_PAID -> Triple(StatusGreenSoft, StatusGreen, "Paid")
                            WithdrawalEntity.STATUS_REJECTED -> Triple(StatusRedSoft, StatusRed, "Rejected")
                            else -> Triple(StatusAmberSoft, StatusAmber, "Pending")
                        }
                        val isBank = wd.payoutMethod.equals(WithdrawalEntity.METHOD_BANK, ignoreCase = true)
                        val displayDetails = wd.payoutDetails.ifBlank { wd.upiId }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = formatRupee(wd.amount),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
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
                                    text = displayDetails,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandBlack.copy(alpha = 0.8f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatTimestamp(wd.requestedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandMuted
                                )
                            }
                            Surface(shape = RoundedCornerShape(50), color = statusBg) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWithdrawModal) {
        WithdrawMoneyModalDialog(
            wallet = wallet,
            commissionPercent = commissionPercent,
            onSubmit = { amount, payoutMethod, upiId, bankAccount, bankIfsc, bankHolder ->
                val err = onRequestWithdrawal(amount, payoutMethod, upiId, bankAccount, bankIfsc, bankHolder)
                if (err == null) {
                    showWithdrawModal = false
                }
                err
            },
            onDismiss = { showWithdrawModal = false }
        )
    }
}

@Composable
private fun PaymentSummaryMiniCard(
    badgeText: String,
    badgeBg: Color,
    badgeFg: Color,
    icon: ImageVector,
    rideCount: Int,
    grossLabel: String,
    grossAmount: String,
    commissionLabel: String,
    commissionAmount: String,
    extraLine: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.border(1.dp, OutlineLight, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = badgeText,
                            tint = badgeFg,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeFg
                        )
                    }
                }
                Text(
                    text = "$rideCount ride${if (rideCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandMuted
                )
            }

            Column {
                Text(
                    text = grossAmount,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandBlack
                )
                Text(
                    text = grossLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandMuted
                )
            }

            HorizontalDivider(color = OutlineLight)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = commissionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = commissionAmount,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = StatusRed
                )
            }

            if (extraLine != null) {
                Text(
                    text = extraLine,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = StatusGreen
                )
            }
        }
    }
}

@Composable
private fun FormulaRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.78f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun WithdrawMoneyModalDialog(
    wallet: CaptainWalletBreakdown,
    commissionPercent: Double,
    onSubmit: (
        amount: Double,
        payoutMethod: String,
        upiId: String,
        bankAccount: String,
        bankIfsc: String,
        bankHolder: String
    ) -> String?,
    onDismiss: () -> Unit
) {
    var amountText by remember {
        mutableStateOf(
            if (wallet.netAvailableBalance >= 1.0) {
                formatRupee(wallet.netAvailableBalance).removePrefix("₹")
            } else {
                ""
            }
        )
    }
    var payoutMethod by remember { mutableStateOf(WithdrawalEntity.METHOD_UPI) }
    var upiIdText by remember { mutableStateOf("") }
    var bankHolderText by remember { mutableStateOf("") }
    var bankAccountText by remember { mutableStateOf("") }
    var bankIfscText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 460.dp)
                .testTag("captain_withdraw_modal"),
            shape = RoundedCornerShape(24.dp),
            color = SurfaceCard,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(BrandBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = "Withdraw money",
                                tint = BrandYellow,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Withdraw Money",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack
                            )
                            Text(
                                text = "UPI or Bank payout · ${formatPercent(commissionPercent)} Admin fee",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("withdraw_modal_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close withdraw modal",
                            tint = BrandMuted
                        )
                    }
                }

                // Clear Deduction Summary inside Withdraw Modal
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceVariantLight.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        ModalSummaryRow(
                            label = "UPI Net Earnings",
                            value = "+${formatRupee(wallet.upiNetEarned)}",
                            valueColor = StatusGreen
                        )
                        ModalSummaryRow(
                            label = "Admin Commission on Cash",
                            value = "-${formatRupee(wallet.cashCommission)}",
                            valueColor = StatusRed
                        )
                        ModalSummaryRow(
                            label = "Admin Commission Deducted (₹)",
                            value = formatRupee(wallet.totalCommission),
                            valueColor = StatusRed,
                            bold = true
                        )
                        ModalSummaryRow(
                            label = "Already Withdrawn / Pending",
                            value = "-${formatRupee(wallet.withdrawnOrPending)}",
                            valueColor = BrandMuted
                        )
                        HorizontalDivider(color = OutlineLight)
                        ModalSummaryRow(
                            label = "Final Withdrawable Balance",
                            value = formatRupee(wallet.netAvailableBalance),
                            valueColor = BrandBlack,
                            bold = true
                        )
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter { c -> c.isDigit() || c == '.' }
                        errorMessage = null
                    },
                    label = { Text("Withdraw Amount (₹)") },
                    placeholder = { Text("e.g., 250") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    prefix = { Text("₹ ", fontWeight = FontWeight.Bold, color = BrandBlack) },
                    trailingIcon = {
                        TextButton(
                            onClick = {
                                amountText = formatRupee(wallet.netAvailableBalance).removePrefix("₹")
                                errorMessage = null
                            }
                        ) {
                            Text(
                                text = "MAX",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandBlack
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight,
                        cursorColor = BrandBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_amount_input")
                )

                // Payout Method Toggle: UPI ID vs Bank Details
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Payout Method",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandBlack
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val upiSelected = payoutMethod == WithdrawalEntity.METHOD_UPI
                        Surface(
                            onClick = {
                                payoutMethod = WithdrawalEntity.METHOD_UPI
                                errorMessage = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (upiSelected) BrandBlack else SurfaceVariantLight,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("withdraw_method_upi")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = "UPI payout",
                                    tint = if (upiSelected) BrandYellow else BrandBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "UPI ID",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (upiSelected) Color.White else BrandBlack
                                )
                            }
                        }

                        val bankSelected = payoutMethod == WithdrawalEntity.METHOD_BANK
                        Surface(
                            onClick = {
                                payoutMethod = WithdrawalEntity.METHOD_BANK
                                errorMessage = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (bankSelected) BrandBlack else SurfaceVariantLight,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("withdraw_method_bank")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalance,
                                    contentDescription = "Bank payout",
                                    tint = if (bankSelected) BrandYellow else BrandBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Bank Details",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bankSelected) Color.White else BrandBlack
                                )
                            }
                        }
                    }
                }

                if (payoutMethod == WithdrawalEntity.METHOD_UPI) {
                    OutlinedTextField(
                        value = upiIdText,
                        onValueChange = {
                            upiIdText = it
                            errorMessage = null
                        },
                        label = { Text("Your UPI ID") },
                        placeholder = { Text("e.g., name@upi") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlack,
                            unfocusedBorderColor = OutlineLight,
                            cursorColor = BrandBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_upi_input")
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = bankHolderText,
                            onValueChange = {
                                bankHolderText = it
                                errorMessage = null
                            },
                            label = { Text("Account Holder Name") },
                            placeholder = { Text("e.g., Raju Islam") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandBlack,
                                unfocusedBorderColor = OutlineLight,
                                cursorColor = BrandBlack
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_bank_holder_input")
                        )
                        OutlinedTextField(
                            value = bankAccountText,
                            onValueChange = {
                                bankAccountText = it.filter { c -> c.isDigit() }
                                errorMessage = null
                            },
                            label = { Text("Account Number") },
                            placeholder = { Text("e.g., 123456789012") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandBlack,
                                unfocusedBorderColor = OutlineLight,
                                cursorColor = BrandBlack
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_bank_account_input")
                        )
                        OutlinedTextField(
                            value = bankIfscText,
                            onValueChange = {
                                bankIfscText = it.uppercase().take(11)
                                errorMessage = null
                            },
                            label = { Text("IFSC Code") },
                            placeholder = { Text("e.g., SBIN0001234") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BrandBlack,
                                unfocusedBorderColor = OutlineLight,
                                cursorColor = BrandBlack
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("withdraw_bank_ifsc_input")
                        )
                    }
                }

                errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusRedSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusRed,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            val parsed = amountText.toDoubleOrNull() ?: 0.0
                            errorMessage = onSubmit(
                                parsed,
                                payoutMethod,
                                upiIdText,
                                bankAccountText,
                                bankIfscText,
                                bankHolderText
                            )
                        },
                        enabled = wallet.netAvailableBalance > 0.0,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlack,
                            contentColor = BrandYellow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("withdraw_submit_button")
                    ) {
                        Text(
                            text = "Request Withdrawal",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Cancel", color = BrandMuted, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModalSummaryRow(
    label: String,
    value: String,
    valueColor: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) BrandBlack else BrandMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
