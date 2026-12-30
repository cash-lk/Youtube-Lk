package com.example

import com.example.core.SecretConfig
import com.example.core.SecurityUtils
import com.example.data.CompetitorAnalyzer
import com.example.data.VideoSeoAnalyzer
import com.example.data.local.ConnectedChannelEntity
import com.example.data.local.YouTubeVideoEntity
import com.example.data.remote.ProxyChannelPayload
import com.example.data.remote.ProxyVideoPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnalyzerAndSecurityTest {

    @Test
    fun `password hashing verifies valid password and rejects wrong one`() {
        val salt = SecurityUtils.generateSaltBase64()
        val hash = SecurityUtils.hashSecret("Creator2026!", salt)
        assertTrue(SecurityUtils.verifySecret("Creator2026!", salt, hash))
        assertFalse(SecurityUtils.verifySecret("WrongPass123", salt, hash))
    }

    @Test
    fun `email and password validators enforce rules`() {
        assertTrue(SecurityUtils.isValidEmail("creator@youtubelk.lk"))
        assertFalse(SecurityUtils.isValidEmail("not-an-email"))
        assertTrue(SecurityUtils.isStrongPassword("SafePass99"))
        assertFalse(SecurityUtils.isStrongPassword("short1"))
        assertFalse(SecurityUtils.isStrongPassword("onlyletters"))
    }

    @Test
    fun `secret config treats placeholder URL as unconfigured`() {
        assertFalse(SecretConfig.isBackendConfigured)
        assertFalse(SecretConfig.isYouTubeApiConfigured)
        assertFalse(SecretConfig.isOAuthConfigured)
        assertFalse(SecretConfig.isPaymentConfigured)
        assertFalse(SecretConfig.isGeminiConfigured)
    }

    @Test
    fun `video seo analyzer scores strong video higher than empty draft`() {
        val strong = VideoSeoAnalyzer.analyzeDraft(
            videoId = "v_strong",
            title = "How to Grow a Sri Lanka Tech Channel Fast in 2026 (Guide)",
            description = "Learn the exact step-by-step Sri Lanka tech channel growth plan for 2026 using smartphone filming and SEO. " +
                "0:00 Intro\n1:15 Camera setup\n3:40 SEO titles\n\n" +
                "Subscribe and comment your niche below!\nhttps://example.com\n#YouTubeLK #SriLanka #TechTips #CreatorGrowth",
            thumbnailUrl = "https://img.youtube.com/vi/abc/hqdefault.jpg",
            viewCount = 10000,
            likeCount = 650,
            commentCount = 85,
            durationIso = "PT9M20S",
            scriptDraft = "Why do 90% of new channels stall? Today I show the exact system.\n\n[B-ROLL: analytics]\n\nComment below and subscribe!",
        )
        val weak = VideoSeoAnalyzer.analyzeDraft(
            videoId = "v_weak",
            title = "TEST VIDEO",
            description = "",
            viewCount = null,
            likeCount = null,
            commentCount = null,
        )
        assertTrue("Strong score (${strong.seoScore}) should exceed weak (${weak.seoScore})", strong.seoScore > weak.seoScore + 35)
        assertNotNull(strong.engagementRatePercent)
        assertNull(weak.engagementRatePercent)
        assertFalse("Sinhala hook feedback should interpolate length properly", strong.hookFeedbackSi.contains("\$firstLine.length"))
        assertTrue(weak.weakPointsEn.isNotEmpty())
        assertTrue(strong.scriptWordCount > 10)
    }

    @Test
    fun `channel audit computes aggregate stats without crashing on empty list`() {
        val emptySummary = VideoSeoAnalyzer.analyzeChannel(emptyList())
        assertEquals(0, emptySummary.totalAnalyzed)
        assertNull(emptySummary.avgEngagementRatePercent)

        val videos = listOf(
            YouTubeVideoEntity("u1", "id1", "UC1", "How to Edit Reels Fast 2026", "0:00 Intro #reels #editing", null, "2026-01-01", "PT55S", 5000, 300, 40, 1L),
            YouTubeVideoEntity("u1", "id2", "UC1", "vlog", "", null, "2026-01-02", "PT3M10S", 500, 5, 1, 1L),
        )
        val summary = VideoSeoAnalyzer.analyzeChannel(videos)
        assertEquals(2, summary.totalAnalyzed)
        assertEquals(5500L, summary.totalViews)
        assertEquals(2750L, summary.avgViewsPerVideo)
        assertEquals("id1", summary.topVideo?.videoId)
        assertEquals("id2", summary.weakestVideo?.videoId)
    }

    @Test
    fun `competitor analyzer finds real content gap keywords and handles hidden subscribers`() {
        val yourChannel = ConnectedChannelEntity(
            userId = "u1",
            channelId = "UC_YOURS",
            title = "My LK Tech",
            handle = "@mylktech",
            description = "",
            customUrl = "@mylktech",
            thumbnailUrl = null,
            country = "LK",
            publishedAt = null,
            subscriberCount = 1200,
            hiddenSubscriberCount = false,
            viewCount = 45000,
            videoCount = 20,
            uploadsPlaylistId = null,
            connectionMethod = "BACKEND_API",
            oauthAccessToken = null,
            lastSyncedAt = 1L,
        )
        val yourVideos = listOf(
            YouTubeVideoEntity("u1", "y1", "UC_YOURS", "Best Budget Phones Guide", "Desc #tech #phones", null, "2026-02-01", "PT8M", 2000, 100, 10, 1L),
        )
        val competitor = ProxyChannelPayload(
            channelId = "UC_COMP",
            title = "Rival Creator",
            handle = "@rival",
            description = "Tech reviews",
            thumbnailUrl = null,
            country = "LK",
            publishedAt = null,
            subscriberCount = null,
            hiddenSubscriberCount = true,
            viewCount = 500000,
            videoCount = 50,
            videos = listOf(
                ProxyVideoPayload("c1", "Drone Review Camera Comparison", "0:00 Start #drone #camera", null, "2026-02-10", "PT10M", 15000, 900, 120),
                ProxyVideoPayload("c2", "Drone Cinematography Tips", "0:00 Start #drone", null, "2026-02-15", "PT9M", 8000, 400, 50),
            ),
        )

        val result = CompetitorAnalyzer.compare(competitor, yourChannel, yourVideos)
        assertNull("Hidden competitor subscriber count must yield null gap", result.subscriberGap)
        assertTrue("Expected 'drone' in content gap keywords", result.contentGapKeywords.contains("drone"))
        assertEquals("c1", result.topCompetitorVideos.first().videoId)
        assertEquals(11500L, result.competitorAvgViewsPerVideo)
        assertTrue(result.recommendationsEn.isNotEmpty())
        assertTrue(result.recommendationsSi.isNotEmpty())
    }
}
