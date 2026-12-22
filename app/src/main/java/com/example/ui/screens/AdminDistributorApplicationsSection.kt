package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.DistributorApplication
import com.example.data.remote.DistributorApplicationDocuments
import com.example.data.remote.DistributorApplicationsState
import com.example.data.remote.KycDocReview
import com.example.ui.components.formatTimestamp
import com.example.util.DecodedDocumentBytes
import com.example.util.ImageBase64Util
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandMuted
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.BrandYellowSoft
import com.example.ui.theme.OutlineLight
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberSoft
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenSoft
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedSoft
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfacePage
import com.example.ui.theme.SurfaceVariantLight

private enum class ApplicationFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected")
}

@Composable
fun AdminDistributorApplicationsContent(
    state: DistributorApplicationsState,
    updatingApplicationIds: Set<String>,
    onUpdateStatus: (applicationId: String, newStatus: String) -> Unit,
    onVerifyAndActivate: (
        applicationId: String,
        distributorId: String,
        distributorPassword: String,
        onError: (String?) -> Unit
    ) -> Unit = { _, _, _, _ -> },
    onRejectDocument: (applicationId: String, docKey: String, reason: String) -> Unit = { _, _, _ -> },
    onApproveDocument: (applicationId: String, docKey: String) -> Unit = { _, _ -> },
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(ApplicationFilter.ALL) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SurfacePage)
    ) {
        // Header
        Surface(
            color = BrandBlack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("admin_dist_apps_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Admin Overview",
                        tint = BrandYellow
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Distributor Applications",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandYellow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Live RTDB · distributor_applications / distributor_status",
                        style = MaterialTheme.typography.labelSmall,
                        color = SurfaceCard.copy(alpha = 0.72f)
                    )
                }
                IconButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("admin_dist_apps_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh applications from Firebase RTDB",
                        tint = BrandYellow
                    )
                }
            }
        }

        when (state) {
            is DistributorApplicationsState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = BrandBlack)
                        Text(
                            text = "Loading live applications from Firebase RTDB…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrandMuted
                        )
                    }
                }
            }

            is DistributorApplicationsState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = StatusRedSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Error",
                                tint = StatusRed,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Could Not Load Applications",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandBlack
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandBlack.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandBlack,
                                    contentColor = BrandYellow
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("admin_dist_apps_retry_button")
                            ) {
                                Text("Retry", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            is DistributorApplicationsState.Success -> {
                val allApps = state.applications
                val pendingCount = allApps.count { it.status == DistributorApplication.STATUS_PENDING }
                val approvedCount = allApps.count { it.status == DistributorApplication.STATUS_APPROVED }
                val rejectedCount = allApps.count { it.status == DistributorApplication.STATUS_REJECTED }

                val filteredApps = when (selectedFilter) {
                    ApplicationFilter.ALL -> allApps
                    ApplicationFilter.PENDING -> allApps.filter { it.status == DistributorApplication.STATUS_PENDING }
                    ApplicationFilter.APPROVED -> allApps.filter { it.status == DistributorApplication.STATUS_APPROVED }
                    ApplicationFilter.REJECTED -> allApps.filter { it.status == DistributorApplication.STATUS_REJECTED }
                }

                // Filter Chip Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ApplicationFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            ApplicationFilter.ALL -> allApps.size
                            ApplicationFilter.PENDING -> pendingCount
                            ApplicationFilter.APPROVED -> approvedCount
                            ApplicationFilter.REJECTED -> rejectedCount
                        }
                        val isSelected = selectedFilter == filter
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = RoundedCornerShape(50),
                            color = if (isSelected) BrandBlack else SurfaceCard,
                            modifier = Modifier
                                .height(48.dp)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) BrandYellow else OutlineLight,
                                    shape = RoundedCornerShape(50)
                                )
                                .testTag("admin_dist_app_filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "${filter.label} ($count)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) BrandYellow else BrandBlack,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(BrandYellowSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AssignmentInd,
                                    contentDescription = null,
                                    tint = BrandBlack,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Text(
                                text = if (allApps.isEmpty()) {
                                    "No Distributor Applications Yet"
                                } else {
                                    "No ${selectedFilter.label} Applications"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack
                            )
                            Text(
                                text = "New submissions in Firebase RTDB 'distributor_applications' / 'distributor_status' will appear here live.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredApps, key = { it.id }) { app ->
                            DistributorApplicationCard(
                                application = app,
                                isUpdating = updatingApplicationIds.contains(app.id),
                                onUpdateStatus = { newStatus ->
                                    onUpdateStatus(app.id, newStatus)
                                },
                                onVerifyAndActivate = { distId, password, onError ->
                                    onVerifyAndActivate(app.id, distId, password, onError)
                                },
                                onRejectDocument = { docKey, reason ->
                                    onRejectDocument(app.id, docKey, reason)
                                },
                                onApproveDocument = { docKey ->
                                    onApproveDocument(app.id, docKey)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DistributorApplicationCard(
    application: DistributorApplication,
    isUpdating: Boolean,
    onUpdateStatus: (String) -> Unit,
    onVerifyAndActivate: (
        distributorId: String,
        distributorPassword: String,
        onError: (String?) -> Unit
    ) -> Unit,
    onRejectDocument: (docKey: String, reason: String) -> Unit,
    onApproveDocument: (docKey: String) -> Unit
) {
    val context = LocalContext.current
    var previewDocument by remember(application.id) { mutableStateOf<PreviewableKycDoc?>(null) }
    var rejectDocTarget by remember(application.id) { mutableStateOf<Pair<String, String>?>(null) }
    val (statusBg, statusFg) = when (application.status) {
        DistributorApplication.STATUS_APPROVED -> StatusGreenSoft to StatusGreen
        DistributorApplication.STATUS_REJECTED -> StatusRedSoft to StatusRed
        else -> StatusAmberSoft to StatusAmber
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (application.status == DistributorApplication.STATUS_PENDING) 1.5.dp else 1.dp,
                color = if (application.status == DistributorApplication.STATUS_PENDING) BrandYellow else OutlineLight,
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("distributor_application_card_${application.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Avatar + Name + Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(BrandBlack),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = application.fullName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandYellow
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                copyTextToClipboard(context, "Name", application.fullName)
                            }
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                            .testTag("dist_app_copy_name_${application.id}")
                    ) {
                        Text(
                            text = application.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy name",
                            tint = BrandMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (application.referenceNumber.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BrandYellowSoft,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    copyTextToClipboard(context, "Reference Number", application.referenceNumber)
                                }
                                .testTag("dist_app_ref_${application.id}")
                        ) {
                            Text(
                                text = "Ref: ${application.referenceNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandBlack,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (application.createdAtMillis > 0L) {
                        Text(
                            text = formatTimestamp(application.createdAtMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusBg
                ) {
                    Text(
                        text = application.status,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Copyable Phone + Direct Call button
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceVariantLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = application.phone.isNotBlank()) {
                                copyTextToClipboard(context, "Mobile Number", application.phone)
                            }
                            .padding(horizontal = 8.dp, vertical = 12.dp)
                            .testTag("dist_app_copy_phone_${application.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = BrandBlack,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = application.phone.ifBlank { "No phone provided" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (application.phone.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy mobile number",
                                tint = BrandMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    if (application.phone.isNotBlank()) {
                        Button(
                            onClick = {
                                val dialIntent = Intent(
                                    Intent.ACTION_DIAL,
                                    Uri.parse("tel:${application.phone.trim()}")
                                ).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(dialIntent) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandYellow,
                                contentColor = BrandBlack
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dist_app_call_${application.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Call ${application.fullName}",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Call",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Copyable Details rows
            if (application.email.isNotBlank()) {
                ApplicationInfoRow(
                    icon = Icons.Rounded.Email,
                    label = "Email",
                    value = application.email,
                    onCopy = { copyTextToClipboard(context, "Email ID", application.email) },
                    testTag = "dist_app_copy_email_${application.id}"
                )
            }
            if (application.cityArea.isNotBlank()) {
                ApplicationInfoRow(
                    icon = Icons.Rounded.LocationOn,
                    label = "City / District / Area",
                    value = application.cityArea,
                    onCopy = { copyTextToClipboard(context, "Address", application.cityArea) },
                    testTag = "dist_app_copy_address_${application.id}"
                )
            }
            if (application.experience.isNotBlank()) {
                ApplicationInfoRow(
                    icon = Icons.Rounded.BusinessCenter,
                    label = "Experience / Business",
                    value = application.experience
                )
            }

            // KYC Documents section: shown when pending/not approved, or approved while ID or Password is missing.
            // Collapsed into a compact status pill (with optional "View Docs" toggle) once approved with BOTH ID & Password set.
            if (application.documents.hasAnyDocument()) {
                val docKeys = application.documents.uploadedKeys()
                val shouldHideDocs = application.shouldHideKycDocuments()
                var docsExpanded by remember(
                    application.id,
                    shouldHideDocs,
                    application.status,
                    application.kycStatus,
                    application.distributorId,
                    application.distributorPassword
                ) { mutableStateOf(!shouldHideDocs) }

                if (shouldHideDocs) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StatusGreenSoft,
                        border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dist_app_docs_hidden_pill_${application.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Credentials Ready",
                                tint = StatusGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (docsExpanded) {
                                    "Credentials Ready — Docs Shown"
                                } else {
                                    "Credentials Ready — Docs Hidden"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = StatusGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { docsExpanded = !docsExpanded },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, StatusGreen),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dist_app_toggle_docs_${application.id}")
                            ) {
                                Icon(
                                    imageVector = if (docsExpanded) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = if (docsExpanded) "Hide KYC Documents" else "View KYC Documents",
                                    tint = StatusGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (docsExpanded) "Hide Docs" else "View Docs",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusGreen,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (!shouldHideDocs || docsExpanded) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandYellowSoft.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BrandYellow, RoundedCornerShape(14.dp))
                        .testTag("dist_app_kyc_docs_section_${application.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = "KYC Documents",
                                tint = BrandBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "KYC Documents (${docKeys.size} uploaded)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandBlack
                            )
                        }

                        docKeys.forEach { docKey ->
                            val docUrl = application.documents.urlForKey(docKey)
                            val docTitle = DistributorApplicationDocuments.displayName(docKey)
                            val viewLabel = DistributorApplicationDocuments.viewButtonLabel(docKey)
                            val review = application.docReviewFor(docKey)
                            val (pillBg, pillFg) = when {
                                review.isRejected -> StatusRedSoft to StatusRed
                                review.isApproved -> StatusGreenSoft to StatusGreen
                                else -> SurfaceCard to StatusAmber
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SurfaceCard,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (review.isRejected) StatusRed else if (review.isApproved) StatusGreen.copy(alpha = 0.5f) else OutlineLight
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dist_app_doc_row_${docKey}_${application.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Description,
                                                contentDescription = null,
                                                tint = BrandBlack,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = docTitle,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = BrandBlack,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = pillBg
                                        ) {
                                            Text(
                                                text = review.status,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = pillFg,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    if (review.isRejected && review.reason.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = StatusRedSoft,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Reason: ${review.reason}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = StatusRed,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                openOrPreviewKycDocument(
                                                    context = context,
                                                    label = viewLabel,
                                                    rawDocument = docUrl,
                                                    onPreviewImage = { preview ->
                                                        previewDocument = preview
                                                    }
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = BrandBlack,
                                                contentColor = BrandYellow
                                            ),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("dist_app_doc_${docKey}_${application.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = viewLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (review.isRejected) {
                                            OutlinedButton(
                                                onClick = { onApproveDocument(docKey) },
                                                enabled = !isUpdating,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.2.dp, StatusGreen),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("dist_app_doc_approve_${docKey}_${application.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = StatusGreen,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Mark Valid",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = StatusGreen,
                                                    maxLines = 1
                                                )
                                            }
                                        } else {
                                            Button(
                                                onClick = { rejectDocTarget = docKey to docTitle },
                                                enabled = !isUpdating,
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = StatusRedSoft,
                                                    contentColor = StatusRed
                                                ),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("dist_app_doc_reject_${docKey}_${application.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Reject Doc",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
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
            }

            // Verify & Issue Login Credentials Section (only when Submitted and NO rejected docs)
            if (application.hasRejectedDocuments()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusRedSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StatusRed.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .testTag("dist_app_rejected_docs_banner_${application.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Rejected documents",
                            tint = StatusRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Rejected document(s) pending re-upload by applicant. Credentials will be issued only after all documents are approved.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusRed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else if (application.kycStatus.equals(DistributorApplication.KYC_SUBMITTED, ignoreCase = true) &&
                application.status != DistributorApplication.STATUS_REJECTED
            ) {
                var issuedDistId by remember(application.id) { mutableStateOf(application.distributorId) }
                var issuedPassword by remember(application.id) { mutableStateOf(application.distributorPassword) }
                var passwordVisible by remember(application.id) { mutableStateOf(false) }
                var credentialsError by remember(application.id) { mutableStateOf<String?>(null) }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusGreenSoft.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, StatusGreen, RoundedCornerShape(14.dp))
                        .testTag("dist_app_verify_section_${application.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "Verify & Issue Login Credentials",
                                tint = StatusGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Verify & Issue Login Credentials",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandBlack
                            )
                        }

                        OutlinedTextField(
                            value = issuedDistId,
                            onValueChange = {
                                issuedDistId = it
                                credentialsError = null
                            },
                            label = { Text("Distributor ID") },
                            placeholder = { Text("e.g., HT-D1024") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = "Distributor ID",
                                    tint = BrandBlack
                                )
                            },
                            singleLine = true,
                            enabled = !isUpdating,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StatusGreen,
                                unfocusedBorderColor = OutlineLight,
                                focusedContainerColor = SurfaceCard,
                                unfocusedContainerColor = SurfaceCard
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dist_app_id_input_${application.id}")
                        )

                        OutlinedTextField(
                            value = issuedPassword,
                            onValueChange = {
                                issuedPassword = it
                                credentialsError = null
                            },
                            label = { Text("Password") },
                            placeholder = { Text("Enter login password") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Password",
                                    tint = BrandBlack
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = if (passwordVisible) "Hide Password" else "Show Password"
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            singleLine = true,
                            enabled = !isUpdating,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StatusGreen,
                                unfocusedBorderColor = OutlineLight,
                                focusedContainerColor = SurfaceCard,
                                unfocusedContainerColor = SurfaceCard
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dist_app_pwd_input_${application.id}")
                        )

                        credentialsError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusRed
                            )
                        }

                        Button(
                            onClick = {
                                val cleanId = issuedDistId.trim()
                                val cleanPwd = issuedPassword.trim()
                                when {
                                    cleanId.isBlank() -> credentialsError = "Please enter Distributor ID (e.g., HT-D1024)."
                                    cleanPwd.isBlank() -> credentialsError = "Please enter a Password."
                                    else -> {
                                        credentialsError = null
                                        onVerifyAndActivate(cleanId, cleanPwd) { err ->
                                            credentialsError = err
                                        }
                                    }
                                }
                            },
                            enabled = !isUpdating,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StatusGreen,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dist_app_verify_activate_${application.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Verify & Activate Account",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            } else if (application.canShowCredentialsIssuedBadge()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusGreenSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, StatusGreen.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .testTag("dist_app_verified_badge_${application.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = "KYC Verified",
                                tint = StatusGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "KYC Verified · Credentials Issued",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = StatusGreen
                            )
                        }
                        Text(
                            text = "Distributor ID: ${application.distributorId}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack
                        )
                        if (application.distributorPassword.isNotBlank()) {
                            Text(
                                text = "Password: ${application.distributorPassword}",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandBlack
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = OutlineLight)

            // Status Action Buttons
            if (isUpdating) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = BrandBlack,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Updating status in Firebase RTDB…",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandMuted
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isPending = application.status == DistributorApplication.STATUS_PENDING
                    val isApproved = application.status == DistributorApplication.STATUS_APPROVED
                    val isRejected = application.status == DistributorApplication.STATUS_REJECTED

                    OutlinedButton(
                        onClick = { onUpdateStatus(DistributorApplication.STATUS_PENDING) },
                        enabled = !isPending,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dist_app_pending_${application.id}")
                    ) {
                        Text(
                            text = "Pending",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isPending) StatusAmber else BrandBlack,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = { onUpdateStatus(DistributorApplication.STATUS_APPROVED) },
                        enabled = !isApproved,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusGreen,
                            contentColor = Color.White,
                            disabledContainerColor = StatusGreenSoft,
                            disabledContentColor = StatusGreen
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dist_app_approve_${application.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isApproved) "Approved" else "Approve",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = { onUpdateStatus(DistributorApplication.STATUS_REJECTED) },
                        enabled = !isRejected,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusRed,
                            contentColor = Color.White,
                            disabledContainerColor = StatusRedSoft,
                            disabledContentColor = StatusRed
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dist_app_reject_${application.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isRejected) "Rejected" else "Reject",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    previewDocument?.let { doc ->
        KycDocumentPreviewDialog(
            document = doc,
            onOpenExternal = {
                openDecodedDocumentExternally(context, doc.label, doc.decoded)
            },
            onDismiss = { previewDocument = null }
        )
    }

    rejectDocTarget?.let { (docKey, docTitle) ->
        RejectDocumentReasonDialog(
            docTitle = docTitle,
            onConfirmReject = { reason ->
                rejectDocTarget = null
                onRejectDocument(docKey, reason)
            },
            onDismiss = { rejectDocTarget = null }
        )
    }
}

private data class PreviewableKycDoc(
    val label: String,
    val bitmap: ImageBitmap,
    val decoded: DecodedDocumentBytes
)

private fun openOrPreviewKycDocument(
    context: Context,
    label: String,
    rawDocument: String,
    onPreviewImage: (PreviewableKycDoc) -> Unit
) {
    val cleanValue = rawDocument.trim()
    if (cleanValue.startsWith("http://", ignoreCase = true) ||
        cleanValue.startsWith("https://", ignoreCase = true)
    ) {
        runCatching {
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanValue)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(viewIntent)
        }.onFailure {
            Toast.makeText(
                context,
                "No app found to open $label",
                Toast.LENGTH_SHORT
            ).show()
        }
        return
    }

    val decoded = ImageBase64Util.decodeDataUrlOrBase64(cleanValue)
    if (decoded == null) {
        Toast.makeText(
            context,
            "Invalid document URL or Base64 data for $label",
            Toast.LENGTH_SHORT
        ).show()
        return
    }

    if (decoded.isImage) {
        val bitmap = ImageBase64Util.decodeBase64ToImageBitmap(cleanValue)
        if (bitmap != null) {
            onPreviewImage(PreviewableKycDoc(label = label, bitmap = bitmap, decoded = decoded))
            return
        }
    }

    // Fallback for PDFs or images that couldn't be decoded inline: write temp file and open via FileProvider
    openDecodedDocumentExternally(context, label, decoded)
}

private fun openDecodedDocumentExternally(
    context: Context,
    label: String,
    decoded: DecodedDocumentBytes
) {
    val uri = ImageBase64Util.writeDocumentToCacheUri(context, label, decoded)
    if (uri == null) {
        Toast.makeText(
            context,
            "Could not prepare $label for viewing",
            Toast.LENGTH_SHORT
        ).show()
        return
    }
    runCatching {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, decoded.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(viewIntent)
    }.onFailure {
        Toast.makeText(
            context,
            "No viewer app found for $label (${decoded.mimeType})",
            Toast.LENGTH_SHORT
        ).show()
    }
}

@Composable
private fun KycDocumentPreviewDialog(
    document: PreviewableKycDoc,
    onOpenExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = BrandBlack,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .border(1.5.dp, BrandYellow, RoundedCornerShape(22.dp))
                .testTag("kyc_document_preview_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = BrandYellow,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = document.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandYellow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("kyc_preview_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close preview",
                            tint = Color.White
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .background(Color.Black)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                if (nextScale > 1f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = document.bitmap,
                        contentDescription = document.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offsetX,
                                translationY = offsetY
                            )
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, BrandYellow.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Reset Zoom",
                            color = BrandYellow,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onOpenExternal,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandYellow,
                            contentColor = BrandBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kyc_preview_open_external_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Open App",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun copyTextToClipboard(context: Context, label: String, value: String) {
    val clean = value.trim()
    if (clean.isBlank()) return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, clean))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}

@Composable
private fun RejectDocumentReasonDialog(
    docTitle: String,
    onConfirmReject: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val quickReasons = listOf(
        "Blurry image",
        "Details mismatch",
        "Expired/Unclear",
        "Cropped/Incomplete"
    )
    var reasonInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, BrandBlack, RoundedCornerShape(22.dp))
                .testTag("reject_doc_reason_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StatusRedSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = StatusRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reject $docTitle",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = BrandBlack
                        )
                        Text(
                            text = "Only this document will require re-upload.",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                    }
                }

                // Quick reason chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickReasons.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { preset ->
                                val selected = reasonInput.equals(preset, ignoreCase = true)
                                Surface(
                                    onClick = {
                                        reasonInput = preset
                                        validationError = null
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) BrandBlack else BrandYellowSoft,
                                    border = BorderStroke(1.dp, if (selected) BrandYellow else OutlineLight),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    ) {
                                        Text(
                                            text = preset,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) BrandYellow else BrandBlack,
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
                    value = reasonInput,
                    onValueChange = {
                        reasonInput = it
                        validationError = null
                    },
                    label = { Text("Rejection reason") },
                    placeholder = { Text("e.g., Blurry image") },
                    singleLine = false,
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StatusRed,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reject_doc_reason_input")
                )

                validationError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold, color = BrandBlack)
                    }
                    Button(
                        onClick = {
                            val clean = reasonInput.trim()
                            if (clean.isBlank()) {
                                validationError = "Please select or enter a reason."
                                return@Button
                            }
                            onConfirmReject(clean)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reject_doc_confirm_button")
                    ) {
                        Text("Reject Doc", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplicationInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    onCopy: (() -> Unit)? = null,
    testTag: String? = null
) {
    val baseModifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .let { m -> if (onCopy != null) m.clickable(onClick = onCopy) else m }
        .let { m -> if (testTag != null) m.testTag(testTag) else m }
        .padding(horizontal = 4.dp, vertical = 6.dp)

    Row(
        modifier = baseModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = BrandMuted,
            modifier = Modifier.size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = BrandMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = BrandBlack
            )
        }
        if (onCopy != null) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "Copy $label",
                tint = BrandMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
