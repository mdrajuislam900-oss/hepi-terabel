package com.example.data.remote

import android.content.Context
import com.example.HepiTerabelApplication
import com.example.data.model.UserRole
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class FirestoreUserRecord(
    val uid: String,
    val mobile: String,
    val email: String,
    val role: String
) {
    fun userRole(): UserRole = when (role.trim().uppercase(Locale.US)) {
        "ADMIN" -> UserRole.ADMIN
        "CAPTAIN", "DRIVER" -> UserRole.CAPTAIN
        else -> UserRole.RIDER
    }
}

sealed class FirestoreLookupResult {
    data class Found(val record: FirestoreUserRecord) : FirestoreLookupResult()
    data object NotFound : FirestoreLookupResult()
    data class Error(val message: String) : FirestoreLookupResult()
}

/**
 * Queries and stores mobile-number-to-email mappings in Firestore `users/{uid}`
 * so users can log in and reset passwords with their 10-digit mobile number
 * without paid SMS OTP.
 */
class FirebaseFirestoreUsersRepository {

    private fun ensureFirestore(context: Context): FirebaseFirestore {
        val firebaseApp = HepiTerabelApplication.ensureFirebaseInitialized(context)
            ?: return FirebaseFirestore.getInstance()
        return FirebaseFirestore.getInstance(firebaseApp)
    }

    suspend fun findUserByMobile(
        context: Context,
        rawMobile: String
    ): FirestoreLookupResult {
        val cleanedMobile = cleanMobileNumber(rawMobile)
        if (cleanedMobile.length != 10) {
            return FirestoreLookupResult.Error("Please enter a valid 10-digit mobile number.")
        }

        return try {
            val db = ensureFirestore(context)
            val snapshot = db.collection(USERS_COLLECTION)
                .whereEqualTo(FIELD_MOBILE, cleanedMobile)
                .limit(1)
                .get()
                .awaitTask()

            val doc = snapshot.documents.firstOrNull()
                ?: return FirestoreLookupResult.NotFound

            val email = doc.getString(FIELD_EMAIL)?.trim()?.lowercase(Locale.US).orEmpty()
            if (email.isBlank()) {
                return FirestoreLookupResult.Error(
                    "This mobile number is missing a recovery email. Please contact Hepi Terabel support."
                )
            }

            val role = doc.getString(FIELD_ROLE)?.trim().orEmpty().ifBlank { UserRole.RIDER.name }
            FirestoreLookupResult.Found(
                FirestoreUserRecord(
                    uid = doc.id,
                    mobile = doc.getString(FIELD_MOBILE)?.trim().orEmpty().ifBlank { cleanedMobile },
                    email = email,
                    role = role
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            FirestoreLookupResult.Error(mapFirestoreError(e, "look up your mobile number"))
        }
    }

    suspend fun getUserRoleByUid(
        context: Context,
        uid: String
    ): Result<String> {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing user ID while checking role."))
        }
        return try {
            val db = ensureFirestore(context)
            val doc = db.collection(USERS_COLLECTION)
                .document(cleanUid)
                .get()
                .awaitTask()
            if (!doc.exists()) {
                return Result.failure(IllegalStateException("Account profile not found in Firestore (users/$cleanUid)."))
            }
            val role = doc.getString(FIELD_ROLE)?.trim().orEmpty()
            Result.success(role)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFirestoreError(e, "verify your account role")))
        }
    }

    suspend fun isMobileRegistered(
        context: Context,
        rawMobile: String
    ): Result<Boolean> {
        val cleanedMobile = cleanMobileNumber(rawMobile)
        if (cleanedMobile.length != 10) {
            return Result.failure(IllegalArgumentException("Please enter a valid 10-digit mobile number."))
        }

        return try {
            val db = ensureFirestore(context)
            val snapshot = db.collection(USERS_COLLECTION)
                .whereEqualTo(FIELD_MOBILE, cleanedMobile)
                .limit(1)
                .get()
                .awaitTask()
            Result.success(!snapshot.isEmpty)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFirestoreError(e, "check if this mobile number is registered")))
        }
    }

    suspend fun saveUserProfile(
        context: Context,
        uid: String,
        rawMobile: String,
        rawEmail: String,
        role: UserRole
    ): Result<Unit> {
        val cleanUid = uid.trim()
        val cleanedMobile = cleanMobileNumber(rawMobile)
        val cleanEmail = rawEmail.trim().lowercase(Locale.US)
        if (cleanUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing user ID while saving profile."))
        }
        if (cleanedMobile.length != 10) {
            return Result.failure(IllegalArgumentException("Please enter a valid 10-digit mobile number."))
        }
        if (cleanEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a valid recovery email address."))
        }

        return try {
            val db = ensureFirestore(context)
            val data = hashMapOf<String, Any>(
                FIELD_MOBILE to cleanedMobile,
                FIELD_EMAIL to cleanEmail,
                FIELD_ROLE to role.name,
                FIELD_CREATED_AT to FieldValue.serverTimestamp()
            )
            db.collection(USERS_COLLECTION)
                .document(cleanUid)
                .set(data, SetOptions.merge())
                .awaitTask()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFirestoreError(e, "save your account details")))
        }
    }

    private fun mapFirestoreError(exception: Throwable, actionDescription: String): String {
        if (exception is FirebaseNetworkException) {
            return "Network error. Please check your internet connection and try again."
        }
        if (exception is FirebaseFirestoreException) {
            return when (exception.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Firestore denied access while trying to $actionDescription. Check your Firestore Security Rules for the users collection."
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "Could not reach Firestore right now. Please check your internet connection and try again."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Firestore database is not created yet for this Firebase project. Enable Cloud Firestore in Firebase Console."
                else -> exception.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not $actionDescription right now. Please try again."
            }
        }
        return exception.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Could not $actionDescription right now. Please try again."
    }

    companion object {
        const val USERS_COLLECTION = "users"
        const val FIELD_MOBILE = "mobile"
        const val FIELD_EMAIL = "email"
        const val FIELD_ROLE = "role"
        const val FIELD_CREATED_AT = "createdAt"

        fun cleanMobileNumber(raw: String): String {
            return raw.filter { it.isDigit() }.takeLast(10)
        }

        fun maskEmail(rawEmail: String): String {
            val email = rawEmail.trim()
            val atIndex = email.indexOf('@')
            if (atIndex <= 0 || atIndex == email.lastIndex) return "***"
            val local = email.substring(0, atIndex)
            val domain = email.substring(atIndex)
            val visiblePrefix = when {
                local.length >= 3 -> local.take(2)
                else -> local.take(1)
            }
            return "$visiblePrefix***$domain"
        }
    }
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exception ->
        if (cont.isActive) cont.resumeWithException(exception)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}
