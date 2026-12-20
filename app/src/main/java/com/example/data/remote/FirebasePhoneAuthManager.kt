package com.example.data.remote

import android.app.Activity
import com.example.HepiTerabelApplication
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

data class VerifiedPhoneUser(
    val uid: String,
    val e164Phone: String
)

sealed class PhoneOtpSendResult {
    data class CodeSent(
        val verificationId: String,
        val resendToken: PhoneAuthProvider.ForceResendingToken
    ) : PhoneOtpSendResult()

    data class AutoVerified(val user: VerifiedPhoneUser) : PhoneOtpSendResult()

    data class Error(val message: String) : PhoneOtpSendResult()
}

sealed class PhoneOtpVerifyResult {
    data class Success(val user: VerifiedPhoneUser) : PhoneOtpVerifyResult()
    data class Error(val message: String) : PhoneOtpVerifyResult()
}

/**
 * Handles real Firebase Phone Number Authentication (+91 E.164 format) on Android.
 * Firebase Auth automatically performs Play Integrity / invisible reCAPTCHA app verification.
 * No demo or bypass OTP paths exist.
 */
class FirebasePhoneAuthManager {

    private fun ensureFirebaseAuth(activity: Activity): FirebaseAuth {
        val firebaseApp = HepiTerabelApplication.ensureFirebaseInitialized(activity)
            ?: run {
                val underlying = HepiTerabelApplication.lastInitError
                if (underlying != null) {
                    throw IllegalStateException(
                        "Firebase init failed: ${underlying.localizedMessage ?: underlying.javaClass.simpleName}",
                        underlying
                    )
                }
                if (!HepiTerabelApplication.hasGoogleAppIdResource(activity)) {
                    throw IllegalStateException(
                        "Firebase config (google_app_id) is missing from this APK build. " +
                            "Verify app/google-services.json (exact filename, no spaces) matches " +
                            "package_name com.aistudio.hepiterabel.qrxvkt and rebuild the APK."
                    )
                }
                throw IllegalStateException(
                    "Default FirebaseApp could not be initialized even though google_app_id is present."
                )
            }
        return FirebaseAuth.getInstance(firebaseApp)
    }

    fun sendOtp(
        activity: Activity,
        rawTenDigitPhone: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onResult: (PhoneOtpSendResult) -> Unit
    ) {
        val cleanDigits = rawTenDigitPhone.filter { it.isDigit() }
        if (cleanDigits.length != 10) {
            onResult(PhoneOtpSendResult.Error("Invalid phone number. Please enter a valid 10-digit mobile number."))
            return
        }

        val auth = try {
            ensureFirebaseAuth(activity)
        } catch (e: Exception) {
            onResult(
                PhoneOtpSendResult.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not initialize Hepi Terabel Phone Auth. Please check google-services.json."
                )
            )
            return
        }

        val formattedPhone = "+91$cleanDigits"
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signInWithCredential(auth, credential) { verifyResult ->
                    when (verifyResult) {
                        is PhoneOtpVerifyResult.Success ->
                            onResult(PhoneOtpSendResult.AutoVerified(verifyResult.user))
                        is PhoneOtpVerifyResult.Error ->
                            onResult(PhoneOtpSendResult.Error(verifyResult.message))
                    }
                }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                onResult(PhoneOtpSendResult.Error(mapSendErrorMessage(e)))
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                onResult(PhoneOtpSendResult.CodeSent(verificationId, token))
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(formattedPhone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (resendToken != null) {
            optionsBuilder.setForceResendingToken(resendToken)
        }

        try {
            PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
        } catch (e: Exception) {
            onResult(PhoneOtpSendResult.Error(mapSendErrorMessage(e)))
        }
    }

