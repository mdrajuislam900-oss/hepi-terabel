package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ImageNotSupported
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CaptainKycEntity
import com.example.data.local.UserEntity
import com.example.data.model.UserRole
import com.example.ui.AdminKycFilter
import com.example.ui.components.MonoBadge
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
import com.example.util.ImageBase64Util

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminKycVerificationContent(
    users: List<UserEntity>,
    kycMap: Map<String, CaptainKycEntity>,
    filter: AdminKycFilter,
    onFilterSelect: (AdminKycFilter) -> Unit,
    onApproveCaptain: (String, String) -> Unit,
    onRejectCaptain: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val captains = users.filter { it.userRole() == UserRole.CAPTAIN }
    var selectedPhone by remember { mutableStateOf<String?>(null) }
    var zoomPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }

    val statusFor: (UserEntity) -> String = { captain ->
        kycMap[captain.phone]?.kycStatus ?: CaptainKycEntity.STATUS_NOT_SUBMITTED
    }

    val pendingCount = captains.count {
        val s = statusFor(it)
        s == CaptainKycEntity.STATUS_PENDING || s == CaptainKycEntity.STATUS_NOT_SUBMITTED
    }
    val approvedCount = captains.count { statusFor(it) == CaptainKycEntity.STATUS_APPROVED }
    val rejectedCount = captains.count { statusFor(it) == CaptainKycEntity.STATUS_REJECTED }

    val filteredCaptains = captains.filter { captain ->
        val s = statusFor(captain)
        when (filter) {
            AdminKycFilter.ALL -> true
            AdminKycFilter.PENDING ->
                s == CaptainKycEntity.STATUS_PENDING || s == CaptainKycEntity.STATUS_NOT_SUBMITTED
            AdminKycFilter.APPROVED -> s == CaptainKycEntity.STATUS_APPROVED
            AdminKycFilter.REJECTED -> s == CaptainKycEntity.STATUS_REJECTED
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
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "KYC Verification",
                style = MaterialTheme.typography.headlineLarge,
                color = BrandBlack
            )
            Text(
                text = "Tap any Captain to inspect documents, check progress, and approve or reject.",
                style = MaterialTheme.typography.bodySmall,
                color = BrandMuted
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminKycFilter.entries.forEach { option ->
                    val count = when (option) {
                        AdminKycFilter.ALL -> captains.size
                        AdminKycFilter.PENDING -> pendingCount
                        AdminKycFilter.APPROVED -> approvedCount
                        AdminKycFilter.REJECTED -> rejectedCount
                    }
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
                            .testTag("admin_kyc_filter_${option.name.lowercase()}")
                    ) {
                        Text(
                            text = "${option.label} ($count)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) BrandYellow else BrandBlack,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredCaptains.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No captains in this KYC status.",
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
                    items(filteredCaptains, key = { it.phone }) { captain ->
                        val kyc = kycMap[captain.phone] ?: CaptainKycEntity(
                            phone = captain.phone,
                            fullName = captain.name,
                            vehicleNumber = captain.vehicleNumber
                        )
                        AdminKycListCard(
                            captain = captain,
                            kyc = kyc,
                            onClick = { selectedPhone = captain.phone }
                        )
                    }
                }
            }
        }
    }

    selectedPhone?.let { phone ->
        val captain = captains.firstOrNull { it.phone == phone }
        if (captain != null) {
            val kyc = kycMap[phone] ?: CaptainKycEntity(
                phone = phone,
                fullName = captain.name,
                vehicleNumber = captain.vehicleNumber
            )
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { selectedPhone = null },
                sheetState = sheetState,
                containerColor = SurfaceCard
            ) {
                AdminKycReviewModalContent(
                    captain = captain,
                    kyc = kyc,
                    onZoomPhoto = { title, b64 -> zoomPhoto = title to b64 },
                    onApprove = {
                        onApproveCaptain(captain.phone, captain.name)
                        selectedPhone = null
                    },
                    onReject = { reason ->
                        onRejectCaptain(captain.phone, captain.name, reason)
                        selectedPhone = null
                    }
                )
            }
        }
    }

    zoomPhoto?.let { (title, b64) ->
        ZoomablePhotoDialog(
            title = title,
            base64 = b64,
            onDismiss = { zoomPhoto = null }
        )
    }
}

