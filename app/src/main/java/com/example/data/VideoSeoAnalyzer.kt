package com.example.data

import com.example.core.Formatters
import com.example.data.local.YouTubeVideoEntity
import kotlin.math.roundToInt

data class ScoreBreakdown(
    val titleScore: Int,         // max 25
    val descriptionScore: Int,   // max 25
    val keywordTagScore: Int,    // max 15
    val engagementScore: Int,    // max 20 (scales honestly if likes/comments unavailable)
    val packagingScore: Int,     // max 15
) {
    val total: Int get() = (titleScore + descriptionScore + keywordTagScore + engagementScore + packagingScore).coerceIn(0, 100)
}

data class VideoAuditResult(
    val videoId: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String?,
    val viewCount: Long?,
    val likeCount: Long?,
    val commentCount: Long?,
    val durationIso: String?,
    val publishedAt: String?,
    val seoScore: Int,
    val grade: String,
    val breakdown: ScoreBreakdown,
    val engagementRatePercent: Double?,
    val extractedTitleKeywords: List<String>,
    val missingKeywordsInDescription: List<String>,
    val detectedHashtags: List<String>,
    val weakPointsEn: List<String>,
    val weakPointsSi: List<String>,
    val suggestionsEn: List<String>,
    val suggestionsSi: List<String>,
    val hookFeedbackEn: String,
    val hookFeedbackSi: String,
    val thumbnailFeedbackEn: String,
    val thumbnailFeedbackSi: String,
    val scriptWordCount: Int,
    val estimatedReadMinutes: Double,
    val scriptFeedbackEn: List<String>,
    val scriptFeedbackSi: List<String>,
) {
    fun weakPoints(isSinhala: Boolean): List<String> = if (isSinhala) weakPointsSi else weakPointsEn
    fun suggestions(isSinhala: Boolean): List<String> = if (isSinhala) suggestionsSi else suggestionsEn
    fun hookFeedback(isSinhala: Boolean): String = if (isSinhala) hookFeedbackSi else hookFeedbackEn
    fun thumbnailFeedback(isSinhala: Boolean): String = if (isSinhala) thumbnailFeedbackSi else thumbnailFeedbackEn
    fun scriptFeedback(isSinhala: Boolean): List<String> = if (isSinhala) scriptFeedbackSi else scriptFeedbackEn
}

data class ChannelAuditSummary(
    val totalAnalyzed: Int,
    val averageSeoScore: Int,
    val grade: String,
    val totalViews: Long,
    val avgViewsPerVideo: Long,
    val avgEngagementRatePercent: Double?,
    val topVideo: VideoAuditResult?,
    val weakestVideo: VideoAuditResult?,
    val recurringWeakPointsEn: List<Pair<String, Int>>,
    val recurringWeakPointsSi: List<Pair<String, Int>>,
    val growthOpportunitiesEn: List<String>,
    val growthOpportunitiesSi: List<String>,
    val perVideoResults: List<VideoAuditResult>,
)

/**
 * Deterministic real-data SEO, metadata, engagement, and script pacing analyzer.
 * Computes scores strictly from actual YouTube metadata/counts or user-entered drafts.
 * Never fabricates retention, watch time, CTR, or private Analytics metrics.
 */
object VideoSeoAnalyzer {

    private val stopWords = setOf(
        "the", "and", "for", "with", "that", "this", "from", "your", "into", "about",
        "how", "what", "when", "where", "which", "will", "have", "has", "are", "was",
        "you", "our", "out", "new", "all", "can", "not", "but", "more", "very", "just",
    )

    private val powerWords = listOf(
        "how", "why", "best", "top", "guide", "tutorial", "secret", "mistake", "fast",
        "easy", "real", "truth", "review", "tips", "vs", "ultimate", "step", "2025", "2026",
        "2027", "කෙසේද", "හොඳම", "රහස්", "වැරදි", "ඉක්මන්", "විස්තර", "සිංහල",
    )

    private val ctaTokens = listOf(
        "subscribe", "comment", "like", "share", "follow", "join", "bell", "playlist",
        "සබ්ස්ක්‍රයිබ්", "අදහස්", "කැමති", "බෙදාගන්න",
    )

    fun analyzeVideo(
        video: YouTubeVideoEntity,
        scriptDraft: String = "",
    ): VideoAuditResult = analyzeDraft(
        videoId = video.videoId,
        title = video.title,
        description = video.description,
        thumbnailUrl = video.thumbnailUrl,
        viewCount = video.viewCount,
        likeCount = video.likeCount,
        commentCount = video.commentCount,
        durationIso = video.durationIso,
        publishedAt = video.publishedAt,
        scriptDraft = scriptDraft,
    )

