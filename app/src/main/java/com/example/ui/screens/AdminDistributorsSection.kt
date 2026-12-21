package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.DistributorEntity
import com.example.data.local.DistributorWithdrawalEntity
import com.example.data.local.UserEntity
import com.example.data.model.formatPercent
import com.example.data.model.formatRupee
import com.example.ui.components.MonoBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowSoft
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedSoft
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceVariantLight

private enum class DistributorAdminSection {
    ACCOUNTS,
    WITHDRAWALS
}

@Composable
fun AdminDistributorsListContent(
    distributors: List<DistributorEntity>,
    distributorWithdrawals: List<DistributorWithdrawalEntity>,
    defaultCommissionPercent: Double,
    allUsers: List<UserEntity>,
    onUpdateDefaultCommissionPercent: (Double) -> String?,
    onCreateDistributor: (
        name: String,
        phone: String,
        area: String,
        username: String,
        password: String,
        commissionRate: Double?
    ) -> String?,
    onUpdateDistributorCommissionRate: (DistributorEntity, Double?) -> String?,
    onToggleDistributorStatus: (DistributorEntity) -> Unit,
    onDeleteDistributor: (DistributorEntity) -> Unit,
    onMarkWithdrawalPaid: (DistributorWithdrawalEntity) -> Unit,
    onRejectWithdrawal: (DistributorWithdrawalEntity) -> Unit,
    modifier: Modifier = Modifier,
    onUpdateDistributorDetails: (
        distributor: DistributorEntity,
        name: String,
        phone: String,
        area: String,
        username: String,
        password: String,
        commissionRate: Double?
    ) -> String? = { dist, _, _, _, _, _, rate -> onUpdateDistributorCommissionRate(dist, rate) }
) {
    var activeSection by remember { mutableStateOf(DistributorAdminSection.ACCOUNTS) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<DistributorEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DistributorEntity?>(null) }
    var rejectTarget by remember { mutableStateOf<DistributorWithdrawalEntity?>(null) }

    val activeCount = distributors.count { it.isActive }
    val inactiveCount = distributors.count { !it.isActive }
    val pendingWdCount = distributorWithdrawals.count {
        it.status.equals(DistributorWithdrawalEntity.STATUS_PENDING, ignoreCase = true)
    }
    val teamByKey = remember(allUsers) {
        allUsers.filter { it.distributorId.isNotBlank() }
            .groupBy { it.distributorId.trim().lowercase() }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-switcher: Accounts | Withdrawals (N)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceVariantLight)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val sections = listOf(
                DistributorAdminSection.ACCOUNTS to "Accounts (${distributors.size})",
                DistributorAdminSection.WITHDRAWALS to if (pendingWdCount > 0) {
                    "Withdrawals ($pendingWdCount)"
                } else {
                    "Withdrawals"
                }
            )
            sections.forEach { (section, label) ->
                val selected = activeSection == section
                Surface(
                    onClick = { activeSection = section },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) BrandYellow else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_dist_section_${section.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (activeSection == DistributorAdminSection.ACCOUNTS) {
            GlobalDistributorCommissionCard(
                defaultPercent = defaultCommissionPercent,
                onSave = onUpdateDefaultCommissionPercent
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = RoundedCornerShape(50), color = BrandBlack) {
                        Text(
                            text = "${distributors.size} Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandYellow,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = StatusGreenSoft) {
                        Text(
                            text = "$activeCount Active",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StatusGreen,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = StatusRedSoft) {
                        Text(
                            text = "$inactiveCount Inactive",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StatusRed,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandYellow,
                        contentColor = BrandBlack
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_add_distributor_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create Distributor",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "New ID",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (distributors.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = SurfaceCard
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(BrandYellowSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = "No distributors yet",
                                tint = BrandBlack,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "No Distributors Created Yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack
                        )
                        Text(
                            text = "Tap \"New ID\" to create a Distributor account. They can open their hidden portal by tapping the Hepi Terabel logo 5 times in 3 seconds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(distributors, key = { it.id }) { dist ->
                        val teamMembers = buildSet {
                            addAll(teamByKey[dist.id.trim().lowercase()].orEmpty())
                            addAll(teamByKey[dist.username.trim().lowercase()].orEmpty())
                        }
                        val onlineCount = teamMembers.count { it.isOnline }
                        DistributorAdminCard(
                            distributor = dist,
                            globalDefaultCommission = defaultCommissionPercent,
                            teamCount = teamMembers.size,
                            onlineCount = onlineCount,
                            onEditDetails = { editTarget = dist },
                            onToggleStatus = { onToggleDistributorStatus(dist) },
                            onDeleteClick = { deleteTarget = dist }
                        )
                    }
                }
            }
        } else {
            // Distributor Withdrawals Approval List
            AdminDistributorWithdrawalsList(
                withdrawals = distributorWithdrawals,
                onMarkPaid = onMarkWithdrawalPaid,
                onRejectRequest = { rejectTarget = it },
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showCreateDialog) {
        CreateDistributorDialog(
            globalDefaultCommission = defaultCommissionPercent,
            onDismiss = { showCreateDialog = false },
            onSubmit = { name, phone, area, username, password, customRate ->
                val err = onCreateDistributor(name, phone, area, username, password, customRate)
                if (err == null) {
                    showCreateDialog = false
                }
                err
            }
        )
    }

    editTarget?.let { target ->
        EditDistributorDialog(
            distributor = target,
            globalDefaultCommission = defaultCommissionPercent,
            onDismiss = { editTarget = null },
            onSubmit = { name, phone, area, username, password, newRate ->
                val err = onUpdateDistributorDetails(target, name, phone, area, username, password, newRate)
                if (err == null) {
                    editTarget = null
                }
                err
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Distributor?") },
            text = {
                Text(
                    "Remove \"${target.name}\" (${target.username}) from /distributors in Firebase? This revokes their portal login immediately."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDistributor(target)
                        deleteTarget = null
                    }
                ) {
                    Text("Delete", color = StatusRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    rejectTarget?.let { wd ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Reject Withdrawal?") },
            text = {
                Text(
                    "Reject ${wd.distributorName}'s withdrawal of ${formatRupee(wd.amount)}? This amount will be automatically refunded back to their wallet balance."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRejectWithdrawal(wd)
                        rejectTarget = null
                    }
                ) {
                    Text("Reject & Refund", color = StatusRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun GlobalDistributorCommissionCard(
    defaultPercent: Double,
    onSave: (Double) -> String?
) {
    var inputText by remember(defaultPercent) {
        mutableStateOf(
            if (defaultPercent % 1.0 == 0.0) defaultPercent.toInt().toString()
            else defaultPercent.toString()
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(defaultPercent) {
        inputText = if (defaultPercent % 1.0 == 0.0) defaultPercent.toInt().toString()
        else defaultPercent.toString()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, OutlineLight, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BrandBlack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Percent,
                        contentDescription = null,
                        tint = BrandYellow,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Global Default Distributor Commission",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack
                    )
                    Text(
                        text = "Default 5% · Synced to /settings/defaultDistributorCommissionPercent",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it.filter { c -> c.isDigit() || c == '.' }.take(5)
                        errorMsg = null
                    },
                    label = { Text("Default %") },
                    suffix = { Text("%") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_global_dist_commission_input")
                )
                Button(
                    onClick = {
                        val parsed = inputText.toDoubleOrNull()
                        if (parsed == null) {
                            errorMsg = "Enter a valid number"
                        } else {
                            errorMsg = onSave(parsed)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlack,
                        contentColor = BrandYellow
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_global_dist_commission_save")
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }

            errorMsg?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusRed
                )
            }
        }
    }
}

@Composable
private fun AdminDistributorWithdrawalsList(
    withdrawals: List<DistributorWithdrawalEntity>,
    onMarkPaid: (DistributorWithdrawalEntity) -> Unit,
    onRejectRequest: (DistributorWithdrawalEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (withdrawals.isEmpty()) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = SurfaceCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(BrandYellowSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = "No distributor withdrawals",
                        tint = BrandBlack,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "No Withdrawal Requests Yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlack
                )
                Text(
                    text = "Distributor commission payout requests appear here in real time from Firebase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandMuted
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(withdrawals, key = { it.id }) { wd ->
                DistributorWithdrawalAdminCard(
                    withdrawal = wd,
                    onMarkPaid = { onMarkPaid(wd) },
                    onReject = { onRejectRequest(wd) }
                )
            }
        }
    }
}

@Composable
private fun DistributorWithdrawalAdminCard(
    withdrawal: DistributorWithdrawalEntity,
    onMarkPaid: () -> Unit,
    onReject: () -> Unit
) {
    val isPending = withdrawal.status.equals(DistributorWithdrawalEntity.STATUS_PENDING, ignoreCase = true)
    val isPaid = withdrawal.status.equals(DistributorWithdrawalEntity.STATUS_PAID, ignoreCase = true)
    val badgeBg = when {
        isPaid -> StatusGreenSoft
        isPending -> BrandYellowSoft
        else -> StatusRedSoft
    }
    val badgeFg = when {
        isPaid -> StatusGreen
        isPending -> BrandBlack
        else -> StatusRed
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isPending) BrandYellow else OutlineLight,
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("admin_dist_wd_card_${withdrawal.id}"),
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
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = withdrawal.distributorName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonoBadge(text = withdrawal.distributorId)
                        Text(
                            text = withdrawal.id,
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeBg
                ) {
                    Text(
                        text = withdrawal.status.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceVariantLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "UPI ID",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                        Text(
                            text = withdrawal.upiId,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandBlack
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Amount",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                        Text(
                            text = formatRupee(withdrawal.amount),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandBlack
                        )
                    }
                }
            }

            Text(
                text = buildString {
                    append("Requested: ${formatTimestamp(withdrawal.requestedAt)}")
                    withdrawal.paidAt?.let { append(" · Paid: ${formatTimestamp(it)}") }
                },
                style = MaterialTheme.typography.labelSmall,
                color = BrandMuted
            )

            if (isPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_dist_wd_reject_${withdrawal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Reject withdrawal",
                            tint = StatusRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reject", color = StatusRed, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onMarkPaid,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_dist_wd_paid_${withdrawal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Mark as paid",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mark as Paid", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun copyDistributorText(context: Context, label: String, value: String, toastMessage: String) {
    val clean = value.trim()
    if (clean.isEmpty()) return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, clean))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

private fun generateDistributorPassword(): String = "HT@${(1000..9999).random()}"

@Composable
private fun DistributorAdminCard(
    distributor: DistributorEntity,
    globalDefaultCommission: Double,
    teamCount: Int,
    onlineCount: Int,
    onEditDetails: () -> Unit,
    onToggleStatus: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current
    var showPassword by remember(distributor.id) { mutableStateOf(false) }
    val effectiveRate = distributor.effectiveCommissionRate(globalDefaultCommission)
    val isCustomRate = distributor.commissionRate != null
    val displayUsername = distributor.username.trim().ifBlank { distributor.id }
    val displayPassword = distributor.password.trim()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (distributor.isActive) OutlineLight else StatusRed.copy(alpha = 0.4f),
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("admin_distributor_card_${distributor.id}"),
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val displayName = distributor.name.trim()
                    .ifBlank { distributor.username.trim() }
                    .ifBlank { distributor.id }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (distributor.isActive) BrandBlack else SurfaceVariantLight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (distributor.isActive) BrandYellow else BrandMuted
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    copyDistributorText(
                                        context = context,
                                        label = "Distributor ID",
                                        value = displayUsername,
                                        toastMessage = "Distributor ID copied"
                                    )
                                }
                                .padding(end = 4.dp)
                                .testTag("admin_distributor_copy_id_badge_${distributor.id}")
                        ) {
                            MonoBadge(text = displayUsername)
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Distributor ID $displayUsername",
                                tint = BrandMuted,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (distributor.isActive) StatusGreenSoft else StatusRedSoft
                        ) {
                            Text(
                                text = if (distributor.isActive) "ACTIVE" else "INACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (distributor.isActive) StatusGreen else StatusRed,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Switch(
                    checked = distributor.isActive,
                    onCheckedChange = { onToggleStatus() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = BrandBlack,
                        checkedTrackColor = BrandYellow,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = StatusRed.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.testTag("admin_distributor_toggle_${distributor.id}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = BrandMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = distributor.phone.ifBlank { "—" },
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandBlack
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = BrandMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = distributor.area.ifBlank { "—" },
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Credentials Strip (ID & Password with view/copy)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = BrandYellowSoft.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BrandYellow.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = BrandBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Distributor ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandMuted
                            )
                            Text(
                                text = displayUsername,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                copyDistributorText(
                                    context = context,
                                    label = "Distributor ID",
                                    value = displayUsername,
                                    toastMessage = "Distributor ID copied"
                                )
                            },
                            modifier = Modifier.testTag("admin_distributor_copy_id_${distributor.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Distributor ID for ${distributor.name}",
                                tint = BrandBlack,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = BrandBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Password",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandMuted
                            )
                            Text(
                                text = if (showPassword) {
                                    displayPassword.ifBlank { "Not set" }
                                } else {
                                    if (displayPassword.isBlank()) "Not set" else "••••••••"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { showPassword = !showPassword },
                            modifier = Modifier.testTag("admin_distributor_toggle_pw_${distributor.id}")
                        ) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                tint = BrandBlack,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (displayPassword.isNotBlank()) {
                                    copyDistributorText(
                                        context = context,
                                        label = "Distributor Password",
                                        value = displayPassword,
                                        toastMessage = "Password copied"
                                    )
                                }
                            },
                            enabled = displayPassword.isNotBlank(),
                            modifier = Modifier.testTag("admin_distributor_copy_pw_${distributor.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy password for ${distributor.name}",
                                tint = if (displayPassword.isNotBlank()) BrandBlack else BrandMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Commission Rate & Wallet Summary Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceVariantLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Commission Rate",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                        Text(
                            text = "${formatPercent(effectiveRate)} ${if (isCustomRate) "(custom)" else "(default)"}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Wallet · Total Earned",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                        Text(
                            text = "${formatRupee(distributor.walletBalance)} · ${formatRupee(distributor.totalEarned)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = StatusGreen
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BrandYellowSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = BrandBlack,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$teamCount Team",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (onlineCount > 0) StatusGreenSoft else SurfaceVariantLight
                    ) {
                        Text(
                            text = "$onlineCount Online",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (onlineCount > 0) StatusGreen else BrandMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditDetails,
                        modifier = Modifier.testTag("admin_distributor_edit_rate_${distributor.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit distributor details and credentials for ${distributor.name}",
                            tint = BrandBlack,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("admin_distributor_delete_${distributor.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete ${distributor.name}",
                            tint = StatusRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditDistributorDialog(
    distributor: DistributorEntity,
    globalDefaultCommission: Double,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        phone: String,
        area: String,
        username: String,
        password: String,
        commissionRate: Double?
    ) -> String?
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(distributor.name) }
    var phone by remember { mutableStateOf(distributor.phone.filter { it.isDigit() }.takeLast(10)) }
    var area by remember { mutableStateOf(distributor.area) }
    var username by remember { mutableStateOf(distributor.username.ifBlank { distributor.id }) }
    var password by remember { mutableStateOf(distributor.password) }
    var passwordVisible by remember { mutableStateOf(false) }
    var rateText by remember {
        mutableStateOf(
            distributor.commissionRate?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }.orEmpty()
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(26.dp),
            color = SurfaceCard,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BrandBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit Distributor",
                            tint = BrandYellow,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Edit Distributor",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandBlack
                        )
                        Text(
                            text = "Syncs profile, ID, password & rate to Firebase RTDB",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandMuted
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Distributor Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_edit_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.filter { c -> c.isDigit() }.take(10)
                        errorMsg = null
                    },
                    label = { Text("Phone Number (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_edit_phone_input")
                )

                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it; errorMsg = null },
                    label = { Text("Area / Zone (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_edit_area_input")
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.replace(" ", ""); errorMsg = null },
                    label = { Text("Distributor ID (Username)") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                copyDistributorText(
                                    context = context,
                                    label = "Distributor ID",
                                    value = username,
                                    toastMessage = "Distributor ID copied"
                                )
                            },
                            modifier = Modifier.testTag("dist_edit_copy_username")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy Distributor ID",
                                tint = BrandBlack,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_edit_username_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible }
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        copyDistributorText(
                                            context = context,
                                            label = "Distributor Password",
                                            value = password,
                                            toastMessage = "Password copied"
                                        )
                                    },
                                    enabled = password.isNotBlank(),
                                    modifier = Modifier.testTag("dist_edit_copy_password")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy password",
                                        tint = if (password.isNotBlank()) BrandBlack else BrandMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlack,
                            unfocusedBorderColor = OutlineLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dist_edit_password_input")
                    )

                    TextButton(
                        onClick = {
                            password = generateDistributorPassword()
                            passwordVisible = true
                            errorMsg = null
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dist_edit_generate_password")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = BrandBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Generate New Password",
                            color = BrandBlack,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OutlinedTextField(
                    value = rateText,
                    onValueChange = {
                        rateText = it.filter { c -> c.isDigit() || c == '.' }.take(5)
                        errorMsg = null
                    },
                    label = { Text("Custom Commission Rate (%) — Optional") },
                    placeholder = { Text("Default: ${formatPercent(globalDefaultCommission)}") },
                    suffix = { Text("%") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_edit_rate_input")
                )

                if (distributor.commissionRate != null || rateText.isNotBlank()) {
                    TextButton(
                        onClick = {
                            rateText = ""
                            errorMsg = null
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dist_edit_reset_rate")
                    ) {
                        Text(
                            text = "Reset to Global Default (${formatPercent(globalDefaultCommission)})",
                            color = BrandBlack
                        )
                    }
                }

                errorMsg?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusRedSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusRed,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel", color = BrandBlack)
                    }
                    Button(
                        onClick = {
                            val trimmed = rateText.trim()
                            val parsedRate = if (trimmed.isEmpty()) {
                                null
                            } else {
                                trimmed.toDoubleOrNull() ?: run {
                                    errorMsg = "Enter a valid percentage (0–50)"
                                    return@Button
                                }
                            }
                            errorMsg = onSubmit(name, phone, area, username, password, parsedRate)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlack,
                            contentColor = BrandYellow
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dist_edit_rate_save")
                    ) {
                        Text("Save Changes", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateDistributorDialog(
    globalDefaultCommission: Double,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        phone: String,
        area: String,
        username: String,
        password: String,
        commissionRate: Double?
    ) -> String?
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var commissionRateText by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(26.dp),
            color = SurfaceCard,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BrandBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = "Create Distributor",
                            tint = BrandYellow,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Create Distributor ID",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandBlack
                        )
                        Text(
                            text = "Saved under /distributors in Firebase",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandMuted
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text("Distributor Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_create_name_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.filter { c -> c.isDigit() }.take(10)
                        errorMessage = null
                    },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_create_phone_input")
                )

                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it; errorMessage = null },
                    label = { Text("Area / Zone") },
                    placeholder = { Text("e.g., Malda North / Sector 5") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_create_area_input")
                )

                OutlinedTextField(
                    value = commissionRateText,
                    onValueChange = {
                        commissionRateText = it.filter { c -> c.isDigit() || c == '.' }.take(5)
                        errorMessage = null
                    },
                    label = { Text("Commission Rate (%) — Optional") },
                    placeholder = { Text("Default: ${formatPercent(globalDefaultCommission)}") },
                    suffix = { Text("%") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_create_commission_input")
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.replace(" ", ""); errorMessage = null },
                    label = { Text("Distributor ID (Username)") },
                    placeholder = { Text("e.g., dist_north01") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_create_username_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (passwordVisible) "Hide password" else "Show password"
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dist_create_password_input")
                )

                errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusRedSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusRed,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel", color = BrandBlack)
                    }
                    Button(
                        onClick = {
                            val trimmedRate = commissionRateText.trim()
                            val parsedRate = if (trimmedRate.isEmpty()) {
                                null
                            } else {
                                trimmedRate.toDoubleOrNull() ?: run {
                                    errorMessage = "Enter a valid commission rate (0–50%)"
                                    return@Button
                                }
                            }
                            errorMessage = onSubmit(name, phone, area, username, password, parsedRate)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlack,
                            contentColor = BrandYellow
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dist_create_submit_button")
                    ) {
                        Text(
                            text = "Create ID",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
