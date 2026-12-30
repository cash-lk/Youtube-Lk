package com.example.core

import com.example.BuildConfig

/**
 * Central config reader for non-secret public configuration only.
 * Supports an optional runtime HTTPS BACKEND_BASE_URL set by the owner inside
 * Setup Guide (stored in DataStore), falling back to BuildConfig.BACKEND_BASE_URL.
 * Zero private API keys or secrets are embedded in the Android APK.
 */
object SecretConfig {
    const val OAUTH_REDIRECT_URI = "com.aistudio.youtubelk.rtxkpm:/oauth2redirect"
    const val YOUTUBE_READONLY_SCOPE = "https://www.googleapis.com/auth/youtube.readonly"
    const val YOUTUBE_ANALYTICS_SCOPE = "https://www.googleapis.com/auth/yt-analytics.readonly"

    @Volatile
    private var runtimeOverrideUrl: String = ""

    @Volatile
    private var runtimeOwnerToken: String = ""

    fun cleanHttpsUrl(raw: String?): String {
        val value = raw?.trim().orEmpty().trimEnd('/')
        if (value.isEmpty() ||
            value.startsWith("MY_") ||
            value.contains("PLACEHOLDER", ignoreCase = true) ||
            value.contains("your-backend-host", ignoreCase = true) ||
            value.contains("yourdomain", ignoreCase = true) ||
            value.equals("null", ignoreCase = true)
        ) {
            return ""
        }
        if (!value.startsWith("https://", ignoreCase = true)) return ""
        val withoutScheme = value.substringAfter("://")
        val host = withoutScheme.substringBefore("/").substringBefore(":")
        if (host.isBlank() || !host.contains(".") || host.contains(" ")) return ""
        return value
    }

    fun isValidHttpsUrl(raw: String?): Boolean = cleanHttpsUrl(raw).isNotEmpty()

    /** Update runtime backend URL override (non-secret public HTTPS URL only). */
    fun setRuntimeBackendUrl(raw: String?) {
        runtimeOverrideUrl = cleanHttpsUrl(raw)
    }

    /** Optional runtime owner access token entered by the owner (never hardcoded in APK). */
    fun setRuntimeOwnerToken(raw: String?) {
        runtimeOwnerToken = raw?.trim().orEmpty()
    }

    val ownerAccessToken: String
        get() = runtimeOwnerToken

    val buildTimeBackendUrl: String
        get() = cleanHttpsUrl(runCatching { BuildConfig.BACKEND_BASE_URL }.getOrNull())

    val hasBuildTimeBackend: Boolean
        get() = buildTimeBackendUrl.isNotEmpty()

    /** Public HTTPS base URL for the backend API proxy (runtime override takes precedence). */
    val backendBaseUrl: String
        get() = runtimeOverrideUrl.ifEmpty { buildTimeBackendUrl }

    val isBackendConfigured: Boolean get() = backendBaseUrl.isNotEmpty()

    // Firebase setup was declined by the user; no Firebase SDKs or credentials are bundled.
    const val isFirebaseConfigured: Boolean = false

    // All sensitive API keys live strictly on the server backend or Firebase AI Logic (never in APK).
    val isGeminiConfigured: Boolean get() = isFirebaseConfigured || isBackendConfigured
    val isYouTubeApiConfigured: Boolean get() = isBackendConfigured
    val isOAuthConfigured: Boolean get() = isBackendConfigured
    val isPaymentConfigured: Boolean get() = isBackendConfigured
}
