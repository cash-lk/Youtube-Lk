package com.example.data.remote

import android.net.Uri
import com.example.core.SecretConfig
import com.example.data.AiVideoAnalysisRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

data class BackendHealthStatus(
    val url: String,
    val ok: Boolean,
    val youtubeConfigured: Boolean,
    val oauthConfigured: Boolean,
    val geminiConfigured: Boolean,
    val ownerTokenRequired: Boolean,
    val latencyMs: Long,
)

data class ProxyChannelPayload(
    val channelId: String,
    val title: String,
    val handle: String?,
    val description: String,
    val thumbnailUrl: String?,
    val country: String?,
    val publishedAt: String?,
    val subscriberCount: Long?,
    val hiddenSubscriberCount: Boolean,
    val viewCount: Long,
    val videoCount: Long,
    val videos: List<ProxyVideoPayload>,
)

data class ProxyVideoPayload(
    val videoId: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String?,
    val publishedAt: String,
    val durationIso: String?,
    val viewCount: Long,
    val likeCount: Long?,
    val commentCount: Long?,
)

data class AiVideoDeepReport(
    val betterTitles: List<String>,
    val improvedDescription: String,
    val recommendedTags: List<String>,
    val trendingHashtags: List<String>,
    val hookRewrite: String,
    val thumbnailCritique: String,
    val scriptFeedback: String,
    val growthRecommendations: List<String>,
    val rawText: String = "",
) {
    fun formatForCopy(): String = buildString {
        if (betterTitles.isNotEmpty()) {
            appendLine("Better Viral Titles:")
            betterTitles.forEachIndexed { idx, t -> appendLine("${idx + 1}. $t") }
            appendLine()
        }
        if (improvedDescription.isNotBlank()) {
            appendLine("Improved Description:")
            appendLine(improvedDescription)
            appendLine()
        }
        if (recommendedTags.isNotEmpty()) {
            appendLine("Recommended SEO Tags:")
            appendLine(recommendedTags.joinToString(", "))
            appendLine()
        }
        if (trendingHashtags.isNotEmpty()) {
            appendLine("Trending Hashtags:")
            appendLine(trendingHashtags.joinToString(" "))
            appendLine()
        }
        if (hookRewrite.isNotBlank()) {
            appendLine("Hook Rewrite (First 15s):")
            appendLine(hookRewrite)
            appendLine()
        }
        if (thumbnailCritique.isNotBlank()) {
            appendLine("Thumbnail Improvements:")
            appendLine(thumbnailCritique)
            appendLine()
        }
        if (scriptFeedback.isNotBlank()) {
            appendLine("Script & Content Feedback:")
            appendLine(scriptFeedback)
            appendLine()
        }
        if (growthRecommendations.isNotEmpty()) {
            appendLine("Growth Recommendations:")
            growthRecommendations.forEach { appendLine("- $it") }
        }
    }.trim()
}

data class PrivateAnalyticsReport(
    val startDate: String,
    val endDate: String,
    val views: Long?,
    val estimatedMinutesWatched: Double?,
    val averageViewDurationSec: Double?,
    val averageViewPercentage: Double?,
    val subscribersGained: Long?,
)

/**
 * Client for the companion secure HTTPS backend proxy (/backend/server.js).
 * All secrets (YOUTUBE_API_KEY, GOOGLE_OAUTH_CLIENT_SECRET, GEMINI_API_KEY, payment keys)
 * live strictly on the backend server — NEVER inside this Android APK.
 */
class BackendProxyClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build(),
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var analyticsSessionToken: String? = null

    fun hasActiveAnalyticsSession(): Boolean = !analyticsSessionToken.isNullOrBlank()

    fun clearAnalyticsSession() {
        analyticsSessionToken = null
    }

    private fun requireBaseUrl(): String? = SecretConfig.backendBaseUrl.takeIf { it.isNotEmpty() }

    private fun friendlyNetworkError(e: Exception, fallback: String): String = when (e) {
        is UnknownHostException ->
            "Server IP address / DNS could not be resolved. Verify your HTTPS BACKEND_BASE_URL spelling or continue in Offline Local Studio mode."
        is SocketTimeoutException ->
            "Backend server timed out. Free-tier hosts like Render take 30–60s to wake up — please retry in a moment."
        is ConnectException ->
            "Could not connect to the backend server. Confirm the service is deployed and running."
        is SSLException ->
            "Secure HTTPS/TLS handshake failed. Check that your backend host provides a valid SSL certificate."
        else -> e.message?.takeIf { it.isNotBlank() } ?: fallback
    }

    suspend fun checkHealth(overrideUrl: String? = null): ApiResult<BackendHealthStatus> = withContext(Dispatchers.IO) {
        val candidate = if (overrideUrl != null) {
            SecretConfig.cleanHttpsUrl(overrideUrl)
        } else {
            SecretConfig.backendBaseUrl
        }
        if (candidate.isEmpty()) {
            return@withContext ApiResult.NotConfigured(
                serviceName = "Secure Backend API",
                message = "Enter a valid public HTTPS backend URL (e.g. https://youtubelk-backend.onrender.com). App continues working locally offline without it.",
            )
        }
        val started = System.currentTimeMillis()
        try {
            val req = Request.Builder().url("$candidate/api/health").get().build()
            httpClient.newCall(req).execute().use { resp ->
                val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(1L)
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext ApiResult.Error(
                        parseErr(raw, "Health check failed with HTTP ${resp.code}. Make sure /backend/server.js is deployed."),
                        resp.code,
                    )
                }
                val json = JSONObject(raw)
                ApiResult.Success(
                    BackendHealthStatus(
                        url = candidate,
                        ok = json.optBoolean("ok", false),
                        youtubeConfigured = json.optBoolean("youtubeConfigured", false),
                        oauthConfigured = json.optBoolean("oauthConfigured", false),
                        geminiConfigured = json.optBoolean("geminiConfigured", false),
                        ownerTokenRequired = json.optBoolean("ownerTokenRequired", false),
                        latencyMs = elapsed,
                    ),
                )
            }
        } catch (e: Exception) {
            ApiResult.Error(friendlyNetworkError(e, "Unable to reach backend /api/health."))
        }
    }

    suspend fun fetchChannelByQuery(query: String): ApiResult<ProxyChannelPayload> = withContext(Dispatchers.IO) {
        val base = requireBaseUrl() ?: return@withContext ApiResult.NotConfigured(
            serviceName = "Secure Backend API",
            message = "Offline Local Mode: no backend URL is set. You can still use Owner Vault, Content Planner, and the Viral SEO Analyzer on drafts. Connect a deployed HTTPS backend in Setup Guide to sync live YouTube channels.",
        )
        try {
            val url = Uri.parse("$base/api/youtube/channel")
                .buildUpon()
                .appendQueryParameter("q", query.trim())
                .build()
                .toString()
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext ApiResult.Error(parseErr(raw, "Backend returned HTTP ${resp.code}"), resp.code)
                }
                ApiResult.Success(parseChannel(JSONObject(raw)))
            }
        } catch (e: Exception) {
            ApiResult.Error(friendlyNetworkError(e, "Unable to reach backend proxy."))
        }
    }

    suspend fun buildOAuthStartUrl(state: String, codeChallenge: String): ApiResult<Uri> = withContext(Dispatchers.IO) {
        val base = requireBaseUrl() ?: return@withContext ApiResult.NotConfigured(
            serviceName = "Google OAuth Backend",
            message = "BACKEND_BASE_URL is not configured yet. Deploy /backend/server.js with GOOGLE_OAUTH_CLIENT_ID and GOOGLE_OAUTH_CLIENT_SECRET kept strictly on the server.",
        )
        try {
            val url = Uri.parse("$base/api/oauth/google/start")
                .buildUpon()
                .appendQueryParameter("state", state)
                .appendQueryParameter("code_challenge", codeChallenge)
                .appendQueryParameter("redirect_uri", SecretConfig.OAUTH_REDIRECT_URI)
                .build()
                .toString()
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext ApiResult.Error(parseErr(raw, "OAuth start failed (${resp.code})"), resp.code)
                }
                val authUrl = JSONObject(raw).optString("authorizationUrl")
                if (!authUrl.startsWith("https://")) {
                    return@withContext ApiResult.Error("Backend returned an invalid authorization URL.")
                }
                ApiResult.Success(Uri.parse(authUrl))
            }
        } catch (e: Exception) {
            ApiResult.Error(friendlyNetworkError(e, "Network error starting OAuth flow."))
        }
    }

    suspend fun exchangeOAuthCode(code: String, codeVerifier: String): ApiResult<ProxyChannelPayload> =
        withContext(Dispatchers.IO) {
            val base = requireBaseUrl() ?: return@withContext ApiResult.NotConfigured(
                serviceName = "Google OAuth Backend",
                message = "BACKEND_BASE_URL is not configured.",
            )
            try {
                val payload = JSONObject().apply {
                    put("code", code)
                    put("codeVerifier", codeVerifier)
                    put("redirectUri", SecretConfig.OAUTH_REDIRECT_URI)
                }
                val req = Request.Builder()
                    .url("$base/api/oauth/google/exchange")
                    .post(payload.toString().toRequestBody(jsonMedia))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext ApiResult.Error(parseErr(raw, "OAuth exchange failed (${resp.code})"), resp.code)
                    }
                    val json = JSONObject(raw)
                    json.optString("analyticsSessionToken").takeIf { it.isNotBlank() }?.let {
                        analyticsSessionToken = it
                    }
                    ApiResult.Success(parseChannel(json))
                }
            } catch (e: Exception) {
                ApiResult.Error(friendlyNetworkError(e, "Network error completing OAuth."))
            }
        }

    suspend fun createCheckoutSession(
        userId: String,
        userEmail: String,
        billingCycle: String,
        currency: String,
        referenceId: String,
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val base = requireBaseUrl() ?: return@withContext ApiResult.NotConfigured(
            serviceName = "Payment Backend",
            message = "BACKEND_BASE_URL is not configured. Deploy /backend/server.js with Stripe or PayHere credentials on the server to verify payments via webhook.",
        )
        try {
            val payload = JSONObject().apply {
                put("userId", userId)
                put("email", userEmail)
                put("billingCycle", billingCycle)
                put("currency", currency)
                put("referenceId", referenceId)
            }
            val req = Request.Builder()
                .url("$base/api/payments/create-checkout")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext ApiResult.Error(parseErr(raw, "Checkout creation failed (${resp.code})"), resp.code)
                }
                val checkoutUrl = JSONObject(raw).optString("checkoutUrl")
                if (!checkoutUrl.startsWith("https://")) {
                    return@withContext ApiResult.Error("Invalid checkout URL returned by backend.")
                }
                ApiResult.Success(checkoutUrl)
            }
        } catch (e: Exception) {
            ApiResult.Error(friendlyNetworkError(e, "Network error creating checkout session."))
        }
    }

    suspend fun generateAiViaBackend(
        toolId: String,
        prompt: String,
        languageCode: String,
    ): ApiResult<String> = withContext(Dispatchers.IO) {
        val base = requireBaseUrl() ?: return@withContext ApiResult.NotConfigured(
            serviceName = "Firebase AI Logic / Backend",
            message = "Gemini AI requires Firebase AI Logic (zero APK keys) or a deployed BACKEND_BASE_URL proxy with GEMINI_API_KEY stored server-side.",
        )
        try {
            val payload = JSONObject().apply {
                put("toolId", toolId)
                put("prompt", prompt)
                put("language", languageCode)
            }
            val reqBuilder = Request.Builder()
                .url("$base/api/ai/generate")
                .post(payload.toString().toRequestBody(jsonMedia))
            SecretConfig.ownerAccessToken.takeIf { it.isNotBlank() }?.let { token ->
                reqBuilder.header("X-Owner-Token", token)
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext ApiResult.Error(parseErr(raw, "AI generation failed (${resp.code})"), resp.code)
                }
                val text = JSONObject(raw).optString("output")
                if (text.isBlank()) ApiResult.Error("Backend returned an empty AI output.")
                else ApiResult.Success(text)
            }
        } catch (e: Exception) {
            ApiResult.Error(friendlyNetworkError(e, "Network error reaching AI backend."))
        }
    }

    suspend fun analyzeVideoViaBackend(
        request: AiVideoAnalysisRequest,
    ): ApiResult<AiVideoDeepReport> = withContext(Dispatchers.IO) {
        val base = requireBaseUrl() ?: return@withContext ApiResult.NotConfigured(
            serviceName = "AI Viral Video Analyzer",
            message = "Deploy /backend/server.js with GEMINI_API_KEY on the server and set BACKEND_BASE_URL in AI Studio Secrets for AI-rewritten titles, descriptions, tags, hooks, and thumbnail critique.",
        )
        try {
            val payload = JSONObject().apply {
                put("title", request.title)
                put("description", request.description)
                if (request.viewCount != null) put("viewCount", request.viewCount)
                if (request.likeCount != null) put("likeCount", request.likeCount)
                if (request.commentCount != null) put("commentCount", request.commentCount)
                put("scriptDraft", request.scriptDraft)
                put("thumbnailNotes", request.thumbnailNotes)
                put("language", request.outputLanguageCode)
                put("deterministicWeakPoints", JSONArray(request.deterministicWeakPoints))
            }
            val reqBuilder = Request.Builder()
                .url("$base/api/ai/analyze-video")
                .post(payload.toString().toRequestBody(jsonMedia))
            SecretConfig.ownerAccessToken.takeIf { it.isNotBlank() }?.let { token ->
                reqBuilder.header("X-Owner-Token", token)
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext ApiResult.Error(parseErr(raw, "Video analysis failed (${resp.code})"), resp.code)
                }
                val json = JSONObject(raw)
                ApiResult.Success(
                    AiVideoDeepReport(
                        betterTitles = parseStringList(json.optJSONArray("betterTitles")),
                        improvedDescription = json.optString("improvedDescription"),
                        recommendedTags = parseStringList(json.optJSONArray("recommendedTags")),
                        trendingHashtags = parseStringList(json.optJSONArray("trendingHashtags")),
                        hookRewrite = json.optString("hookRewrite"),
                        thumbnailCritique = json.optString("thumbnailCritique"),
                        scriptFeedback = json.optString("scriptFeedback"),
                        growthRecommendations = parseStringList(json.optJSONArray("growthRecommendations")),
                        rawText = json.optString("rawText"),
                    ),
                )
            }
        } catch (e: Exception) {
            ApiResult.Error(friendlyNetworkError(e, "Network error running AI video analyzer."))
        }
    }

    suspend fun fetchPrivateAnalytics(
        videoId: String? = null,
    ): ApiResult<PrivateAnalyticsReport> = withContext(Dispatchers.IO) {
        val base = requireBaseUrl() ?: return@withContext ApiResult.NotConfigured(
            serviceName = "YouTube Analytics API",
            message = "Private retention, watch time, and average view duration require YouTube Analytics API v2 (${SecretConfig.YOUTUBE_ANALYTICS_SCOPE}) authorized via BACKEND_BASE_URL. No retention data is invented.",
        )
        try {
            val builder = Uri.parse("$base/api/youtube/analytics").buildUpon()
            if (!videoId.isNullOrBlank() && videoId != "draft") {
                builder.appendQueryParameter("videoId", videoId)
            }
            val reqBuilder = Request.Builder().url(builder.build().toString()).get()
            analyticsSessionToken?.takeIf { it.isNotBlank() }?.let { token ->
                reqBuilder.header("Authorization", "Bearer $token")
            }
            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext ApiResult.Error(parseErr(raw, "YouTube Analytics API returned HTTP ${resp.code}"), resp.code)
                }
                val json = JSONObject(raw)
                ApiResult.Success(
                    PrivateAnalyticsReport(
                        startDate = json.optString("startDate"),
                        endDate = json.optString("endDate"),
                        views = if (json.has("views") && !json.isNull("views")) json.optLong("views") else null,
                        estimatedMinutesWatched = if (json.has("estimatedMinutesWatched") && !json.isNull("estimatedMinutesWatched")) json.optDouble("estimatedMinutesWatched") else null,
                        averageViewDurationSec = if (json.has("averageViewDurationSec") && !json.isNull("averageViewDurationSec")) json.optDouble("averageViewDurationSec") else null,
                        averageViewPercentage = if (json.has("averageViewPercentage") && !json.isNull("averageViewPercentage")) json.optDouble("averageViewPercentage") else null,
                        subscribersGained = if (json.has("subscribersGained") && !json.isNull("subscribersGained")) json.optLong("subscribersGained") else null,
                    ),
                )
            }
        } catch (e: Exception) {
            ApiResult.Error(friendlyNetworkError(e, "Network error contacting YouTube Analytics backend."))
        }
    }

    private fun parseStringList(arr: JSONArray?): List<String> = buildList {
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty()) add(s)
            }
        }
    }

    private fun parseChannel(json: JSONObject): ProxyChannelPayload {
        val arr = json.optJSONArray("videos")
        val videos = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val v = arr.optJSONObject(i) ?: continue
                    add(
                        ProxyVideoPayload(
                            videoId = v.optString("videoId"),
                            title = v.optString("title"),
                            description = v.optString("description"),
                            thumbnailUrl = v.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                            publishedAt = v.optString("publishedAt"),
                            durationIso = v.optString("durationIso").takeIf { it.isNotBlank() },
                            viewCount = v.optLong("viewCount", 0L),
                            likeCount = if (v.has("likeCount") && !v.isNull("likeCount")) v.optLong("likeCount") else null,
                            commentCount = if (v.has("commentCount") && !v.isNull("commentCount")) v.optLong("commentCount") else null,
                        ),
                    )
                }
            }
        }
        return ProxyChannelPayload(
            channelId = json.optString("channelId"),
            title = json.optString("title").ifBlank { "Untitled Channel" },
            handle = json.optString("handle").takeIf { it.isNotBlank() },
            description = json.optString("description"),
            thumbnailUrl = json.optString("thumbnailUrl").takeIf { it.isNotBlank() },
            country = json.optString("country").takeIf { it.isNotBlank() },
            publishedAt = json.optString("publishedAt").takeIf { it.isNotBlank() },
            subscriberCount = if (json.has("subscriberCount") && !json.isNull("subscriberCount")) json.optLong("subscriberCount") else null,
            hiddenSubscriberCount = json.optBoolean("hiddenSubscriberCount", false),
            viewCount = json.optLong("viewCount", 0L),
            videoCount = json.optLong("videoCount", 0L),
            videos = videos,
        )
    }

    private fun parseErr(raw: String, fallback: String): String =
        runCatching { JSONObject(raw).optString("error") }.getOrNull().orEmpty().ifBlank { fallback }
}
