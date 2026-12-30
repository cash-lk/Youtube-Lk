package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)],
)
data class UserEntity(
    @PrimaryKey val id: String,
    val email: String,
    val displayName: String,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String = "USER", // USER | ADMIN
    val plan: String = "FREE", // FREE | PREMIUM
    val billingCycle: String = "NONE", // NONE | MONTHLY | YEARLY
    val subscriptionStatus: String = "ACTIVE", // ACTIVE | CANCEL_PENDING | EXPIRED
    val subscriptionExpiresAt: Long? = null,
    val bio: String = "",
    val niche: String = "",
    val avatarUri: String? = null,
    val preferredLanguage: String = "en",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "password_resets")
data class PasswordResetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val email: String,
    val codeHash: String,
    val codeSalt: String,
    val expiresAt: Long,
    val used: Boolean = false,
)

@Entity(
    tableName = "connected_channels",
    primaryKeys = ["userId", "channelId"],
    indices = [Index(value = ["userId"])],
)
data class ConnectedChannelEntity(
    val userId: String,
    val channelId: String,
    val title: String,
    val handle: String?,
    val description: String,
    val customUrl: String?,
    val thumbnailUrl: String?,
    val country: String?,
    val publishedAt: String?,
    val subscriberCount: Long?,
    val hiddenSubscriberCount: Boolean,
    val viewCount: Long,
    val videoCount: Long,
    val uploadsPlaylistId: String?,
    val connectionMethod: String, // OAUTH_BACKEND | BACKEND_API
    val oauthAccessToken: String? = null,
    val lastSyncedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "channel_snapshots",
    indices = [Index(value = ["userId", "channelId", "capturedAt"])],
)
data class ChannelSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val channelId: String,
    val subscriberCount: Long,
    val viewCount: Long,
    val videoCount: Long,
    val capturedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "youtube_videos",
    primaryKeys = ["userId", "videoId"],
    indices = [Index(value = ["userId", "channelId", "publishedAt"])],
)
data class YouTubeVideoEntity(
    val userId: String,
    val videoId: String,
    val channelId: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String?,
    val publishedAt: String,
    val durationIso: String?,
    val viewCount: Long,
    val likeCount: Long?,
    val commentCount: Long?,
    val syncedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "ai_generations",
    indices = [Index(value = ["userId", "createdAt"])],
)
data class AiGenerationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val toolId: String,
    val prompt: String,
    val language: String,
    val outputText: String,
    val imageFilePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "content_plans",
    indices = [Index(value = ["userId", "scheduledDateMillis"])],
)
data class ContentPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val title: String,
    val topic: String,
    val format: String = "LONG", // LONG | SHORT | LIVE
    val scheduledDateMillis: Long,
    val status: String = "IDEA", // IDEA | SCRIPTING | FILMING | READY | PUBLISHED
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "payment_records",
    indices = [Index(value = ["userId", "createdAt"])],
)
data class PaymentRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val userEmail: String,
    val plan: String,
    val billingCycle: String,
    val amountLkr: Long,
    val amountUsd: Double,
    val currency: String = "LKR",
    val gateway: String,
    val status: String, // PENDING_VERIFICATION | VERIFIED | FAILED | CANCELLED
    val referenceId: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "activity_logs",
    indices = [Index(value = ["timestamp"]), Index(value = ["userId"])],
)
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String?,
    val actorEmail: String,
    val category: String, // AUTH | CHANNEL | AI | PLAN | BILLING | ADMIN
    val action: String,
    val details: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val freeDailyAiQuota: Int = 5,
    val premiumMonthlyLkr: Long = 2900,
    val premiumYearlyLkr: Long = 29000,
    val premiumMonthlyUsd: Double = 9.99,
    val premiumYearlyUsd: Double = 99.00,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Scheduled maintenance in progress.",
    val supportEmail: String = "support@youtubelk.app",
    val defaultRegion: String = "LK",
    val updatedAt: Long = System.currentTimeMillis(),
)