@Composable
private fun AdminKycListCard(
    captain: UserEntity,
    kyc: CaptainKycEntity,
    onClick: () -> Unit
) {
    val (badgeBg, badgeFg, badgeText) = when (kyc.kycStatus) {
        CaptainKycEntity.STATUS_APPROVED -> Triple(StatusGreenSoft, StatusGreen, "APPROVED")
        CaptainKycEntity.STATUS_PENDING -> Triple(StatusAmberSoft, StatusAmber, "PENDING")
        CaptainKycEntity.STATUS_REJECTED -> Triple(StatusRedSoft, StatusRed, "REJECTED")
        else -> Triple(SurfaceVariantLight, BrandMuted, "INCOMPLETE")
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = if (kyc.kycStatus == CaptainKycEntity.STATUS_PENDING) 2.dp else 1.dp,
                color = if (kyc.kycStatus == CaptainKycEntity.STATUS_PENDING) BrandYellow else OutlineLight,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .testTag("admin_kyc_card_${captain.phone}"),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (kyc.kycStatus == CaptainKycEntity.STATUS_APPROVED) BrandYellow else BrandBlack),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = captain.name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (kyc.kycStatus == CaptainKycEntity.STATUS_APPROVED) BrandBlack else BrandYellow
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = captain.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = BrandBlack
                )
                Text(
                    text = "+91 ${captain.phone} · ${kyc.vehicle().displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandMuted
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonoBadge(
                        text = kyc.vehicleNumber.ifBlank { captain.vehicleNumber.ifBlank { "No Plate" } },
                        backgroundColor = SurfaceVariantLight,
                        textColor = BrandBlack
                    )
                    Text(
                        text = "${kyc.completedStepsCount()}/5 steps",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandMuted
                    )
                }
            }

            Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun AdminKycReviewModalContent(
    captain: UserEntity,
    kyc: CaptainKycEntity,
    onZoomPhoto: (String, String) -> Unit,
    onApprove: () -> Unit,
    onReject: (String) -> Unit
) {
    var rejectionReason by remember(kyc.phone) { mutableStateOf(kyc.rejectionReason) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = captain.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrandBlack
                )
                Text(
                    text = "+91 ${captain.phone} · ${kyc.vehicle().displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = BrandMuted
                )
                if (captain.email.isNotBlank()) {
                    Text(
                        text = captain.email,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = BrandBlack
                    )
                }
                if (captain.distributorId.isNotBlank()) {
                    Text(
                        text = "Distributor ID: ${captain.distributorId}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = BrandMuted
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = "KYC review",
                tint = BrandBlack,
                modifier = Modifier.size(28.dp)
            )
        }

        // Step Completion Checklist
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceVariantLight.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Verification Steps (${kyc.completedStepsCount()}/5 Completed)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlack
                )
                KycCheckRow("Personal Details", kyc.personalDone, "${kyc.vehicle().displayName} · ${kyc.vehicleNumber}")
                KycCheckRow("Aadhaar Card", kyc.aadhaarDone, maskAadhaar(kyc.aadhaarNumber))
                KycCheckRow("Driving Licence (DL)", kyc.dlDone, kyc.dlNumber)
                KycCheckRow("Vehicle RC", kyc.rcDone, kyc.rcNumber)
                KycCheckRow("Live Selfie", kyc.selfieDone, if (kyc.selfieBase64.isNotBlank()) "Photo uploaded" else "No photo")
            }
        }

        // Document Numbers Summary
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = BrandYellowSoft,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Document Numbers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = BrandBlack)
                DocNumberRow("Aadhaar", maskAadhaar(kyc.aadhaarNumber).ifBlank { "Not entered" })
                DocNumberRow("DL Number", kyc.dlNumber.ifBlank { "Not entered" })
                DocNumberRow("RC Number", kyc.rcNumber.ifBlank { "Not entered" })
                DocNumberRow("Vehicle No.", kyc.vehicleNumber.ifBlank { "Not entered" })
            }
        }

        // Uploaded Photos Gallery (Click to Zoom)
        Text("Uploaded Photos (tap to zoom)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = BrandBlack)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReviewPhotoTile("Aadhaar Front", kyc.aadhaarFrontBase64, onZoomPhoto, Modifier.weight(1f))
            ReviewPhotoTile("Aadhaar Back", kyc.aadhaarBackBase64, onZoomPhoto, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReviewPhotoTile("Driving Licence", kyc.dlPhotoBase64, onZoomPhoto, Modifier.weight(1f))
            ReviewPhotoTile("Vehicle RC", kyc.rcPhotoBase64, onZoomPhoto, Modifier.weight(1f))
            ReviewPhotoTile("Live Selfie", kyc.selfieBase64, onZoomPhoto, Modifier.weight(1f))
        }

        HorizontalDivider(color = OutlineLight)

        // Approve Button
        Button(
            onClick = onApprove,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BrandYellow,
                contentColor = BrandBlack
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("admin_approve_captain_button")
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Approve Captain", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
        }

        // Reject with Reason
        OutlinedTextField(
            value = rejectionReason,
            onValueChange = { rejectionReason = it },
            label = { Text("Rejection reason (if rejecting)") },
            placeholder = { Text("e.g., Blurry Aadhaar photo") },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = StatusRed,
                unfocusedBorderColor = OutlineLight
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_rejection_reason_input")
        )

        Button(
            onClick = { onReject(rejectionReason) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = StatusRed,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("admin_reject_captain_button")
        ) {
            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Reject KYC", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DocNumberRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = BrandBlack.copy(alpha = 0.72f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = BrandBlack)
    }
}

@Composable
private fun ReviewPhotoTile(
    title: String,
    base64: String,
    onZoom: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(base64) { ImageBase64Util.decodeBase64ToImageBitmap(base64) }
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, OutlineLight, RoundedCornerShape(12.dp))
            .clickable(enabled = bitmap != null) { onZoom(title, base64) },
        color = SurfaceVariantLight,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (bitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = CircleShape,
                        color = BrandBlack.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Zoom $title",
                            tint = BrandYellow,
                            modifier = Modifier.padding(3.dp).size(13.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(78.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ImageNotSupported,
                        contentDescription = "Not uploaded",
                        tint = BrandMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = BrandBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
