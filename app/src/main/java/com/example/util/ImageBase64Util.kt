package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale

data class DecodedDocumentBytes(
    val bytes: ByteArray,
    val mimeType: String,
    val extension: String
) {
    val isImage: Boolean get() = mimeType.startsWith("image/", ignoreCase = true)
}

/**
 * Compresses selected document/selfie images into lightweight JPEG Base64 strings
 * and decodes Base64 / data-URL KYC documents for in-app preview or FileProvider viewing.
 */
object ImageBase64Util {

    suspend fun uriToCompressedBase64(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int = 520,
        jpegQuality: Int = 62
    ): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val original = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val scaled = scaleDownIfNeeded(original, maxDimensionPx)
            val outputStream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, outputStream)
            val bytes = outputStream.toByteArray()

            if (scaled !== original) scaled.recycle()
            original.recycle()

            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun bitmapToCompressedBase64(
        bitmap: Bitmap,
        maxDimensionPx: Int = 520,
        jpegQuality: Int = 62
    ): String? = withContext(Dispatchers.IO) {
        try {
            val scaled = scaleDownIfNeeded(bitmap, maxDimensionPx)
            val outputStream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, outputStream)
            val bytes = outputStream.toByteArray()

            if (scaled !== bitmap) scaled.recycle()

            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Decodes a `data:<mime>;base64,<payload>` URL or raw Base64 string into bytes + MIME metadata.
     * Returns null if [raw] is blank or not valid Base64.
     */
    fun decodeDataUrlOrBase64(raw: String?): DecodedDocumentBytes? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return null
        }

        var declaredMime: String? = null
        val payload = if (trimmed.startsWith("data:", ignoreCase = true)) {
            val commaIdx = trimmed.indexOf(',')
            if (commaIdx <= 0) return null
            val header = trimmed.substring(5, commaIdx)
            declaredMime = header.substringBefore(';').trim().lowercase(Locale.US).ifBlank { null }
            if (!header.contains("base64", ignoreCase = true)) {
                return null
            }
            trimmed.substring(commaIdx + 1)
        } else {
            trimmed
        }

        val cleanedPayload = payload.replace("\\s".toRegex(), "")
        if (cleanedPayload.isEmpty()) return null

        val bytes = try {
            Base64.decode(cleanedPayload, Base64.DEFAULT)
        } catch (_: IllegalArgumentException) {
            try {
                Base64.decode(cleanedPayload, Base64.URL_SAFE or Base64.NO_PADDING)
            } catch (_: Exception) {
                return null
            }
        } catch (_: Exception) {
            return null
        }

        if (bytes.isEmpty()) return null
        val mime = declaredMime ?: detectMimeType(bytes)
        val ext = mimeToExtension(mime)
        return DecodedDocumentBytes(bytes = bytes, mimeType = mime, extension = ext)
    }

    fun decodeBase64ToImageBitmap(base64: String?, maxDimensionPx: Int = 1920): ImageBitmap? {
        val decoded = decodeDataUrlOrBase64(base64) ?: return null
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(decoded.bytes, 0, decoded.bytes.size, boundsOpts)
            val sampleSize = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimensionPx)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeByteArray(decoded.bytes, 0, decoded.bytes.size, decodeOpts)?.asImageBitmap()
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Writes decoded KYC document bytes to `cacheDir/kyc_docs` and returns a FileProvider URI.
     */
    fun writeDocumentToCacheUri(
        context: Context,
        label: String,
        decoded: DecodedDocumentBytes
    ): Uri? = try {
        val dir = File(context.cacheDir, "kyc_docs").apply { mkdirs() }
        val safeName = label.lowercase(Locale.US)
            .replace("[^a-z0-9]+".toRegex(), "_")
            .trim('_')
            .ifBlank { "kyc_document" }
        val file = File(dir, "${safeName}_${System.currentTimeMillis()}.${decoded.extension}")
        file.outputStream().use { out ->
            out.write(decoded.bytes)
            out.flush()
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    } catch (_: Exception) {
        null
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        var longest = maxOf(width, height)
        while (longest / sample > maxDimension) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }

    private fun detectMimeType(bytes: ByteArray): String {
        if (bytes.size >= 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            val b2 = bytes[2].toInt() and 0xFF
            val b3 = bytes[3].toInt() and 0xFF
            // JPEG: FF D8 FF
            if (b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF) return "image/jpeg"
            // PNG: 89 50 4E 47
            if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) return "image/png"
            // GIF: 47 49 46 38
            if (b0 == 0x47 && b1 == 0x49 && b2 == 0x46 && b3 == 0x38) return "image/gif"
            // PDF: %PDF (25 50 44 46)
            if (b0 == 0x25 && b1 == 0x50 && b2 == 0x44 && b3 == 0x46) return "application/pdf"
            // WebP: RIFF....WEBP
            if (bytes.size >= 12 &&
                b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46 &&
                (bytes[8].toInt() and 0xFF) == 0x57 &&
                (bytes[9].toInt() and 0xFF) == 0x45 &&
                (bytes[10].toInt() and 0xFF) == 0x42 &&
                (bytes[11].toInt() and 0xFF) == 0x50
            ) {
                return "image/webp"
            }
        }
        return "image/jpeg"
    }

    private fun mimeToExtension(mimeType: String): String = when (mimeType.lowercase(Locale.US)) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        "application/pdf" -> "pdf"
        else -> "jpg"
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = maxOf(width, height)
        if (longest <= maxDimension) return bitmap

        val ratio = maxDimension.toFloat() / longest.toFloat()
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
