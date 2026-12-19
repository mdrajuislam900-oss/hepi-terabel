package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CaptainKycEntity
import com.example.data.local.UserEntity
import com.example.data.model.VehicleType
import com.example.ui.components.MonoBadge
import com.example.ui.components.icon
import com.example.ui.theme.BrandBlack
import com.example.ui.theme.BrandBlackElevated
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
import kotlinx.coroutines.launch

@Composable
fun CaptainKycScreen(
    user: UserEntity,
    existingKyc: CaptainKycEntity?,
    onSaveDraft: (CaptainKycEntity) -> Unit,
    onSubmitKyc: (CaptainKycEntity) -> Unit,
    onSyncNow: () -> Unit,
    onSwitchToRider: () -> Unit,
    modifier: Modifier = Modifier
) {
    val initialStatus = existingKyc?.kycStatus ?: CaptainKycEntity.STATUS_NOT_SUBMITTED
    var isEditingAfterReject by remember(initialStatus) { mutableStateOf(false) }

    when {
        initialStatus == CaptainKycEntity.STATUS_PENDING -> {
            CaptainKycPendingView(
                kyc = existingKyc ?: CaptainKycEntity(phone = user.phone, fullName = user.name),
                onSyncNow = onSyncNow,
                onSwitchToRider = onSwitchToRider,
                modifier = modifier
            )
        }

        initialStatus == CaptainKycEntity.STATUS_REJECTED && !isEditingAfterReject -> {
            CaptainKycRejectedView(
                kyc = existingKyc ?: CaptainKycEntity(phone = user.phone, fullName = user.name),
                onFixAndResubmit = { isEditingAfterReject = true },
                onSwitchToRider = onSwitchToRider,
                modifier = modifier
            )
        }

        else -> {
            CaptainKycWizardView(
                user = user,
                existingKyc = existingKyc,
                onSaveDraft = onSaveDraft,
                onSubmitKyc = { finalKyc ->
                    isEditingAfterReject = false
                    onSubmitKyc(finalKyc)
                },
                onSwitchToRider = onSwitchToRider,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun CaptainKycPendingView(
    kyc: CaptainKycEntity,
    onSyncNow: () -> Unit,
    onSwitchToRider: () -> Unit,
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
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = BrandBlack
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(BrandYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassTop,
                            contentDescription = "Verification pending",
                            tint = BrandBlack,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = StatusAmberSoft) {
                        Text(
                            text = "VERIFICATION PENDING",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = StatusAmber,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = "Waiting for Admin Approval",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Thanks, ${kyc.fullName.ifBlank { "Captain" }}! Your documents are synced to Firebase. You can go Online once Admin approves your KYC.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 5-Step Status Checklist
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Submitted Verification Steps (${kyc.completedStepsCount()}/5)",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrandBlack
                    )
                    KycCheckRow("Personal Details", kyc.personalDone, "${kyc.vehicle().displayName} · ${kyc.vehicleNumber}")
                    KycCheckRow("Aadhaar Card (Front & Back)", kyc.aadhaarDone, maskAadhaar(kyc.aadhaarNumber))
                    KycCheckRow("Driving Licence (DL)", kyc.dlDone, kyc.dlNumber)
                    KycCheckRow("Vehicle RC Certificate", kyc.rcDone, kyc.rcNumber)
                    KycCheckRow("Live Selfie / Profile Photo", kyc.selfieDone, if (kyc.selfieBase64.isNotBlank()) "Uploaded" else "Missing")
                }
            }

            Button(
                onClick = onSyncNow,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandYellow,
                    contentColor = BrandBlack
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("kyc_pending_refresh_button")
            ) {
                Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Check Approval Status", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = onSwitchToRider,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(imageVector = Icons.Rounded.TwoWheeler, contentDescription = null, tint = BrandBlack, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Switch to Rider Mode", color = BrandBlack, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun CaptainKycRejectedView(
    kyc: CaptainKycEntity,
    onFixAndResubmit: () -> Unit,
    onSwitchToRider: () -> Unit,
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
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, StatusRed.copy(alpha = 0.6f), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                color = StatusRedSoft
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(StatusRed.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "KYC rejected",
                            tint = StatusRed,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = "KYC Verification Rejected",
                        style = MaterialTheme.typography.headlineMedium,
                        color = StatusRed,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "ADMIN REASON",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusRed,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = kyc.rejectionReason.ifBlank { "Please re-upload clear and valid documents." },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandBlack
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onFixAndResubmit,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandBlack,
                    contentColor = BrandYellow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("kyc_reupload_button")
            ) {
                Icon(imageVector = Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Fix & Re-upload Documents", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = onSwitchToRider,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Switch to Rider Mode", color = BrandBlack, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun CaptainKycWizardView(
    user: UserEntity,
    existingKyc: CaptainKycEntity?,
    onSaveDraft: (CaptainKycEntity) -> Unit,
    onSubmitKyc: (CaptainKycEntity) -> Unit,
    onSwitchToRider: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentStep by remember { mutableIntStateOf(1) } // 1..4
    var fullName by remember(existingKyc?.phone) { mutableStateOf(existingKyc?.fullName?.ifBlank { user.name } ?: user.name) }
    var vehicleType by remember(existingKyc?.phone) { mutableStateOf(existingKyc?.vehicle() ?: VehicleType.BIKE) }
    var vehicleNumber by remember(existingKyc?.phone) { mutableStateOf(existingKyc?.vehicleNumber?.ifBlank { user.vehicleNumber } ?: user.vehicleNumber) }

    var aadhaarNumber by remember(existingKyc?.phone) { mutableStateOf(existingKyc?.aadhaarNumber.orEmpty()) }
    var aadhaarFrontB64 by remember(existingKyc?.phone) { mutableStateOf(existingKyc?.aadhaarFrontBase64.orEmpty()) }
    var aadhaarBackB64 by remember(existingKyc?.phone) { mutableStateOf(existingKyc?.aadhaarBackBase64.orEmpty()) }

    var dlNumber by remember(existingKyc?.phone) { mutableStateOf(existingKyc?.dlNumber.orEmpty()) }
    var dlPhotoB64 by remember(existingKyc?.phone) { mutableStateOf(existingKyc?.dlPhotoBase64.orEmpty()) }

    var rcNumber by remember(existingKyc?.phone) { mutableStateOf(existingKyc?.rcNumber.orEmpty()) }
    var rcPhotoB64 by remember(existingKyc?.phone) { mutableStateOf(existingKyc?.rcPhotoBase64.orEmpty()) }

    var selfieB64 by remember(existingKyc?.phone) { mutableStateOf(existingKyc?.selfieBase64.orEmpty()) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var busySlot by remember { mutableStateOf<String?>(null) }
    var activePickerSlot by remember { mutableStateOf<String?>(null) }
    var zoomPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }

    val personalDone = fullName.trim().length >= 2 && vehicleNumber.trim().length >= 6
    val aadhaarDone = aadhaarNumber.length == 12 && aadhaarFrontB64.isNotBlank() && aadhaarBackB64.isNotBlank()
    val dlDone = dlNumber.trim().length >= 5 && dlPhotoB64.isNotBlank()
    val rcDone = rcNumber.trim().length >= 5 && rcPhotoB64.isNotBlank()
    val selfieDone = selfieB64.isNotBlank()

    fun buildSnapshot(): CaptainKycEntity = CaptainKycEntity(
        phone = user.phone,
        fullName = fullName.trim(),
        vehicleType = vehicleType.name,
        vehicleNumber = vehicleNumber.trim().uppercase(),
        aadhaarNumber = aadhaarNumber.trim(),
        aadhaarFrontBase64 = aadhaarFrontB64,
        aadhaarBackBase64 = aadhaarBackB64,
        dlNumber = dlNumber.trim().uppercase(),
        dlPhotoBase64 = dlPhotoB64,
        rcNumber = rcNumber.trim().uppercase(),
        rcPhotoBase64 = rcPhotoB64,
        selfieBase64 = selfieB64,
        personalDone = personalDone,
        aadhaarDone = aadhaarDone,
        dlDone = dlDone,
        rcDone = rcDone,
        selfieDone = selfieDone,
        kycStatus = existingKyc?.kycStatus ?: CaptainKycEntity.STATUS_NOT_SUBMITTED,
        rejectionReason = existingKyc?.rejectionReason.orEmpty()
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val slot = activePickerSlot
        if (uri != null && slot != null) {
            busySlot = slot
            scope.launch {
                val maxPx = if (slot == "selfie") 400 else 560
                val encoded = ImageBase64Util.uriToCompressedBase64(context, uri, maxDimensionPx = maxPx)
                busySlot = null
                if (encoded == null) {
                    errorMessage = "Could not load selected image. Try another photo."
                } else {
                    errorMessage = null
                    when (slot) {
                        "aadhaar_front" -> aadhaarFrontB64 = encoded
                        "aadhaar_back" -> aadhaarBackB64 = encoded
                        "dl" -> dlPhotoB64 = encoded
                        "rc" -> rcPhotoB64 = encoded
                        "selfie" -> selfieB64 = encoded
                    }
                    onSaveDraft(buildSnapshot())
                }
            }
        }
    }

    fun launchPhotoPicker(slot: String) {
        activePickerSlot = slot
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val completedCheckpoints = listOf(personalDone, aadhaarDone, dlDone, rcDone, selfieDone).count { it }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + Verification Progress Tracker
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = BrandBlack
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BrandYellow),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = "Captain KYC",
                                    tint = BrandBlack,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Captain KYC",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "Step $currentStep of 4 · $completedCheckpoints/5 checks done",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrandYellow
                                )
                            }
                        }

                        TextButton(onClick = onSwitchToRider) {
                            Text("Rider Mode", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    LinearProgressIndicator(
                        progress = { currentStep / 4f },
                        color = BrandYellow,
                        trackColor = BrandBlackElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        KycStepMiniChip("Personal", personalDone)
                        KycStepMiniChip("Aadhaar", aadhaarDone)
                        KycStepMiniChip("DL", dlDone)
                        KycStepMiniChip("RC", rcDone)
                        KycStepMiniChip("Selfie", selfieDone)
                    }
                }
            }

            // Step Card Content
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = SurfaceCard,
                shadowElevation = 2.dp
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                    label = "kyc_step"
                ) { step ->
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (step) {
                            1 -> {
                                Text("Step 1: Personal Details", style = MaterialTheme.typography.titleLarge, color = BrandBlack)
                                Text(
                                    "Complete your profile and vehicle information to start verification.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandMuted
                                )
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it; errorMessage = null },
                                    label = { Text("Full Name (as per Aadhaar)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BrandBlack,
                                        unfocusedBorderColor = OutlineLight
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("kyc_name_input")
                                )
                                OutlinedTextField(
                                    value = "+91 ${user.phone}",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Verified Mobile Number") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = OutlineLight,
                                        unfocusedContainerColor = SurfaceVariantLight.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Text("Vehicle Type", style = MaterialTheme.typography.labelLarge, color = BrandBlack)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    VehicleType.entries.forEach { vType ->
                                        val selected = vehicleType == vType
                                        Surface(
                                            onClick = { vehicleType = vType },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) BrandYellow else SurfaceVariantLight,
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) BrandBlack else OutlineLight,
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .testTag("kyc_vehicle_${vType.name.lowercase()}")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = vType.icon(),
                                                    contentDescription = vType.displayName,
                                                    tint = BrandBlack,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    text = vType.displayName.substringBefore(" "),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = BrandBlack
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = vehicleNumber,
                                    onValueChange = { vehicleNumber = it.uppercase(); errorMessage = null },
                                    label = { Text("Vehicle Number") },
                                    placeholder = { Text("e.g., KA 05 HT 4821") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BrandBlack,
                                        unfocusedBorderColor = OutlineLight
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("kyc_vehicle_number_input")
                                )
                            }

                            2 -> {
                                Text("Step 2: Aadhaar Card", style = MaterialTheme.typography.titleLarge, color = BrandBlack)
                                Text(
                                    "Enter your 12-digit Aadhaar number and upload clear Front & Back photos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandMuted
                                )
                                OutlinedTextField(
                                    value = aadhaarNumber,
                                    onValueChange = {
                                        aadhaarNumber = it.filter { c -> c.isDigit() }.take(12)
                                        errorMessage = null
                                    },
                                    label = { Text("Aadhaar Number (12 digits)") },
                                    placeholder = { Text("0000 0000 0000") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = BrandBlack) },
                                    supportingText = { Text("${aadhaarNumber.length}/12 digits") },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BrandBlack,
                                        unfocusedBorderColor = OutlineLight
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("kyc_aadhaar_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DocumentUploadCard(
                                        title = "Aadhaar Front",
                                        base64 = aadhaarFrontB64,
                                        isLoading = busySlot == "aadhaar_front",
                                        onUploadClick = { launchPhotoPicker("aadhaar_front") },
                                        onZoomClick = { zoomPhoto = "Aadhaar Front" to aadhaarFrontB64 },
                                        modifier = Modifier.weight(1f).testTag("kyc_upload_aadhaar_front")
                                    )
                                    DocumentUploadCard(
                                        title = "Aadhaar Back",
                                        base64 = aadhaarBackB64,
                                        isLoading = busySlot == "aadhaar_back",
                                        onUploadClick = { launchPhotoPicker("aadhaar_back") },
                                        onZoomClick = { zoomPhoto = "Aadhaar Back" to aadhaarBackB64 },
                                        modifier = Modifier.weight(1f).testTag("kyc_upload_aadhaar_back")
                                    )
                                }
                            }

                            3 -> {
                                Text("Step 3: DL & Vehicle RC", style = MaterialTheme.typography.titleLarge, color = BrandBlack)
                                Text(
                                    "Upload your Driving Licence and Vehicle Registration Certificate.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandMuted
                                )
                                OutlinedTextField(
                                    value = dlNumber,
                                    onValueChange = { dlNumber = it.uppercase(); errorMessage = null },
                                    label = { Text("Driving Licence (DL) Number") },
                                    placeholder = { Text("e.g., KA052020001234") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BrandBlack,
                                        unfocusedBorderColor = OutlineLight
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("kyc_dl_input")
                                )
                                DocumentUploadCard(
                                    title = "Driving Licence Photo",
                                    base64 = dlPhotoB64,
                                    isLoading = busySlot == "dl",
                                    onUploadClick = { launchPhotoPicker("dl") },
                                    onZoomClick = { zoomPhoto = "Driving Licence" to dlPhotoB64 },
                                    modifier = Modifier.fillMaxWidth().testTag("kyc_upload_dl")
                                )

                                OutlinedTextField(
                                    value = rcNumber,
                                    onValueChange = { rcNumber = it.uppercase(); errorMessage = null },
                                    label = { Text("Vehicle RC Number") },
                                    placeholder = { Text("e.g., RCKA05HT4821") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BrandBlack,
                                        unfocusedBorderColor = OutlineLight
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("kyc_rc_input")
                                )
                                DocumentUploadCard(
                                    title = "Vehicle RC Photo",
                                    base64 = rcPhotoB64,
                                    isLoading = busySlot == "rc",
                                    onUploadClick = { launchPhotoPicker("rc") },
                                    onZoomClick = { zoomPhoto = "Vehicle RC" to rcPhotoB64 },
                                    modifier = Modifier.fillMaxWidth().testTag("kyc_upload_rc")
                                )
                            }

                            4 -> {
                                Text("Step 4: Live Selfie & Submit", style = MaterialTheme.typography.titleLarge, color = BrandBlack)
                                Text(
                                    "Upload a clear selfie so riders and Admin can verify your identity.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandMuted
                                )
                                DocumentUploadCard(
                                    title = "Selfie / Profile Photo",
                                    base64 = selfieB64,
                                    isLoading = busySlot == "selfie",
                                    isSelfie = true,
                                    onUploadClick = { launchPhotoPicker("selfie") },
                                    onZoomClick = { zoomPhoto = "Live Selfie" to selfieB64 },
                                    modifier = Modifier.fillMaxWidth().testTag("kyc_upload_selfie")
                                )

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = BrandYellowSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Verification Checklist ($completedCheckpoints/5)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandBlack
                                        )
                                        KycCheckRow("Personal Details", personalDone, vehicleNumber)
                                        KycCheckRow("Aadhaar Card", aadhaarDone, maskAadhaar(aadhaarNumber))
                                        KycCheckRow("Driving Licence", dlDone, dlNumber)
                                        KycCheckRow("Vehicle RC", rcDone, rcNumber)
                                        KycCheckRow("Live Selfie", selfieDone, if (selfieDone) "Ready" else "Required")
                                    }
                                }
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
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        // Wizard Navigation Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (currentStep > 1) {
                                OutlinedButton(
                                    onClick = {
                                        errorMessage = null
                                        currentStep -= 1
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).height(50.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = BrandBlack, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Back", color = BrandBlack, style = MaterialTheme.typography.labelLarge)
                                }
                            }

                            Button(
                                onClick = {
                                    when (currentStep) {
                                        1 -> {
                                            if (!personalDone) {
                                                errorMessage = "Enter your full name and a valid vehicle number."
                                            } else {
                                                errorMessage = null
                                                onSaveDraft(buildSnapshot())
                                                currentStep = 2
                                            }
                                        }
                                        2 -> {
                                            if (aadhaarNumber.length != 12) {
                                                errorMessage = "Aadhaar number must be exactly 12 digits."
                                            } else if (aadhaarFrontB64.isBlank() || aadhaarBackB64.isBlank()) {
                                                errorMessage = "Upload both Aadhaar Front and Back photos."
                                            } else {
                                                errorMessage = null
                                                onSaveDraft(buildSnapshot())
                                                currentStep = 3
                                            }
                                        }
                                        3 -> {
                                            if (!dlDone) {
                                                errorMessage = "Enter DL number and upload DL photo."
                                            } else if (!rcDone) {
                                                errorMessage = "Enter RC number and upload RC photo."
                                            } else {
                                                errorMessage = null
                                                onSaveDraft(buildSnapshot())
                                                currentStep = 4
                                            }
                                        }
                                        4 -> {
                                            if (!selfieDone) {
                                                errorMessage = "Please upload a live selfie / profile photo."
                                            } else if (!personalDone || !aadhaarDone || !dlDone || !rcDone) {
                                                errorMessage = "Complete all earlier steps before submitting."
                                            } else {
                                                errorMessage = null
                                                onSubmitKyc(buildSnapshot())
                                            }
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (currentStep == 4) BrandYellow else BrandBlack,
                                    contentColor = if (currentStep == 4) BrandBlack else BrandYellow
                                ),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(50.dp)
                                    .testTag(if (currentStep == 4) "kyc_submit_button" else "kyc_next_button")
                            ) {
                                Text(
                                    text = if (currentStep == 4) "Submit for Verification" else "Save & Continue",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                if (currentStep < 4) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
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
private fun DocumentUploadCard(
    title: String,
    base64: String,
    isLoading: Boolean,
    isSelfie: Boolean = false,
    onUploadClick: () -> Unit,
    onZoomClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(base64) { ImageBase64Util.decodeBase64ToImageBitmap(base64) }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (bitmap != null) 2.dp else 1.dp,
                color = if (bitmap != null) StatusGreen else OutlineLight,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { if (bitmap != null) onZoomClick() else onUploadClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (bitmap != null) StatusGreenSoft.copy(alpha = 0.45f) else SurfaceVariantLight
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isLoading) {
                Box(modifier = Modifier.height(92.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BrandBlack, modifier = Modifier.size(28.dp))
                }
            } else if (bitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(105.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = CircleShape,
                        color = BrandBlack.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ZoomIn,
                            contentDescription = "Zoom $title",
                            tint = BrandYellow,
                            modifier = Modifier.padding(4.dp).size(16.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(BrandYellow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSelfie) Icons.Rounded.Face else Icons.Rounded.AddAPhoto,
                        contentDescription = "Upload $title",
                        tint = BrandBlack,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = BrandBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            TextButton(
                onClick = onUploadClick,
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = if (bitmap != null) "Change Photo" else "Choose Photo",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandBlack,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun KycStepMiniChip(label: String, done: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = "$label ${if (done) "complete" else "pending"}",
            tint = if (done) BrandYellow else Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = if (done) Color.White else Color.White.copy(alpha = 0.55f),
            maxLines = 1
        )
    }
}

@Composable
fun KycCheckRow(
    title: String,
    done: Boolean,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = "$title ${if (done) "completed" else "incomplete"}",
            tint = if (done) StatusGreen else BrandMuted,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = BrandBlack
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        MonoBadge(
            text = if (done) "DONE" else "TODO",
            backgroundColor = if (done) StatusGreenSoft else SurfaceVariantLight,
            textColor = if (done) StatusGreen else BrandMuted
        )
    }
}

@Composable
fun ZoomablePhotoDialog(
    title: String,
    base64: String,
    onDismiss: () -> Unit
) {
    val bitmap = remember(base64) { ImageBase64Util.decodeBase64ToImageBitmap(base64) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BrandBlack.copy(alpha = 0.94f))
                .clickable(onClick = onDismiss)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = BrandYellow
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close preview",
                            tint = Color.White
                        )
                    }
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(18.dp))
                    )
                } else {
                    Text(
                        text = "No image uploaded",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

fun maskAadhaar(number: String): String {
    val clean = number.filter { it.isDigit() }
    return if (clean.length == 12) {
        "${clean.substring(0, 4)} ${clean.substring(4, 8)} ${clean.substring(8, 12)}"
    } else clean
}
