package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        RideEntity::class,
        CaptainSessionEntity::class,
        FareRateEntity::class,
        CaptainKycEntity::class,
        PlatformSettingsEntity::class,
        WithdrawalEntity::class,
        DistributorEntity::class,
        DistributorEarningEntity::class,
        DistributorWithdrawalEntity::class,
        ReportEntity::class
    ],
    version = 12,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun hepiTerabelDao(): HepiTerabelDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hepi_terabel_db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
