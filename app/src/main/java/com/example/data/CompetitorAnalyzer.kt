package com.example.data

import com.example.core.Formatters
import com.example.data.local.ConnectedChannelEntity
import com.example.data.local.YouTubeVideoEntity
import com.example.data.remote.ProxyChannelPayload
import com.example.data.remote.ProxyVideoPayload
import kotlin.math.roundToInt

data class CompetitorVideoSummary(
    val videoId: String,
    val title: String,
    val thumbnailUrl: String?,
    val publishedAt: String,
    val viewCount: Long,
    val likeCount: Long?,
    val commentCount: Long?,
    val seoScore: Int,
    val engagementRatePercent: Double?,
)

data class CompetitorComparisonResult(
    val competitor: ProxyChannelPayload,
    val competitorAvgViewsPerVideo: Long,
    val competitorAvgSeoScore: Int,
    val competitorAvgEngagementPercent: Double?,
    val yourAvgViewsPerVideo: Long?,
    val yourAvgSeoScore: Int?,
    val yourAvgEngagementPercent: Double?,
    val subscriberGap: Long?, // competitor - yours (null if hidden or unconnected)
    val contentGapKeywords: List<String>,
    val topCompetitorVideos: List<CompetitorVideoSummary>,
    val recommendationsEn: List<String>,
    val recommendationsSi: List<String>,
) {
    fun recommendations(isSinhala: Boolean): List<String> =
        if (isSinhala) recommendationsSi else recommendationsEn
}

/**
 * Deterministic public-data competitor analyzer.
 * Strictly compares real YouTube Data API v3 payloads fetched through the secure backend proxy.
 * Never fabricates private retention, revenue, CTR, or hidden subscriber counts.
 */
object CompetitorAnalyzer {

    private val stopWords = setOf(
        "the", "and", "for", "with", "that", "this", "from", "your", "into", "about",
        "how", "what", "when", "where", "which", "will", "have", "has", "are", "was",
        "you", "our", "out", "new", "all", "can", "not", "but", "more", "very", "just",
        "video", "official", "full", "part", "sinhala", "sri", "lanka",
    )

