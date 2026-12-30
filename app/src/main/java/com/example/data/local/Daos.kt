package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'")
    suspend fun countAdmins(): Int

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countTotalUsers(): Int

    @Query("SELECT COUNT(*) FROM users")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM users WHERE plan = 'PREMIUM' AND subscriptionStatus = 'ACTIVE'")
    fun observePremiumCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity)

    @Update
    suspend fun update(user: UserEntity)

    @Query("UPDATE users SET isActive = :active WHERE id = :userId")
    suspend fun setActive(userId: String, active: Boolean)

    @Query("UPDATE users SET role = :role WHERE id = :userId")
    suspend fun setRole(userId: String, role: String)

    @Query("UPDATE users SET plan = :plan, billingCycle = :cycle, subscriptionStatus = :status, subscriptionExpiresAt = :expiresAt WHERE id = :userId")
    suspend fun updateSubscription(
        userId: String,
        plan: String,
        cycle: String,
        status: String,
        expiresAt: Long?,
    )

    @Query("UPDATE users SET passwordHash = :hash, passwordSalt = :salt WHERE id = :userId")
    suspend fun updatePassword(userId: String, hash: String, salt: String)
}

@Dao
interface PasswordResetDao {
    @Insert
    suspend fun insert(reset: PasswordResetEntity)

    @Query("SELECT * FROM password_resets WHERE LOWER(email) = LOWER(:email) AND used = 0 ORDER BY id DESC LIMIT 1")
    suspend fun getLatestActive(email: String): PasswordResetEntity?

    @Query("UPDATE password_resets SET used = 1 WHERE id = :id")
    suspend fun markUsed(id: Long)
}

@Dao
interface ChannelDao {
    @Query("SELECT * FROM connected_channels WHERE userId = :userId ORDER BY lastSyncedAt DESC")
    fun observeChannels(userId: String): Flow<List<ConnectedChannelEntity>>

    @Query("SELECT * FROM connected_channels WHERE userId = :userId ORDER BY lastSyncedAt DESC")
    suspend fun getChannels(userId: String): List<ConnectedChannelEntity>

    @Query("SELECT * FROM connected_channels WHERE userId = :userId AND channelId = :channelId LIMIT 1")
    suspend fun getChannelById(userId: String, channelId: String): ConnectedChannelEntity?

    @Query("SELECT COUNT(*) FROM connected_channels")
    fun observeConnectedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannel(channel: ConnectedChannelEntity)

    @Query("DELETE FROM connected_channels WHERE userId = :userId AND channelId = :channelId")
    suspend fun deleteChannelById(userId: String, channelId: String)

    @Insert
    suspend fun insertSnapshot(snapshot: ChannelSnapshotEntity)

    @Query("SELECT * FROM channel_snapshots WHERE userId = :userId AND channelId = :channelId ORDER BY capturedAt ASC")
    fun observeSnapshots(userId: String, channelId: String): Flow<List<ChannelSnapshotEntity>>

    @Query("DELETE FROM channel_snapshots WHERE userId = :userId AND channelId = :channelId")
    suspend fun deleteSnapshotsByChannel(userId: String, channelId: String)

    @Query("SELECT * FROM youtube_videos WHERE userId = :userId ORDER BY publishedAt DESC")
    fun observeVideos(userId: String): Flow<List<YouTubeVideoEntity>>

    @Query("SELECT * FROM youtube_videos WHERE userId = :userId AND channelId = :channelId ORDER BY publishedAt DESC")
    fun observeVideosByChannel(userId: String, channelId: String): Flow<List<YouTubeVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideos(videos: List<YouTubeVideoEntity>)

    @Query("DELETE FROM youtube_videos WHERE userId = :userId AND channelId = :channelId")
    suspend fun deleteVideosByChannel(userId: String, channelId: String)
}

@Dao
interface AiDao {
    @Query("SELECT * FROM ai_generations WHERE userId = :userId ORDER BY createdAt DESC LIMIT 100")
    fun observeHistory(userId: String): Flow<List<AiGenerationEntity>>

    @Query("SELECT * FROM ai_generations WHERE userId = :userId AND toolId = :toolId ORDER BY createdAt DESC LIMIT 30")
    fun observeHistoryByTool(userId: String, toolId: String): Flow<List<AiGenerationEntity>>

    @Query("SELECT COUNT(*) FROM ai_generations WHERE userId = :userId AND createdAt >= :dayStartMillis")
    fun observeRunsSince(userId: String, dayStartMillis: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM ai_generations WHERE userId = :userId AND createdAt >= :dayStartMillis")
    suspend fun countRunsSince(userId: String, dayStartMillis: Long): Int

    @Query("SELECT COUNT(*) FROM ai_generations WHERE createdAt >= :dayStartMillis")
    fun observeGlobalRunsSince(dayStartMillis: Long): Flow<Int>

    @Insert
    suspend fun insert(generation: AiGenerationEntity): Long

    @Query("DELETE FROM ai_generations WHERE id = :id AND userId = :userId")
    suspend fun delete(id: Long, userId: String)
}

@Dao
interface ContentPlanDao {
    @Query("SELECT * FROM content_plans WHERE userId = :userId ORDER BY scheduledDateMillis ASC")
    fun observePlans(userId: String): Flow<List<ContentPlanEntity>>

    @Insert
    suspend fun insert(plan: ContentPlanEntity): Long

    @Update
    suspend fun update(plan: ContentPlanEntity)

    @Query("DELETE FROM content_plans WHERE id = :id AND userId = :userId")
    suspend fun delete(id: Long, userId: String)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payment_records WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserPayments(userId: String): Flow<List<PaymentRecordEntity>>

    @Query("SELECT * FROM payment_records ORDER BY createdAt DESC")
    fun observeAllPayments(): Flow<List<PaymentRecordEntity>>

    @Insert
    suspend fun insert(payment: PaymentRecordEntity): Long

    @Query("UPDATE payment_records SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)
}

@Dao
interface ActivityLogDao {
    @Query("SELECT * FROM activity_logs WHERE userId = :userId ORDER BY timestamp DESC LIMIT 50")
    fun observeUserActivity(userId: String): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT 150")
    fun observeAllActivity(): Flow<List<ActivityLogEntity>>

    @Insert
    suspend fun insert(log: ActivityLogEntity)
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)
}
