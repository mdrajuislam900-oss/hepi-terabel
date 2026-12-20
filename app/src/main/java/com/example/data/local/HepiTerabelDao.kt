package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HepiTerabelDao {
    // Users
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Query("SELECT * FROM users WHERE phone = :phone LIMIT 1")
    fun observeUser(phone: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE phone = :phone LIMIT 1")
    suspend fun getUser(phone: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY updatedAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users ORDER BY updatedAt DESC")
    suspend fun getAllUsersList(): List<UserEntity>

    @Query("UPDATE users SET isBlocked = :isBlocked, updatedAt = :updatedAt WHERE phone = :phone")
    suspend fun setUserBlocked(
        phone: String,
        isBlocked: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE users SET earnings = earnings + :amount, updatedAt = :updatedAt WHERE phone = :phone")
    suspend fun addCaptainEarnings(
        phone: String,
        amount: Int,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE users
        SET liveLat = :lat,
            liveLng = :lng,
            locationUpdatedAt = :locationUpdatedAt,
            isOnline = :isOnline,
            updatedAt = :locationUpdatedAt
        WHERE phone = :phone
        """
    )
    suspend fun updateUserLiveLocation(
        phone: String,
        lat: Double,
        lng: Double,
        isOnline: Boolean,
        locationUpdatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE users SET isOnline = :isOnline, updatedAt = :updatedAt WHERE phone = :phone")
    suspend fun setUserOnline(
        phone: String,
        isOnline: Boolean,
        updatedAt: Long = System.currentTimeMillis()
    )

    // Rides (newest first)
    @Query("SELECT * FROM rides ORDER BY createdAt DESC")
    fun observeAllRides(): Flow<List<RideEntity>>

    @Query("SELECT * FROM rides ORDER BY createdAt DESC")
    suspend fun getAllRidesList(): List<RideEntity>

    @Query("SELECT * FROM rides WHERE status IN ('SEARCHING', 'ACCEPTED', 'IN_PROGRESS') ORDER BY createdAt DESC LIMIT 1")
    fun observeActiveRide(): Flow<RideEntity?>

    @Query("SELECT * FROM rides WHERE status = 'SEARCHING' ORDER BY createdAt DESC")
    fun observeSearchingRides(): Flow<List<RideEntity>>

    @Query("SELECT * FROM rides WHERE id = :rideId LIMIT 1")
    suspend fun getRideById(rideId: String): RideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRide(ride: RideEntity)

    @Query(
        """
        UPDATE rides 
        SET status = :status, 
            captainName = :captainName, 
            captainPhone = :captainPhone, 
            captainRating = :captainRating,
            vehicleNumber = :vehicleNumber,
            updatedAt = :updatedAt
        WHERE id = :rideId
        """
    )
    suspend fun assignCaptain(
        rideId: String,
        status: String,
        captainName: String,
        captainPhone: String,
        captainRating: Double,
        vehicleNumber: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE rides 
        SET status = :status, 
            updatedAt = :updatedAt, 
            completedAt = CASE WHEN :status = 'COMPLETED' THEN :updatedAt ELSE completedAt END
        WHERE id = :rideId
        """
    )
    suspend fun updateRideStatus(
        rideId: String,
        status: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM rides WHERE id = :rideId")
    suspend fun deleteRide(rideId: String)

    // Captain Session
    @Query("SELECT * FROM captain_session WHERE id = 1 LIMIT 1")
    fun observeCaptainSession(): Flow<CaptainSessionEntity?>

    @Query("SELECT * FROM captain_session WHERE id = 1 LIMIT 1")
    suspend fun getCaptainSession(): CaptainSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCaptainSession(session: CaptainSessionEntity)

    // Fare Rates
    @Query("SELECT * FROM fare_rates")
    fun observeFareRates(): Flow<List<FareRateEntity>>

    @Query("SELECT * FROM fare_rates")
    suspend fun getAllFareRatesList(): List<FareRateEntity>

    @Query("SELECT * FROM fare_rates WHERE vehicleType = :vehicleType LIMIT 1")
    suspend fun getFareRate(vehicleType: String): FareRateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFareRate(rate: FareRateEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFareRatesIfAbsent(rates: List<FareRateEntity>)

    // Captain KYC
    @Query("SELECT * FROM captain_kyc ORDER BY updatedAt DESC")
    fun observeAllKycs(): Flow<List<CaptainKycEntity>>

    @Query("SELECT * FROM captain_kyc ORDER BY updatedAt DESC")
    suspend fun getAllKycsList(): List<CaptainKycEntity>

    @Query("SELECT * FROM captain_kyc WHERE phone = :phone LIMIT 1")
    fun observeKyc(phone: String): Flow<CaptainKycEntity?>

    @Query("SELECT * FROM captain_kyc WHERE phone = :phone LIMIT 1")
    suspend fun getKyc(phone: String): CaptainKycEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKyc(kyc: CaptainKycEntity)

    // Complete Ride with Commission Calculation
    @Query(
        """
        UPDATE rides
        SET status = 'COMPLETED',
            commissionPercentApplied = :commissionPercent,
            commissionAmount = :commissionAmount,
            netEarning = :netEarning,
            updatedAt = :updatedAt,
            completedAt = :updatedAt
        WHERE id = :rideId
        """
    )
    suspend fun completeRideWithCommission(
        rideId: String,
        commissionPercent: Double,
        commissionAmount: Double,
        netEarning: Double,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE rides
        SET upiUtrNumber = :utrNumber,
            paymentStatus = :paymentStatus,
            updatedAt = :updatedAt
        WHERE id = :rideId
        """
    )
    suspend fun updateRideUpiUtr(
        rideId: String,
        utrNumber: String,
        paymentStatus: String = RideEntity.PAYMENT_STATUS_PENDING,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE rides
        SET paymentStatus = :paymentStatus,
            updatedAt = :updatedAt
        WHERE id = :rideId
        """
    )
    suspend fun updateRidePaymentStatus(
        rideId: String,
        paymentStatus: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE rides
        SET paymentMethod = :paymentMethod,
            updatedAt = :updatedAt
        WHERE id = :rideId
        """
    )
    suspend fun updateRidePaymentMethod(
        rideId: String,
        paymentMethod: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE rides
        SET captainLiveLat = :lat,
            captainLiveLng = :lng,
            captainLocUpdatedAt = :locUpdatedAt,
            updatedAt = :locUpdatedAt
        WHERE id = :rideId
        """
    )
    suspend fun updateRideCaptainLocation(
        rideId: String,
        lat: Double,
        lng: Double,
        locUpdatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE rides
        SET riderLiveLat = :lat,
            riderLiveLng = :lng,
            riderLocUpdatedAt = :locUpdatedAt,
            updatedAt = :locUpdatedAt
        WHERE id = :rideId
        """
    )
    suspend fun updateRideRiderLocation(
        rideId: String,
        lat: Double,
        lng: Double,
        locUpdatedAt: Long = System.currentTimeMillis()
    )

    // Platform Settings (/settings/commissionPercent)
    @Query("SELECT * FROM platform_settings WHERE id = 1 LIMIT 1")
    fun observePlatformSettings(): Flow<PlatformSettingsEntity?>

    @Query("SELECT * FROM platform_settings WHERE id = 1 LIMIT 1")
    suspend fun getPlatformSettings(): PlatformSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlatformSettings(settings: PlatformSettingsEntity)

    // Withdrawals (/withdrawals/{withdrawalId})
    @Query("SELECT * FROM withdrawals ORDER BY requestedAt DESC")
    fun observeAllWithdrawals(): Flow<List<WithdrawalEntity>>

    @Query("SELECT * FROM withdrawals ORDER BY requestedAt DESC")
    suspend fun getAllWithdrawalsList(): List<WithdrawalEntity>

    @Query("SELECT * FROM withdrawals WHERE id = :id LIMIT 1")
    suspend fun getWithdrawalById(id: String): WithdrawalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWithdrawal(withdrawal: WithdrawalEntity)

    // Distributors (/distributors/{distributorId})
    @Query("SELECT * FROM distributors ORDER BY createdAt DESC")
    fun observeAllDistributors(): Flow<List<DistributorEntity>>

    @Query("SELECT * FROM distributors ORDER BY createdAt DESC")
    suspend fun getAllDistributorsList(): List<DistributorEntity>

    @Query("SELECT * FROM distributors WHERE id = :id LIMIT 1")
    suspend fun getDistributorById(id: String): DistributorEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDistributor(distributor: DistributorEntity)

    @Query("UPDATE distributors SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateDistributorStatus(
        id: String,
        status: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM distributors WHERE id = :id")
    suspend fun deleteDistributorById(id: String)

    @Query("UPDATE distributors SET commissionRate = :rate, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateDistributorCommissionRate(
        id: String,
        rate: Double?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE distributors
        SET walletBalance = :walletBalance,
            totalEarned = :totalEarned,
            updatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateDistributorWallet(
        id: String,
        walletBalance: Double,
        totalEarned: Double,
        updatedAt: Long = System.currentTimeMillis()
    )

    // Distributor Earnings (/distributors/{distributorId}/earnings/{rideId})
    @Query("SELECT * FROM distributor_earnings ORDER BY timestamp DESC")
    fun observeAllDistributorEarnings(): Flow<List<DistributorEarningEntity>>

    @Query("SELECT * FROM distributor_earnings WHERE distributorId = :distributorId ORDER BY timestamp DESC")
    fun observeDistributorEarnings(distributorId: String): Flow<List<DistributorEarningEntity>>

    @Query("SELECT * FROM distributor_earnings ORDER BY timestamp DESC")
    suspend fun getAllDistributorEarningsList(): List<DistributorEarningEntity>

    @Query("SELECT * FROM distributor_earnings WHERE distributorId = :distributorId AND rideId = :rideId LIMIT 1")
    suspend fun getDistributorEarningByRide(distributorId: String, rideId: String): DistributorEarningEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDistributorEarning(earning: DistributorEarningEntity)

    // Distributor Withdrawals (/distributorWithdrawals/{withdrawalId})
    @Query("SELECT * FROM distributor_withdrawals ORDER BY requestedAt DESC")
    fun observeAllDistributorWithdrawals(): Flow<List<DistributorWithdrawalEntity>>

    @Query("SELECT * FROM distributor_withdrawals ORDER BY requestedAt DESC")
    suspend fun getAllDistributorWithdrawalsList(): List<DistributorWithdrawalEntity>

    @Query("SELECT * FROM distributor_withdrawals WHERE id = :id LIMIT 1")
    suspend fun getDistributorWithdrawalById(id: String): DistributorWithdrawalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDistributorWithdrawal(withdrawal: DistributorWithdrawalEntity)

    // Reports / Help Support Tickets (/reports/{reportId})
    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeAllReports(): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    suspend fun getAllReportsList(): List<ReportEntity>

    @Query("SELECT * FROM reports WHERE id = :id LIMIT 1")
    suspend fun getReportById(id: String): ReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(report: ReportEntity)
}
