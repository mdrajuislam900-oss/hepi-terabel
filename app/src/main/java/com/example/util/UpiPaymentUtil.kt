package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.widget.Toast
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Generates NPCI-compliant UPI deep link URIs (`upi://pay?pa=...&pn=...&am=...&cu=INR`),
 * encodes crisp scannable QR code Bitmaps using ZXing, and launches installed UPI apps.
 */
fun buildUpiPaymentUri(
    adminUpiId: String,
    merchantName: String,
    amount: Int
): String {
    val cleanPa = adminUpiId.trim()
    val cleanMerchant = merchantName.trim().ifBlank { "HepiTerabel" }
    val encodedPn = Uri.encode(cleanMerchant)
    val safeAmount = amount.coerceAtLeast(1)
    return "upi://pay?pa=$cleanPa&pn=$encodedPn&am=$safeAmount&cu=INR"
}

fun generateQrCodeBitmap(
    content: String,
    sizePx: Int = 512,
    darkColor: Int = Color.BLACK,
    lightColor: Int = Color.WHITE
): Bitmap? {
    if (content.isBlank() || sizePx <= 0) return null
    return try {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix[x, y]) darkColor else lightColor
            }
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    } catch (_: Exception) {
        null
    }
}

fun openUpiPaymentApp(context: Context, upiUri: String): Boolean {
    if (upiUri.isBlank()) return false
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val chooser = Intent.createChooser(intent, "Pay via UPI App").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(chooser)
        true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            "No UPI app (PhonePe/GPay/Paytm) found on this device",
            Toast.LENGTH_SHORT
        ).show()
        false
    } catch (_: Exception) {
        Toast.makeText(
            context,
            "Unable to open UPI app right now",
            Toast.LENGTH_SHORT
        ).show()
        false
    }
}
