package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Compresses selected document/selfie images into lightweight JPEG Base64 strings
 * so they can be stored directly inside Firebase Realtime Database without extra Storage setup.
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

    fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val clean = if (base64.contains(",")) base64.substringAfter(",") else base64
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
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
