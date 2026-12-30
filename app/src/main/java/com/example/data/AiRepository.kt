package com.example.data

import com.example.data.remote.ApiResult

data class AiVideoAnalysisRequest(
    val title: String,
    val description: String,
    val viewCount: Long?,
    val likeCount: Long?,
    val commentCount: Long?,
    val scriptDraft: String,
    val thumbnailNotes: String,
    val outputLanguageCode: String,
    val deterministicWeakPoints: List<String>,
)

/**
 * Single abstraction for all AI Creator Tool and Viral Video Analyzer calls.
 * When Firebase AI Logic (`Firebase.ai`) is enabled, swap in a `FirebaseAiLogicRepository` implementation.
 * Zero Gemini API keys are stored inside the Android APK.
 */
interface AiRepository {
    suspend fun generateText(
        tool: AiToolDefinition,
        topicPrompt: String,
        outputLanguageCode: String,
    ): ApiResult<String>

    suspend fun generateThumbnailNotice(
        prompt: String,
    ): ApiResult<String>

    suspend fun analyzeVideoDeep(
        request: AiVideoAnalysisRequest,
    ): ApiResult<String>
}

/**
 * Safe unconfigured implementation used while Firebase setup is declined and no backend proxy URL is set.
 * Never fabricates mock AI outputs or stores API keys inside the APK.
 */
class PendingFirebaseAiRepository : AiRepository {
    override suspend fun generateText(
        tool: AiToolDefinition,
        topicPrompt: String,
        outputLanguageCode: String,
    ): ApiResult<String> {
        return ApiResult.NotConfigured(
            serviceName = "Firebase AI Logic (Gemini)",
            message = "Deep AI generation requires Firebase AI Logic (zero API keys in APK) or a deployed HTTPS backend in BACKEND_BASE_URL. No fake AI text was fabricated.",
        )
    }

    override suspend fun generateThumbnailNotice(prompt: String): ApiResult<String> {
        return ApiResult.NotConfigured(
            serviceName = "Firebase AI Logic (Thumbnails)",
            message = "16:9 AI thumbnail generation requires Firebase AI Logic (Blaze plan) or a server-side proxy endpoint. Zero API keys are embedded in this APK.",
        )
    }

    override suspend fun analyzeVideoDeep(request: AiVideoAnalysisRequest): ApiResult<String> {
        return ApiResult.NotConfigured(
            serviceName = "AI Viral Video Analyzer",
            message = "The real-data SEO score, weak points, missing keywords, and script pacing audit ran locally above. For AI-rewritten titles, descriptions, tags, hooks, and thumbnail critique, enable Firebase AI Logic or connect BACKEND_BASE_URL.",
        )
    }
}
