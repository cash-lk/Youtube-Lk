package com.example.data

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesStore
import com.example.data.remote.BackendProxyClient

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    private val prefsStore = PreferencesStore(appContext)
    private val backendProxy = BackendProxyClient()
    private val aiRepository: AiRepository = PendingFirebaseAiRepository()

    val repository = YouTubeLkRepository(
        db = database,
        prefs = prefsStore,
        backendProxy = backendProxy,
        aiRepository = aiRepository,
    )
}
