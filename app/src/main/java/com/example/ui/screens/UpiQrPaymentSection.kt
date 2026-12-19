package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.RideEntity
import com.example.data.model.DEFAULT_ADMIN_UPI_ID
import com.example.data.model.DEFAULT_MERCHANT_NAME
import com.example.ui.components.MonoBadge
import com.example.ui.theme.BrandBlack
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
import com.example.util.buildUpiPaymentUri
import com.example.util.generateQrCodeBitmap
import com.example.util.openUpiPaymentApp

@Composable
fun AdminUpiSettingsCard(
    adminUpiId: String,
    merchantName: String,
    onSaveUpiSettings: (upiId: String, merchantName: String) -> String?,
    modifier: Modifier = Modifier
) {
    var upiText by remember(adminUpiId) { mutableStateOf(adminUpiId) }
    var merchantText by remember(merchantName) {
        mutableStateOf(merchantName.ifBlank { DEFAULT_MERCHANT_NAME })
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(adminUpiId, merchantName) {
        upiText = adminUpiId
        merchantText = merchantName.ifBlank { DEFAULT_MERCHANT_NAME }
    }

    val previewUri = remember(upiText, merchantText) {
        if (upiText.trim().contains("@")) {
            buildUpiPaymentUri(
                adminUpiId = upiText.trim(),
                merchantName = merchantText.trim().ifBlank { DEFAULT_MERCHANT_NAME },
                amount = 100
            )
        } else {
            ""
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.5.dp, BrandYellow, RoundedCornerShape(22.dp))
            .testTag("admin_upi_settings_card"),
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "UPI QR settings",
                            tint = BrandYellow,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "UPI QR Payment Settings",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrandBlack
                        )
                        Text(
                            text = "/settings/adminUpiId · /settings/merchantName",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (adminUpiId.isNotBlank()) StatusGreenSoft else StatusAmberSoft
                ) {
                    Text(
                        text = if (adminUpiId.isNotBlank()) "LIVE" else "SET UPI",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (adminUpiId.isNotBlank()) StatusGreen else StatusAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            OutlinedTextField(
                value = upiText,
                onValueChange = {
                    upiText = it
                    errorText = null
                },
                label = { Text("Admin UPI ID") },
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
                    .testTag("admin_upi_id_input")
            )

            OutlinedTextField(
                value = merchantText,
                onValueChange = {
                    merchantText = it
                    errorText = null
                },
                label = { Text("Merchant Name") },
                placeholder = { Text("Hepi Terabel") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrandBlack,
                    unfocusedBorderColor = OutlineLight,
                    cursorColor = BrandBlack
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_merchant_name_input")
            )

            errorText?.let { err ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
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

            if (previewUri.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandYellowSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "QR Deep-Link Preview (₹100 sample)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack
                        )
                        Text(
                            text = previewUri,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = BrandBlack.copy(alpha = 0.78f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Button(
                onClick = { errorText = onSaveUpiSettings(upiText, merchantText) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandBlack,
                    contentColor = BrandYellow
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_upi_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save UPI Settings", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun RiderUpiQrPaymentCard(
    fareAmount: Int,
    adminUpiId: String,
    merchantName: String,
    isPaymentVerified: Boolean = false,
    existingUtr: String = "",
    showUtrInput: Boolean = false,
    onSubmitUtr: ((String) -> String?)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cleanUpi = adminUpiId.trim().ifBlank { DEFAULT_ADMIN_UPI_ID }
    val cleanMerchant = merchantName.trim().ifBlank { DEFAULT_MERCHANT_NAME }
    val hasUpiConfigured = cleanUpi.contains("@") && cleanUpi.length >= 5

    val upiUri = remember(cleanUpi, cleanMerchant, fareAmount) {
        if (hasUpiConfigured) {
            buildUpiPaymentUri(
                adminUpiId = cleanUpi,
                merchantName = cleanMerchant,
                amount = fareAmount
            )
        } else {
            ""
        }
    }

    val qrBitmap = remember(upiUri) {
        if (upiUri.isNotBlank()) generateQrCodeBitmap(upiUri, sizePx = 560) else null
    }

    var utrText by remember(existingUtr) { mutableStateOf(existingUtr) }
    var utrError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(existingUtr) {
        if (existingUtr.isNotBlank() && utrText.isBlank()) {
            utrText = existingUtr
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.5.dp,
                color = if (isPaymentVerified) StatusGreen else BrandYellow,
                shape = RoundedCornerShape(20.dp)
            )
            .testTag("rider_upi_qr_card"),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header + Status Badge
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
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BrandBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "Dynamic UPI QR",
                            tint = BrandYellow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Scan & Pay via UPI",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack
                        )
                        Text(
                            text = cleanMerchant,
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                    }
                }

                Text(
                    text = "₹$fareAmount",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandBlack
                )
            }

            // Verification Status Pill
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isPaymentVerified) StatusGreenSoft else StatusAmberSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rider_payment_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isPaymentVerified) {
                            Icons.Rounded.Verified
                        } else {
                            Icons.Rounded.HourglassTop
                        },
                        contentDescription = null,
                        tint = if (isPaymentVerified) StatusGreen else StatusAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPaymentVerified) {
                            "Payment Successful ✓"
                        } else {
                            "Payment Pending Confirmation"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isPaymentVerified) StatusGreen else StatusAmber
                    )
                }
            }

            if (!hasUpiConfigured) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceVariantLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Admin UPI ID not configured yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlack,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Ask the Admin to add their UPI ID under Settings, or switch payment method to Cash.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // High-contrast Scannable QR Frame
                if (qrBitmap != null && !isPaymentVerified) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .border(2.dp, BrandBlack, RoundedCornerShape(18.dp))
                            .padding(10.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Scannable UPI QR code for ₹$fareAmount to $cleanUpi",
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier
                                .size(192.dp)
                                .testTag("rider_upi_qr_image")
                        )
                    }

                    Text(
                        text = "UPI ID: $cleanUpi",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlack
                    )
                }

                // Direct UPI App Button (PhonePe / GPay / Paytm)
                if (!isPaymentVerified) {
                    Button(
                        onClick = { openUpiPaymentApp(context, upiUri) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlack,
                            contentColor = BrandYellow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pay_via_upi_app_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open UPI app",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pay via UPI App · ₹$fareAmount",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Optional 12-digit UTR / Reference Number Input (on active ride)
                if (showUtrInput && onSubmitUtr != null && !isPaymentVerified) {
                    HorizontalDivider(color = OutlineLight)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Paid? Enter 12-digit UTR (Optional)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlack
                            )
                            if (existingUtr.isNotBlank()) {
                                MonoBadge(
                                    text = "Saved",
                                    backgroundColor = StatusBlueSoft,
                                    textColor = StatusBlue
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = utrText,
                                onValueChange = {
                                    utrText = it.filter { c -> c.isDigit() }.take(12)
                                    utrError = null
                                },
                                placeholder = { Text("12-digit UTR / Ref No.") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BrandBlack,
                                    unfocusedBorderColor = OutlineLight,
                                    cursorColor = BrandBlack
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("rider_utr_input")
                            )

                            Button(
                                onClick = { utrError = onSubmitUtr(utrText) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandYellow,
                                    contentColor = BrandBlack
                                ),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("rider_submit_utr_button")
                            ) {
                                Text(
                                    text = "Submit",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        utrError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusRed
                            )
                        }
                    }
                } else if (existingUtr.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "UTR / Ref No.",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMuted
                        )
                        MonoBadge(
                            text = existingUtr,
                            backgroundColor = StatusBlueSoft,
                            textColor = StatusBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentVerificationBadgeRow(
    ride: RideEntity,
    onVerifyPayment: () -> Unit,
    actionLabel: String? = null,
    testTagPrefix: String = "verify_payment",
    modifier: Modifier = Modifier
) {
    val isPaid = ride.isPaymentPaid()
    val isCash = ride.payment() == com.example.data.model.PaymentMethod.CASH
    val resolvedActionLabel = actionLabel ?: if (isCash) {
        "Confirm Cash Received ✓"
    } else {
        "Confirm UPI Received ✓"
    }
    val modeBg = if (isCash) StatusGreenSoft else StatusBlueSoft
    val modeFg = if (isCash) StatusGreen else StatusBlue

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.5.dp,
                color = if (isPaid) StatusGreen.copy(alpha = 0.6f) else StatusAmber.copy(alpha = 0.6f),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("${testTagPrefix}_card_${ride.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isPaid) StatusGreenSoft else StatusAmberSoft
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isPaid) Icons.Rounded.Verified else Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = if (isPaid) StatusGreen else StatusAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isPaid) {
                            "Payment Successful ✓"
                        } else {
                            "Payment Pending Confirmation"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isPaid) StatusGreen else StatusAmber
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isPaid) SurfaceCard else modeBg
                ) {
                    Text(
                        text = if (isCash) "CASH" else "UPI",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = modeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (ride.upiUtrNumber.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Rider UTR / Ref No.",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandBlack.copy(alpha = 0.75f)
                    )
                    MonoBadge(
                        text = ride.upiUtrNumber,
                        backgroundColor = SurfaceCard,
                        textColor = BrandBlack
                    )
                }
            }

            if (!isPaid) {
                Button(
                    onClick = onVerifyPayment,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlack,
                        contentColor = BrandYellow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("${testTagPrefix}_${ride.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = resolvedActionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
