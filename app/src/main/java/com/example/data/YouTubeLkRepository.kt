package com.example.data

import android.net.Uri
import com.example.core.Formatters
import com.example.core.SecretConfig
import com.example.core.SecurityUtils
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AiGenerationEntity
import com.example.data.local.AppDatabase
import com.example.data.local.AppSettingsEntity
import com.example.data.local.ChannelSnapshotEntity
import com.example.data.local.ConnectedChannelEntity
import com.example.data.local.ContentPlanEntity
import com.example.data.local.PasswordResetEntity
import com.example.data.local.PaymentRecordEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.UserEntity
import com.example.data.local.YouTubeVideoEntity
import com.example.data.remote.AiVideoDeepReport
import com.example.data.remote.ApiResult
import com.example.data.remote.BackendHealthStatus
import com.example.data.remote.BackendProxyClient
import com.example.data.remote.PrivateAnalyticsReport
import com.example.data.remote.ProxyChannelPayload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

sealed interface AuthResult {
    data class Success(val user: UserEntity) : AuthResult
    data class Failure(val message: String) : AuthResult
}

sealed interface ResetRequestResult {
    data class Created(val recoveryCode: String, val notice: String) : ResetRequestResult
    data class Failure(val message: String) : ResetRequestResult
}

/**
 * Unified repository enforcing zero embedded API keys in the Android APK.
 * All external YouTube Data API v3, Google OAuth, payment checkout, and server-side AI
 * requests route strictly through BackendProxyClient (HTTPS) or AiRepository (Firebase AI Logic).
 */
