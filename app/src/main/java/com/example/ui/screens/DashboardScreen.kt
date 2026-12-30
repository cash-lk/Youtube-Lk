package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.local.ActivityLogEntity
import com.example.data.local.AppSettingsEntity
import com.example.data.local.ChannelSnapshotEntity
import com.example.data.local.ConnectedChannelEntity
import com.example.data.local.UserEntity
import com.example.data.local.YouTubeVideoEntity
import com.example.ui.components.ChannelGrowthChart
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioGold

@Composable
fun DashboardScreen(
    strings: AppStrings,
    user: UserEntity,
    settings: AppSettingsEntity,
    channels: List<ConnectedChannelEntity>,
    channel: ConnectedChannelEntity?,
    snapshots: List<ChannelSnapshotEntity>,
    videos: List<YouTubeVideoEntity>,
    aiRunsToday: Int,
    recentActivity: List<ActivityLogEntity>,
    channelBusy: Boolean,
    onSelectChannel: (String) -> Unit,
    onNavigateChannel: () -> Unit,
    onNavigateAiStudio: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onSyncNow: () -> Unit,
    onSyncAll: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    var chartUseViews by rememberSaveable { mutableStateOf(false) }
    val latestVideo = videos.firstOrNull()
    val isPremium = true // Private single-owner app always unlocks all features

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (settings.maintenanceMode && user.role != "ADMIN") {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                ) {
                    Text(
                        text = settings.maintenanceMessage,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.dashboardTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${user.displayName} • Private Owner • All AI Unlocked",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    StatusPill(
                        label = if (SecretConfig.isYouTubeApiConfigured || SecretConfig.isOAuthConfigured) "API Ready" else "Setup Needed",
                        isConfigured = SecretConfig.isYouTubeApiConfigured || SecretConfig.isOAuthConfigured,
                    )
                }
                if (channels.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(channels, key = { it.channelId }) { ch ->
                            FilterChip(
                                selected = ch.channelId == channel?.channelId,
                                onClick = { onSelectChannel(ch.channelId) },
                                label = { Text(ch.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("dashboard_channel_chip_${ch.channelId}"),
                            )
                        }
                    }
                }
            }
        }

        // Real KPI grid (never shows fake numbers!)
        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricCard(
                        label = strings.totalSubscribers,
                        value = when {
                            channel == null -> "—"
                            channel.hiddenSubscriberCount -> "Hidden"
                            else -> Formatters.formatCompactCount(channel.subscriberCount)
                        },
                        subtitle = if (channel == null) "Not connected" else "Live YouTube count",
                        icon = Icons.Rounded.Group,
                        accent = CrimsonRed,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = strings.channelViews,
                        value = if (channel == null) "—" else Formatters.formatCompactCount(channel.viewCount),
                        subtitle = if (channel == null) "Not connected" else Formatters.formatExactCount(channel.viewCount),
                        icon = Icons.Rounded.Visibility,
                        accent = StudioBlue,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricCard(
                        label = strings.totalVideos,
                        value = if (channel == null) "—" else Formatters.formatExactCount(channel.videoCount),
                        subtitle = if (channel == null) "Not connected" else "${videos.size} synced",
                        icon = Icons.Rounded.VideoLibrary,
                        accent = StudioEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = strings.aiRunsToday,
                        value = if (isPremium || user.role == "ADMIN") "$aiRunsToday / ∞" else "$aiRunsToday / ${settings.freeDailyAiQuota}",
                        subtitle = if (SecretConfig.isGeminiConfigured) "Gemini live" else "Setup needed",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = StudioGold,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Connection / Quick Actions Banner
        item {
            Surface(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (channel == null) {
                        Text(
                            text = strings.noChannelConnectedTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = strings.noChannelConnectedDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onNavigateChannel,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonRed,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dashboard_connect_channel_button"),
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.connectChannel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onOpenSetup,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dashboard_setup_guide_button"),
                            ) {
                                Text(strings.setupGuide)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = channel.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Last synced: ${Formatters.formatTimestamp(channel.lastSyncedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (channels.size >= 2) {
                                    OutlinedButton(
                                        onClick = onSyncAll,
                                        enabled = !channelBusy,
                                        modifier = Modifier.height(48.dp).testTag("dashboard_sync_all_button"),
                                    ) {
                                        Text(if (strings.isSinhala) "සියල්ල" else "All")
                                    }
                                }
                                Button(
                                    onClick = onSyncNow,
                                    enabled = !channelBusy,
                                    modifier = Modifier.height(48.dp).testTag("dashboard_sync_button"),
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (channelBusy) "..." else strings.syncNow)
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onNavigateAiStudio,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dashboard_open_ai_button"),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.aiStudioTitle)
                    }
                    Button(
                        onClick = onOpenAnalyzer,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dashboard_open_analyzer_button"),
                    ) {
                        Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (strings.isSinhala) "AI වයිරල් වීඩියෝ විශ්ලේෂකය" else "Run Viral Video Analyzer",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // Latest Video Performance
        if (latestVideo != null) {
            item {
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = strings.latestVideo,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (!latestVideo.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = latestVideo.thumbnailUrl,
                                contentDescription = stringResource(R.string.cd_video_thumbnail),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }
                        Text(
                            text = latestVideo.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "${strings.views}: ${Formatters.formatCompactCount(latestVideo.viewCount)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = StudioBlue,
                            )
                            Text(
                                "${strings.likes}: ${Formatters.formatCompactCount(latestVideo.likeCount)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = StudioEmerald,
                            )
                            Text(
                                "${strings.comments}: ${Formatters.formatCompactCount(latestVideo.commentCount)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = StudioGold,
                            )
                        }
                    }
                }
            }
        }

        // Channel Growth Chart (real snapshots only)
        item {
            Surface(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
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
                            text = strings.growthChart,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = !chartUseViews,
                                onClick = { chartUseViews = false },
                                label = { Text(strings.totalSubscribers) },
                            )
                            FilterChip(
                                selected = chartUseViews,
                                onClick = { chartUseViews = true },
                                label = { Text(strings.views) },
                            )
                        }
                    }
                    ChannelGrowthChart(
                        snapshots = snapshots,
                        emptyMessage = strings.growthChartEmpty,
                        useViews = chartUseViews,
                    )
                }
            }
        }

        // Recent Activity
        item {
            Row(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(20.dp))
                Text(
                    text = strings.recentActivity,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        if (recentActivity.isEmpty()) {
            item {
                Text(
                    text = strings.noActivityYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                )
            }
        } else {
            items(recentActivity.take(8), key = { it.id }) { log ->
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = log.action.replace("_", " "),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = log.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonRed,
                            )
                        }
                        if (log.details.isNotBlank()) {
                            Text(
                                text = log.details,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = Formatters.formatTimestamp(log.timestamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
