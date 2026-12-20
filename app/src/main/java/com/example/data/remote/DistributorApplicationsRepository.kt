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
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val existsInApplicationsNode: Boolean = true,
    val existsInStatusNode: Boolean = false,
    val statusNodeKey: String = ""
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
 * Reads and updates Distributor Applications directly in Firebase Realtime Database
 * (`distributor_applications` and `distributor_status` nodes) so the Admin Panel
 * stays live-synced with the website's application and status tracking pages.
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
                    cachedApplications = cachedApplications + (cleanId to target.copy(
                        status = normalizedStatus,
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

        return try {
            when (val result = rtdbClient.patchDistributorApplicationCredentials(target, cleanDistId, cleanPassword)) {
                is FetchResult.Success -> {
                    cachedApplications = cachedApplications + (cleanId to target.copy(
                        kycStatus = DistributorApplication.KYC_VERIFIED,
                        distributorId = cleanDistId,
                        distributorPassword = cleanPassword,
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