class YouTubeLkRepository(
    private val db: AppDatabase,
    private val prefs: PreferencesStore,
    private val backendProxy: BackendProxyClient,
    private val aiRepository: AiRepository,
) {
    private val userDao = db.userDao()
    private val resetDao = db.passwordResetDao()
    private val channelDao = db.channelDao()
    private val aiDao = db.aiDao()
    private val planDao = db.contentPlanDao()
    private val paymentDao = db.paymentDao()
    private val activityDao = db.activityLogDao()
    private val settingsDao = db.appSettingsDao()

    val appPrefs = prefs.prefsFlow

    fun observeUser(userId: String): Flow<UserEntity?> = userDao.observeById(userId)
    fun observeAllUsers(): Flow<List<UserEntity>> = userDao.observeAllUsers()
    fun observeTotalUsers(): Flow<Int> = userDao.observeTotalCount()
    fun observePremiumUsers(): Flow<Int> = userDao.observePremiumCount()
    fun observeConnectedChannelsCount(): Flow<Int> = channelDao.observeConnectedCount()
    fun observeGlobalAiRunsToday(): Flow<Int> = aiDao.observeGlobalRunsSince(Formatters.dayBucketStart())

    fun observeSettings(): Flow<AppSettingsEntity> =
        settingsDao.observeSettings().map { it ?: AppSettingsEntity() }

    fun observeChannels(userId: String): Flow<List<ConnectedChannelEntity>> = channelDao.observeChannels(userId)
    fun observeSnapshots(userId: String, channelId: String): Flow<List<ChannelSnapshotEntity>> =
        channelDao.observeSnapshots(userId, channelId)
    fun observeVideos(userId: String): Flow<List<YouTubeVideoEntity>> = channelDao.observeVideos(userId)
    fun observeVideosByChannel(userId: String, channelId: String): Flow<List<YouTubeVideoEntity>> =
        channelDao.observeVideosByChannel(userId, channelId)
    fun observeAiHistory(userId: String): Flow<List<AiGenerationEntity>> = aiDao.observeHistory(userId)
    fun observeAiRunsToday(userId: String): Flow<Int> = aiDao.observeRunsSince(userId, Formatters.dayBucketStart())
    fun observeContentPlans(userId: String): Flow<List<ContentPlanEntity>> = planDao.observePlans(userId)
    fun observeUserPayments(userId: String): Flow<List<PaymentRecordEntity>> = paymentDao.observeUserPayments(userId)
    fun observeAllPayments(): Flow<List<PaymentRecordEntity>> = paymentDao.observeAllPayments()
    fun observeUserActivity(userId: String): Flow<List<ActivityLogEntity>> = activityDao.observeUserActivity(userId)
    fun observeAllActivity(): Flow<List<ActivityLogEntity>> = activityDao.observeAllActivity()

    suspend fun ensureDefaults() {
        if (settingsDao.getSettings() == null) {
            settingsDao.upsert(AppSettingsEntity())
        }
        val savedPrefs = prefs.prefsFlow.first()
        SecretConfig.setRuntimeBackendUrl(savedPrefs.customBackendUrl)
        SecretConfig.setRuntimeOwnerToken(savedPrefs.ownerAccessToken)
    }

    suspend fun hasOwnerAccount(): Boolean = userDao.countTotalUsers() > 0

    suspend fun hasAdminAccount(): Boolean = userDao.countAdmins() > 0

    suspend fun setLanguage(code: String) = prefs.setLanguageCode(code)
    suspend fun setDarkTheme(enabled: Boolean) = prefs.setDarkTheme(enabled)
    suspend fun setActiveChannelId(channelId: String?) = prefs.setActiveChannelId(channelId)

    suspend fun checkBackendHealth(overrideUrl: String? = null): ApiResult<BackendHealthStatus> =
        backendProxy.checkHealth(overrideUrl)

    suspend fun saveCustomBackendUrl(rawUrl: String, ownerToken: String? = null): ApiResult<String> {
        val cleaned = SecretConfig.cleanHttpsUrl(rawUrl)
        if (cleaned.isEmpty()) {
            return ApiResult.Error("Enter a valid public HTTPS URL (example: https://youtubelk-backend.onrender.com).")
        }
        prefs.setCustomBackendUrl(cleaned)
        SecretConfig.setRuntimeBackendUrl(cleaned)
        if (ownerToken != null) {
            val cleanToken = ownerToken.trim()
            prefs.setOwnerAccessToken(cleanToken.ifEmpty { null })
            SecretConfig.setRuntimeOwnerToken(cleanToken)
        }
        return ApiResult.Success(cleaned)
    }

    suspend fun clearCustomBackendUrl() {
        prefs.setCustomBackendUrl(null)
        prefs.setOwnerAccessToken(null)
        SecretConfig.setRuntimeBackendUrl(null)
        SecretConfig.setRuntimeOwnerToken(null)
        backendProxy.clearAnalyticsSession()
    }

    /**
     * Private single-owner setup: allows creating the sole owner account only once
     * when the vault is empty. Every subsequent call is permanently rejected so
     * public registration is disabled at both the UI and repository layers.
     */
    suspend fun registerUser(
        fullName: String,
        email: String,
        password: String,
        languageCode: String,
        createAsFirstAdmin: Boolean = true,
    ): AuthResult {
        if (userDao.countTotalUsers() > 0) {
            return AuthResult.Failure("Public registration is disabled. This YouTube LK app is locked to its single owner.")
        }
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return AuthResult.Failure("Please enter the owner's full name.")
        if (!SecurityUtils.isValidEmail(cleanEmail)) return AuthResult.Failure("Please enter a valid email address.")
        if (!SecurityUtils.isStrongPassword(password)) {
            return AuthResult.Failure("Password must be at least 8 characters and include letters and numbers.")
        }
        val salt = SecurityUtils.generateSaltBase64()
        val hash = SecurityUtils.hashSecret(password, salt)
        val owner = UserEntity(
            id = UUID.randomUUID().toString(),
            email = cleanEmail,
            displayName = cleanName,
            passwordHash = hash,
            passwordSalt = salt,
            role = "ADMIN",
            plan = "PREMIUM",
            billingCycle = "OWNER",
            subscriptionStatus = "ACTIVE",
            subscriptionExpiresAt = null,
            preferredLanguage = languageCode,
            isActive = true,
            createdAt = System.currentTimeMillis(),
            lastLoginAt = System.currentTimeMillis(),
        )
        userDao.insert(owner)
        prefs.resetLoginLockout()
        prefs.setActiveUserId(owner.id)
        logActivity(
            userId = owner.id,
            actorEmail = owner.email,
            category = "OWNER",
            action = "OWNER_VAULT_INITIALIZED",
            details = "Private owner account created and public registration permanently locked.",
        )
        return AuthResult.Success(owner)
    }

    suspend fun login(email: String, password: String): AuthResult {
        val now = System.currentTimeMillis()
        val (failedCount, lockoutUntil) = prefs.getLockoutState()
        if (lockoutUntil > now) {
            val remainingSec = ((lockoutUntil - now) / 1000L).coerceAtLeast(1L)
            return AuthResult.Failure("Vault temporarily locked after repeated failed attempts. Try again in ${remainingSec}s.")
        }
        val cleanEmail = email.trim().lowercase()
        if (!SecurityUtils.isValidEmail(cleanEmail)) return AuthResult.Failure("Enter a valid email address.")
        val user = userDao.getByEmail(cleanEmail)
        if (user == null) {
            val (nextCount, nextLockUntil) = prefs.recordFailedLogin(MAX_FAILED_LOGIN_ATTEMPTS, LOGIN_LOCKOUT_MS)
            return if (nextLockUntil > now) {
                AuthResult.Failure("Too many failed attempts ($nextCount). Vault locked for ${LOGIN_LOCKOUT_MS / 1000L} seconds.")
            } else {
                AuthResult.Failure("Unauthorized owner credentials. (${MAX_FAILED_LOGIN_ATTEMPTS - nextCount} attempts remaining)")
            }
        }
        if (!user.isActive) {
            return AuthResult.Failure("Owner account is locked.")
        }
        val valid = SecurityUtils.verifySecret(password, user.passwordSalt, user.passwordHash)
        if (!valid) {
            val (nextCount, nextLockUntil) = prefs.recordFailedLogin(MAX_FAILED_LOGIN_ATTEMPTS, LOGIN_LOCKOUT_MS)
            logActivity(user.id, user.email, "SECURITY", "FAILED_OWNER_LOGIN", "Attempt $nextCount failed.")
            return if (nextLockUntil > now) {
                AuthResult.Failure("Too many failed attempts ($nextCount). Vault locked for ${LOGIN_LOCKOUT_MS / 1000L} seconds.")
            } else {
                AuthResult.Failure("Incorrect password. (${MAX_FAILED_LOGIN_ATTEMPTS - nextCount} attempts remaining)")
            }
        }
        prefs.resetLoginLockout()
        // Ensure owner always keeps full personal access (ADMIN + PREMIUM OWNER).
        val updated = user.copy(
            role = "ADMIN",
            plan = "PREMIUM",
            billingCycle = "OWNER",
            subscriptionStatus = "ACTIVE",
            lastLoginAt = now,
        )
        userDao.update(updated)
        prefs.setActiveUserId(updated.id)
        logActivity(updated.id, updated.email, "AUTH", "OWNER_LOGIN", "Private owner signed in ($failedCount prior fails cleared).")
        return AuthResult.Success(updated)
    }

    suspend fun logout(user: UserEntity?) {
        if (user != null) {
            logActivity(user.id, user.email, "AUTH", "OWNER_LOGOUT", "Private owner vault locked.")
        }
        prefs.setActiveUserId(null)
    }

    suspend fun requestPasswordReset(email: String): ResetRequestResult {
        val cleanEmail = email.trim().lowercase()
        if (!SecurityUtils.isValidEmail(cleanEmail)) {
            return ResetRequestResult.Failure("Please enter a valid email address.")
        }
        val user = userDao.getByEmail(cleanEmail)
            ?: return ResetRequestResult.Failure("No registered account matches this email.")
        val code = SecurityUtils.generateResetCode()
        val salt = SecurityUtils.generateSaltBase64()
        val hash = SecurityUtils.hashSecret(code, salt)
        resetDao.insert(
            PasswordResetEntity(
                userId = user.id,
                email = cleanEmail,
                codeHash = hash,
                codeSalt = salt,
                expiresAt = System.currentTimeMillis() + 15 * 60 * 1000L,
            ),
        )
        logActivity(user.id, user.email, "AUTH", "PASSWORD_RESET_REQUESTED", "Generated local recovery code.")
        return ResetRequestResult.Created(
            recoveryCode = code,
            notice = "Email delivery requires Firebase Auth / SMTP backend. Local recovery code shown here (valid 15 min) for on-device reset.",
        )
    }

    suspend fun applyPasswordReset(
        email: String,
        code: String,
        newPassword: String,
    ): AuthResult {
        val cleanEmail = email.trim().lowercase()
        if (!SecurityUtils.isStrongPassword(newPassword)) {
            return AuthResult.Failure("New password must be 8+ characters with letters and numbers.")
        }
        val reset = resetDao.getLatestActive(cleanEmail)
            ?: return AuthResult.Failure("No active reset code found for this email.")
        if (System.currentTimeMillis() > reset.expiresAt) {
            return AuthResult.Failure("Recovery code expired. Please generate a new one.")
        }
        if (!SecurityUtils.verifySecret(code.trim(), reset.codeSalt, reset.codeHash)) {
            return AuthResult.Failure("Invalid recovery code.")
        }
        val user = userDao.getById(reset.userId)
            ?: return AuthResult.Failure("Account no longer exists.")
        val salt = SecurityUtils.generateSaltBase64()
        val hash = SecurityUtils.hashSecret(newPassword, salt)
        userDao.updatePassword(user.id, hash, salt)
        resetDao.markUsed(reset.id)
        prefs.resetLoginLockout()
        logActivity(user.id, user.email, "AUTH", "PASSWORD_RESET_DONE", "Owner password updated and lockout cleared.")
        return AuthResult.Success(user)
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        bio: String,
        niche: String,
        avatarUri: String?,
        languageCode: String,
    ): AuthResult {
        val existing = userDao.getById(userId) ?: return AuthResult.Failure("User not found.")
        val cleanName = displayName.trim()
        if (cleanName.length < 2) return AuthResult.Failure("Display name must be at least 2 characters.")
        val updated = existing.copy(
            displayName = cleanName,
            bio = bio.trim().take(240),
            niche = niche.trim().take(80),
            avatarUri = avatarUri,
            preferredLanguage = languageCode,
        )
        userDao.update(updated)
        prefs.setLanguageCode(languageCode)
        logActivity(userId, existing.email, "AUTH", "PROFILE_UPDATED", "Updated creator profile details.")
        return AuthResult.Success(updated)
    }

    suspend fun promoteCurrentUserToFirstAdmin(userId: String): AuthResult {
        if (userDao.countAdmins() > 0) {
            return AuthResult.Failure("An administrator account already exists.")
        }
        val user = userDao.getById(userId) ?: return AuthResult.Failure("User not found.")
        userDao.setRole(user.id, "ADMIN")
        logActivity(user.id, user.email, "ADMIN", "ADMIN_CLAIMED", "Claimed initial device administrator role.")
        return AuthResult.Success(user.copy(role = "ADMIN"))
    }

    // ---------------- YOUTUBE & GOOGLE OAUTH (VIA SECURE BACKEND PROXY) ----------------

    suspend fun prepareOAuthLaunch(): ApiResult<Uri> {
        val verifier = SecurityUtils.generatePkceVerifier()
        val challenge = SecurityUtils.generatePkceChallenge(verifier)
        val state = SecurityUtils.generateOAuthState()
        val result = backendProxy.buildOAuthStartUrl(state, challenge)
        if (result is ApiResult.Success) {
            prefs.savePendingOAuth(state, verifier)
        }
        return result
    }

    suspend fun completeOAuthCallback(
        user: UserEntity,
        code: String,
        returnedState: String?,
    ): ApiResult<ConnectedChannelEntity> {
        val pending = prefs.consumePendingOAuth()
            ?: return ApiResult.Error("OAuth session expired. Please tap Connect with Google OAuth again.")
        if (returnedState != pending.first) {
            return ApiResult.Error("OAuth state mismatch rejected for security.")
        }
        return when (val res = backendProxy.exchangeOAuthCode(code, pending.second)) {
            is ApiResult.Success -> {
                val saved = persistChannelPayload(user, res.data, "OAUTH_BACKEND")
                ApiResult.Success(saved)
            }
            is ApiResult.NotConfigured -> res
            is ApiResult.Error -> res
        }
    }

    suspend fun connectChannelByHandleOrId(
        user: UserEntity,
        rawInput: String,
    ): ApiResult<ConnectedChannelEntity> {
        val query = rawInput.trim()
        if (query.isEmpty()) return ApiResult.Error("Enter a YouTube @handle or channel ID (UC...).")
        return when (val res = backendProxy.fetchChannelByQuery(query)) {
            is ApiResult.Success -> {
                val saved = persistChannelPayload(user, res.data, "BACKEND_API")
                ApiResult.Success(saved)
            }
            is ApiResult.NotConfigured -> res
            is ApiResult.Error -> res
        }
    }

    suspend fun refreshChannelById(user: UserEntity, channelId: String): ApiResult<ConnectedChannelEntity> {
        val current = channelDao.getChannelById(user.id, channelId)
            ?: return ApiResult.Error("Channel is not connected.")
        return connectChannelByHandleOrId(user, current.channelId)
    }

    suspend fun syncAllChannels(user: UserEntity): Pair<Int, ApiResult<Unit>> {
        val channels = channelDao.getChannels(user.id)
        if (channels.isEmpty()) return 0 to ApiResult.Error("No YouTube channels are connected yet.")
        var synced = 0
        var lastError: ApiResult<Unit>? = null
        for (ch in channels) {
            when (val res = connectChannelByHandleOrId(user, ch.channelId)) {
                is ApiResult.Success -> synced++
                is ApiResult.NotConfigured -> return synced to res
                is ApiResult.Error -> lastError = res
            }
        }
        return if (synced > 0) synced to ApiResult.Success(Unit) else 0 to (lastError ?: ApiResult.Error("Unable to sync channels."))
    }

    suspend fun disconnectChannelById(user: UserEntity, channelId: String) {
        val current = channelDao.getChannelById(user.id, channelId)
        channelDao.deleteChannelById(user.id, channelId)
        channelDao.deleteVideosByChannel(user.id, channelId)
        channelDao.deleteSnapshotsByChannel(user.id, channelId)
        val remaining = channelDao.getChannels(user.id)
        prefs.setActiveChannelId(remaining.firstOrNull()?.channelId)
        logActivity(
            user.id,
            user.email,
            "CHANNEL",
            "CHANNEL_DISCONNECTED",
            "Removed ${current?.title ?: channelId}.",
        )
    }

    private suspend fun persistChannelPayload(
        user: UserEntity,
        payload: ProxyChannelPayload,
        method: String,
    ): ConnectedChannelEntity {
        val entity = ConnectedChannelEntity(
            userId = user.id,
            channelId = payload.channelId,
            title = payload.title,
            handle = payload.handle,
            description = payload.description,
            customUrl = payload.handle,
            thumbnailUrl = payload.thumbnailUrl,
            country = payload.country,
            publishedAt = payload.publishedAt,
            subscriberCount = payload.subscriberCount,
            hiddenSubscriberCount = payload.hiddenSubscriberCount,
            viewCount = payload.viewCount,
            videoCount = payload.videoCount,
            uploadsPlaylistId = null,
            connectionMethod = method,
            oauthAccessToken = null, // Never persisted on client device
            lastSyncedAt = System.currentTimeMillis(),
        )
        channelDao.upsertChannel(entity)
        channelDao.insertSnapshot(
            ChannelSnapshotEntity(
                userId = user.id,
                channelId = entity.channelId,
                subscriberCount = entity.subscriberCount ?: 0L,
                viewCount = entity.viewCount,
                videoCount = entity.videoCount,
                capturedAt = System.currentTimeMillis(),
            ),
        )
        val videos = payload.videos.map { v ->
            YouTubeVideoEntity(
                userId = user.id,
                videoId = v.videoId,
                channelId = entity.channelId,
                title = v.title,
                description = v.description,
                thumbnailUrl = v.thumbnailUrl,
                publishedAt = v.publishedAt,
                durationIso = v.durationIso,
                viewCount = v.viewCount,
                likeCount = v.likeCount,
                commentCount = v.commentCount,
                syncedAt = System.currentTimeMillis(),
            )
        }
        channelDao.deleteVideosByChannel(user.id, entity.channelId)
        if (videos.isNotEmpty()) channelDao.upsertVideos(videos)
        prefs.setActiveChannelId(entity.channelId)
        logActivity(user.id, user.email, "CHANNEL", "CHANNEL_SYNCED", "Synced ${entity.title} via secure backend.")
        return entity
    }

    // ---------------- AI CREATOR TOOLS (ZERO APK KEYS) ----------------

    suspend fun runAiTool(
        user: UserEntity,
        tool: AiToolDefinition,
        topicPrompt: String,
        outputLanguageCode: String,
    ): ApiResult<AiGenerationEntity> {
        val cleanPrompt = topicPrompt.trim()
        if (cleanPrompt.length < 3) {
            return ApiResult.Error("Please describe your video topic or concept (at least 3 characters).")
        }
        val settings = settingsDao.getSettings() ?: AppSettingsEntity()
        val isPremium = user.plan == "PREMIUM" && user.subscriptionStatus == "ACTIVE"
        if (tool.isPremiumOnly && !isPremium && user.role != "ADMIN") {
            return ApiResult.Error("This tool requires a Premium subscription.")
        }
        if (!isPremium && user.role != "ADMIN") {
            val usedToday = aiDao.countRunsSince(user.id, Formatters.dayBucketStart())
            if (usedToday >= settings.freeDailyAiQuota) {
                return ApiResult.Error("Daily free limit reached (${settings.freeDailyAiQuota}/${settings.freeDailyAiQuota}). Upgrade to Premium.")
            }
        }

        // Route via server backend if configured; otherwise delegate to AiRepository (requires Firebase AI Logic).
        val result: ApiResult<String> = if (SecretConfig.isBackendConfigured && !tool.isImageTool) {
            backendProxy.generateAiViaBackend(tool.id, cleanPrompt, outputLanguageCode)
        } else if (tool.isImageTool) {
            aiRepository.generateThumbnailNotice(cleanPrompt)
        } else {
            aiRepository.generateText(tool, cleanPrompt, outputLanguageCode)
        }

        return when (result) {
            is ApiResult.Success -> {
                val saved = AiGenerationEntity(
                    userId = user.id,
                    toolId = tool.id,
                    prompt = cleanPrompt,
                    language = outputLanguageCode,
                    outputText = result.data,
                )
                val id = aiDao.insert(saved)
                logActivity(user.id, user.email, "AI", "AI_GENERATED_${tool.id.uppercase()}", cleanPrompt.take(80))
                ApiResult.Success(saved.copy(id = id))
            }
            is ApiResult.NotConfigured -> result
            is ApiResult.Error -> result
        }
    }

    suspend fun deleteAiHistory(userId: String, id: Long) = aiDao.delete(id, userId)

    // ---------------- VIRAL VIDEO ANALYZER (ZERO APK KEYS) ----------------

    suspend fun analyzeVideoDeep(
        user: UserEntity,
        request: AiVideoAnalysisRequest,
        audit: VideoAuditResult,
    ): ApiResult<AiVideoDeepReport> {
        return if (SecretConfig.isBackendConfigured) {
            when (val res = backendProxy.analyzeVideoViaBackend(request)) {
                is ApiResult.Success -> {
                    val reportText = VideoSeoAnalyzer.formatCopyAllReport(audit, res.data.formatForCopy())
                    aiDao.insert(
                        AiGenerationEntity(
                            userId = user.id,
                            toolId = "viral_analyzer",
                            prompt = request.title.take(120),
                            language = request.outputLanguageCode,
                            outputText = reportText,
                        ),
                    )
                    logActivity(
                        userId = user.id,
                        actorEmail = user.email,
                        category = "AI",
                        action = "VIRAL_VIDEO_ANALYZED",
                        details = "${request.title.take(60)} (SEO ${audit.seoScore}/100)",
                    )
                    res
                }
                is ApiResult.NotConfigured -> res
                is ApiResult.Error -> res
            }
        } else {
            when (val res = aiRepository.analyzeVideoDeep(request)) {
                is ApiResult.Success -> ApiResult.Success(
                    AiVideoDeepReport(
                        betterTitles = emptyList(),
                        improvedDescription = "",
                        recommendedTags = emptyList(),
                        trendingHashtags = emptyList(),
                        hookRewrite = "",
                        thumbnailCritique = "",
                        scriptFeedback = "",
                        growthRecommendations = emptyList(),
                        rawText = res.data,
                    ),
                )
                is ApiResult.NotConfigured -> res
                is ApiResult.Error -> res
            }
        }
    }

    suspend fun fetchPrivateAnalytics(videoId: String?): ApiResult<PrivateAnalyticsReport> =
        backendProxy.fetchPrivateAnalytics(videoId)

    suspend fun fetchPublicCompetitorChannel(rawQuery: String): ApiResult<ProxyChannelPayload> {
        val clean = rawQuery.trim()
        if (clean.length < 2) {
            return ApiResult.Error("Enter a public competitor @handle or YouTube channel ID (UC...).")
        }
        return backendProxy.fetchChannelByQuery(clean)
    }

    // ---------------- CONTENT PLANNER CRUD ----------------

    suspend fun addContentPlan(
        user: UserEntity,
        title: String,
        topic: String,
        format: String,
        scheduledDateMillis: Long,
        notes: String,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        planDao.insert(
            ContentPlanEntity(
                userId = user.id,
                title = cleanTitle,
                topic = topic.trim(),
                format = format,
                scheduledDateMillis = scheduledDateMillis,
                status = "IDEA",
                notes = notes.trim(),
            ),
        )
        logActivity(user.id, user.email, "PLAN", "PLAN_CREATED", cleanTitle)
    }

    suspend fun updateContentPlan(plan: ContentPlanEntity) = planDao.update(plan)
    suspend fun deleteContentPlan(userId: String, id: Long) = planDao.delete(id, userId)

    // ---------------- SUBSCRIPTIONS (SERVER-VERIFIED ONLY) ----------------

    suspend fun createPendingCheckoutAttempt(
        user: UserEntity,
        billingCycle: String,
        currency: String,
    ): ApiResult<String> {
        val referenceId = "YLK-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6).uppercase()}"
        val res = backendProxy.createCheckoutSession(
            userId = user.id,
            userEmail = user.email,
            billingCycle = billingCycle,
            currency = currency,
            referenceId = referenceId,
        )
        if (res is ApiResult.Success) {
            val settings = settingsDao.getSettings() ?: AppSettingsEntity()
            paymentDao.insert(
                PaymentRecordEntity(
                    userId = user.id,
                    userEmail = user.email,
                    plan = "PREMIUM",
                    billingCycle = billingCycle,
                    amountLkr = if (billingCycle == "YEARLY") settings.premiumYearlyLkr else settings.premiumMonthlyLkr,
                    amountUsd = if (billingCycle == "YEARLY") settings.premiumYearlyUsd else settings.premiumMonthlyUsd,
                    currency = currency,
                    gateway = "BACKEND_CHECKOUT",
                    status = "PENDING_VERIFICATION",
                    referenceId = referenceId,
                ),
            )
            logActivity(user.id, user.email, "BILLING", "CHECKOUT_INITIATED", "Ref $referenceId awaiting webhook verification.")
        }
        return res
    }

    suspend fun requestCancellation(user: UserEntity) {
        userDao.updateSubscription(
            userId = user.id,
            plan = user.plan,
            cycle = user.billingCycle,
            status = "CANCEL_PENDING",
            expiresAt = user.subscriptionExpiresAt,
        )
        logActivity(user.id, user.email, "BILLING", "CANCEL_REQUESTED", "User requested subscription cancellation.")
    }

    // ---------------- ADMIN OPERATIONS ----------------

    suspend fun adminSetUserActive(admin: UserEntity, targetUser: UserEntity, active: Boolean) {
        if (admin.role != "ADMIN") return
        if (admin.id == targetUser.id && !active) return
        userDao.setActive(targetUser.id, active)
        logActivity(admin.id, admin.email, "ADMIN", if (active) "USER_RESTORED" else "USER_SUSPENDED", "Target: ${targetUser.email}")
    }

    suspend fun adminUpdateSubscription(
        admin: UserEntity,
        targetUser: UserEntity,
        plan: String,
        billingCycle: String,
        status: String,
    ) {
        if (admin.role != "ADMIN") return
        val expiresAt = if (plan == "PREMIUM" && status == "ACTIVE") {
            val days = if (billingCycle == "YEARLY") 365L else 30L
            System.currentTimeMillis() + days * 24L * 60L * 60L * 1000L
        } else null
        userDao.updateSubscription(targetUser.id, plan, billingCycle, status, expiresAt)
        logActivity(admin.id, admin.email, "ADMIN", "SUBSCRIPTION_UPDATED", "Set ${targetUser.email} -> $plan ($billingCycle / $status)")
    }

    suspend fun adminUpdateSettings(admin: UserEntity, settings: AppSettingsEntity) {
        if (admin.role != "ADMIN") return
        settingsDao.upsert(settings.copy(id = 1, updatedAt = System.currentTimeMillis()))
        logActivity(admin.id, admin.email, "ADMIN", "SETTINGS_UPDATED", "Quota=${settings.freeDailyAiQuota}, Maintenance=${settings.maintenanceMode}")
    }

    private suspend fun logActivity(
        userId: String?,
        actorEmail: String,
        category: String,
        action: String,
        details: String,
    ) {
        activityDao.insert(
            ActivityLogEntity(
                userId = userId,
                actorEmail = actorEmail,
                category = category,
                action = action,
                details = details,
            ),
        )
    }

    companion object {
        const val MAX_FAILED_LOGIN_ATTEMPTS = 5
        const val LOGIN_LOCKOUT_MS = 60_000L
    }
}
