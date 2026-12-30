package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AiToolCatalog
import com.example.data.AiToolDefinition
import com.example.data.AiVideoAnalysisRequest
import com.example.data.AuthResult
import com.example.data.ChannelAuditSummary
import com.example.data.CompetitorAnalyzer
import com.example.data.CompetitorComparisonResult
import com.example.data.ResetRequestResult
import com.example.data.VideoAuditResult
import com.example.data.VideoSeoAnalyzer
import com.example.data.YouTubeLkRepository
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AiGenerationEntity
import com.example.data.local.AppPrefs
import com.example.data.local.AppSettingsEntity
import com.example.data.local.ChannelSnapshotEntity
import com.example.data.local.ConnectedChannelEntity
import com.example.data.local.ContentPlanEntity
import com.example.data.local.PaymentRecordEntity
import com.example.data.local.UserEntity
import com.example.data.local.YouTubeVideoEntity
import com.example.core.SecretConfig
import com.example.data.remote.AiVideoDeepReport
import com.example.data.remote.ApiResult
import com.example.data.remote.BackendHealthStatus
import com.example.data.remote.PrivateAnalyticsReport
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiEvent {
    data class Toast(val message: String) : UiEvent
    data class OpenExternalUrl(val uri: Uri) : UiEvent
    data class ConfigRequired(val serviceName: String, val message: String) : UiEvent
}

data class AdminOverviewState(
    val totalUsers: Int = 0,
    val premiumUsers: Int = 0,
    val connectedChannels: Int = 0,
    val aiRunsToday: Int = 0,
    val users: List<UserEntity> = emptyList(),
    val payments: List<PaymentRecordEntity> = emptyList(),
    val activity: List<ActivityLogEntity> = emptyList(),
)

data class AiToolUiState(
    val selectedToolId: String = AiToolCatalog.allTools.first().id,
    val isRunning: Boolean = false,
    val latestOutput: AiGenerationEntity? = null,
    val errorMessage: String? = null,
    val notConfiguredService: String? = null,
)

