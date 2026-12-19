package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/**
 * Cleans a phone number and launches the device's native phone dialer via a `tel:` URI.
 * Uses ACTION_DIAL so no runtime CALL_PHONE permission is required and works reliably
 * across Android devices and APK builds.
 */
fun openPhoneDialer(context: Context, rawPhone: String?): Boolean {
    val trimmed = rawPhone?.trim().orEmpty()
    if (trimmed.isEmpty() || trimmed.equals("null", ignoreCase = true)) {
        Toast.makeText(context, "Phone number not available", Toast.LENGTH_SHORT).show()
        return false
    }

    val digitsOnly = trimmed.filter { it.isDigit() }
    if (digitsOnly.length < 7) {
        Toast.makeText(context, "Phone number not available", Toast.LENGTH_SHORT).show()
        return false
    }

    val telNumber = when {
        trimmed.startsWith("+") -> "+$digitsOnly"
        digitsOnly.length == 10 -> "+91$digitsOnly"
        else -> digitsOnly
    }

    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$telNumber")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    return try {
        context.startActivity(dialIntent)
        true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Phone dialer not available on this device", Toast.LENGTH_SHORT).show()
        false
    } catch (_: Exception) {
        Toast.makeText(context, "Phone number not available", Toast.LENGTH_SHORT).show()
        false
    }
}
