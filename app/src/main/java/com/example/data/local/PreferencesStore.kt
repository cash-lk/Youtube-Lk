package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "youtubelk_prefs")

data class AppPrefs(
    val activeUserId: String? = null,
    val activeChannelId: String? = null,
    val languageCode: String = "en",
    val darkTheme: Boolean = true,
    val customBackendUrl: String? = null,
    val ownerAccessToken: String? = null,
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val ACTIVE_CHANNEL_ID = stringPreferencesKey("active_channel_id")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val OAUTH_VERIFIER = stringPreferencesKey("oauth_verifier")
        val OAUTH_STATE = stringPreferencesKey("oauth_state")
        val FAILED_LOGIN_COUNT = intPreferencesKey("failed_login_count")
        val LOCKOUT_UNTIL_MILLIS = longPreferencesKey("lockout_until_millis")
        val CUSTOM_BACKEND_URL = stringPreferencesKey("custom_backend_url")
        val OWNER_ACCESS_TOKEN = stringPreferencesKey("owner_access_token")
    }

    val prefsFlow: Flow<AppPrefs> = context.dataStore.data.map { prefs ->
        AppPrefs(
            activeUserId = prefs[Keys.ACTIVE_USER_ID]?.takeIf { it.isNotBlank() },
            activeChannelId = prefs[Keys.ACTIVE_CHANNEL_ID]?.takeIf { it.isNotBlank() },
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            customBackendUrl = prefs[Keys.CUSTOM_BACKEND_URL]?.takeIf { it.isNotBlank() },
            ownerAccessToken = prefs[Keys.OWNER_ACCESS_TOKEN]?.takeIf { it.isNotBlank() },
        )
    }

    suspend fun setActiveUserId(userId: String?) {
        context.dataStore.edit { prefs ->
            if (userId.isNullOrBlank()) prefs.remove(Keys.ACTIVE_USER_ID)
            else prefs[Keys.ACTIVE_USER_ID] = userId
        }
    }

    suspend fun setActiveChannelId(channelId: String?) {
        context.dataStore.edit { prefs ->
            if (channelId.isNullOrBlank()) prefs.remove(Keys.ACTIVE_CHANNEL_ID)
            else prefs[Keys.ACTIVE_CHANNEL_ID] = channelId
        }
    }

    suspend fun setLanguageCode(code: String) {
        val normalized = if (code == "si") "si" else "en"
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = normalized
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setCustomBackendUrl(url: String?) {
        context.dataStore.edit { prefs ->
            val cleaned = url?.trim()?.trimEnd('/')
            if (cleaned.isNullOrBlank()) prefs.remove(Keys.CUSTOM_BACKEND_URL)
            else prefs[Keys.CUSTOM_BACKEND_URL] = cleaned
        }
    }

    suspend fun setOwnerAccessToken(token: String?) {
        context.dataStore.edit { prefs ->
            val cleaned = token?.trim()
            if (cleaned.isNullOrBlank()) prefs.remove(Keys.OWNER_ACCESS_TOKEN)
            else prefs[Keys.OWNER_ACCESS_TOKEN] = cleaned
        }
    }

    suspend fun savePendingOAuth(state: String, verifier: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OAUTH_STATE] = state
            prefs[Keys.OAUTH_VERIFIER] = verifier
        }
    }

    suspend fun consumePendingOAuth(): Pair<String, String>? {
        val current = context.dataStore.data.first()
        val state = current[Keys.OAUTH_STATE]
        val verifier = current[Keys.OAUTH_VERIFIER]
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.OAUTH_STATE)
            prefs.remove(Keys.OAUTH_VERIFIER)
        }
        return if (!state.isNullOrBlank() && !verifier.isNullOrBlank()) state to verifier else null
    }

    suspend fun getLockoutState(): Pair<Int, Long> {
        val current = context.dataStore.data.first()
        return (current[Keys.FAILED_LOGIN_COUNT] ?: 0) to (current[Keys.LOCKOUT_UNTIL_MILLIS] ?: 0L)
    }

    suspend fun recordFailedLogin(maxAttempts: Int = 5, lockoutMs: Long = 60_000L): Pair<Int, Long> {
        var nextCount = 0
        var lockoutUntil = 0L
        context.dataStore.edit { prefs ->
            nextCount = (prefs[Keys.FAILED_LOGIN_COUNT] ?: 0) + 1
            if (nextCount >= maxAttempts) {
                lockoutUntil = System.currentTimeMillis() + lockoutMs
                prefs[Keys.LOCKOUT_UNTIL_MILLIS] = lockoutUntil
                prefs[Keys.FAILED_LOGIN_COUNT] = nextCount
            } else {
                prefs[Keys.FAILED_LOGIN_COUNT] = nextCount
            }
        }
        return nextCount to lockoutUntil
    }

    suspend fun resetLoginLockout() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.FAILED_LOGIN_COUNT)
            prefs.remove(Keys.LOCKOUT_UNTIL_MILLIS)
        }
    }
}
