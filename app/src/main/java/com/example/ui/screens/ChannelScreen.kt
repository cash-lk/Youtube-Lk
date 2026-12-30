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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppStrings
import com.example.core.Formatters
import com.example.core.SecretConfig
import com.example.data.local.ConnectedChannelEntity
import com.example.data.local.YouTubeVideoEntity
import com.example.ui.components.ConfigRequiredBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioGold

@Composable
fun ChannelScreen(
    strings: AppStrings,
    channels: List<ConnectedChannelEntity>,
    activeChannel: ConnectedChannelEntity?,
    videos: List<YouTubeVideoEntity>,
    busy: Boolean,
    errorMessage: String?,
    onConnectOAuth: () -> Unit,
    onConnectHandle: (String) -> Unit,
    onSelectActiveChannel: (String) -> Unit,
    onSyncChannel: (String) -> Unit,
    onSyncAll: () -> Unit,
    onDisconnectChannel: (String) -> Unit,
    onAnalyzeVideo: (String) -> Unit,
    onOpenSetup: () -> Unit,
) {
    var handleInput by rememberSaveable { mutableStateOf("") }
    var channelToRemove by rememberSaveable { mutableStateOf<String?>(null) }

    val removingEntity = channels.firstOrNull { it.channelId == channelToRemove }
    if (removingEntity != null) {
        AlertDialog(
            onDismissRequest = { channelToRemove = null },
            title = { Text(if (strings.isSinhala) "නාලිකාව ඉවත් කරන්නද?" else "Remove Channel?") },
            text = {
                Text("Remove ${removingEntity.title} and its cached snapshots/videos from your private studio? Other connected channels remain untouched.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = removingEntity.channelId
                        channelToRemove = null
                        onDisconnectChannel(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_disconnect_button"),
                ) {
                    Text(if (strings.isSinhala) "ඉවත් කරන්න" else "Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { channelToRemove = null }) { Text(strings.cancel) }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Row(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (strings.isSinhala) "මගේ YouTube නාලිකා" else "My YouTube Channels",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${channels.size} connected • Multi-channel personal vault",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (channels.size >= 2) {
                    OutlinedButton(
                        onClick = onSyncAll,
                        enabled = !busy,
                        modifier = Modifier.height(48.dp).testTag("channels_sync_all_button"),
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (strings.isSinhala) "සියල්ල සමමුහුර්ත" else "Sync All")
                    }
                } else {
                    StatusPill(
                        label = if (channels.isNotEmpty()) "${channels.size} Active" else "None",
                        isConfigured = channels.isNotEmpty(),
                    )
                }
            }
        }

        if (!SecretConfig.isBackendConfigured) {
            item {
                ConfigRequiredBanner(
                    title = "Secure Backend API Not Connected",
                    message = "No API keys are embedded in this APK. Deploy /backend/server.js with YOUTUBE_API_KEY and Google OAuth credentials on your server, then set BACKEND_BASE_URL in AI Studio Secrets. Redirect URI: ${SecretConfig.OAUTH_REDIRECT_URI}",
                    ctaLabel = strings.setupGuide,
                    onOpenSetup = onOpenSetup,
                    modifier = Modifier.widthIn(max = 720.dp),
                )
            }
        }

        // Connected channels list (multiple channels supported)
        items(channels, key = { it.channelId }) { ch ->
            val isActive = ch.channelId == activeChannel?.channelId
            Surface(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (isActive) 2.dp else 1.dp,
                    color = if (isActive) CrimsonRed else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (!ch.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = ch.thumbnailUrl,
                                contentDescription = stringResource(R.string.cd_channel_avatar),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(CircleShape),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = stringResource(R.string.cd_channel_avatar),
                                modifier = Modifier.size(56.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Active channel",
                                        tint = CrimsonRed,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = "${ch.handle ?: ch.channelId} • ${ch.country ?: "Global"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Synced: ${Formatters.formatTimestamp(ch.lastSyncedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatBlock(
                            strings.totalSubscribers,
                            if (ch.hiddenSubscriberCount) "Hidden" else Formatters.formatExactCount(ch.subscriberCount),
                        )
                        StatBlock(strings.channelViews, Formatters.formatCompactCount(ch.viewCount))
                        StatBlock(strings.totalVideos, Formatters.formatExactCount(ch.videoCount))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!isActive) {
                            OutlinedButton(
                                onClick = { onSelectActiveChannel(ch.channelId) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("channel_select_${ch.channelId}"),
                            ) {
                                Text(if (strings.isSinhala) "තෝරන්න" else "Set Active", maxLines = 1)
                            }
                        }
                        Button(
                            onClick = { onSyncChannel(ch.channelId) },
                            enabled = !busy,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("channel_sync_${ch.channelId}"),
                        ) {
                            if (busy && isActive) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.syncNow, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = { channelToRemove = ch.channelId },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("channel_remove_${ch.channelId}"),
                        ) {
                            Icon(Icons.Rounded.LinkOff, contentDescription = "Remove channel", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Always show Add YouTube Channel section so owner can link multiple channels
        item {
            Row(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.AddLink, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(20.dp))
                Text(
                    text = if (channels.isEmpty()) {
                        if (strings.isSinhala) "ඔබේ YouTube නාලිකාව සම්බන්ධ කරන්න" else "Connect Your YouTube Channel"
                    } else {
                        if (strings.isSinhala) "තවත් YouTube නාලිකාවක් එක් කරන්න" else "Add Another YouTube Channel"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.connectViaOAuth,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        StatusPill(
                            label = if (SecretConfig.isOAuthConfigured) strings.configured else strings.notConfigured,
                            isConfigured = SecretConfig.isOAuthConfigured,
                        )
                    }
                    Text(
                        text = "Requests read-only scopes (youtube.readonly + yt-analytics.readonly) using OAuth 2.0 PKCE so private channel analytics load safely.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onConnectOAuth,
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("channel_oauth_button"),
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.connectViaOAuth, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.connectViaHandle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        StatusPill(
                            label = if (SecretConfig.isYouTubeApiConfigured) strings.configured else strings.notConfigured,
                            isConfigured = SecretConfig.isYouTubeApiConfigured,
                        )
                    }
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text(strings.channelHandleHint) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("channel_handle_input"),
                    )
                    Button(
                        onClick = { onConnectHandle(handleInput) },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("channel_fetch_handle_button"),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Text(strings.fetchChannel)
                        }
                    }
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(20.dp))
                Text(
                    text = if (activeChannel != null) {
                        "${activeChannel.title} • ${strings.videoList} (${videos.size})"
                    } else {
                        "${strings.videoList} (${videos.size})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (videos.isEmpty()) {
            item {
                Text(
                    text = strings.noVideosYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                )
            }
        } else {
            items(videos, key = { it.videoId }) { video ->
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!video.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = video.thumbnailUrl,
                                contentDescription = stringResource(R.string.cd_video_thumbnail),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(124.dp)
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${Formatters.formatIsoDateShort(video.publishedAt)} • ${Formatters.formatDurationIso(video.durationIso)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "${Formatters.formatCompactCount(video.viewCount)} views",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioBlue,
                                )
                                Text(
                                    "${Formatters.formatCompactCount(video.likeCount)} likes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioEmerald,
                                )
                                Text(
                                    "${Formatters.formatCompactCount(video.commentCount)} cmts",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioGold,
                                )
                            }
                            TextButton(
                                onClick = { onAnalyzeVideo(video.videoId) },
                                modifier = Modifier.height(48.dp).testTag("channel_analyze_${video.videoId}"),
                            ) {
                                Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonRed)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (strings.isSinhala) "SEO විශ්ලේෂණය" else "Analyze SEO",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CrimsonRed,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
