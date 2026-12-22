package com.example.data.remote

import android.util.Log
import androidx.annotation.Keep
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import java.util.Locale

@Keep
data class KycDocReview(
    val status: String = STATUS_PENDING,
    val reason: String = ""
) {
    val isRejected: Boolean get() = status.equals(STATUS_REJECTED, ignoreCase = true)
    val isApproved: Boolean get() = status.equals(STATUS_APPROVED, ignoreCase = true)
    val isPending: Boolean get() = !isRejected && !isApproved

    companion object {
        const val STATUS_PENDING = "Pending"
        const val STATUS_APPROVED = "Approved"
        const val STATUS_REJECTED = "Rejected"

        fun normalize(raw: String?): String = when (raw?.trim()?.lowercase(Locale.US)) {
            "approved", "verified" -> STATUS_APPROVED
            "rejected" -> STATUS_REJECTED
            else -> STATUS_PENDING
        }
    }
}

@Keep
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

    fun urlForKey(docKey: String): String = when (docKey.lowercase(Locale.US)) {
        DOC_KEY_AADHAAR -> aadhaarUrl
        DOC_KEY_PAN -> panUrl
        DOC_KEY_VOTER -> voterUrl
        DOC_KEY_EDUCATION -> educationUrl
        else -> ""
    }

    fun withReplacedUrl(docKey: String, newUrl: String): DistributorApplicationDocuments =
        when (docKey.lowercase(Locale.US)) {
            DOC_KEY_AADHAAR -> copy(aadhaarUrl = newUrl)
            DOC_KEY_PAN -> copy(panUrl = newUrl)
            DOC_KEY_VOTER -> copy(voterUrl = newUrl)
            DOC_KEY_EDUCATION -> copy(educationUrl = newUrl)
            else -> this
        }

    fun uploadedKeys(): List<String> = buildList {
        if (aadhaarUrl.isNotBlank()) add(DOC_KEY_AADHAAR)
        if (panUrl.isNotBlank()) add(DOC_KEY_PAN)
        if (voterUrl.isNotBlank()) add(DOC_KEY_VOTER)
        if (educationUrl.isNotBlank()) add(DOC_KEY_EDUCATION)
    }

    companion object {
        const val DOC_KEY_AADHAAR = "aadhaar"
        const val DOC_KEY_PAN = "pan"
        const val DOC_KEY_VOTER = "voter"
        const val DOC_KEY_EDUCATION = "education"

        fun displayName(docKey: String): String = when (docKey.lowercase(Locale.US)) {
            DOC_KEY_AADHAAR -> "Aadhaar Card"
            DOC_KEY_PAN -> "PAN Card"
            DOC_KEY_VOTER -> "Voter ID"
            DOC_KEY_EDUCATION -> "Education Certificate"
            else -> docKey.replaceFirstChar { it.uppercase(Locale.US) }
        }

        fun viewButtonLabel(docKey: String): String = when (docKey.lowercase(Locale.US)) {
            DOC_KEY_AADHAAR -> "View Aadhaar"
            DOC_KEY_PAN -> "View PAN"
            DOC_KEY_VOTER -> "View Voter ID"
            DOC_KEY_EDUCATION -> "View Education"
            else -> "View ${displayName(docKey)}"
        }

        fun rtdbUrlField(docKey: String): String = when (docKey.lowercase(Locale.US)) {
            DOC_KEY_AADHAAR -> "aadhaarUrl"
            DOC_KEY_PAN -> "panUrl"
            DOC_KEY_VOTER -> "voterUrl"
            DOC_KEY_EDUCATION -> "educationUrl"
            else -> "${docKey}Url"
        }
    }
}

