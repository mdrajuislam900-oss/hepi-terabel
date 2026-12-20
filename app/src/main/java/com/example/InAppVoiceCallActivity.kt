package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.data.model.UserRole
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallConfig
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallFragment

/**
 * Masked 1-on-1 In-App Voice Call Activity powered by ZegoCloud UIKit Prebuilt Call.
 * Uses the active rideId from Firebase RTDB as the callID so only the matched Rider
 * and Captain can join, without ever exposing real mobile numbers.
 */
class InAppVoiceCallActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val container = FrameLayout(this).apply {
            id = android.R.id.content
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.parseColor("#111827"))
        }
        val fragmentContainerId = generateSafeContainerId()
        val fragmentContainer = FrameLayout(this).apply {
            id = fragmentContainerId
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        container.addView(fragmentContainer)
        setContentView(container)

        val rideId = intent.getStringExtra(EXTRA_CALL_ID).orEmpty().trim()
        val userId = intent.getStringExtra(EXTRA_USER_ID).orEmpty().trim()
        val userName = intent.getStringExtra(EXTRA_USER_NAME).orEmpty().trim().ifBlank { "Hepi User" }
        val partnerLabel = intent.getStringExtra(EXTRA_PARTNER_LABEL).orEmpty().trim().ifBlank { "Partner" }

        val hasMicPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMicPermission) {
            showFallbackMessage(
                container = fragmentContainer,
                title = "Microphone Permission Needed",
                body = "Allow microphone access to start a private voice call with $partnerLabel. Real mobile numbers remain hidden."
            )
            return
        }

        if (rideId.isBlank() || userId.isBlank()) {
            showFallbackMessage(
                container = fragmentContainer,
                title = "Call Unavailable",
                body = "No active ride room was found for this call. Please go back and try again."
            )
            return
        }

        val appId = BuildConfig.ZEGOCLOUD_APP_ID.trim().toLongOrNull() ?: 0L
        val appSign = BuildConfig.ZEGOCLOUD_APP_SIGN.trim()
        val isConfigured = appId > 0L &&
            appSign.isNotBlank() &&
            !appSign.equals("YOUR_APP_SIGN", ignoreCase = true)

        if (!isConfigured) {
            showFallbackMessage(
                container = fragmentContainer,
                title = "Voice Call Setup Needed",
                body = "Private In-App Calling uses ZegoCloud for ride room ${rideId.takeLast(8)}.\n\nAdd ZEGOCLOUD_APP_ID and ZEGOCLOUD_APP_SIGN in the Secrets panel to connect live audio. Your phone number stays hidden."
            )
            return
        }

        val safeCallId = sanitizeZegoId(rideId)
        val safeUserId = sanitizeZegoId(userId)

        val config = ZegoUIKitPrebuiltCallConfig.oneOnOneVoiceCall()
        val fragment = ZegoUIKitPrebuiltCallFragment.newInstance(
            appId,
            appSign,
            safeUserId,
            userName,
            safeCallId,
            config
        )

        supportFragmentManager.beginTransaction()
            .replace(fragmentContainerId, fragment)
            .commitNow()
    }

    private fun showFallbackMessage(
        container: FrameLayout,
        title: String,
        body: String
    ) {
        val density = resources.displayMetrics.density
        val padH = (28 * density).toInt()
        val padV = (20 * density).toInt()
        val spacing = (14 * density).toInt()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(padH, padV * 2, padH, padV * 2)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }

        val badge = TextView(this).apply {
            text = "HEPI TERABEL · PRIVATE CALL"
            textSize = 11f
            setTextColor(android.graphics.Color.parseColor("#FACC15"))
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, spacing)
        }

        val titleView = TextView(this).apply {
            text = title
            textSize = 22f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, spacing / 2)
        }

        val bodyView = TextView(this).apply {
            text = body
            textSize = 14f
            setTextColor(android.graphics.Color.parseColor("#D1D5DB"))
            gravity = Gravity.CENTER
            setLineSpacing(6f, 1f)
            setPadding(0, 0, 0, spacing * 2)
        }

        val closeBtn = Button(this).apply {
            text = "Close"
            isAllCaps = false
            textSize = 15f
            setTextColor(android.graphics.Color.parseColor("#111827"))
            setBackgroundColor(android.graphics.Color.parseColor("#FACC15"))
            minimumHeight = (48 * density).toInt()
            setPadding((32 * density).toInt(), (12 * density).toInt(), (32 * density).toInt(), (12 * density).toInt())
            setOnClickListener { finish() }
        }

        card.addView(badge)
        card.addView(titleView)
        card.addView(bodyView)
        card.addView(closeBtn)
        container.addView(card)
    }

    private fun generateSafeContainerId(): Int = android.view.View.generateViewId()

    companion object {
        const val EXTRA_CALL_ID = "extra_call_id"
        const val EXTRA_USER_ID = "extra_user_id"
        const val EXTRA_USER_NAME = "extra_user_name"
        const val EXTRA_PARTNER_LABEL = "extra_partner_label"

        private fun sanitizeZegoId(raw: String): String =
            raw.replace(Regex("[^a-zA-Z0-9_]"), "_").take(60).ifBlank { "hepi_user" }

        /**
         * Builds a privacy-safe ZegoCloud userID using Firebase UID first, never exposing
         * the raw 10-digit mobile number.
         */
        fun buildMaskedUserId(role: UserRole, firebaseUid: String, fallbackSeed: String): String {
            val cleanUid = firebaseUid.trim()
            if (cleanUid.isNotEmpty()) {
                return sanitizeZegoId(cleanUid)
            }
            val prefix = if (role == UserRole.CAPTAIN) "captain" else "rider"
            val hash = fallbackSeed.hashCode().toUInt().toString(16)
            return "${prefix}_$hash"
        }

        fun buildMaskedDisplayName(role: UserRole, fullName: String): String {
            val firstName = fullName.trim().substringBefore(" ").trim()
            return if (role == UserRole.CAPTAIN) {
                if (firstName.isNotEmpty()) "Captain $firstName" else "Captain"
            } else {
                if (firstName.isNotEmpty()) "Rider $firstName" else "Rider"
            }
        }

        fun createIntent(
            context: Context,
            rideId: String,
            userId: String,
            userName: String,
            partnerLabel: String
        ): Intent = Intent(context, InAppVoiceCallActivity::class.java).apply {
            putExtra(EXTRA_CALL_ID, rideId)
            putExtra(EXTRA_USER_ID, userId)
            putExtra(EXTRA_USER_NAME, userName)
            putExtra(EXTRA_PARTNER_LABEL, partnerLabel)
        }
    }
}