    fun analyzeDraft(
        videoId: String = "draft",
        title: String,
        description: String,
        thumbnailUrl: String? = null,
        viewCount: Long? = null,
        likeCount: Long? = null,
        commentCount: Long? = null,
        durationIso: String? = null,
        publishedAt: String? = null,
        scriptDraft: String = "",
    ): VideoAuditResult {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        val lowerTitle = cleanTitle.lowercase()
        val lowerDesc = cleanDesc.lowercase()

        val weakEn = mutableListOf<String>()
        val weakSi = mutableListOf<String>()
        val sugEn = mutableListOf<String>()
        val sugSi = mutableListOf<String>()

        // 1. TITLE SCORE (max 25)
        var titleScore = 0
        val titleLen = cleanTitle.length
        when {
            titleLen in 40..70 -> titleScore += 10
            titleLen in 25..39 || titleLen in 71..85 -> {
                titleScore += 6
                weakEn.add("Title length ($titleLen chars) is outside the 40–70 char mobile display sweet spot.")
                weakSi.add("මාතෘකාවේ දිග ($titleLen අක්ෂර) ජංගම තිරයට සුදුසු 40–70 පරාසයෙන් පිටත පවතී.")
            }
            titleLen == 0 -> {
                weakEn.add("Video title is empty.")
                weakSi.add("වීඩියෝ මාතෘකාව හිස්ව පවතී.")
            }
            else -> {
                titleScore += 3
                weakEn.add("Title is ${if (titleLen < 25) "too short" else "too long"} ($titleLen chars) and may hurt CTR.")
                weakSi.add("මාතෘකාව ${if (titleLen < 25) "ඉතා කෙටිය" else "ඉතා දිගුය"} ($titleLen අක්ෂර).")
            }
        }
        val hasPowerWord = powerWords.any { lowerTitle.contains(it) }
        if (hasPowerWord) {
            titleScore += 6
        } else {
            sugEn.add("Add a curiosity or value word (e.g., 'How', 'Guide', 'Mistakes', or Sinhala hook word) to raise CTR.")
            sugSi.add("වැඩි නැරඹුම් සඳහා ආකර්ෂණීය වචනයක් ('කෙසේද', 'වැරදි', 'හොඳම', 'Guide') මාතෘකාවට එක් කරන්න.")
        }
        val hasNumber = cleanTitle.any { it.isDigit() }
        if (hasNumber) {
            titleScore += 4
        } else {
            sugEn.add("Test adding a specific number, year, or result metric in the title for stronger clarity.")
            sugSi.add("වඩා පැහැදිලි බවක් සඳහා මාතෘකාවට ඉලක්කමක් හෝ වර්ෂය එක් කර උත්සාහ කරන්න.")
        }
        val upperLetters = cleanTitle.count { it.isUpperCase() }
        val totalLetters = cleanTitle.count { it.isLetter() }.coerceAtLeast(1)
        val capsRatio = upperLetters.toDouble() / totalLetters.toDouble()
        if (capsRatio <= 0.55) {
            titleScore += 5
        } else {
            weakEn.add("Excessive ALL-CAPS in title can look spammy and reduce viewer trust.")
            weakSi.add("මාතෘකාවේ අනවශ්‍ය ලෙස ALL-CAPS භාවිතය නරඹන්නන්ගේ විශ්වාසය අඩු කරයි.")
        }

        // 2. DESCRIPTION SCORE (max 25)
        var descScore = 0
        when {
            cleanDesc.length >= 250 -> descScore += 10
            cleanDesc.length >= 120 -> {
                descScore += 6
                weakEn.add("Description is short (${cleanDesc.length} chars). Aim for 250+ chars for richer search indexing.")
                weakSi.add("විස්තරය කෙටිය (${cleanDesc.length} අක්ෂර). වඩා හොඳ SEO සඳහා අක්ෂර 250+ ලියන්න.")
            }
            cleanDesc.isEmpty() -> {
                weakEn.add("Description is missing completely — major SEO loss.")
                weakSi.add("වීඩියෝ විස්තරය හිස්ව පවතී — මෙය විශාල SEO දුර්වලතාවකි.")
            }
            else -> {
                descScore += 3
                weakEn.add("Description is very thin (${cleanDesc.length} chars).")
                weakSi.add("විස්තරය ඉතා කෙටිය (${cleanDesc.length} අක්ෂර).")
            }
        }
        val hasChapters = Regex("\\b\\d{1,2}:\\d{2}\\b").containsMatchIn(cleanDesc)
        if (hasChapters) {
            descScore += 6
        } else {
            weakEn.add("No timestamp chapters (e.g., 0:00 Intro) found in description.")
            weakSi.add("විස්තරයේ වේලා සටහන් (chapters - උදා: 0:00 Intro) අඩංගු නොවේ.")
            sugEn.add("Add timestamp chapters starting with 0:00 to unlock Google Key Moments & better navigation.")
            sugSi.add("Google සෙවුම් වල Key Moments ලබාගැනීමට 0:00 සිට timestamp chapters එක් කරන්න.")
        }
        val hasCta = ctaTokens.any { lowerDesc.contains(it) }
        if (hasCta) {
            descScore += 5
        } else {
            sugEn.add("Add a clear engagement CTA (ask a specific question for comments + subscribe invite).")
            sugSi.add("අදහස් දැක්වීමට ප්‍රශ්නයක් සහ subscribe ආරාධනාවක් විස්තරයට එක් කරන්න.")
        }
        val hasLinksOrSocial = lowerDesc.contains("https://") || lowerDesc.contains("http://")
        if (hasLinksOrSocial) descScore += 4

        // 3. KEYWORDS & HASHTAGS SCORE (max 15)
        val titleKeywords = cleanTitle
            .split(Regex("[\\s|\\-–—:,.!?()\\[\\]/]+"))
            .map { it.trim().lowercase() }
            .filter { it.length >= 3 && it !in stopWords && !it.startsWith("#") }
            .distinct()
            .take(8)
        val missingKeywords = titleKeywords.filter { kw -> !lowerDesc.contains(kw) }
        val hashtags = Regex("#[\\p{L}\\p{N}_]+").findAll(cleanDesc).map { it.value }.distinct().toList()

        var kwScore = 0
        if (titleKeywords.isNotEmpty()) {
            val coveredRatio = (titleKeywords.size - missingKeywords.size).toDouble() / titleKeywords.size.toDouble()
            kwScore += (coveredRatio * 8.0).roundToInt()
            if (missingKeywords.isNotEmpty()) {
                weakEn.add("Title keywords missing from description: ${missingKeywords.take(4).joinToString(", ")}.")
                weakSi.add("විස්තරයේ අඩු මාතෘකා මූල පද: ${missingKeywords.take(4).joinToString(", ")}.")
            }
        }
        when (hashtags.size) {
            in 2..5 -> kwScore += 7
            1 -> {
                kwScore += 4
                sugEn.add("Include 3–5 targeted hashtags (broad + niche + Sri Lanka discovery).")
                sugSi.add("හෑෂ්ටැග් 3–5ක් එක් කරන්න (පුළුල් + නීෂ් + ශ්‍රී ලංකා සෙවුම්).")
            }
            0 -> {
                weakEn.add("No hashtags found in description.")
                weakSi.add("විස්තරයේ හෑෂ්ටැග් (#) කිසිවක් නොමැත.")
            }
            in 6..15 -> kwScore += 5
            else -> {
                kwScore += 2
                weakEn.add("Too many hashtags (${hashtags.size}). YouTube ignores all hashtags if more than 15 are added.")
                weakSi.add("හෑෂ්ටැග් ගණන ඉතා වැඩිය (${hashtags.size}). 15කට වඩා වැඩි නම් YouTube ඒවා නොසලකා හරී.")
            }
        }

        // 4. REAL ENGAGEMENT SCORE (max 20) — never invents missing counts
        var engagementRate: Double? = null
        val engagementScore = if (viewCount != null && viewCount > 0L && (likeCount != null || commentCount != null)) {
            val interactions = (likeCount ?: 0L) + (commentCount ?: 0L)
            val rate = (interactions.toDouble() / viewCount.toDouble()) * 100.0
            engagementRate = rate
            when {
                rate >= 6.0 -> 20
                rate >= 3.5 -> 16
                rate >= 1.8 -> 11
                else -> {
                    weakEn.add("Engagement rate is ${String.format("%.2f", rate)}% — opportunity to improve hooks & comment prompts.")
                    weakSi.add("සම්බන්ධතා අනුපාතය ${String.format("%.2f", rate)}% — ආරම්භක hook සහ ප්‍රශ්න වැඩිදියුණු කළ හැක.")
                    sugEn.add("Pin a thought-provoking question in the comments immediately after publishing.")
                    sugSi.add("වීඩියෝව දැමූ වහාම නරඹන්නන්ගෙන් අදහස් අසන ප්‍රශ්නයක් pin comment එකක් ලෙස දමන්න.")
                    6
                }
            }
        } else {
            // Neutral baseline when API data is absent (e.g., draft or hidden counts)
            10
        }

        // 5. PACKAGING & FORMAT SCORE (max 15)
        var packagingScore = 0
        val thumbFeedbackEn: String
        val thumbFeedbackSi: String
        if (!thumbnailUrl.isNullOrBlank()) {
            packagingScore += 9
            thumbFeedbackEn = "Thumbnail image detected from YouTube. Ensure 16:9 high contrast, ≤3 bold words, one focal face/subject, and clear mobile legibility."
            thumbFeedbackSi = "YouTube සිඟිති රූපය හඳුනාගත්තා. ඉහළ වර්ණ ප්‍රතිවිරෝධය, කෙටි වචන 3ක් හෝ අඩු, සහ පැහැදිලි ප්‍රධාන රූපයක් තහවුරු කරන්න."
        } else {
            packagingScore += 3
            weakEn.add("No connected thumbnail URL available for visual inspection.")
            weakSi.add("පරීක්ෂා කිරීමට සිඟිති රූපයක් ලබාගත නොහැක.")
            thumbFeedbackEn = "Upload a custom 1280×720 (16:9) thumbnail with high subject/background contrast and minimal text."
            thumbFeedbackSi = "1280×720 (16:9) ප්‍රමාණයේ, පැහැදිලි ප්‍රතිවිරෝධයක් ඇති කෙටි වචන සහිත සිඟිති රූපයක් උඩුගත කරන්න."
        }
        val durationSec = parseDurationSeconds(durationIso)
        if (durationSec != null) {
            if (durationSec in 1..60 || durationSec >= 480) {
                packagingScore += 6
            } else {
                packagingScore += 4
                sugEn.add("Consider testing tighter Shorts (≤60s) or deeper 8+ min mid-roll-eligible formats.")
                sugSi.add("තත්පර 60ට අඩු Shorts හෝ මිනිත්තු 8ට වැඩි දිගු වීඩියෝ ආකෘති උත්සාහ කරන්න.")
            }
        } else {
            packagingScore += 4
        }

        // Hook feedback (based on first 140 chars of description / title promise)
        val firstLine = cleanDesc.lineSequence().firstOrNull()?.trim().orEmpty()
        val hookFeedbackEn = if (firstLine.length in 30..160) {
            "Opening line (${firstLine.length} chars) reinforces your video promise well. Open the spoken video directly inside the result — skip long logo intros."
        } else {
            "Strengthen your first 2 lines so viewers instantly understand the payoff before clicking 'Show more', and mirror that hook in the first 5 seconds of video."
        }
        val hookFeedbackSi = if (firstLine.length in 30..160) {
            "පළමු විස්තර පේළිය (${firstLine.length} අක්ෂර) හොඳින් පෙනේ. වීඩියෝවේ පළමු තත්පර 5 තුළ කෙලින්ම ප්‍රතිඵලය පෙන්වන්න — දිගු intro මගහරින්න."
        } else {
            "පළමු පේළි 2 ශක්තිමත් කරන්න; නරඹන්නාට වීඩියෝවෙන් ලැබෙන ප්‍රතිලාභය ක්ෂණිකව පෙන්වන්න."
        }

        // Script draft analysis (real structural audit — never fake AI!)
        val scriptWords = scriptDraft.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val wordCount = scriptWords.size
        val readMinutes = wordCount / 140.0
        val scriptEn = mutableListOf<String>()
        val scriptSi = mutableListOf<String>()
        if (wordCount > 0) {
            val opening = scriptDraft.take(180).lowercase()
            val hasQuestionHook = opening.contains("?") || opening.contains("how") || opening.contains("why") || opening.contains("කෙසේද")
            if (!hasQuestionHook) {
                scriptEn.add("Opening lacks a clear curiosity question or payoff promise in the first ~10 seconds.")
                scriptSi.add("මුල් තත්පර 10 තුළ කුතුහලය දනවන ප්‍රශ්නයක් හෝ පැහැදිලි පොරොන්දුවක් අඩුය.")
            }
            if (wordCount > 350 && !scriptDraft.contains("[") && !scriptDraft.contains("\n\n")) {
                scriptEn.add("Long block of script detected — break into segments with B-roll/pattern interrupts every 30–45s.")
                scriptSi.add("පිටපත එකම දිගු කොටසක් ලෙස පවතී — තත්පර 30–45කට වරක් B-roll/වෙනස්කම් එක් කරන්න.")
            }
            if (!ctaTokens.any { scriptDraft.lowercase().contains(it) }) {
                scriptEn.add("No spoken subscribe/comment CTA detected inside the script draft.")
                scriptSi.add("පිටපත තුළ අදහස්/subscribe ආරාධනාවක් හඳුනාගත්තේ නැත.")
            }
            if (scriptEn.isEmpty()) {
                scriptEn.add("Strong structural pacing (~${String.format("%.1f", readMinutes)} min read). Add concrete visual cues for retention.")
                scriptSi.add("හොඳ ව්‍යුහයක් (මිනිත්තු ~${String.format("%.1f", readMinutes)}). දෘශ්‍ය ඉඟි එක් කිරීමෙන් නැරඹුම් කාලය වැඩි කරගන්න.")
            }
        }

        val breakdown = ScoreBreakdown(
            titleScore = titleScore.coerceIn(0, 25),
            descriptionScore = descScore.coerceIn(0, 25),
            keywordTagScore = kwScore.coerceIn(0, 15),
            engagementScore = engagementScore.coerceIn(0, 20),
            packagingScore = packagingScore.coerceIn(0, 15),
        )
        val total = breakdown.total

        return VideoAuditResult(
            videoId = videoId,
            title = cleanTitle.ifBlank { "Untitled Video" },
            description = cleanDesc,
            thumbnailUrl = thumbnailUrl,
            viewCount = viewCount,
            likeCount = likeCount,
            commentCount = commentCount,
            durationIso = durationIso,
            publishedAt = publishedAt,
            seoScore = total,
            grade = gradeForScore(total),
            breakdown = breakdown,
            engagementRatePercent = engagementRate,
            extractedTitleKeywords = titleKeywords,
            missingKeywordsInDescription = missingKeywords,
            detectedHashtags = hashtags,
            weakPointsEn = weakEn,
            weakPointsSi = weakSi,
            suggestionsEn = sugEn,
            suggestionsSi = sugSi,
            hookFeedbackEn = hookFeedbackEn,
            hookFeedbackSi = hookFeedbackSi,
            thumbnailFeedbackEn = thumbFeedbackEn,
            thumbnailFeedbackSi = thumbFeedbackSi,
            scriptWordCount = wordCount,
            estimatedReadMinutes = readMinutes,
            scriptFeedbackEn = scriptEn,
            scriptFeedbackSi = scriptSi,
        )
    }