@Keep
data class DistributorApplication(
    val id: String = "",
    val referenceNumber: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val cityArea: String = "",
    val experience: String = "",
    val status: String = STATUS_PENDING,
    val rawStatusPresent: Boolean = false,
    val kycStatus: String = "",
    val distributorId: String = "",
    val distributorPassword: String = "",
    val documents: DistributorApplicationDocuments = DistributorApplicationDocuments(),
    val docStatuses: Map<String, KycDocReview> = emptyMap(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val existsInApplicationsNode: Boolean = true,
    val existsInStatusNode: Boolean = false,
    val statusNodeKey: String = ""
) {
    fun docReviewFor(docKey: String): KycDocReview {
        val existing = docStatuses[docKey.lowercase(Locale.US)]
        if (existing != null) return existing
        return if (status.equals(STATUS_APPROVED, ignoreCase = true) &&
            kycStatus.equals(KYC_VERIFIED, ignoreCase = true)
        ) {
            KycDocReview(status = KycDocReview.STATUS_APPROVED)
        } else {
            KycDocReview(status = KycDocReview.STATUS_PENDING)
        }
    }

    fun rejectedDocKeys(): List<String> =
        documents.uploadedKeys().filter { docReviewFor(it).isRejected } +
            docStatuses.filter { (k, v) ->
                v.isRejected && documents.urlForKey(k).isBlank()
            }.keys

    fun hasRejectedDocuments(): Boolean = docStatuses.values.any { it.isRejected }

    fun hasProvisionedCredentials(): Boolean =
        distributorId.isNotBlank() && distributorPassword.isNotBlank()

    fun isApprovedForDocsCollapse(): Boolean {
        if (status.equals(STATUS_REJECTED, ignoreCase = true)) return false
        if (hasRejectedDocuments()) return false
        val appApproved = status.equals(STATUS_APPROVED, ignoreCase = true)
        val kycApproved = kycStatus.equals(KYC_VERIFIED, ignoreCase = true) ||
            kycStatus.equals(STATUS_APPROVED, ignoreCase = true)
        return appApproved || kycApproved
    }

    /**
     * Hide/collapse KYC Documents only once BOTH:
     * - the application or KYC is approved (and not rejected), AND
     * - both Distributor ID and Password are present and non-empty.
     */
    fun shouldHideKycDocuments(): Boolean =
        isApprovedForDocsCollapse() && hasProvisionedCredentials()

    /**
     * Credentials issued badge MUST only be displayed when the application is actually Approved,
     * KYC is Verified, and there are no rejected documents.
     */
    fun canShowCredentialsIssuedBadge(): Boolean =
        status.equals(STATUS_APPROVED, ignoreCase = true) &&
            kycStatus.equals(KYC_VERIFIED, ignoreCase = true) &&
            !hasRejectedDocuments() &&
            distributorId.isNotBlank()

    companion object {
        const val STATUS_PENDING = "Pending"
        const val STATUS_APPROVED = "Approved"
        const val STATUS_REJECTED = "Rejected"
        const val KYC_SUBMITTED = "Submitted"
        const val KYC_VERIFIED = "Verified"
        const val KYC_REJECTED = "Rejected"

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
 * Reads and updates Distributor Applications directly in Firebase Realtime Database
 * (`distributor_applications` and `distributor_status` nodes) so the Admin Panel
 * and Distributor KYC tracker stay live-synced with the website.
 */
class DistributorApplicationsRepository(
    private val rtdbClient: FirebaseRtdbClient = FirebaseRtdbClient()
) {
    @Volatile
    private var cachedApplications: Map<String, DistributorApplication> = emptyMap()

    fun observeApplications(): Flow<DistributorApplicationsState> = flow {
        emit(DistributorApplicationsState.Loading)
        while (currentCoroutineContext().isActive) {
            try {
                when (val result = rtdbClient.fetchDistributorApplications()) {
                    is FetchResult.Success -> {
                        cachedApplications = result.data.associateBy { it.id }
                        emit(DistributorApplicationsState.Success(result.data))
                    }
                    is FetchResult.PermissionDenied -> {
                        emit(
                            DistributorApplicationsState.Error(
                                "Firebase RTDB denied access. Please allow read/write on 'distributor_applications' and 'distributor_status'."
                            )
                        )
                    }
                    is FetchResult.Failure -> {
                        if (cachedApplications.isEmpty()) {
                            emit(
                                DistributorApplicationsState.Error(
                                    result.message.ifBlank { "Unable to reach Firebase Realtime Database." }
                                )
                            )
                        } else {
                            Log.w(TAG, "Transient RTDB poll failure: ${result.message}")
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Unexpected error polling RTDB distributor_applications", e)
                if (cachedApplications.isEmpty()) {
                    emit(
                        DistributorApplicationsState.Error(
                            e.localizedMessage?.takeIf { it.isNotBlank() }
                                ?: "Failed to load distributor applications."
                        )
                    )
                }
            }
            delay(POLL_INTERVAL_MS)
        }
    }

    suspend fun findApplicationByReferenceOrPhone(query: String): Result<DistributorApplication?> {
        val clean = query.trim()
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your Reference Number or Mobile Number."))
        }
        val normalizedQuery = clean.uppercase(Locale.US)
        val digitsOnly = clean.filter { it.isDigit() }
        return try {
            when (val result = rtdbClient.fetchDistributorApplications()) {
                is FetchResult.Success -> {
                    cachedApplications = result.data.associateBy { it.id }
                    val matched = result.data.firstOrNull { app ->
                        app.referenceNumber.equals(clean, ignoreCase = true) ||
                            app.id.equals(clean, ignoreCase = true) ||
                            app.referenceNumber.uppercase(Locale.US) == normalizedQuery ||
                            (digitsOnly.length >= 10 && app.phone.filter { it.isDigit() }.endsWith(digitsOnly.takeLast(10)))
                    }
                    Result.success(matched)
                }
                is FetchResult.PermissionDenied -> Result.failure(
                    Exception("Firebase RTDB denied read access to distributor applications.")
                )
                is FetchResult.Failure -> Result.failure(
                    Exception(result.message.ifBlank { "Could not look up application status." })
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Failed to look up application."))
        }
    }

    suspend fun updateApplicationStatus(applicationId: String, newStatus: String): Result<Unit> {
        val cleanId = applicationId.trim()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid application ID."))
        }
        val normalizedStatus = DistributorApplication.normalizeStatus(newStatus)
        val target = cachedApplications[cleanId]
            ?: DistributorApplication(id = cleanId, referenceNumber = cleanId, existsInApplicationsNode = true)

        return try {
            when (val result = rtdbClient.patchDistributorApplicationStatus(target, normalizedStatus)) {
                is FetchResult.Success -> {
                    val isRejected = normalizedStatus.equals(DistributorApplication.STATUS_REJECTED, ignoreCase = true)
                    cachedApplications = cachedApplications + (cleanId to target.copy(
                        status = normalizedStatus,
                        distributorId = if (isRejected) "" else target.distributorId,
                        distributorPassword = if (isRejected) "" else target.distributorPassword,
                        updatedAtMillis = System.currentTimeMillis()
                    ))
                    Result.success(Unit)
                }
                is FetchResult.PermissionDenied -> Result.failure(
                    Exception("Firebase RTDB write denied. Check rules on 'distributor_applications' / 'distributor_status'.")
                )
                is FetchResult.Failure -> Result.failure(
                    Exception(result.message.ifBlank { "Could not update status in Firebase Realtime Database." })
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed updating RTDB status for $cleanId", e)
            Result.failure(
                Exception(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not update status in Firebase Realtime Database.",
                    e
                )
            )
        }
    }

    suspend fun rejectDocument(
        applicationId: String,
        docKey: String,
        reason: String
    ): Result<DistributorApplication> {
        val cleanId = applicationId.trim()
        val cleanKey = docKey.trim().lowercase(Locale.US)
        val cleanReason = reason.trim()
        if (cleanId.isBlank() || cleanKey.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid application or document."))
        }
        if (cleanReason.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter or select a rejection reason."))
        }
        val target = cachedApplications[cleanId]
            ?: return Result.failure(IllegalArgumentException("Application not found. Please refresh."))

        // Mark ONLY the targeted document rejected; preserve valid/other documents (defaulting non-rejected uploaded docs to Approved)
        val updatedStatuses = target.docStatuses.toMutableMap()
        target.documents.uploadedKeys().forEach { key ->
            if (key != cleanKey && updatedStatuses[key]?.isRejected != true) {
                updatedStatuses[key] = KycDocReview(status = KycDocReview.STATUS_APPROVED, reason = "")
            }
        }
        updatedStatuses[cleanKey] = KycDocReview(
            status = KycDocReview.STATUS_REJECTED,
            reason = cleanReason
        )

        return try {
            when (
                val result = rtdbClient.patchDistributorDocumentRejection(
                    application = target,
                    docKey = cleanKey,
                    reason = cleanReason,
                    mergedDocStatuses = updatedStatuses
                )
            ) {
                is FetchResult.Success -> {
                    val updated = target.copy(
                        status = DistributorApplication.STATUS_REJECTED,
                        kycStatus = DistributorApplication.KYC_REJECTED,
                        distributorId = "",
                        distributorPassword = "",
                        docStatuses = updatedStatuses,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    cachedApplications = cachedApplications + (cleanId to updated)
                    Result.success(updated)
                }
                is FetchResult.PermissionDenied -> Result.failure(
                    Exception("Firebase RTDB write denied. Check rules on 'distributor_applications' / 'distributor_status'.")
                )
                is FetchResult.Failure -> Result.failure(
                    Exception(result.message.ifBlank { "Could not reject document in Firebase RTDB." })
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Failed to reject document.", e))
        }
    }

    suspend fun approveDocument(
        applicationId: String,
        docKey: String
    ): Result<DistributorApplication> {
        val cleanId = applicationId.trim()
        val cleanKey = docKey.trim().lowercase(Locale.US)
        val target = cachedApplications[cleanId]
            ?: return Result.failure(IllegalArgumentException("Application not found. Please refresh."))

        val updatedStatuses = target.docStatuses.toMutableMap()
        updatedStatuses[cleanKey] = KycDocReview(status = KycDocReview.STATUS_APPROVED, reason = "")

        return try {
            when (val result = rtdbClient.patchDistributorDocumentApproval(target, cleanKey)) {
                is FetchResult.Success -> {
                    val updated = target.copy(
                        docStatuses = updatedStatuses,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    cachedApplications = cachedApplications + (cleanId to updated)
                    Result.success(updated)
                }
                is FetchResult.PermissionDenied -> Result.failure(
                    Exception("Firebase RTDB write denied.")
                )
                is FetchResult.Failure -> Result.failure(
                    Exception(result.message.ifBlank { "Could not approve document." })
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Failed to approve document.", e))
        }
    }

    suspend fun reuploadRejectedDocument(
        applicationId: String,
        docKey: String,
        newDataUrl: String
    ): Result<DistributorApplication> {
        val cleanId = applicationId.trim()
        val cleanKey = docKey.trim().lowercase(Locale.US)
        val target = cachedApplications[cleanId]
            ?: return Result.failure(IllegalArgumentException("Application not found. Please refresh."))

        val currentReview = target.docReviewFor(cleanKey)
        if (!currentReview.isRejected) {
            return Result.failure(IllegalStateException("Only rejected documents can be re-uploaded."))
        }

        val updatedDocs = target.documents.withReplacedUrl(cleanKey, newDataUrl)
        val updatedStatuses = target.docStatuses.toMutableMap()
        updatedStatuses[cleanKey] = KycDocReview(
            status = KycDocReview.STATUS_PENDING,
            reason = ""
        )
        val anyRemainingRejected = updatedStatuses.values.any { it.isRejected }
        val nextAppStatus = if (anyRemainingRejected) {
            DistributorApplication.STATUS_PENDING
        } else {
            DistributorApplication.STATUS_PENDING
        }

        return try {
            when (
                val result = rtdbClient.patchDistributorDocumentReupload(
                    application = target,
                    docKey = cleanKey,
                    newDataUrl = newDataUrl,
                    nextAppStatus = nextAppStatus
                )
            ) {
                is FetchResult.Success -> {
                    val updated = target.copy(
                        documents = updatedDocs,
                        docStatuses = updatedStatuses,
                        status = nextAppStatus,
                        kycStatus = DistributorApplication.KYC_SUBMITTED,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    cachedApplications = cachedApplications + (cleanId to updated)
                    Result.success(updated)
                }
                is FetchResult.PermissionDenied -> Result.failure(
                    Exception("Firebase RTDB write denied. Check rules on 'distributor_applications'.")
                )
                is FetchResult.Failure -> Result.failure(
                    Exception(result.message.ifBlank { "Could not upload document." })
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Failed to re-upload document.", e))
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
        val target = cachedApplications[cleanId]
            ?: DistributorApplication(id = cleanId, referenceNumber = cleanId, existsInApplicationsNode = true)

        val approvedStatuses = target.docStatuses.toMutableMap()
        target.documents.uploadedKeys().forEach { key ->
            approvedStatuses[key] = KycDocReview(status = KycDocReview.STATUS_APPROVED, reason = "")
        }

        return try {
            when (val result = rtdbClient.patchDistributorApplicationCredentials(target, cleanDistId, cleanPassword, approvedStatuses)) {
                is FetchResult.Success -> {
                    cachedApplications = cachedApplications + (cleanId to target.copy(
                        status = DistributorApplication.STATUS_APPROVED,
                        kycStatus = DistributorApplication.KYC_VERIFIED,
                        distributorId = cleanDistId,
                        distributorPassword = cleanPassword,
                        docStatuses = approvedStatuses,
                        updatedAtMillis = System.currentTimeMillis()
                    ))
                    Result.success(Unit)
                }
                is FetchResult.PermissionDenied -> Result.failure(
                    Exception("Firebase RTDB write denied. Check rules on 'distributor_applications' / 'distributor_status'.")
                )
                is FetchResult.Failure -> Result.failure(
                    Exception(result.message.ifBlank { "Could not activate account in Firebase Realtime Database." })
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed activating RTDB distributor $cleanId", e)
            Result.failure(
                Exception(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not activate account in Firebase Realtime Database.",
                    e
                )
            )
        }
    }

    companion object {
        const val COLLECTION_NAME = "distributor_applications"
        private const val POLL_INTERVAL_MS = 2500L
        private const val TAG = "DistributorAppsRepo"
    }
}
