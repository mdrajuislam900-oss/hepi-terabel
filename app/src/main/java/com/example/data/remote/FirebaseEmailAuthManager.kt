package com.example.data.remote

import android.content.Context
import android.util.Patterns
import com.example.HepiTerabelApplication
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import java.util.Locale

data class AuthenticatedEmailUser(
    val uid: String,
    val email: String,
    val displayName: String
)

sealed class EmailAuthResult {
    data class Success(val user: AuthenticatedEmailUser) : EmailAuthResult()
    data class Error(val message: String, val code: String = "") : EmailAuthResult()
}

sealed class PasswordResetResult {
    data object Success : PasswordResetResult()
    data class Error(val message: String, val code: String = "") : PasswordResetResult()
}

/**
 * Handles free-tier Firebase Email/Password Authentication (works on the Spark plan
 * with zero Blaze billing or SMS quota requirements).
 */
class FirebaseEmailAuthManager {

    private fun ensureFirebaseAuth(context: Context): FirebaseAuth {
        val firebaseApp = HepiTerabelApplication.ensureFirebaseInitialized(context)
            ?: return FirebaseAuth.getInstance()
        return FirebaseAuth.getInstance(firebaseApp)
    }

    fun signIn(
        context: Context,
        rawEmail: String,
        rawPassword: String,
        onResult: (EmailAuthResult) -> Unit
    ) {
        val email = rawEmail.trim().lowercase(Locale.US)
        val password = rawPassword.trim()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            onResult(EmailAuthResult.Error("Please enter a valid email address."))
            return
        }
        if (password.isBlank()) {
            onResult(EmailAuthResult.Error("Please enter your password."))
            return
        }