    fun compare(
        competitor: ProxyChannelPayload,
        yourChannel: ConnectedChannelEntity?,
        yourVideos: List<YouTubeVideoEntity>,
    ): CompetitorComparisonResult {
        val compAudits = competitor.videos.map { v ->
            val audit = VideoSeoAnalyzer.analyzeDraft(
                videoId = v.videoId,
                title = v.title,
                description = v.description,
                thumbnailUrl = v.thumbnailUrl,
                viewCount = v.viewCount,
                likeCount = v.likeCount,
                commentCount = v.commentCount,
                durationIso = v.durationIso,
                publishedAt = v.publishedAt,
            )
            v to audit
        }

        val compAvgSeo = if (compAudits.isNotEmpty()) {
            compAudits.map { it.second.seoScore }.average().roundToInt()
        } else 0

        val compAvgViews = if (competitor.videos.isNotEmpty()) {
            competitor.videos.sumOf { it.viewCount } / competitor.videos.size
        } else 0L

        val compEngRates = compAudits.mapNotNull { it.second.engagementRatePercent }
        val compAvgEng = if (compEngRates.isNotEmpty()) compEngRates.average() else null

        val yourAudit = if (yourVideos.isNotEmpty()) VideoSeoAnalyzer.analyzeChannel(yourVideos) else null
        val yourAvgViews = yourAudit?.avgViewsPerVideo
        val yourAvgSeo = yourAudit?.averageSeoScore
        val yourAvgEng = yourAudit?.avgEngagementRatePercent

        val subGap = if (
            !competitor.hiddenSubscriberCount &&
            competitor.subscriberCount != null &&
            yourChannel != null &&
            !yourChannel.hiddenSubscriberCount &&
            yourChannel.subscriberCount != null
        ) {
            competitor.subscriberCount - yourChannel.subscriberCount
        } else null

        // Extract recurring title keywords from competitor's synced public videos
        val yourTitleTokens = yourVideos
            .flatMap { tokenize(it.title) }
            .toSet()

        val compKeywordCounts = mutableMapOf<String, Int>()
        competitor.videos.forEach { v ->
            tokenize(v.title).distinct().forEach { token ->
                compKeywordCounts[token] = (compKeywordCounts[token] ?: 0) + 1
            }
        }
        val gapKeywords = compKeywordCounts.entries
            .filter { it.key !in yourTitleTokens }
            .sortedByDescending { it.value }
            .take(10)
            .map { it.key }

        val topVideos = compAudits
            .sortedByDescending { it.first.viewCount }
            .take(6)
            .map { (v: ProxyVideoPayload, audit: VideoAuditResult) ->
                CompetitorVideoSummary(
                    videoId = v.videoId,
                    title = v.title,
                    thumbnailUrl = v.thumbnailUrl,
                    publishedAt = v.publishedAt,
                    viewCount = v.viewCount,
                    likeCount = v.likeCount,
                    commentCount = v.commentCount,
                    seoScore = audit.seoScore,
                    engagementRatePercent = audit.engagementRatePercent,
                )
            }

        val recEn = mutableListOf<String>()
        val recSi = mutableListOf<String>()

        if (gapKeywords.isNotEmpty()) {
            val preview = gapKeywords.take(4).joinToString(", ")
            recEn.add("Topic gap opportunity: competitor covers [$preview] that are missing from your recent titles.")
            recSi.add("මාතෘකා අවස්ථාව: තරඟකරුගේ වීඩියෝවල ඇති [$preview] ඔබේ මාතෘකාවල නොමැත.")
        }
        if (yourAvgSeo != null && compAvgSeo > 0) {
            if (compAvgSeo > yourAvgSeo) {
                recEn.add("SEO benchmark: competitor averages $compAvgSeo/100 vs your $yourAvgSeo/100 — prioritize chapters, 3–5 hashtags, and keyword-rich descriptions.")
                recSi.add("SEO සංසන්දනය: තරඟකරුගේ සාමාන්‍යය $compAvgSeo/100 (ඔබේ $yourAvgSeo/100) — chapters, හෑෂ්ටැග් සහ විස්තර වැඩිදියුණු කරන්න.")
            } else {
                recEn.add("SEO advantage: your channel averages $yourAvgSeo/100 vs competitor's $compAvgSeo/100 — focus on stronger hooks and thumbnail contrast to capture clicks.")
                recSi.add("SEO වාසිය: ඔබේ ලකුණු $yourAvgSeo/100 (තරඟකරුගේ $compAvgSeo/100) — වඩා ආකර්ෂණීය hook සහ thumbnail මගින් views වැඩි කරගන්න.")
            }
        }
        if (topVideos.isNotEmpty()) {
            val best = topVideos.first()
            recEn.add("Study their #1 public video (${Formatters.formatCompactCount(best.viewCount)} views) and craft a fresher, more practical angle for your audience.")
            recSi.add("ඔවුන්ගේ වැඩිම views ලැබූ වීඩියෝව (${Formatters.formatCompactCount(best.viewCount)}) අධ්‍යයනය කර ඊට වඩා ප්‍රායෝගික කෝණයකින් වීඩියෝවක් සාදන්න.")
        }
        if (compAvgEng != null && yourAvgEng != null && compAvgEng > yourAvgEng + 0.5) {
            recEn.add("Competitor engagement (${String.format("%.2f", compAvgEng)}%) leads yours (${String.format("%.2f", yourAvgEng)}%). Add pinned comment questions & earlier CTAs.")
            recSi.add("තරඟකරුගේ සම්බන්ධතාව (${String.format("%.2f", compAvgEng)}%) ඔබේ (${String.format("%.2f", yourAvgEng)}%) ට වඩා වැඩිය. Pinned comment ප්‍රශ්න එක් කරන්න.")
        }
        if (recEn.isEmpty()) {
            recEn.add("Connect your own YouTube channel to unlock direct side-by-side SEO, views, and engagement benchmarks.")
            recSi.add("සෘජු SEO සහ සම්බන්ධතා සංසන්දනය සඳහා ඔබේ YouTube නාලිකාවද සම්බන්ධ කරන්න.")
        }

        return CompetitorComparisonResult(
            competitor = competitor,
            competitorAvgViewsPerVideo = compAvgViews,
            competitorAvgSeoScore = compAvgSeo,
            competitorAvgEngagementPercent = compAvgEng,
            yourAvgViewsPerVideo = yourAvgViews,
            yourAvgSeoScore = yourAvgSeo,
            yourAvgEngagementPercent = yourAvgEng,
            subscriberGap = subGap,
            contentGapKeywords = gapKeywords,
            topCompetitorVideos = topVideos,
            recommendationsEn = recEn,
            recommendationsSi = recSi,
        )
    }

    private fun tokenize(title: String): List<String> =
        title.lowercase()
            .split(Regex("[\\s|\\-–—:,.!?()\\[\\]/#]+"))
            .map { it.trim() }
            .filter { it.length >= 3 && it !in stopWords && !it.all(Char::isDigit) }
}