    fun verifyOtp(
        activity: Activity,
        verificationId: String,
        otpCode: String,
        onResult: (PhoneOtpVerifyResult) -> Unit
    ) {
        val cleanCode = otpCode.filter { it.isDigit() }
        if (cleanCode.length != 6) {
            onResult(PhoneOtpVerifyResult.Error("Please enter the 6-digit OTP sent to your phone."))
            return
        }
        if (verificationId.isBlank()) {
            onResult(PhoneOtpVerifyResult.Error("Verification session expired. Tap Resend OTP to get a new code."))
            return
        }
        val auth = try {
            ensureFirebaseAuth(activity)
        } catch (e: Exception) {
            onResult(
                PhoneOtpVerifyResult.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Hepi Terabel verification service is unavailable right now."
                )
            )
            return
        }

        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            signInWithCredential(auth, credential, onResult)
        } catch (e: Exception) {
            onResult(PhoneOtpVerifyResult.Error(mapVerifyErrorMessage(e)))
        }
    }

    fun signOut() {
        runCatching {
            FirebaseAuth.getInstance().signOut()
        }
    }

    private fun signInWithCredential(
        auth: FirebaseAuth,
        credential: PhoneAuthCredential,
        onResult: (PhoneOtpVerifyResult) -> Unit
    ) {
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = task.result?.user
                    if (user != null) {
                        onResult(
                            PhoneOtpVerifyResult.Success(
                                VerifiedPhoneUser(
                                    uid = user.uid,
                                    e164Phone = user.phoneNumber.orEmpty()
                                )
                            )
                        )
                    } else {
                        onResult(PhoneOtpVerifyResult.Error("Verification succeeded, but user account details could not be loaded."))
                    }
                } else {
                    val ex = task.exception
                    onResult(PhoneOtpVerifyResult.Error(mapVerifyErrorMessage(ex)))
                }
            }
    }

    private fun mapSendErrorMessage(exception: Throwable?): String {
        val rawMessage = exception?.message.orEmpty()
        if (rawMessage.contains("17499") ||
            rawMessage.contains("BILLING_NOT_ENABLED", ignoreCase = true)
        ) {
            return "Real SMS OTP requires the Blaze billing plan in Firebase Console (or add a test phone number under Authentication → Sign-in method → Phone for free testing)."
        }
        if (rawMessage.contains("web operation was canceled", ignoreCase = true) ||
            rawMessage.contains("web operation was cancelled", ignoreCase = true)
        ) {
            return "Security verification was canceled before completing. Tap Send OTP and finish the verification screen to continue."
        }
        if (rawMessage.contains("17006") ||
            rawMessage.contains("region enabled", ignoreCase = true) ||
            rawMessage.contains("SMS unable to be sent", ignoreCase = true)
        ) {
            return "SMS to India (+91) is blocked in Firebase Console. Go to Authentication → Settings → SMS region policy and enable India."
        }
        if (rawMessage.contains("INVALID_CERT_HASH", ignoreCase = true) ||
            rawMessage.contains("certificate hash", ignoreCase = true)
        ) {
            return "This APK's SHA-1/SHA-256 certificate is not registered in Firebase Console. Add the matching fingerprints for com.aistudio.hepiterabel.qrxvkt and re-download google-services.json."
        }
        if (exception is FirebaseTooManyRequestsException) {
            return "Too many OTP requests for this number. Please wait a while and try again."
        }
        if (exception is FirebaseNetworkException) {
            return "Network error. Check your internet connection and try again."
        }
        if (exception is FirebaseAuthMissingActivityForRecaptchaException) {
            return "App verification could not launch. Please reopen Hepi Terabel and try again."
        }
        if (exception is FirebaseAuthException) {
            return when (exception.errorCode) {
                "ERROR_INVALID_PHONE_NUMBER", "ERROR_MISSING_PHONE_NUMBER" ->
                    "Invalid phone number. Enter a valid 10-digit mobile number."
                "ERROR_QUOTA_EXCEEDED" ->
                    "SMS quota exceeded for Hepi Terabel right now. Please try again later."
                "ERROR_TOO_MANY_REQUESTS" ->
                    "Too many OTP attempts. Please wait a few minutes and try again."
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Phone Sign-In or India (+91) SMS region is disabled in Firebase Console. Check Authentication → Sign-in method & Settings → SMS region policy."
                "ERROR_APP_NOT_AUTHORIZED" ->
                    "This app build is not authorized for Phone Auth yet. Add SHA-1/SHA-256 in Firebase Console and re-download google-services.json."
                "ERROR_CAPTCHA_CHECK_FAILED" ->
                    "Security verification failed for Hepi Terabel. Ensure SHA-1/SHA-256 match in Firebase Console and try again."
                "ERROR_SESSION_EXPIRED" ->
                    "Verification session expired. Please request a new OTP."
                else -> exception.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not send OTP right now. Please try again."
            }
        }
        if (exception is FirebaseAuthInvalidCredentialsException) {
            return "Invalid phone number. Please enter a valid 10-digit mobile number."
        }
        return exception?.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Could not send OTP right now. Please try again."
    }

    private fun mapVerifyErrorMessage(exception: Throwable?): String {
        if (exception is FirebaseTooManyRequestsException) {
            return "Too many failed verification attempts. Please wait before trying again."
        }
        if (exception is FirebaseNetworkException) {
            return "Network error while verifying OTP. Check your internet connection."
        }
        if (exception is FirebaseAuthException) {
            return when (exception.errorCode) {
                "ERROR_INVALID_VERIFICATION_CODE" ->
                    "Wrong OTP entered. Please check the 6-digit SMS code and try again."
                "ERROR_SESSION_EXPIRED" ->
                    "This OTP has expired. Tap Resend OTP to receive a new code."
                "ERROR_INVALID_VERIFICATION_ID" ->
                    "Verification session expired. Tap Resend OTP to receive a new code."
                "ERROR_TOO_MANY_REQUESTS" ->
                    "Too many attempts. Please wait a few minutes before retrying."
                "ERROR_INVALID_PHONE_NUMBER" ->
                    "Invalid phone number format."
                else -> exception.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "OTP verification failed. Please try again."
            }
        }
        if (exception is FirebaseAuthInvalidCredentialsException) {
            return "Wrong or expired OTP. Please check the 6-digit SMS code and try again."
        }
        return exception?.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "OTP verification failed. Please try again."
    }
}
