package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.remote.DistributorApplication
import com.example.data.remote.DistributorApplicationDocuments
import com.example.data.remote.KycDocReview
import com.example.ui.DistributorKycLookupState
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
import com.example.ui.theme.SurfaceVariantLight
import com.example.util.ImageBase64Util
import kotlinx.coroutines.launch

@Composable
fun DistributorKycStatusScreen(
    lookupState: DistributorKycLookupState,
    reuploadingDocKey: String?,
    onSearch: (String) -> Unit,
    onReuploadDocument: (applicationId: String, docKey: String, dataUrl: String) -> Unit,
    onMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var pendingDocKeyForPicker by remember { mutableStateOf<String?>(null) }
    var pendingAppIdForPicker by remember { mutableStateOf<String?>(null) }

    BackHandler { onBack() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val docKey = pendingDocKeyForPicker
        val appId = pendingAppIdForPicker
        pendingDocKeyForPicker = null
        pendingAppIdForPicker = null
        if (uri != null && docKey != null && appId != null) {
            scope.launch {
                val base64 = ImageBase64Util.uriToCompressedBase64(
                    context = context,
                    uri = uri,
                    maxDimensionPx = 960,
                    jpegQuality = 72
                )
                if (base64.isNullOrBlank()) {
                    onMessage("Could not read selected image. Please try another photo.")
                } else {
                    val dataUrl = "data:image/jpeg;base64,$base64"
                    onReuploadDocument(appId, docKey, dataUrl)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BrandBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .testTag("dist_kyc_status_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = BrandYellow
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KYC Status & Re-upload",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandYellow
                    )
                    Text(
                        text = "Track your application or re-upload rejected documents",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }

            // Lookup Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Reference Number or Mobile Number") },
                        placeholder = { Text("e.g., HT-DIST-12345 or 9876543210") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = BrandBlack
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = BrandBlack,
                            unfocusedBorderColor = OutlineLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dist_kyc_lookup_input")
                    )

                    Button(
                        onClick = { onSearch(query) },
                        enabled = lookupState !is DistributorKycLookupState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandYellow,
                            contentColor = BrandBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("dist_kyc_lookup_button")
                    ) {
                        if (lookupState is DistributorKycLookupState.Loading) {
                            CircularProgressIndicator(
                                color = BrandBlack,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Check Status",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // State Content
            when (lookupState) {
                is DistributorKycLookupState.Idle -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Enter the Reference Number or Mobile Number used in your Distributor application to check document verification status.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                is DistributorKycLookupState.Loading -> Unit

                is DistributorKycLookupState.NotFound -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = StatusAmberSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = StatusAmber
                            )
                            Text(
                                text = "No Application Found",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandBlack
                            )
                            Text(
                                text = "Could not find an application matching \"${lookupState.query}\". Please double-check your Reference Number or Mobile Number.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandBlack.copy(alpha = 0.78f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                is DistributorKycLookupState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = StatusRedSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lookupState.message,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusRed,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                is DistributorKycLookupState.Found -> {
                    val app = lookupState.application
                    val (statusBg, statusFg) = when (app.status) {
                        DistributorApplication.STATUS_APPROVED -> StatusGreenSoft to StatusGreen
                        DistributorApplication.STATUS_REJECTED -> StatusRedSoft to StatusRed
                        else -> StatusAmberSoft to StatusAmber
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.5.dp,
                                color = if (app.hasRejectedDocuments()) StatusRed else BrandYellow,
                                shape = RoundedCornerShape(22.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Summary Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = BrandBlack
                                    )
                                    if (app.referenceNumber.isNotBlank()) {
                                        Text(
                                            text = "Ref: ${app.referenceNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandMuted
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = statusBg
                                ) {
                                    Text(
                                        text = app.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = statusFg,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            // Credentials card ONLY when strictly Approved + KYC Verified + no rejected docs
                            if (app.canShowCredentialsIssuedBadge()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = StatusGreenSoft,
                                    border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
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
                                                contentDescription = null,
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
                                            text = "Distributor ID: ${app.distributorId}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandBlack
                                        )
                                        if (app.distributorPassword.isNotBlank()) {
                                            Text(
                                                text = "Password: ${app.distributorPassword}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = BrandBlack
                                            )
                                        }
                                    }
                                }
                            } else if (app.hasRejectedDocuments()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = StatusRedSoft,
                                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Action required: One or more KYC documents were rejected. Please re-upload ONLY the rejected document(s) below. Approved documents do not need re-uploading.",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StatusRed,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = OutlineLight)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Badge,
                                    contentDescription = null,
                                    tint = BrandBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Document Verification Status",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandBlack
                                )
                            }

                            val docKeys = linkedSetOf<String>().apply {
                                addAll(app.documents.uploadedKeys())
                                addAll(app.docStatuses.keys)
                            }.toList()

                            if (docKeys.isEmpty()) {
                                Text(
                                    text = "No KYC documents have been uploaded yet for this application.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandMuted
                                )
                            } else {
                                docKeys.forEach { docKey ->
                                    val review = app.docReviewFor(docKey)
                                    val docUrl = app.documents.urlForKey(docKey)
                                    val isUploadingThis = reuploadingDocKey == docKey
                                    DistributorDocStatusItem(
                                        docKey = docKey,
                                        docUrl = docUrl,
                                        review = review,
                                        isUploading = isUploadingThis,
                                        enabled = reuploadingDocKey == null,
                                        onReuploadClick = {
                                            pendingAppIdForPicker = app.id
                                            pendingDocKeyForPicker = docKey
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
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
private fun DistributorDocStatusItem(
    docKey: String,
    docUrl: String,
    review: KycDocReview,
    isUploading: Boolean,
    enabled: Boolean,
    onReuploadClick: () -> Unit
) {
    val label = DistributorApplicationDocuments.displayName(docKey)
    val previewBitmap = remember(docUrl) { ImageBase64Util.decodeBase64ToImageBitmap(docUrl, maxDimensionPx = 400) }
    val bg: Color
    val border: Color
    val fg: Color
    val pillText: String
    when {
        review.isRejected -> {
            bg = StatusRedSoft.copy(alpha = 0.7f)
            border = StatusRed
            fg = StatusRed
            pillText = "Rejected"
        }
        review.isApproved -> {
            bg = StatusGreenSoft.copy(alpha = 0.65f)
            border = StatusGreen
            fg = StatusGreen
            pillText = "Approved"
        }
        else -> {
            bg = SurfaceVariantLight
            border = OutlineLight
            fg = StatusAmber
            pillText = "Pending"
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dist_kyc_doc_item_$docKey")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BrandBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                review.isRejected -> Icons.Rounded.ErrorOutline
                                review.isApproved -> Icons.Rounded.CheckCircle
                                else -> Icons.Rounded.HourglassTop
                            },
                            contentDescription = null,
                            tint = BrandYellow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandBlack
                    )
                    Text(
                        text = when {
                            review.isRejected -> "Needs re-upload"
                            review.isApproved -> "Verified · No re-upload needed"
                            else -> "Pending Admin review"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = fg
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SurfaceCard
                ) {
                    Text(
                        text = pillText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            if (review.isRejected) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Rejection reason: ${review.reason.ifBlank { "Please upload a clearer photo." }}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = StatusRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Button(
                    onClick = onReuploadClick,
                    enabled = enabled && !isUploading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlack,
                        contentColor = BrandYellow
                    ),
                    contentPadding = PaddingValues(vertical = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dist_kyc_reupload_$docKey")
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(
                            color = BrandYellow,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Uploading…", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Re-upload $label",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            } else if (review.isApproved) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = StatusGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Locked as approved — no re-upload required.",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusGreen
                    )
                }
            }
        }
    }
}
