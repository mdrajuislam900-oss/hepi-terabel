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
    val role: String,
    val name: String = "",
    val source: String = ""
) {
    fun userRole(): UserRole = when (role.trim().uppercase(Locale.US)) {
        "ADMIN" -> UserRole.ADMIN
        "CAPTAIN", "DRIVER" -> UserRole.CAPTAIN
        else -> UserRole.RIDER
    }
}

sealed class FirestoreLookupResult {
    data class Found(val record: FirestoreUserRecord) : FirestoreLookupResult()
    data class MissingEmail(val record: FirestoreUserRecord) : FirestoreLookupResult()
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
        rawMobile: String,
        preferredRole: UserRole? = null
    ): FirestoreLookupResult {
        val cleanedMobile = cleanMobileNumber(rawMobile)
        if (cleanedMobile.length != 10) {
            return FirestoreLookupResult.Error("Please enter a valid 10-digit mobile number.")
        }

        val collections = if (preferredRole == UserRole.CAPTAIN) {
            listOf(
                "captains" to "CAPTAIN",
                "captain_applications" to "CAPTAIN",
                "captain_kyc" to "CAPTAIN",
                "drivers" to "CAPTAIN",
                USERS_COLLECTION to UserRole.RIDER.name,
                "riders" to UserRole.RIDER.name,
                "distributors" to "DISTRIBUTOR"
            )
        } else {
            listOf(
                USERS_COLLECTION to UserRole.RIDER.name,
                "captains" to "CAPTAIN",
                "captain_applications" to "CAPTAIN",
                "captain_kyc" to "CAPTAIN",
                "drivers" to "CAPTAIN",
                "riders" to UserRole.RIDER.name,
                "distributors" to "DISTRIBUTOR"
            )
        }

        val candidates = mobileCandidates(cleanedMobile)
        val lookupFields = listOf(
            FIELD_MOBILE,
            FIELD_PHONE,
            FIELD_PHONE_NUMBER,
            "mobileNumber",
            "contact",
            "contactNumber",
            "id"
        )
        val emailFields = listOf(FIELD_EMAIL, "recoveryEmail", "userEmail", "emailId", "mail", "gmail")
        val nameFields = listOf("name", "fullName", "displayName", "captainName", "driverName")

        return try {
            val db = ensureFirestore(context)
            var fallbackMissingEmail: FirestoreUserRecord? = null
            var firstError: Exception? = null

            for ((collectionName, defaultRole) in collections) {
                var matchedDoc: com.google.firebase.firestore.DocumentSnapshot? = null
                try {
                    for (field in lookupFields) {
                        val snapshot = db.collection(collectionName)
                            .whereIn(field, candidates)
                            .limit(1)
                            .get()
                            .awaitTask()
                        if (!snapshot.isEmpty) {
                            matchedDoc = snapshot.documents.firstOrNull()
                            break
                        }
                    }
                    if (matchedDoc == null) {
                        for (candidate in candidates) {
                            val doc = db.collection(collectionName)
                                .document(candidate)
                                .get()
                                .awaitTask()
                            if (doc.exists()) {
                                matchedDoc = doc
                                break
                            }
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    if (firstError == null) firstError = e
                    continue
                }

                val doc = matchedDoc ?: continue
                val email = emailFields
                    .firstNotNullOfOrNull { doc.getString(it)?.trim()?.takeIf { s -> s.isNotBlank() && s.contains("@") } }
                    ?.lowercase(Locale.US)
                    .orEmpty()
                val storedMobile = listOf(FIELD_MOBILE, FIELD_PHONE, FIELD_PHONE_NUMBER, "mobileNumber", "contact", "contactNumber")
                    .firstNotNullOfOrNull { doc.getString(it)?.trim()?.takeIf { s -> s.isNotBlank() } }
                    ?.let { cleanMobileNumber(it).takeIf { d -> d.length == 10 } }
                    ?: cleanedMobile
                val role = doc.getString(FIELD_ROLE)?.trim().orEmpty().ifBlank { defaultRole }
                val name = nameFields
                    .firstNotNullOfOrNull { doc.getString(it)?.trim()?.takeIf { s -> s.isNotBlank() } }
                    .orEmpty()

                val record = FirestoreUserRecord(
                    uid = doc.id,
                    mobile = storedMobile,
                    email = email,
                    role = role,
                    name = name,
                    source = collectionName
                )

                if (email.isNotBlank()) {
                    return FirestoreLookupResult.Found(record)
                }
                if (fallbackMissingEmail == null ||
                    (fallbackMissingEmail.name.isBlank() && name.isNotBlank())
                ) {
                    fallbackMissingEmail = record
                }
            }

            if (fallbackMissingEmail != null) {
                FirestoreLookupResult.MissingEmail(fallbackMissingEmail)
            } else if (firstError != null && collections.isNotEmpty()) {
                // Only report Firestore error if nothing matched anywhere in Firestore
                FirestoreLookupResult.Error(mapFirestoreError(firstError, "look up your mobile number"))
            } else {
                FirestoreLookupResult.NotFound
            }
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
            val candidates = mobileCandidates(cleanedMobile)
            for (field in listOf(FIELD_MOBILE, FIELD_PHONE, FIELD_PHONE_NUMBER)) {
                val snapshot = db.collection(USERS_COLLECTION)
                    .whereIn(field, candidates)
                    .limit(1)
                    .get()
                    .awaitTask()
                if (!snapshot.isEmpty) {
                    return Result.success(true)
                }
            }
            Result.success(false)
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
        const val FIELD_PHONE = "phone"
        const val FIELD_PHONE_NUMBER = "phoneNumber"
        const val FIELD_EMAIL = "email"
        const val FIELD_ROLE = "role"
        const val FIELD_CREATED_AT = "createdAt"

        fun cleanMobileNumber(raw: String): String {
            return raw.filter { it.isDigit() }.takeLast(10)
        }

        fun mobileCandidates(cleanedMobile: String): List<String> {
            val digits = cleanMobileNumber(cleanedMobile)
            if (digits.length != 10) return listOf(cleanedMobile.trim()).filter { it.isNotBlank() }
            return listOf(
                digits,
                "+91$digits",
                "91$digits",
                "+91 $digits"
            ).distinct()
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
