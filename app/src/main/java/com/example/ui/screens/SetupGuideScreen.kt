package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppStrings
import com.example.core.SecretConfig
import com.example.data.remote.BackendHealthStatus
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioEmerald

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupGuideScreen(
    strings: AppStrings,
    customBackendUrl: String?,
    ownerAccessToken: String?,
    backendHealth: BackendHealthStatus?,
    backendCheckBusy: Boolean,
    backendStatusMessage: String?,
    onTestConnection: (String) -> Unit,
    onSaveBackendUrl: (String, String) -> Unit,
    onClearBackendUrl: () -> Unit,
    onBack: () -> Unit,
) {
    var urlInput by rememberSaveable(customBackendUrl) {
        mutableStateOf(customBackendUrl ?: SecretConfig.buildTimeBackendUrl)
    }
    var ownerTokenInput by rememberSaveable(ownerAccessToken) {
        mutableStateOf(ownerAccessToken.orEmpty())
    }
    val activeUrl = SecretConfig.backendBaseUrl

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.setupGuide, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("setup_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Security guarantee banner
            item {
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = StudioEmerald.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = "Zero Secrets in APK: No Gemini, YouTube, OAuth client secret, or payment gateway keys are bundled in this Android build. Only a public HTTPS BACKEND_BASE_URL is used.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            // Live Runtime Backend Connector & Health Check
            item {
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Live Backend Connection",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            StatusPill(
                                label = when {
                                    backendHealth?.ok == true -> "Online (${backendHealth.latencyMs}ms)"
                                    activeUrl.isNotEmpty() -> "Saved"
                                    else -> "Offline Local"
                                },
                                isConfigured = backendHealth?.ok == true || activeUrl.isNotEmpty(),
                            )
                        }
                        Text(
                            text = "Paste your deployed HTTPS backend URL below to test /api/health and connect live YouTube Data API v3, OAuth, Analytics, and Gemini AI — no APK rebuild needed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text("Real HTTPS Backend URL (leave empty for Offline)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("setup_backend_url_input"),
                        )
                        OutlinedTextField(
                            value = ownerTokenInput,
                            onValueChange = { ownerTokenInput = it },
                            label = { Text("Optional OWNER_ACCESS_TOKEN (if set on server)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("setup_owner_token_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onTestConnection(urlInput) },
                                enabled = !backendCheckBusy,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("setup_test_backend_button"),
                            ) {
                                if (backendCheckBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Test Health")
                                }
                            }
                            Button(
                                onClick = { onSaveBackendUrl(urlInput, ownerTokenInput) },
                                enabled = !backendCheckBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("setup_save_backend_button"),
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save & Test")
                            }
                        }
                        if (activeUrl.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    urlInput = ""
                                    ownerTokenInput = ""
                                    onClearBackendUrl()
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("setup_offline_mode_button"),
                            ) {
                                Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear URL & Use Offline Local Mode")
                            }
                        }
                        if (!backendStatusMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (backendHealth?.ok == true) {
                                    StudioEmerald.copy(alpha = 0.12f)
                                } else {
                                    StudioAmber.copy(alpha = 0.12f)
                                },
                            ) {
                                Text(
                                    text = backendStatusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                )
                            }
                        }
                        if (backendHealth != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HealthRow("Server /api/health", backendHealth.ok)
                                HealthRow("YOUTUBE_API_KEY", backendHealth.youtubeConfigured)
                                HealthRow("GOOGLE_OAUTH_CLIENT_ID", backendHealth.oauthConfigured)
                                HealthRow("GEMINI_API_KEY", backendHealth.geminiConfigured)
                                HealthRow("OWNER_ACCESS_TOKEN Gate", backendHealth.ownerTokenRequired)
                            }
                        }
                    }
                }
            }

            item {
                SetupCard(
                    title = "1. Works Offline Without Any Backend",
                    status = "Ready Now",
                    ok = true,
                    body = "Even with no backend connected, these real features work 100% locally on your phone with zero fake data:\n• Private single-owner login (salted PBKDF2 + 5-try lockout)\n• Deterministic Viral Video SEO Score & Weak-Point Audit (drafts & synced videos)\n• Hook, title, description & script pacing analyzer\n• Full Content Planner CRUD & Owner Admin Console\n• Bilingual English & Sinhala (සිංහල) UI + dark/light theme.",
                )
            }
            item {
                SetupCard(
                    title = "2. Free-Tier Backend Hosting (Render / Cloud Run)",
                    status = if (SecretConfig.isBackendConfigured) strings.configured else "Optional",
                    ok = SecretConfig.isBackendConfigured,
                    body = "Included files in /backend: server.js, package.json, Dockerfile, render.yaml.\n\nOption A — Render (Free Web Service):\n• Push this repo to GitHub\n• Create New → Blueprint on render.com (uses backend/render.yaml)\n• Set server secrets: YOUTUBE_API_KEY, GEMINI_API_KEY, GOOGLE_OAUTH_CLIENT_ID, GOOGLE_OAUTH_CLIENT_SECRET\n• Copy your https://youtubelk-backend.onrender.com URL and paste it above.\n\nOption B — Google Cloud Run (Free Tier):\n• Run inside /backend: gcloud run deploy youtubelk-backend --source . --region asia-southeast1 --allow-unauthenticated\n• Add env vars in Cloud Run → Variables & Secrets.",
                )
            }
            item {
                SetupCard(
                    title = "3. Google Cloud OAuth 2.0 & YouTube APIs",
                    status = if (backendHealth?.oauthConfigured == true) "Live" else "Via Backend",
                    ok = backendHealth?.oauthConfigured == true,
                    body = "• Enable 'YouTube Data API v3' (10,000 free quota units/day) & 'YouTube Analytics API'\n• OAuth scopes:\n  ${SecretConfig.YOUTUBE_READONLY_SCOPE}\n  ${SecretConfig.YOUTUBE_ANALYTICS_SCOPE}\n• Authorized redirect URI:\n  ${SecretConfig.OAUTH_REDIRECT_URI}\n• Keep all client secrets strictly on the backend server.",
                )
            }
            item {
                SetupCard(
                    title = "4. Install Final APK on Your Android Phone",
                    status = "Ready",
                    ok = true,
                    body = "• In AI Studio, open the menu / Settings → Download APK (or build locally with ./gradlew assembleDebug)\n• Transfer app-debug.apk to your Android phone via USB, Google Drive, or direct download\n• Tap the APK file → Allow 'Install unknown apps' for your file manager/browser\n• Open YouTube LK → Create your one-time Private Owner Account (public registration locks immediately).",
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HealthRow(label: String, ok: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (ok) StudioEmerald else StudioAmber,
                modifier = Modifier.size(16.dp),
            )
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
        StatusPill(label = if (ok) "OK" else "Missing", isConfigured = ok)
    }
}

@Composable
private fun SetupCard(
    title: String,
    status: String,
    ok: Boolean,
    body: String,
) {
    Surface(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                StatusPill(label = status, isConfigured = ok)
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
