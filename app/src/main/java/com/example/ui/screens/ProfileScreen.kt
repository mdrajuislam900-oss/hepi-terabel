package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.data.local.CaptainKycEntity
import com.example.data.local.ReportEntity
import com.example.data.local.RideEntity
import com.example.data.local.UserEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.RideStatus
import com.example.data.model.UserRole
import com.example.data.model.VehicleType
import com.example.data.remote.CloudSyncState
import com.example.data.remote.CloudSyncStatus
import com.example.ui.components.MonoBadge
import com.example.ui.components.icon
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
import com.example.util.ImageBase64Util
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    user: UserEntity,
    userRides: List<RideEntity>,
    userReports: List<ReportEntity>,
    captainKyc: CaptainKycEntity?,
    cloudSyncState: CloudSyncState,
    onUpdateProfile: (
        name: String,
        profilePhotoBase64: String,
        vehicleType: VehicleType?,
        vehicleNumber: String?
    ) -> String?,
    onSelectDefaultPayment: (PaymentMethod) -> Unit,
    onSubmitReport: (subject: String, message: String, targetRole: String) -> String?,
    onSyncNow: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val currentRole = user.userRole()
    val isCaptain = currentRole == UserRole.CAPTAIN

    // Strictly scoped to this logged-in user's rides
    val completedCount = userRides.count {
        it.rideStatus() == RideStatus.COMPLETED &&
            (if (isCaptain) it.captainPhone == user.phone else it.riderPhone == user.phone)
    }
    val totalFareValue = userRides
        .filter {
            it.rideStatus() == RideStatus.COMPLETED &&
                (if (isCaptain) it.captainPhone == user.phone else it.riderPhone == user.phone)
        }
        .sumOf { it.fareAmount }

    val effectivePhoto = user.profilePhotoBase64.ifBlank {
        if (isCaptain) captainKyc?.selfieBase64.orEmpty() else ""
    }
    val avatarBitmap = remember(effectivePhoto) {
        ImageBase64Util.decodeBase64ToImageBitmap(effectivePhoto)
    }
    val captainVehicleType = if (isCaptain) {
        captainKyc?.vehicle() ?: user.vehicleTypeEnum() ?: VehicleType.BIKE
    } else null
    val captainVehicleNumber = if (isCaptain) {
        user.vehicleNumber.ifBlank { captainKyc?.vehicleNumber.orEmpty() }
    } else ""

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isCaptain) "Captain Profile" else "Rider Profile",
                    style = MaterialTheme.typography.headlineLarge,
                    color = BrandBlack
                )
                OutlinedButton(
                    onClick = { showEditDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("profile_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit Profile",
                        tint = BrandBlack,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Edit Profile",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandBlack
                    )
                }
            }

            // Dark Identity Header Card (Strictly Isolated to Current Logged-In User)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = BrandBlack
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(BrandYellow)
                                .clickable { showEditDialog = true }
                                .testTag("profile_avatar_box"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap,
                                    contentDescription = "${user.name} profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = user.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandBlack
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "+91 ${user.phone}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = "ID: ${user.phone}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandYellow.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BrandYellow
                        ) {
                            Text(
                                text = currentRole.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProfileStatTile(
                            value = "$completedCount",
                            label = "Completed Rides",
                            modifier = Modifier.weight(1f)
                        )
                        ProfileStatTile(
                            value = "₹$totalFareValue",
                            label = if (isCaptain) "Total Earned" else "Total Rides Value",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Captain-Only Vehicle Details Card
            if (isCaptain && captainVehicleType != null) {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Registered Vehicle",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrandBlack
                            )
                            val kycApproved = captainKyc?.kycStatus == CaptainKycEntity.STATUS_APPROVED
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (kycApproved) StatusGreenSoft else BrandYellowSoft
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = if (kycApproved) StatusGreen else BrandBlack,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (kycApproved) "KYC Verified" else (captainKyc?.kycStatus?.uppercase() ?: "PENDING"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (kycApproved) StatusGreen else BrandBlack
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(BrandYellow),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = captainVehicleType.icon(),
                                    contentDescription = captainVehicleType.displayName,
                                    tint = BrandBlack,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = captainVehicleType.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrandBlack
                                )
                                Text(
                                    text = "Receives strictly ${captainVehicleType.displayName} ride requests",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandMuted
                                )
                            }
                            MonoBadge(
                                text = captainVehicleNumber.ifBlank { "UNSET" },
                                backgroundColor = BrandBlack,
                                textColor = BrandYellow
                            )
                        }
                    }
                }
            }

            // Default Payment Method Card (for Riders)
            if (!isCaptain) {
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
                            text = "Default Payment Method",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandBlack
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PaymentMethod.entries.forEach { method ->
                                val selected = user.paymentPref() == method
                                Surface(
                                    onClick = { onSelectDefaultPayment(method) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) BrandYellow else SurfaceVariantLight,
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) BrandBlack else OutlineLight,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (method == PaymentMethod.CASH) {
                                                Icons.Rounded.Payments
                                            } else {
                                                Icons.Rounded.AccountBalanceWallet
                                            },
                                            contentDescription = method.label,
                                            tint = BrandBlack,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = method.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = BrandBlack
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live Firebase Realtime Database Sync Card
            val (syncBg, syncFg, syncIcon) = when (cloudSyncState.status) {
                CloudSyncStatus.CONNECTED -> Triple(StatusGreenSoft, StatusGreen, Icons.Rounded.CloudDone)
                CloudSyncStatus.PERMISSION_DENIED -> Triple(StatusRedSoft, StatusRed, Icons.Rounded.CloudOff)
                CloudSyncStatus.OFFLINE -> Triple(SurfaceVariantLight, BrandMuted, Icons.Rounded.CloudOff)
                CloudSyncStatus.CONNECTING -> Triple(BrandYellowSoft, BrandBlack, Icons.Rounded.CloudSync)
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = syncBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = syncIcon,
                        contentDescription = cloudSyncState.status.label,
                        tint = syncFg,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cloudSyncState.status.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = syncFg
                        )
                        Text(
                            text = cloudSyncState.errorDetail
                                ?: "hepi-terabel-default-rtdb.asia-southeast1.firebasedatabase.app",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandBlack.copy(alpha = 0.72f),
                            maxLines = 2
                        )
                    }
                    IconButton(
                        onClick = onSyncNow,
                        modifier = Modifier.testTag("profile_sync_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Sync with Firebase now",
                            tint = syncFg
                        )
                    }
                }
            }

            // Report / Help Support Tickets Card (Rider -> Distributor; Captain -> Distributor or Admin)
            UserReportsHistoryCard(
                reports = userReports,
                onNewReportClick = { showReportDialog = true }
            )

            // Logout Button
            OutlinedButton(
                onClick = { showLogoutDialog = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("profile_logout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = "Logout",
                    tint = StatusRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Logout",
                    style = MaterialTheme.typography.labelLarge,
                    color = StatusRed
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            user = user,
            isCaptain = isCaptain,
            initialPhotoBase64 = effectivePhoto,
            initialVehicleType = captainVehicleType ?: VehicleType.BIKE,
            initialVehicleNumber = captainVehicleNumber,
            onDismiss = { showEditDialog = false },
            onSave = { name, photoB64, vehType, vehNum ->
                val error = onUpdateProfile(name, photoB64, vehType, vehNum)
                if (error == null) showEditDialog = false
                error
            }
        )
    }

    if (showReportDialog) {
        SubmitReportDialog(
            isCaptain = isCaptain,
            onDismiss = { showReportDialog = false },
            onSubmit = { subject, message, targetRole ->
                val error = onSubmitReport(subject, message, targetRole)
                if (error == null) showReportDialog = false
                error
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = SurfaceCard,
            title = {
                Text("Log out of Hepi Terabel?", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    "Your active session and cached profile state will be cleared completely on logout.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BrandMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlack,
                        contentColor = BrandYellow
                    ),
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text("Logout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = BrandBlack)
                }
            }
        )
    }
}

@Composable
private fun EditProfileDialog(
    user: UserEntity,
    isCaptain: Boolean,
    initialPhotoBase64: String,
    initialVehicleType: VehicleType,
    initialVehicleNumber: String,
    onDismiss: () -> Unit,
    onSave: (name: String, photoBase64: String, vehicleType: VehicleType?, vehicleNumber: String?) -> String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(user.phone) { mutableStateOf(user.name) }
    var photoBase64 by remember(user.phone) { mutableStateOf(initialPhotoBase64) }
    var vehicleType by remember(user.phone) { mutableStateOf(initialVehicleType) }
    var vehicleNumber by remember(user.phone) { mutableStateOf(initialVehicleNumber) }
    var isCompressing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val previewBitmap = remember(photoBase64) {
        ImageBase64Util.decodeBase64ToImageBitmap(photoBase64)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isCompressing = true
            scope.launch {
                val encoded = ImageBase64Util.uriToCompressedBase64(context, uri, maxDimensionPx = 360, jpegQuality = 60)
                isCompressing = false
                if (encoded == null) {
                    errorMessage = "Could not load selected image."
                } else {
                    errorMessage = null
                    photoBase64 = encoded
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        title = {
            Text(
                text = "Edit Profile",
                style = MaterialTheme.typography.titleLarge,
                color = BrandBlack
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Profile Photo Picker
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(BrandYellow)
                        .border(2.dp, BrandBlack, CircleShape)
                        .clickable {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("edit_profile_photo_picker"),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isCompressing -> CircularProgressIndicator(color = BrandBlack, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                        previewBitmap != null -> Image(
                            bitmap = previewBitmap,
                            contentDescription = "Selected profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.AddAPhoto,
                            contentDescription = "Add profile photo",
                            tint = BrandBlack,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                TextButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Text(
                        text = if (previewBitmap == null) "Upload Profile Photo" else "Change Profile Photo",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandBlack
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text("Full Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlack,
                        unfocusedBorderColor = OutlineLight
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )

                if (isCaptain) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Vehicle Type",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrandBlack
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VehicleType.entries.forEach { v ->
                                val selected = vehicleType == v
                                Surface(
                                    onClick = { vehicleType = v },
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
                                        .testTag("edit_profile_vehicle_${v.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = v.displayName.substringBefore(" "),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = BrandBlack
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = vehicleNumber,
                        onValueChange = { vehicleNumber = it.uppercase(); errorMessage = null },
                        label = { Text("Vehicle Number") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlack,
                            unfocusedBorderColor = OutlineLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_vehicle_number_input")
                    )
                }

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = onSave(
                        name,
                        photoBase64,
                        if (isCaptain) vehicleType else null,
                        if (isCaptain) vehicleNumber else null
                    )
                    if (err != null) errorMessage = err
                },
                enabled = !isCompressing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandBlack,
                    contentColor = BrandYellow
                ),
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = BrandBlack)
            }
        }
    )
}

@Composable
private fun ProfileStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.08f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = BrandYellow
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}