data class ViralAnalyzerUiState(
    val mode: Int = 0, // 0 = Single Video, 1 = Entire Channel
    val selectedVideoId: String = "draft",
    val draftTitle: String = "",
    val draftDescription: String = "",
    val draftScript: String = "",
    val thumbnailNotes: String = "",
    val currentAudit: VideoAuditResult? = null,
    val channelAudit: ChannelAuditSummary? = null,
    val deepReport: AiVideoDeepReport? = null,
    val isAnalyzing: Boolean = false,
    val aiNoticeMessage: String? = null,
    val aiNotConfigured: Boolean = false,
    val privateAnalytics: PrivateAnalyticsReport? = null,
    val isLoadingAnalytics: Boolean = false,
    val analyticsNotice: String? = null,
    val requestedStudioSection: Int? = null,
    val competitorQuery: String = "",
    val competitorBusy: Boolean = false,
    val competitorNotice: String? = null,
    val competitorNotConfigured: Boolean = false,
    val competitorComparison: CompetitorComparisonResult? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class YouTubeLkViewModel(
    private val repository: YouTubeLkRepository,
) : ViewModel() {

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val appPrefs: StateFlow<AppPrefs> = repository.appPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPrefs())

    val appSettings: StateFlow<AppSettingsEntity> = repository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsEntity())

    val currentUser: StateFlow<UserEntity?> = appPrefs
        .flatMapLatest { prefs ->
            val id = prefs.activeUserId
            if (id.isNullOrBlank()) flowOf(null) else repository.observeUser(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val isSessionLoaded: StateFlow<Boolean> = repository.appPrefs
        .combine(MutableStateFlow(true)) { _, ready -> ready }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val connectedChannels: StateFlow<List<ConnectedChannelEntity>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else repository.observeChannels(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeChannel: StateFlow<ConnectedChannelEntity?> = combine(connectedChannels, appPrefs) { channels, prefs ->
        channels.firstOrNull { it.channelId == prefs.activeChannelId } ?: channels.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val connectedChannel: StateFlow<ConnectedChannelEntity?> = activeChannel

    val channelSnapshots: StateFlow<List<ChannelSnapshotEntity>> = activeChannel
        .flatMapLatest { channel ->
            if (channel == null) flowOf(emptyList())
            else repository.observeSnapshots(channel.userId, channel.channelId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allVideos: StateFlow<List<YouTubeVideoEntity>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else repository.observeVideos(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val videos: StateFlow<List<YouTubeVideoEntity>> = combine(allVideos, activeChannel) { all, active ->
        if (active == null) all else all.filter { it.channelId == active.channelId }.ifEmpty { all }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiHistory: StateFlow<List<AiGenerationEntity>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else repository.observeAiHistory(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiRunsToday: StateFlow<Int> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(0) else repository.observeAiRunsToday(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val contentPlans: StateFlow<List<ContentPlanEntity>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else repository.observeContentPlans(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPayments: StateFlow<List<PaymentRecordEntity>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else repository.observeUserPayments(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userActivity: StateFlow<List<ActivityLogEntity>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else repository.observeUserActivity(user.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _hasOwnerAccount = MutableStateFlow(true)
    val hasOwnerAccount: StateFlow<Boolean> = _hasOwnerAccount.asStateFlow()

    val hasAdminAccount: StateFlow<Boolean> = _hasOwnerAccount.asStateFlow()

    val adminState: StateFlow<AdminOverviewState> = currentUser
        .flatMapLatest { user ->
            if (user?.role != "ADMIN") {
                flowOf(AdminOverviewState())
            } else {
                combine(
                    repository.observeTotalUsers(),
                    repository.observePremiumUsers(),
                    repository.observeConnectedChannelsCount(),
                    repository.observeGlobalAiRunsToday(),
                    repository.observeAllUsers(),
                ) { total, premium, channels, aiRuns, users ->
                    AdminOverviewState(
                        totalUsers = total,
                        premiumUsers = premium,
                        connectedChannels = channels,
                        aiRunsToday = aiRuns,
                        users = users,
                    )
                }.combine(
                    combine(
                        repository.observeAllPayments(),
                        repository.observeAllActivity(),
                    ) { payments, activity -> payments to activity },
                ) { base, (payments, activity) ->
                    base.copy(payments = payments, activity = activity)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminOverviewState())

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _resetCodeBanner = MutableStateFlow<Pair<String, String>?>(null)
    val resetCodeBanner: StateFlow<Pair<String, String>?> = _resetCodeBanner.asStateFlow()

    private val _channelBusy = MutableStateFlow(false)
    val channelBusy: StateFlow<Boolean> = _channelBusy.asStateFlow()

    private val _channelError = MutableStateFlow<String?>(null)
    val channelError: StateFlow<String?> = _channelError.asStateFlow()

    private val _aiUiState = MutableStateFlow(AiToolUiState())
    val aiUiState: StateFlow<AiToolUiState> = _aiUiState.asStateFlow()

    private val _analyzerState = MutableStateFlow(ViralAnalyzerUiState())
    val analyzerState: StateFlow<ViralAnalyzerUiState> = _analyzerState.asStateFlow()

    private val _backendHealth = MutableStateFlow<BackendHealthStatus?>(null)
    val backendHealth: StateFlow<BackendHealthStatus?> = _backendHealth.asStateFlow()

    private val _backendCheckBusy = MutableStateFlow(false)
    val backendCheckBusy: StateFlow<Boolean> = _backendCheckBusy.asStateFlow()

    private val _backendStatusMessage = MutableStateFlow<String?>(null)
    val backendStatusMessage: StateFlow<String?> = _backendStatusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaults()
            _hasOwnerAccount.value = repository.hasOwnerAccount()
        }
        viewModelScope.launch {
            repository.appPrefs.collect { p ->
                SecretConfig.setRuntimeBackendUrl(p.customBackendUrl)
                SecretConfig.setRuntimeOwnerToken(p.ownerAccessToken)
            }
        }
    }

    fun testBackendConnection(rawUrl: String?) {
        viewModelScope.launch {
            _backendCheckBusy.value = true
            _backendStatusMessage.value = null
            when (val res = repository.checkBackendHealth(rawUrl)) {
                is ApiResult.Success -> {
                    _backendHealth.value = res.data
                    _backendStatusMessage.value = "Connected in ${res.data.latencyMs} ms."
                }
                is ApiResult.NotConfigured -> {
                    _backendHealth.value = null
                    _backendStatusMessage.value = res.message
                }
                is ApiResult.Error -> {
                    _backendHealth.value = null
                    _backendStatusMessage.value = res.message
                }
            }
            _backendCheckBusy.value = false
        }
    }

    fun saveBackendUrl(rawUrl: String, ownerToken: String? = null) {
        viewModelScope.launch {
            when (val res = repository.saveCustomBackendUrl(rawUrl, ownerToken)) {
                is ApiResult.Success -> {
                    _backendStatusMessage.value = "Saved ${res.data}. Verifying /api/health..."
                    _events.tryEmit(UiEvent.Toast("Backend URL saved."))
                    testBackendConnection(res.data)
                }
                is ApiResult.Error -> {
                    _backendStatusMessage.value = res.message
                }
                is ApiResult.NotConfigured -> {
                    _backendStatusMessage.value = res.message
                }
            }
        }
    }

    fun clearBackendUrl() {
        viewModelScope.launch {
            repository.clearCustomBackendUrl()
            _backendHealth.value = null
            _backendStatusMessage.value = "Switched to Offline Local Studio mode."
            _events.tryEmit(UiEvent.Toast("Backend URL cleared. Offline Local Mode active."))
        }
    }

    fun clearAuthMessages() {
        _authError.value = null
        _resetCodeBanner.value = null
    }

    fun clearChannelError() {
        _channelError.value = null
    }

    fun showMessage(message: String) {
        _events.tryEmit(UiEvent.Toast(message))
    }

    fun refreshAdminExistence() {
        viewModelScope.launch {
            _hasOwnerAccount.value = repository.hasOwnerAccount()
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (appPrefs.value.languageCode == "en") "si" else "en"
            repository.setLanguage(next)
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { repository.setLanguage(code) }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            repository.setDarkTheme(!appPrefs.value.darkTheme)
        }
    }

    // ---------------- AUTH ----------------

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (val res = repository.login(email, password)) {
                is AuthResult.Success -> {
                    _hasOwnerAccount.value = true
                    _events.tryEmit(UiEvent.Toast("Owner vault unlocked. Welcome back, ${res.user.displayName}"))
                }
                is AuthResult.Failure -> _authError.value = res.message
            }
            _authBusy.value = false
        }
    }

    fun registerOwner(fullName: String, email: String, password: String, confirm: String) {
        if (password != confirm) {
            _authError.value = "Passwords do not match."
            return
        }
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (
                val res = repository.registerUser(
                    fullName = fullName,
                    email = email,
                    password = password,
                    languageCode = appPrefs.value.languageCode,
                    createAsFirstAdmin = true,
                )
            ) {
                is AuthResult.Success -> {
                    _hasOwnerAccount.value = true
                    _events.tryEmit(UiEvent.Toast("Private owner vault initialized for ${res.user.displayName}. Public registration is now locked."))
                }
                is AuthResult.Failure -> {
                    _hasOwnerAccount.value = repository.hasOwnerAccount()
                    _authError.value = res.message
                }
            }
            _authBusy.value = false
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.logout(currentUser.value)
            _authError.value = null
            _aiUiState.value = AiToolUiState()
            _analyzerState.value = ViralAnalyzerUiState()
        }
    }

    fun requestPasswordReset(email: String) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            _resetCodeBanner.value = null
            when (val res = repository.requestPasswordReset(email)) {
                is ResetRequestResult.Created -> _resetCodeBanner.value = res.recoveryCode to res.notice
                is ResetRequestResult.Failure -> _authError.value = res.message
            }
            _authBusy.value = false
        }
    }

    fun applyPasswordReset(email: String, code: String, newPassword: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (val res = repository.applyPasswordReset(email, code, newPassword)) {
                is AuthResult.Success -> {
                    _resetCodeBanner.value = null
                    _events.tryEmit(UiEvent.Toast("Password updated. You can now sign in."))
                    onDone()
                }
                is AuthResult.Failure -> _authError.value = res.message
            }
            _authBusy.value = false
        }
    }

    fun saveProfile(displayName: String, bio: String, niche: String, avatarUri: String?, lang: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            when (val res = repository.updateProfile(user.id, displayName, bio, niche, avatarUri, lang)) {
                is AuthResult.Success -> _events.tryEmit(UiEvent.Toast("Profile saved."))
                is AuthResult.Failure -> _events.tryEmit(UiEvent.Toast(res.message))
            }
        }
    }

    fun claimInitialAdmin() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            when (val res = repository.promoteCurrentUserToFirstAdmin(user.id)) {
                is AuthResult.Success -> {
                    _hasOwnerAccount.value = true
                    _events.tryEmit(UiEvent.Toast("Owner Administrator role verified for ${user.email}."))
                }
                is AuthResult.Failure -> _events.tryEmit(UiEvent.Toast(res.message))
            }
        }
    }

    // ---------------- YOUTUBE ----------------

    fun launchGoogleOAuth() {
        viewModelScope.launch {
            _channelError.value = null
            when (val res = repository.prepareOAuthLaunch()) {
                is ApiResult.Success -> _events.tryEmit(UiEvent.OpenExternalUrl(res.data))
                is ApiResult.NotConfigured -> {
                    _channelError.value = res.message
                    _events.tryEmit(UiEvent.ConfigRequired(res.serviceName, res.message))
                }
                is ApiResult.Error -> _channelError.value = res.message
            }
        }
    }

    fun handleOAuthRedirect(uri: Uri) {
        val user = currentUser.value ?: return
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            _channelError.value = "Google OAuth cancelled or denied: $error"
            return
        }
        val code = uri.getQueryParameter("code") ?: return
        val state = uri.getQueryParameter("state")
        viewModelScope.launch {
            _channelBusy.value = true
            _channelError.value = null
            when (val res = repository.completeOAuthCallback(user, code, state)) {
                is ApiResult.Success -> _events.tryEmit(UiEvent.Toast("Connected ${res.data.title}!"))
                is ApiResult.NotConfigured -> {
                    _channelError.value = res.message
                    _events.tryEmit(UiEvent.ConfigRequired(res.serviceName, res.message))
                }
                is ApiResult.Error -> _channelError.value = res.message
            }
            _channelBusy.value = false
        }
    }

    fun connectByHandleOrId(input: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            _channelBusy.value = true
            _channelError.value = null
            when (val res = repository.connectChannelByHandleOrId(user, input)) {
                is ApiResult.Success -> _events.tryEmit(UiEvent.Toast("Synced ${res.data.title}"))
                is ApiResult.NotConfigured -> {
                    _channelError.value = res.message
                    _events.tryEmit(UiEvent.ConfigRequired(res.serviceName, res.message))
                }
                is ApiResult.Error -> _channelError.value = res.message
            }
            _channelBusy.value = false
        }
    }

    fun selectActiveChannel(channelId: String) {
        viewModelScope.launch {
            repository.setActiveChannelId(channelId)
        }
    }

    fun syncChannelNow(channelId: String? = activeChannel.value?.channelId) {
        val user = currentUser.value ?: return
        val targetId = channelId ?: return
        viewModelScope.launch {
            _channelBusy.value = true
            _channelError.value = null
            when (val res = repository.refreshChannelById(user, targetId)) {
                is ApiResult.Success -> _events.tryEmit(UiEvent.Toast("Refreshed ${res.data.title} with live data."))
                is ApiResult.NotConfigured -> {
                    _channelError.value = res.message
                    _events.tryEmit(UiEvent.ConfigRequired(res.serviceName, res.message))
                }
                is ApiResult.Error -> _channelError.value = res.message
            }
            _channelBusy.value = false
        }
    }

    fun syncAllChannels() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            _channelBusy.value = true
            _channelError.value = null
            val (count, result) = repository.syncAllChannels(user)
            when (result) {
                is ApiResult.Success -> _events.tryEmit(UiEvent.Toast("Synced $count YouTube channel(s)."))
                is ApiResult.NotConfigured -> {
                    _channelError.value = result.message
                    _events.tryEmit(UiEvent.ConfigRequired(result.serviceName, result.message))
                }
                is ApiResult.Error -> _channelError.value = result.message
            }
            _channelBusy.value = false
        }
    }

    fun disconnectChannel(channelId: String? = activeChannel.value?.channelId) {
        val user = currentUser.value ?: return
        val targetId = channelId ?: return
        viewModelScope.launch {
            repository.disconnectChannelById(user, targetId)
            _events.tryEmit(UiEvent.Toast("Channel removed from your private studio."))
        }
    }

    // ---------------- AI STUDIO ----------------

    fun selectAiTool(toolId: String) {
        _aiUiState.value = AiToolUiState(selectedToolId = toolId)
    }

    fun runAiTool(tool: AiToolDefinition, prompt: String, outputLanguage: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            _aiUiState.value = _aiUiState.value.copy(
                selectedToolId = tool.id,
                isRunning = true,
                errorMessage = null,
                notConfiguredService = null,
            )
            when (val res = repository.runAiTool(user, tool, prompt, outputLanguage)) {
                is ApiResult.Success -> {
                    _aiUiState.value = _aiUiState.value.copy(
                        isRunning = false,
                        latestOutput = res.data,
                    )
                }
                is ApiResult.NotConfigured -> {
                    _aiUiState.value = _aiUiState.value.copy(
                        isRunning = false,
                        errorMessage = res.message,
                        notConfiguredService = res.serviceName,
                    )
                    _events.tryEmit(UiEvent.ConfigRequired(res.serviceName, res.message))
                }
                is ApiResult.Error -> {
                    _aiUiState.value = _aiUiState.value.copy(
                        isRunning = false,
                        errorMessage = res.message,
                    )
                }
            }
        }
    }

    fun deleteAiHistory(id: Long) {
        val user = currentUser.value ?: return
        viewModelScope.launch { repository.deleteAiHistory(user.id, id) }
    }

    // ---------------- VIRAL VIDEO ANALYZER ----------------

    fun setAnalyzerMode(mode: Int) {
        _analyzerState.value = _analyzerState.value.copy(mode = mode)
        if (mode == 1) {
            runChannelAudit()
        }
    }

    fun consumeRequestedStudioSection() {
        if (_analyzerState.value.requestedStudioSection != null) {
            _analyzerState.value = _analyzerState.value.copy(requestedStudioSection = null)
        }
    }

    fun openAnalyzerTab(mode: Int = 0) {
        _analyzerState.value = _analyzerState.value.copy(
            mode = mode,
            requestedStudioSection = 0,
        )
        if (mode == 1) {
            runChannelAudit()
        }
    }

    fun selectVideoForAnalyzer(videoId: String, autoAudit: Boolean = false) {
        val video = allVideos.value.firstOrNull { it.videoId == videoId }
        if (video == null) {
            _analyzerState.value = _analyzerState.value.copy(
                selectedVideoId = "draft",
                deepReport = null,
                aiNoticeMessage = null,
                aiNotConfigured = false,
                privateAnalytics = null,
                analyticsNotice = null,
            )
            return
        }
        _analyzerState.value = _analyzerState.value.copy(
            mode = 0,
            selectedVideoId = video.videoId,
            draftTitle = video.title,
            draftDescription = video.description,
            deepReport = null,
            aiNoticeMessage = null,
            aiNotConfigured = false,
            privateAnalytics = null,
            analyticsNotice = null,
            requestedStudioSection = if (autoAudit) 0 else _analyzerState.value.requestedStudioSection,
        )
        if (autoAudit) {
            runSingleVideoAudit(outputLanguage = appPrefs.value.languageCode)
        }
    }

    fun updateAnalyzerDraft(
        title: String = _analyzerState.value.draftTitle,
        description: String = _analyzerState.value.draftDescription,
        script: String = _analyzerState.value.draftScript,
        thumbnailNotes: String = _analyzerState.value.thumbnailNotes,
    ) {
        _analyzerState.value = _analyzerState.value.copy(
            draftTitle = title,
            draftDescription = description,
            draftScript = script,
            thumbnailNotes = thumbnailNotes,
        )
    }

    fun runSingleVideoAudit(outputLanguage: String) {
        val user = currentUser.value ?: return
        val state = _analyzerState.value
        val selectedVideo = allVideos.value.firstOrNull { it.videoId == state.selectedVideoId }

        val titleToAudit = if (selectedVideo != null && state.draftTitle.isBlank()) selectedVideo.title else state.draftTitle
        val descToAudit = if (selectedVideo != null && state.draftDescription.isBlank()) selectedVideo.description else state.draftDescription

        if (titleToAudit.trim().length < 2) {
            _analyzerState.value = state.copy(
                aiNoticeMessage = "Please enter a video title or select a synced YouTube video to analyze.",
                aiNotConfigured = false,
            )
            return
        }

        // 1. Always run deterministic real-data SEO & script audit immediately (zero fake stats).
        val audit = if (selectedVideo != null) {
            VideoSeoAnalyzer.analyzeVideo(selectedVideo, scriptDraft = state.draftScript).let { base ->
                if (titleToAudit.trim() != selectedVideo.title.trim() || descToAudit.trim() != selectedVideo.description.trim()) {
                    VideoSeoAnalyzer.analyzeDraft(
                        videoId = selectedVideo.videoId,
                        title = titleToAudit,
                        description = descToAudit,
                        thumbnailUrl = selectedVideo.thumbnailUrl,
                        viewCount = selectedVideo.viewCount,
                        likeCount = selectedVideo.likeCount,
                        commentCount = selectedVideo.commentCount,
                        durationIso = selectedVideo.durationIso,
                        publishedAt = selectedVideo.publishedAt,
                        scriptDraft = state.draftScript,
                    )
                } else {
                    base
                }
            }
        } else {
            VideoSeoAnalyzer.analyzeDraft(
                videoId = "draft",
                title = titleToAudit,
                description = descToAudit,
                scriptDraft = state.draftScript,
            )
        }

        _analyzerState.value = _analyzerState.value.copy(
            mode = 0,
            currentAudit = audit,
            isAnalyzing = true,
            deepReport = null,
            aiNoticeMessage = null,
            aiNotConfigured = false,
        )

        // 2. Request live AI optimization pack via secure backend (or honest NotConfigured notice).
        viewModelScope.launch {
            val request = AiVideoAnalysisRequest(
                title = audit.title,
                description = audit.description,
                viewCount = audit.viewCount,
                likeCount = audit.likeCount,
                commentCount = audit.commentCount,
                scriptDraft = state.draftScript,
                thumbnailNotes = state.thumbnailNotes,
                outputLanguageCode = outputLanguage,
                deterministicWeakPoints = audit.weakPointsEn,
            )
            when (val res = repository.analyzeVideoDeep(user, request, audit)) {
                is ApiResult.Success -> {
                    _analyzerState.value = _analyzerState.value.copy(
                        isAnalyzing = false,
                        deepReport = res.data,
                        aiNoticeMessage = null,
                        aiNotConfigured = false,
                    )
                    _events.tryEmit(UiEvent.Toast("Viral Video SEO Pack generated!"))
                }
                is ApiResult.NotConfigured -> {
                    _analyzerState.value = _analyzerState.value.copy(
                        isAnalyzing = false,
                        aiNoticeMessage = res.message,
                        aiNotConfigured = true,
                    )
                }
                is ApiResult.Error -> {
                    _analyzerState.value = _analyzerState.value.copy(
                        isAnalyzing = false,
                        aiNoticeMessage = res.message,
                        aiNotConfigured = false,
                    )
                }
            }
        }
    }

    fun runChannelAudit() {
        val summary = VideoSeoAnalyzer.analyzeChannel(videos.value)
        _analyzerState.value = _analyzerState.value.copy(
            channelAudit = summary,
        )
    }

    fun loadPrivateAnalytics(videoId: String?) {
        viewModelScope.launch {
            _analyzerState.value = _analyzerState.value.copy(
                isLoadingAnalytics = true,
                analyticsNotice = null,
            )
            when (val res = repository.fetchPrivateAnalytics(videoId)) {
                is ApiResult.Success -> {
                    _analyzerState.value = _analyzerState.value.copy(
                        isLoadingAnalytics = false,
                        privateAnalytics = res.data,
                        analyticsNotice = null,
                    )
                }
                is ApiResult.NotConfigured -> {
                    _analyzerState.value = _analyzerState.value.copy(
                        isLoadingAnalytics = false,
                        privateAnalytics = null,
                        analyticsNotice = res.message,
                    )
                }
                is ApiResult.Error -> {
                    _analyzerState.value = _analyzerState.value.copy(
                        isLoadingAnalytics = false,
                        privateAnalytics = null,
                        analyticsNotice = res.message,
                    )
                }
            }
        }
    }

    // ---------------- COMPETITOR CHANNEL ANALYSIS ----------------

    fun updateCompetitorQuery(query: String) {
        _analyzerState.value = _analyzerState.value.copy(competitorQuery = query)
    }

    fun analyzeCompetitorChannel(rawQuery: String = _analyzerState.value.competitorQuery) {
        val clean = rawQuery.trim()
        if (clean.length < 2) {
            _analyzerState.value = _analyzerState.value.copy(
                competitorNotice = "Enter a public competitor @handle or YouTube channel ID (UC...).",
                competitorNotConfigured = false,
            )
            return
        }
        viewModelScope.launch {
            _analyzerState.value = _analyzerState.value.copy(
                competitorQuery = clean,
                competitorBusy = true,
                competitorNotice = null,
                competitorNotConfigured = false,
            )
            when (val res = repository.fetchPublicCompetitorChannel(clean)) {
                is ApiResult.Success -> {
                    val comparison = CompetitorAnalyzer.compare(
                        competitor = res.data,
                        yourChannel = connectedChannel.value,
                        yourVideos = videos.value,
                    )
                    _analyzerState.value = _analyzerState.value.copy(
                        competitorBusy = false,
                        competitorComparison = comparison,
                        competitorNotice = null,
                        competitorNotConfigured = false,
                    )
                }
                is ApiResult.NotConfigured -> {
                    _analyzerState.value = _analyzerState.value.copy(
                        competitorBusy = false,
                        competitorComparison = null,
                        competitorNotice = res.message,
                        competitorNotConfigured = true,
                    )
                }
                is ApiResult.Error -> {
                    _analyzerState.value = _analyzerState.value.copy(
                        competitorBusy = false,
                        competitorComparison = null,
                        competitorNotice = res.message,
                        competitorNotConfigured = false,
                    )
                }
            }
        }
    }

    // ---------------- CONTENT PLANNER ----------------

    fun addContentPlan(title: String, topic: String, format: String, dateMillis: Long, notes: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.addContentPlan(user, title, topic, format, dateMillis, notes)
            _events.tryEmit(UiEvent.Toast("Added to Content Planner."))
        }
    }

    fun cyclePlanStatus(plan: ContentPlanEntity) {
        val order = listOf("IDEA", "SCRIPTING", "FILMING", "READY", "PUBLISHED")
        val idx = order.indexOf(plan.status).coerceAtLeast(0)
        val next = order[(idx + 1) % order.size]
        viewModelScope.launch {
            repository.updateContentPlan(plan.copy(status = next))
        }
    }

    fun deleteContentPlan(id: Long) {
        val user = currentUser.value ?: return
        viewModelScope.launch { repository.deleteContentPlan(user.id, id) }
    }

    // ---------------- SUBSCRIPTIONS ----------------

    fun startCheckout(billingCycle: String, currency: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            when (val res = repository.createPendingCheckoutAttempt(user, billingCycle, currency)) {
                is ApiResult.Success -> _events.tryEmit(UiEvent.OpenExternalUrl(Uri.parse(res.data)))
                is ApiResult.NotConfigured -> _events.tryEmit(UiEvent.ConfigRequired(res.serviceName, res.message))
                is ApiResult.Error -> _events.tryEmit(UiEvent.Toast(res.message))
            }
        }
    }

    fun requestCancelSubscription() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.requestCancellation(user)
            _events.tryEmit(UiEvent.Toast("Cancellation request recorded."))
        }
    }

    // ---------------- ADMIN ----------------

    fun adminToggleUserActive(target: UserEntity) {
        val admin = currentUser.value ?: return
        viewModelScope.launch {
            repository.adminSetUserActive(admin, target, !target.isActive)
        }
    }

    fun adminChangeSubscription(target: UserEntity, plan: String, cycle: String, status: String) {
        val admin = currentUser.value ?: return
        viewModelScope.launch {
            repository.adminUpdateSubscription(admin, target, plan, cycle, status)
            _events.tryEmit(UiEvent.Toast("Updated ${target.email} subscription."))
        }
    }

    fun adminSaveSettings(settings: AppSettingsEntity) {
        val admin = currentUser.value ?: return
        viewModelScope.launch {
            repository.adminUpdateSettings(admin, settings)
            _events.tryEmit(UiEvent.Toast("Platform settings saved."))
        }
    }

    class Factory(private val repository: YouTubeLkRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return YouTubeLkViewModel(repository) as T
        }
    }
}