        val auth = try {
            ensureFirebaseAuth(context)
        } catch (e: Exception) {
            onResult(
                EmailAuthResult.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not connect to Firebase Authentication. Please check google-services.json."
                )
            )
            return
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = task.result?.user
                    if (user != null) {
                        onResult(
                            EmailAuthResult.Success(
                                AuthenticatedEmailUser(
                                    uid = user.uid,
                                    email = user.email.orEmpty().ifBlank { email },
                                    displayName = user.displayName.orEmpty()
                                )
                            )
                        )
                    } else {
                        onResult(EmailAuthResult.Error("Signed in, but user details could not be loaded."))
                    }
                } else {
                    onResult(mapAuthErrorResult(task.exception))
                }
            }
    }

    fun createAccount(
        context: Context,
        rawName: String,
        rawEmail: String,
        rawPassword: String,
        onResult: (EmailAuthResult) -> Unit
    ) {
        val name = rawName.trim()
        val email = rawEmail.trim().lowercase(Locale.US)
        val password = rawPassword.trim()

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            onResult(EmailAuthResult.Error("Please enter a valid recovery email address."))
            return
        }
        if (password.length < 6) {
            onResult(EmailAuthResult.Error("Password must be at least 6 characters."))
            return
        }

        val auth = try {
            ensureFirebaseAuth(context)
        } catch (e: Exception) {
            onResult(
                EmailAuthResult.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not connect to Firebase Authentication. Please check google-services.json."
                )
            )
            return
        }

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = task.result?.user
                    if (user != null) {
                        if (name.length >= 2) {
                            val profileUpdate = UserProfileChangeRequest.Builder()
                                .setDisplayName(name)
                                .build()
                            user.updateProfile(profileUpdate)
                                .addOnCompleteListener {
                                    onResult(
                                        EmailAuthResult.Success(
                                            AuthenticatedEmailUser(
                                                uid = user.uid,
                                                email = user.email.orEmpty().ifBlank { email },
                                                displayName = name
                                            )
                                        )
                                    )
                                }
                        } else {
                            onResult(
                                EmailAuthResult.Success(
                                    AuthenticatedEmailUser(
                                        uid = user.uid,
                                        email = user.email.orEmpty().ifBlank { email },
                                        displayName = user.displayName.orEmpty()
                                    )
                                )
                            )
                        }
                    } else {
                        onResult(EmailAuthResult.Error("Account created, but user details could not be loaded."))
                    }
                } else {
                    onResult(mapAuthErrorResult(task.exception))
                }
            }
    }

    fun sendPasswordResetEmail(
        context: Context,
        rawEmail: String,
        onResult: (PasswordResetResult) -> Unit
    ) {
        val email = rawEmail.trim().lowercase(Locale.US)
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            onResult(PasswordResetResult.Error("The recovery email linked to this mobile number is invalid."))
            return
        }

        val auth = try {
            ensureFirebaseAuth(context)
        } catch (e: Exception) {
            onResult(
                PasswordResetResult.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not connect to Firebase Authentication. Please check google-services.json."
                )
            )
            return
        }

        auth.sendPasswordResetEmail(email)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    onResult(PasswordResetResult.Success)
                } else {
                    val err = mapAuthErrorResult(task.exception)
                    onResult(PasswordResetResult.Error(message = err.message, code = err.code))
                }
            }
    }

    /**
     * Provisions a new Email/Password user inside a secondary named FirebaseApp
     * so creating a Captain from the Distributor Panel never overwrites the
     * primary FirebaseAuth session on the device.
     */
    fun provisionAccountInSecondaryApp(
        context: Context,
        rawName: String,
        rawEmail: String,
        rawPassword: String,
        onResult: (EmailAuthResult) -> Unit
    ) {
        val name = rawName.trim()
        val email = rawEmail.trim().lowercase(Locale.US)
        val password = rawPassword.trim()

        if (name.length < 2) {
            onResult(EmailAuthResult.Error("Please enter the captain's full name."))
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            onResult(EmailAuthResult.Error("Please enter a valid email address."))
            return
        }
        if (password.length < 6) {
            onResult(EmailAuthResult.Error("Login password must be at least 6 characters."))
            return
        }

        val secondaryAuth = try {
            val appContext = context.applicationContext
            val primaryApp = HepiTerabelApplication.ensureFirebaseInitialized(appContext)
                ?: FirebaseApp.getInstance()
            val secondaryApp = FirebaseApp.getApps(appContext)
                .firstOrNull { it.name == PROVISIONER_APP_NAME }
                ?: FirebaseApp.initializeApp(appContext, primaryApp.options, PROVISIONER_APP_NAME)
            FirebaseAuth.getInstance(secondaryApp)
        } catch (e: Exception) {
            onResult(
                EmailAuthResult.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not connect to Firebase Authentication. Please check google-services.json."
                )
            )
            return
        }

        secondaryAuth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = task.result?.user
                    if (user != null) {
                        val profileUpdate = UserProfileChangeRequest.Builder()
                            .setDisplayName(name)
                            .build()
                        user.updateProfile(profileUpdate)
                            .addOnCompleteListener {
                                val resultUser = AuthenticatedEmailUser(
                                    uid = user.uid,
                                    email = user.email.orEmpty().ifBlank { email },
                                    displayName = name
                                )
                                runCatching { secondaryAuth.signOut() }
                                onResult(EmailAuthResult.Success(resultUser))
                            }
                    } else {
                        runCatching { secondaryAuth.signOut() }
                        onResult(EmailAuthResult.Error("Captain login created, but user details could not be loaded."))
                    }
                } else {
                    val errorResult = when (task.exception) {
                        is FirebaseAuthUserCollisionException ->
                            EmailAuthResult.Error(
                                message = "An account with this email already exists. Please use a different email address.",
                                code = "ERROR_EMAIL_ALREADY_IN_USE"
                            )
                        else -> mapAuthErrorResult(task.exception)
                    }
                    runCatching { secondaryAuth.signOut() }
                    onResult(errorResult)
                }
            }
    }

    fun signOut() {
        runCatching {
            FirebaseAuth.getInstance().signOut()
        }
    }

    companion object {
        private const val PROVISIONER_APP_NAME = "hepi_captain_provisioner"
    }

    private fun mapAuthErrorResult(exception: Throwable?): EmailAuthResult.Error {
        val rawMsg = exception?.message.orEmpty().lowercase(Locale.US)
        val code = when {
            exception is FirebaseAuthException && !exception.errorCode.isNullOrBlank() -> exception.errorCode.orEmpty()
            exception is FirebaseTooManyRequestsException -> "ERROR_TOO_MANY_REQUESTS"
            exception is FirebaseNetworkException -> "ERROR_NETWORK_REQUEST_FAILED"
            rawMsg.contains("incorrect, malformed or has expired") ||
                rawMsg.contains("invalid_login_credentials") ||
                rawMsg.contains("wrong password") -> "ERROR_INVALID_CREDENTIAL"
            else -> ""
        }
        return EmailAuthResult.Error(message = mapAuthError(exception), code = code)
    }

    private fun mapAuthError(exception: Throwable?): String {
        if (exception is FirebaseTooManyRequestsException) {
            return "Too many attempts right now. Please wait a few minutes and try again."
        }
        if (exception is FirebaseNetworkException) {
            return "Network error. Please check your internet connection and try again."
        }
        if (exception is FirebaseAuthUserCollisionException) {
            return "This recovery email is already registered. Switch to Login to sign in."
        }
        if (exception is FirebaseAuthWeakPasswordException) {
            return "Password is too weak. Please use at least 6 characters."
        }
        if (exception is FirebaseAuthInvalidUserException) {
            return "No account found for this mobile number. Switch to Create Account to sign up."
        }
        if (exception is FirebaseAuthInvalidCredentialsException) {
            return when (exception.errorCode) {
                "ERROR_INVALID_EMAIL" -> "Please enter a valid recovery email address."
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                    "Incorrect password. Please try again or tap \"Forgot Password?\"."
                else -> "Invalid login details. Please check your mobile number and password."
            }
        }
        if (exception is FirebaseAuthException) {
            return when (exception.errorCode) {
                "ERROR_INVALID_EMAIL" -> "Please enter a valid recovery email address."
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                    "Incorrect password. Please try again or tap \"Forgot Password?\"."
                "ERROR_USER_NOT_FOUND" ->
                    "No account found for this mobile number. Switch to Create Account to sign up."
                "ERROR_USER_DISABLED" ->
                    "This account has been disabled. Please contact Hepi Terabel support."
                "ERROR_EMAIL_ALREADY_IN_USE" ->
                    "This recovery email is already registered. Switch to Login to sign in."
                "ERROR_WEAK_PASSWORD" ->
                    "Password is too weak. Please use at least 6 characters."
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Email/Password sign-in is disabled in Firebase Console. Enable Authentication → Sign-in method → Email/Password."
                "ERROR_TOO_MANY_REQUESTS" ->
                    "Too many attempts right now. Please wait a few minutes and try again."
                else -> exception.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Authentication failed. Please try again."
            }
        }
        return exception?.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Authentication failed. Please try again."
    }
}
