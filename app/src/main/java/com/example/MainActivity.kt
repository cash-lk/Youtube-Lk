package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppContainer
import com.example.ui.YouTubeLkApp
import com.example.ui.YouTubeLkViewModel

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: YouTubeLkViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = AppContainer(applicationContext)
        viewModel = ViewModelProvider(
            this,
            YouTubeLkViewModel.Factory(container.repository),
        )[YouTubeLkViewModel::class.java]

        handlePotentialOAuthIntent(intent)

        setContent {
            YouTubeLkApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePotentialOAuthIntent(intent)
    }

    private fun handlePotentialOAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "com.aistudio.youtubelk.rtxkpm" &&
            (data.host == "oauth2redirect" || data.path == "/oauth2redirect")
        ) {
            viewModel.handleOAuthRedirect(data)
        }
    }
}
