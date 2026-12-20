package com.example.data.remote

import android.util.Log
import androidx.annotation.Keep
import com.example.HepiTerabelApplication
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Keep
@IgnoreExtraProperties
data class DistributorApplicationDocuments(
    val aadhaarUrl: String = "",
    val panUrl: String = "",
    val voterUrl: String = "",
    val educationUrl: String = ""
) {
    fun hasAnyDocument(): Boolean =
        aadhaarUrl.isNotBlank() ||
            panUrl.isNotBlank() ||
            voterUrl.isNotBlank() ||
            educationUrl.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class DistributorApplication(
    val id: String = "",
    val referenceNumber: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val cityArea: String = "",
    val experience: String = "",
    val status: String = STATUS_PENDING,
    val kycStatus: String = "",
    val distributorId: String = "",
    val distributorPassword: String = "",
    val documents: DistributorApplicationDocuments = DistributorApplicationDocuments(),
    val createdAtMillis: Long = 0L
) {
    companion object {
        const val STATUS_PENDING = "Pending"
        const val STATUS_APPROVED = "Approved"
        const val STATUS_REJECTED = "Rejected"
        const val KYC_SUBMITTED = "Submitted"
        const val KYC_VERIFIED = "Verified"

        fun normalizeStatus(raw: String?): String {
            return when (raw?.trim()?.lowercase(Locale.US)) {
                "approved" -> STATUS_APPROVED
                "rejected" -> STATUS_REJECTED
                else -> STATUS_PENDING
            }
        }
    }
}

sealed class DistributorApplicationsState {
    data object Loading : DistributorApplicationsState()
    data class Success(val applications: List<DistributorApplication>) : DistributorApplicationsState()
    data class Error(val message: String) : DistributorApplicationsState()
}

/**
 * Reads and updates the Cloud Firestore `distributor_applications` collection
 * in the app's existing Firebase project (`hepi-terabel`).
 */
class DistributorApplicationsRepository(
    private val contextProvider: (() -> android.content.Context?)? = null
) {
    private fun firestoreInstance(): FirebaseFirestore {
        contextProvider?.invoke()?.let { ctx ->
            val app = HepiTerabelApplication.ensureFirebaseInitialized(ctx)
            if (app != null) {
                return FirebaseFirestore.getInstance(app)
            }
        }
        return FirebaseFirestore.getInstance()
    }

    fun observeApplications(): Flow<DistributorApplicationsState> = callbackFlow {
        trySend(DistributorApplicationsState.Loading)

        val db = try {
            firestoreInstance()
        } catch (e: Exception) {
            trySend(
                DistributorApplicationsState.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not connect to Cloud Firestore. Please verify google-services.json."
                )
            )
            awaitClose {}
            return@callbackFlow
        }

        val registration = db.collection(COLLECTION_NAME)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Firestore listener error on $COLLECTION_NAME", error)
                    val message = when (error.code) {
                        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                            "Firestore access denied. Please allow Admin read/write rules on 'distributor_applications'."
                        FirebaseFirestoreException.Code.UNAVAILABLE ->
                            "Unable to reach Cloud Firestore. Check your internet connection."
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                            "Cloud Firestore database is not ready yet in project 'hepi-terabel'."
                        else -> error.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Failed to load distributor applications."
                    }
                    trySend(DistributorApplicationsState.Error(message))
                    return@addSnapshotListener
                }

                val parsed = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val referenceNumber = readFirstNonBlank(
                        data,
                        "referenceNumber",
                        "reference_number",
                        "refNumber",
                        "refNo",
                        "applicationNumber"
                    )
                    val fullName = readFirstNonBlank(data, "fullName", "full_name", "name")
                    val phone = readFirstNonBlank(data, "phone", "phoneNumber", "phone_number", "mobile")
                    val email = readFirstNonBlank(data, "email", "emailAddress", "email_address")
                    val cityAreaRaw = readFirstNonBlank(data, "cityArea", "city_area", "city", "area", "location")
                    val districtRaw = readFirstNonBlank(data, "district")
                    val combinedLocation = buildString {
                        if (cityAreaRaw.isNotBlank()) append(cityAreaRaw)
                        if (districtRaw.isNotBlank() && !cityAreaRaw.contains(districtRaw, ignoreCase = true)) {
                            if (isNotEmpty()) append(", ")
                            append(districtRaw)
                        }
                    }
                    val experience = readFirstNonBlank(
                        data,
                        "experience",
                        "currentBusiness",
                        "current_business",
                        "business",
                        "experienceBusiness"
                    )
                    val rawStatus = readFirstNonBlank(data, "status")
                    val kycStatus = readFirstNonBlank(data, "kycStatus", "kyc_status")
                    val distributorId = readFirstNonBlank(data, "distributorId", "distributor_id")
                    val distributorPassword = readFirstNonBlank(data, "distributorPassword", "distributor_password")
                    val docsMap = (data["documents"] as? Map<*, *>)
                        ?: (data["kycDocuments"] as? Map<*, *>)
                    val documents = DistributorApplicationDocuments(
                        aadhaarUrl = readUrl(docsMap, data, "aadhaarUrl", "aadhaar_url", "aadhaar"),
                        panUrl = readUrl(docsMap, data, "panUrl", "pan_url", "pan"),
                        voterUrl = readUrl(docsMap, data, "voterUrl", "voter_url", "voter", "voterIdUrl"),
                        educationUrl = readUrl(docsMap, data, "educationUrl", "education_url", "education")
                    )
                    val createdAtMs = parseTimestampMillis(
                        data["createdAt"] ?: data["created_at"] ?: data["submittedAt"] ?: data["timestamp"]
                    )
                    DistributorApplication(
                        id = doc.id,
                        referenceNumber = referenceNumber,
                        fullName = fullName.ifBlank { "Unnamed Applicant" },
                        phone = phone,
                        email = email,
                        cityArea = combinedLocation,
                        experience = experience,
                        status = DistributorApplication.normalizeStatus(rawStatus),
                        kycStatus = kycStatus,
                        distributorId = distributorId,
                        distributorPassword = distributorPassword,
                        documents = documents,
                        createdAtMillis = createdAtMs
                    )
                }.sortedByDescending { it.createdAtMillis }

                trySend(DistributorApplicationsState.Success(parsed))
            }

        awaitClose {
            registration.remove()
        }
    }

    suspend fun updateApplicationStatus(applicationId: String, newStatus: String): Result<Unit> {
        val cleanId = applicationId.trim()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid application ID."))
        }
        val normalizedStatus = DistributorApplication.normalizeStatus(newStatus)
        return try {
            val db = firestoreInstance()
            suspendCancellableCoroutine<Unit> { cont ->
                db.collection(COLLECTION_NAME)
                    .document(cleanId)
                    .update(
                        mapOf(
                            "status" to normalizedStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .addOnSuccessListener {
                        if (cont.isActive) cont.resume(Unit)
                    }
                    .addOnFailureListener { error ->
                        if (cont.isActive) cont.resumeWithException(error)
                    }
                    .addOnCanceledListener {
                        if (cont.isActive) cont.cancel()
                    }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            Log.e(TAG, "Failed updating status for $cleanId", e)
            val message = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Firestore write denied. Check security rules for 'distributor_applications'."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Application document was not found."
                else -> e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not update status in Firestore."
            }
            Result.failure(Exception(message, e))
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error updating status for $cleanId", e)
            Result.failure(
                Exception(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not update status in Firestore.",
                    e
                )
            )
        }
    }

    suspend fun verifyAndActivateAccount(
        applicationId: String,
        distributorId: String,
        distributorPassword: String
    ): Result<Unit> {
        val cleanId = applicationId.trim()
        val cleanDistId = distributorId.trim()
        val cleanPassword = distributorPassword.trim()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid application ID."))
        }
        if (cleanDistId.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a Distributor ID."))
        }
        if (cleanPassword.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a Password."))
        }
        return try {
            val db = firestoreInstance()
            suspendCancellableCoroutine<Unit> { cont ->
                db.collection(COLLECTION_NAME)
                    .document(cleanId)
                    .update(
                        mapOf(
                            "kycStatus" to DistributorApplication.KYC_VERIFIED,
                            "distributorId" to cleanDistId,
                            "distributorPassword" to cleanPassword,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .addOnSuccessListener {
                        if (cont.isActive) cont.resume(Unit)
                    }
                    .addOnFailureListener { error ->
                        if (cont.isActive) cont.resumeWithException(error)
                    }
                    .addOnCanceledListener {
                        if (cont.isActive) cont.cancel()
                    }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            Log.e(TAG, "Failed verifying & activating $cleanId", e)
            val message = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Firestore write denied. Check security rules for 'distributor_applications'."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "Application document was not found."
                else -> e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not activate account in Firestore."
            }
            Result.failure(Exception(message, e))
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error verifying & activating $cleanId", e)
            Result.failure(
                Exception(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not activate account in Firestore.",
                    e
                )
            )
        }
    }

    private fun readUrl(
        nestedDocs: Map<*, *>?,
        rootData: Map<String, Any>,
        vararg keys: String
    ): String {
        if (nestedDocs != null) {
            for (key in keys) {
                val value = nestedDocs[key]?.toString()?.trim()
                if (!value.isNullOrBlank()) return value
            }
        }
        for (key in keys) {
            val value = rootData[key]?.toString()?.trim()
            if (!value.isNullOrBlank()) return value
        }
        return ""
    }

    private fun readFirstNonBlank(data: Map<String, Any>, vararg keys: String): String {
        for (key in keys) {
            val value = data[key]?.toString()?.trim()
            if (!value.isNullOrBlank()) return value
        }
        return ""
    }

    private fun parseTimestampMillis(raw: Any?): Long {
        return when (raw) {
            is Timestamp -> raw.toDate().time
            is Number -> raw.toLong()
            is java.util.Date -> raw.time
            else -> 0L
        }
    }

    companion object {
        const val COLLECTION_NAME = "distributor_applications"
        private const val TAG = "DistributorAppsRepo"
    }
}