    fun analyzeChannel(videos: List<YouTubeVideoEntity>): ChannelAuditSummary {
        val audits = videos.map { analyzeVideo(it) }
        if (audits.isEmpty()) {
            return ChannelAuditSummary(
                totalAnalyzed = 0,
                averageSeoScore = 0,
                grade = "—",
                totalViews = 0L,
                avgViewsPerVideo = 0L,
                avgEngagementRatePercent = null,
                topVideo = null,
                weakestVideo = null,
                recurringWeakPointsEn = emptyList(),
                recurringWeakPointsSi = emptyList(),
                growthOpportunitiesEn = listOf("Connect your real YouTube channel to run a full-channel SEO audit."),
                growthOpportunitiesSi = listOf("සම්පූර්ණ නාලිකා SEO විශ්ලේෂණයක් සඳහා ඔබේ YouTube නාලිකාව සම්බන්ධ කරන්න."),
                perVideoResults = emptyList(),
            )
        }
        val avgSeo = audits.map { it.seoScore }.average().roundToInt()
        val totalViews = audits.sumOf { it.viewCount ?: 0L }
        val avgViews = totalViews / audits.size
        val engagementRates = audits.mapNotNull { it.engagementRatePercent }
        val avgEng = if (engagementRates.isNotEmpty()) engagementRates.average() else null

        val weakCountEn = mutableMapOf<String, Int>()
        val weakCountSi = mutableMapOf<String, Int>()
        audits.forEach { a ->
            a.weakPointsEn.forEach { w -> weakCountEn[w.substringBefore(" (").substringBefore(":")] = (weakCountEn[w.substringBefore(" (").substringBefore(":")] ?: 0) + 1 }
            a.weakPointsSi.forEach { w -> weakCountSi[w.substringBefore(" (").substringBefore(":")] = (weakCountSi[w.substringBefore(" (").substringBefore(":")] ?: 0) + 1 }
        }

        val opportunitiesEn = buildList {
            val missingChapters = audits.count { !Regex("\\b\\d{1,2}:\\d{2}\\b").containsMatchIn(it.description) }
            if (missingChapters > 0) add("Add timestamp chapters to $missingChapters/${audits.size} videos to boost search snippets.")
            val noHashtags = audits.count { it.detectedHashtags.isEmpty() }
            if (noHashtags > 0) add("Add 3–5 targeted hashtags to $noHashtags/${audits.size} videos for Shorts & topic discovery.")
            val lowSeo = audits.count { it.seoScore < 65 }
            if (lowSeo > 0) add("Prioritize refreshing titles & descriptions on the $lowSeo video(s) scoring below 65.")
            add("Connect YouTube Analytics API (yt-analytics.readonly) via backend for private watch-time & retention curves.")
        }
        val opportunitiesSi = buildList {
            val missingChapters = audits.count { !Regex("\\b\\d{1,2}:\\d{2}\\b").containsMatchIn(it.description) }
            if (missingChapters > 0) add("වීඩියෝ $missingChapters/${audits.size} කට වේලා සටහන් (chapters) එක් කරන්න.")
            val noHashtags = audits.count { it.detectedHashtags.isEmpty() }
            if (noHashtags > 0) add("වීඩියෝ $noHashtags/${audits.size} කට හෑෂ්ටැග් 3–5ක් එක් කරන්න.")
            val lowSeo = audits.count { it.seoScore < 65 }
            if (lowSeo > 0) add("ලකුණු 65ට අඩු වීඩියෝ $lowSeo හි මාතෘකා සහ විස්තර මුලින්ම යාවත්කාලීන කරන්න.")
            add("පෞද්ගලික watch-time සහ retention දත්ත සඳහා YouTube Analytics API සම්බන්ධ කරන්න.")
        }

        return ChannelAuditSummary(
            totalAnalyzed = audits.size,
            averageSeoScore = avgSeo,
            grade = gradeForScore(avgSeo),
            totalViews = totalViews,
            avgViewsPerVideo = avgViews,
            avgEngagementRatePercent = avgEng,
            topVideo = audits.maxByOrNull { it.viewCount ?: 0L },
            weakestVideo = audits.minByOrNull { it.seoScore },
            recurringWeakPointsEn = weakCountEn.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value },
            recurringWeakPointsSi = weakCountSi.entries.sortedByDescending { it.value }.take(5).map { it.key to it.value },
            growthOpportunitiesEn = opportunitiesEn,
            growthOpportunitiesSi = opportunitiesSi,
            perVideoResults = audits,
        )
    }

    fun formatCopyAllReport(audit: VideoAuditResult, aiUpgrade: String? = null): String = buildString {
        appendLine("YouTube LK — SEO Audit Report")
        appendLine("Title: ${audit.title}")
        appendLine("SEO Score: ${audit.seoScore}/100 (${audit.grade})")
        appendLine("Views: ${Formatters.formatExactCount(audit.viewCount)} | Likes: ${Formatters.formatExactCount(audit.likeCount)} | Comments: ${Formatters.formatExactCount(audit.commentCount)}")
        if (audit.missingKeywordsInDescription.isNotEmpty()) {
            appendLine("Missing Keywords: ${audit.missingKeywordsInDescription.joinToString(", ")}")
        }
        if (audit.weakPointsEn.isNotEmpty()) {
            appendLine("\nWeak Points:")
            audit.weakPointsEn.forEach { appendLine("- $it") }
        }
        if (audit.suggestionsEn.isNotEmpty()) {
            appendLine("\nSuggestions:")
            audit.suggestionsEn.forEach { appendLine("- $it") }
        }
        if (!aiUpgrade.isNullOrBlank()) {
            appendLine("\nAI Optimization Pack:")
            appendLine(aiUpgrade)
        }
    }

    private fun gradeForScore(score: Int): String = when {
        score >= 90 -> "A+"
        score >= 80 -> "A"
        score >= 70 -> "B"
        score >= 55 -> "C"
        else -> "D"
    }

    private fun parseDurationSeconds(iso: String?): Int? {
        if (iso.isNullOrBlank()) return null
        val match = Regex("^PT(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?$").matchEntire(iso) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: 0
        val m = match.groupValues[2].toIntOrNull() ?: 0
        val s = match.groupValues[3].toIntOrNull() ?: 0
        return h * 3600 + m * 60 + s
    }
}
