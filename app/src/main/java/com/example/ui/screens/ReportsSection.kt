package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ForwardToInbox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.SportsMotorsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.ReportEntity
import com.example.ui.AdminOverviewStats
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
import com.example.ui.theme.SurfacePage
import com.example.ui.theme.SurfaceVariantLight

@Composable
fun ReportStatusBadge(
    status: String,
    useLongForwardedLabel: Boolean = false
) {
    val isResolved = status.equals(ReportEntity.STATUS_RESOLVED, ignoreCase = true)
    val isForwarded = status.equals(ReportEntity.STATUS_FORWARDED, ignoreCase = true)
    val bg = when {
        isResolved -> StatusGreenSoft
        isForwarded -> BrandBlack
        else -> BrandYellowSoft
    }
    val fg = when {
        isResolved -> StatusGreen
        isForwarded -> BrandYellow
        else -> BrandBlack
    }
    val label = when {
        isResolved -> "Resolved"
        isForwarded -> if (useLongForwardedLabel) "Forwarded to Admin" else "Forwarded"
        else -> "Open"
    }
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SubmitReportDialog(
    isCaptain: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (subject: String, message: String, targetRole: String) -> String?
) {
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var selectedTarget by remember { mutableStateOf(ReportEntity.ROLE_DISTRIBUTOR) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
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
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = "Report or Help",
                            tint = BrandYellow,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Report / Help",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandBlack
                        )
                        Text(
                            text = if (isCaptain) {
                                "Choose who should handle your issue"
                            } else {
                                "Automatically sent to your Distributor"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandMuted
                        )
                    }
                }

                if (isCaptain) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Send Report To",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                ReportEntity.ROLE_DISTRIBUTOR to "Send to Distributor",
                                ReportEntity.ROLE_ADMIN to "Send to Admin"
                            ).forEach { (roleKey, label) ->
                                val selected = selectedTarget == roleKey
                                Surface(
                                    onClick = { selectedTarget = roleKey },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) BrandYellow else SurfaceVariantLight,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) BrandBlack else OutlineLight,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .testTag("report_target_${roleKey.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = BrandBlack,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; errorMsg = null },
                    label = { Text("Subject") },
                    placeholder = { Text("e.g., Payment issue / Ride problem") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_subject_input")
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it; errorMsg = null },
                    label = { Text("Describe Your Issue") },
                    placeholder = { Text("Share ride ID, amount, or details so we can help quickly…") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_message_input")
                )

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
                            val target = if (isCaptain) selectedTarget else ReportEntity.ROLE_DISTRIBUTOR
                            errorMsg = onSubmit(subject, message, target)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlack,
                            contentColor = BrandYellow
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("report_submit_button")
                    ) {
                        Text("Submit", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun UserReportsHistoryCard(
    reports: List<ReportEntity>,
    onNewReportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BrandYellowSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HelpOutline,
                            contentDescription = "Report / Help",
                            tint = BrandBlack,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Report / Help",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack
                        )
                        Text(
                            text = "Track your support tickets",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                    }
                }

                Button(
                    onClick = onNewReportClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlack,
                        contentColor = BrandYellow
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("profile_report_help_button")
                ) {
                    Text(
                        text = "Report / Help",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (reports.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceVariantLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Need help with a ride or payout? Tap \"Report / Help\" above to submit a ticket.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                reports.take(10).forEach { report ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceVariantLight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, OutlineLight, RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = report.subject,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandBlack,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                ReportStatusBadge(
                                    status = report.status,
                                    useLongForwardedLabel = true
                                )
                            }
                            Text(
                                text = report.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandBlack.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "Assigned to: ${report.assignedTo} · ${formatTimestamp(report.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandMuted
                            )
                            if (report.resolutionNote.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = StatusGreenSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Note: ${report.resolutionNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusGreen,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DistributorReportsContent(
    reports: List<ReportEntity>,
    onMarkResolved: (reportId: String, resolutionNote: String) -> Unit,
    onForwardToAdmin: (reportId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var resolveTarget by remember { mutableStateOf<ReportEntity?>(null) }
    var resolutionNoteText by remember { mutableStateOf("") }

    if (reports.isEmpty()) {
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
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(BrandYellowSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SupportAgent,
                        contentDescription = "No reports yet",
                        tint = BrandBlack,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "No Reports Assigned",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlack
                )
                Text(
                    text = "Support tickets from Riders and Captains linked to you will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandMuted
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(reports, key = { it.id }) { report ->
                val canAct = !report.isResolved &&
                    report.assignedTo.equals(ReportEntity.ROLE_DISTRIBUTOR, ignoreCase = true)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (canAct) BrandYellow else OutlineLight,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .testTag("dist_report_card_${report.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceCard,
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = report.subject,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandBlack
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MonoBadge(text = report.reporterRole.uppercase())
                                    Text(
                                        text = "${report.reporterName} · ${report.reporterPhone}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            ReportStatusBadge(status = report.status, useLongForwardedLabel = true)
                        }

                        Text(
                            text = report.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandBlack
                        )

                        Text(
                            text = "${report.id} · ${formatTimestamp(report.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )

                        if (report.resolutionNote.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusGreenSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Note: ${report.resolutionNote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (canAct) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onForwardToAdmin(report.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dist_report_forward_${report.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ForwardToInbox,
                                        contentDescription = "Forward to Admin",
                                        tint = BrandBlack,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Forward to Admin",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandBlack,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = {
                                        resolveTarget = report
                                        resolutionNoteText = ""
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StatusGreen,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dist_report_resolve_${report.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Mark Resolved",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Mark Resolved",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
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
    }

    resolveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { resolveTarget = null },
            containerColor = SurfaceCard,
            title = { Text("Mark Report Resolved", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Add an optional resolution note for ${target.reporterName}:",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted
                    )
                    OutlinedTextField(
                        value = resolutionNoteText,
                        onValueChange = { resolutionNoteText = it },
                        label = { Text("Resolution Note (optional)") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlack,
                            unfocusedBorderColor = OutlineLight
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMarkResolved(target.id, resolutionNoteText)
                        resolveTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusGreen,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Mark Resolved", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { resolveTarget = null }) {
                    Text("Cancel", color = BrandBlack)
                }
            }
        )
    }
}

private enum class AdminReportFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    RESOLVED("Resolved")
}

@Composable
fun AdminReportsContent(
    reports: List<ReportEntity>,
    stats: AdminOverviewStats,
    onMarkResolved: (reportId: String, resolutionNote: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(AdminReportFilter.ALL) }
    var resolveTarget by remember { mutableStateOf<ReportEntity?>(null) }
    var resolutionNoteText by remember { mutableStateOf("") }

    val filteredReports = remember(reports, filter) {
        when (filter) {
            AdminReportFilter.ALL -> reports
            AdminReportFilter.PENDING -> reports.filter { !it.isResolved }
            AdminReportFilter.RESOLVED -> reports.filter { it.isResolved }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfacePage),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Reports & Support",
                        style = MaterialTheme.typography.headlineLarge,
                        color = BrandBlack
                    )
                    Text(
                        text = "Direct Captain reports & Distributor-escalated tickets synced with Firebase.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted
                    )
                }
            }

            // Summary Counter Cards (Top Grid)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminReportStatCard(
                            label = "Total Reports",
                            value = "${stats.totalReportsCount}",
                            icon = Icons.Rounded.ReportProblem,
                            containerColor = BrandBlack,
                            contentColor = BrandYellow,
                            modifier = Modifier.weight(1f)
                        )
                        AdminReportStatCard(
                            label = "Resolved",
                            value = "${stats.resolvedReportsCount}",
                            icon = Icons.Rounded.CheckCircle,
                            containerColor = StatusGreenSoft,
                            contentColor = StatusGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AdminMiniEntityCard(
                            label = "Riders",
                            value = "${stats.totalRiders}",
                            icon = Icons.Rounded.Person,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMiniEntityCard(
                            label = "Captains",
                            value = "${stats.totalCaptains}",
                            icon = Icons.Rounded.SportsMotorsports,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMiniEntityCard(
                            label = "Distributors",
                            value = "${stats.totalDistributors}",
                            icon = Icons.Rounded.Storefront,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Filter Chips: All | Pending | Resolved
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminReportFilter.entries.forEach { option ->
                        val selected = filter == option
                        FilterChip(
                            selected = selected,
                            onClick = { filter = option },
                            label = {
                                val count = when (option) {
                                    AdminReportFilter.ALL -> reports.size
                                    AdminReportFilter.PENDING -> reports.count { !it.isResolved }
                                    AdminReportFilter.RESOLVED -> reports.count { it.isResolved }
                                }
                                Text("${option.label} ($count)")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandYellow,
                                selectedLabelColor = BrandBlack
                            ),
                            modifier = Modifier.testTag("admin_reports_filter_${option.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredReports.isEmpty()) {
                item {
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
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = BrandMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No ${filter.label.lowercase()} reports",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack
                            )
                            Text(
                                text = "Reports sent to Admin or forwarded by Distributors show up here live.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandMuted
                            )
                        }
                    }
                }
            } else {
                items(filteredReports, key = { it.id }) { report ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (!report.isResolved) BrandYellow else OutlineLight,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .testTag("admin_report_card_${report.id}"),
                        shape = RoundedCornerShape(20.dp),
                        color = SurfaceCard,
                        shadowElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = report.subject,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BrandBlack
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MonoBadge(text = report.reporterRole.uppercase())
                                        if (report.isForwarded || report.forwardedByDistributorId.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = BrandYellowSoft
                                            ) {
                                                Text(
                                                    text = "Forwarded by Distributor",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrandBlack,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                ReportStatusBadge(status = report.status)
                            }

                            Text(
                                text = "From: ${report.reporterName} (${report.reporterPhone})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandBlack
                            )
                            if (report.forwardedByDistributorId.isNotBlank()) {
                                Text(
                                    text = "Forwarded from Distributor ID: ${report.forwardedByDistributorId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandMuted
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceVariantLight,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = report.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandBlack,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            Text(
                                text = "${report.id} · ${formatTimestamp(report.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandMuted
                            )

                            if (report.resolutionNote.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = StatusGreenSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Resolution: ${report.resolutionNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusGreen,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            if (!report.isResolved) {
                                Button(
                                    onClick = {
                                        resolveTarget = report
                                        resolutionNoteText = ""
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StatusGreen,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_report_resolve_${report.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Mark Completed / Resolved",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Mark Completed / Resolved",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    resolveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { resolveTarget = null },
            containerColor = SurfaceCard,
            title = { Text("Resolve Report", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Mark ${target.reporterName}'s report (${target.id}) as Completed / Resolved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrandMuted
                    )
                    OutlinedTextField(
                        value = resolutionNoteText,
                        onValueChange = { resolutionNoteText = it },
                        label = { Text("Resolution Note (optional)") },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlack,
                            unfocusedBorderColor = OutlineLight
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMarkResolved(target.id, resolutionNoteText)
                        resolveTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusGreen,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Confirm Resolved", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { resolveTarget = null }) {
                    Text("Cancel", color = BrandBlack)
                }
            }
        )
    }
}

@Composable
private fun AdminReportStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(26.dp)
            )
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = contentColor
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun AdminMiniEntityCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.border(1.dp, OutlineLight, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = BrandBlack,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = BrandBlack
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = BrandMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
