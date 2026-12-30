package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        PasswordResetEntity::class,
        ConnectedChannelEntity::class,
        ChannelSnapshotEntity::class,
        YouTubeVideoEntity::class,
        AiGenerationEntity::class,
        ContentPlanEntity::class,
        PaymentRecordEntity::class,
        ActivityLogEntity::class,
        AppSettingsEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun passwordResetDao(): PasswordResetDao
    abstract fun channelDao(): ChannelDao
    abstract fun aiDao(): AiDao
    abstract fun contentPlanDao(): ContentPlanDao
    abstract fun paymentDao(): PaymentDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "youtube_lk.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
