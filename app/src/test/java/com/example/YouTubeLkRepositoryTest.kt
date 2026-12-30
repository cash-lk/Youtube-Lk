package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiToolCatalog
import com.example.data.AuthResult
import com.example.data.PendingFirebaseAiRepository
import com.example.data.ResetRequestResult
import com.example.data.YouTubeLkRepository
import com.example.data.local.AppDatabase
import com.example.data.local.ConnectedChannelEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.YouTubeVideoEntity
import com.example.data.remote.ApiResult
import com.example.data.remote.BackendProxyClient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YouTubeLkRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var prefs: PreferencesStore
    private lateinit var repo: YouTubeLkRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesStore(context)
        repo = YouTubeLkRepository(
            db = db,
            prefs = prefs,
            backendProxy = BackendProxyClient(),
            aiRepository = PendingFirebaseAiRepository(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `sole owner initialization permanently disables public registration`() = runTest {
        repo.ensureDefaults()
        prefs.resetLoginLockout()
        assertFalse(repo.hasOwnerAccount())

        // First initialization creates the private owner with full ADMIN + PREMIUM OWNER access
        val reg = repo.registerUser("Kasun Perera", "owner@youtubelk.lk", "StrongPass1", "en")
        assertTrue(reg is AuthResult.Success)
        val owner = (reg as AuthResult.Success).user
        assertEquals("ADMIN", owner.role)
        assertEquals("PREMIUM", owner.plan)
        assertEquals("OWNER", owner.billingCycle)
        assertEquals("ACTIVE", owner.subscriptionStatus)
        assertTrue(repo.hasOwnerAccount())

        // Any second account attempt must be permanently rejected
        val secondAttempt = repo.registerUser("Other User", "stranger@example.com", "StrongPass2", "en")
        assertTrue(secondAttempt is AuthResult.Failure)
        assertTrue(
            (secondAttempt as AuthResult.Failure).message.contains("disabled", ignoreCase = true),
        )

        // Password recovery works end to end
        repo.logout(owner)
        val resetReq = repo.requestPasswordReset("owner@youtubelk.lk")
        assertTrue(resetReq is ResetRequestResult.Created)
        val code = (resetReq as ResetRequestResult.Created).recoveryCode
        assertTrue(repo.applyPasswordReset("owner@youtubelk.lk", "000000", "NewPass2026") is AuthResult.Failure)
        assertTrue(repo.applyPasswordReset("owner@youtubelk.lk", code, "NewPass2026") is AuthResult.Success)
        assertTrue(repo.login("owner@youtubelk.lk", "NewPass2026") is AuthResult.Success)
    }

    @Test
    fun `brute force lockout blocks owner login after five failed attempts and clears on reset`() = runTest {
        repo.ensureDefaults()
        prefs.resetLoginLockout()
        val owner = (repo.registerUser("Owner One", "vault@youtubelk.lk", "VaultPass1", "en") as AuthResult.Success).user
        repo.logout(owner)

        repeat(4) {
            val fail = repo.login("vault@youtubelk.lk", "WrongPass99")
            assertTrue(fail is AuthResult.Failure)
        }
        val fifthFail = repo.login("vault@youtubelk.lk", "WrongPass99")
        assertTrue(fifthFail is AuthResult.Failure)
        assertTrue((fifthFail as AuthResult.Failure).message.contains("locked", ignoreCase = true))

        // Even the correct password must be blocked while locked out
        val blockedEvenCorrect = repo.login("vault@youtubelk.lk", "VaultPass1")
        assertTrue(blockedEvenCorrect is AuthResult.Failure)
        assertTrue((blockedEvenCorrect as AuthResult.Failure).message.contains("locked", ignoreCase = true))

        // Recovery flow resets lockout cleanly
        val code = (repo.requestPasswordReset("vault@youtubelk.lk") as ResetRequestResult.Created).recoveryCode
        assertTrue(repo.applyPasswordReset("vault@youtubelk.lk", code, "VaultPass2") is AuthResult.Success)
        assertTrue(repo.login("vault@youtubelk.lk", "VaultPass2") is AuthResult.Success)
    }

    @Test
    fun `multiple YouTube channels coexist and disconnect independently`() = runTest {
        repo.ensureDefaults()
        prefs.resetLoginLockout()
        val owner = (repo.registerUser("Multi Creator", "multi@youtubelk.lk", "MultiPass1", "en") as AuthResult.Success).user

        val ch1 = ConnectedChannelEntity(
            userId = owner.id,
            channelId = "UC_CHANNEL_1",
            title = "Channel One",
            handle = "@channelone",
            description = "Primary channel",
            customUrl = "@channelone",
            thumbnailUrl = null,
            country = "LK",
            publishedAt = "2020-01-01T00:00:00Z",
            subscriberCount = 1000L,
            hiddenSubscriberCount = false,
            viewCount = 50000L,
            videoCount = 10L,
            uploadsPlaylistId = null,
            connectionMethod = "BACKEND_API",
            oauthAccessToken = null,
            lastSyncedAt = 1000L,
        )
        val ch2 = ch1.copy(
            channelId = "UC_CHANNEL_2",
            title = "Channel Two",
            handle = "@channeltwo",
            lastSyncedAt = 2000L,
        )
        db.channelDao().upsertChannel(ch1)
        db.channelDao().upsertChannel(ch2)
        db.channelDao().upsertVideos(
            listOf(
                YouTubeVideoEntity(owner.id, "vid1", "UC_CHANNEL_1", "Video One", "", null, "2025-01-01", "PT5M", 100, 10, 2, 1000L),
                YouTubeVideoEntity(owner.id, "vid2", "UC_CHANNEL_2", "Video Two", "", null, "2025-01-02", "PT6M", 200, 20, 4, 2000L),
            ),
        )

        assertEquals(2, repo.observeChannels(owner.id).first().size)
        assertEquals(2, repo.observeVideos(owner.id).first().size)

        // Removing channel 1 must preserve channel 2 and its video
        repo.disconnectChannelById(owner, "UC_CHANNEL_1")
        val remainingChannels = repo.observeChannels(owner.id).first()
        assertEquals(1, remainingChannels.size)
        assertEquals("UC_CHANNEL_2", remainingChannels.first().channelId)
        val remainingVideos = repo.observeVideos(owner.id).first()
        assertEquals(1, remainingVideos.size)
        assertEquals("vid2", remainingVideos.first().videoId)
    }

    @Test
    fun `owner unlocks all AI tools including premium tools without paywall and honestly reports NotConfigured`() = runTest {
        repo.ensureDefaults()
        prefs.resetLoginLockout()
        val owner = (repo.registerUser("Studio Owner", "studio@youtubelk.lk", "StudioPass1", "si") as AuthResult.Success).user

        val premiumTools = AiToolCatalog.allTools.filter { it.isPremiumOnly }
        assertTrue("Expected premium AI tools in catalog", premiumTools.isNotEmpty())
        for (tool in premiumTools) {
            val res = repo.runAiTool(owner, tool, "Sri Lanka tech review", "en")
            // Must NOT be blocked by paywall Error — must honestly reach NotConfigured when backend/Firebase absent
            assertTrue("Expected NotConfigured (no paywall) for ${tool.id}, got $res", res is ApiResult.NotConfigured)
        }

        // Competitor & private analytics still never invent data
        assertTrue(repo.fetchPublicCompetitorChannel("@example") is ApiResult.NotConfigured)
        assertTrue(repo.fetchPrivateAnalytics("abc123") is ApiResult.NotConfigured)

        // Content planner CRUD works for owner
        repo.addContentPlan(owner, "Colombo Tech Tour", "Walkthrough", "LONG", 1700000000000L, "B-roll list")
        val plans = repo.observeContentPlans(owner.id).first()
        assertEquals(1, plans.size)
        repo.deleteContentPlan(owner.id, plans.first().id)
        assertTrue(repo.observeContentPlans(owner.id).first().isEmpty())
    }

    @Test
    fun `backend url validation and offline resilience prevent dns crashes`() = runTest {
        com.example.core.SecretConfig.setRuntimeBackendUrl(null)
        assertEquals("", com.example.core.SecretConfig.cleanHttpsUrl("MY_BACKEND_BASE_URL"))
        assertEquals("", com.example.core.SecretConfig.cleanHttpsUrl("http://insecure.example.com"))
        assertEquals("", com.example.core.SecretConfig.cleanHttpsUrl("https://localhost"))
        assertEquals("", com.example.core.SecretConfig.cleanHttpsUrl("https://your-backend-host.example"))
        assertEquals(
            "https://youtubelk-backend.onrender.com",
            com.example.core.SecretConfig.cleanHttpsUrl("https://youtubelk-backend.onrender.com/"),
        )

        // Blank/placeholder health check returns honest NotConfigured
        val notCfg = repo.checkBackendHealth("MY_BACKEND_BASE_URL")
        assertTrue(notCfg is ApiResult.NotConfigured)

        // Runtime override persists in DataStore and resets cleanly back to Offline Mode
        val saved = repo.saveCustomBackendUrl("https://youtubelk-backend.onrender.com/")
        assertTrue(saved is ApiResult.Success)
        assertEquals("https://youtubelk-backend.onrender.com", com.example.core.SecretConfig.backendBaseUrl)

        repo.clearCustomBackendUrl()
        assertEquals("", com.example.core.SecretConfig.backendBaseUrl)
    }
}
