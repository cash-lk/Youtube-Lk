package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.CompetitorComparisonResult
import com.example.ui.ViralAnalyzerUiState
import com.example.ui.components.ConfigRequiredBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompetitorAnalysisContent(
    strings: AppStrings,
    state: ViralAnalyzerUiState,
    onUpdateQuery: (String) -> Unit,
    onAnalyzeCompetitor: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    val si = strings.isSinhala

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.CompareArrows, contentDescription = null, tint = CrimsonRed)
                        Text(
                            text = if (si) "තරඟකරු නාලිකා විශ්ලේෂණය" else "Competitor Channel Analysis",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    StatusPill(
                        label = if (SecretConfig.isYouTubeApiConfigured) "API Ready" else "Needs Backend",
                        isConfigured = SecretConfig.isYouTubeApiConfigured,
                    )
                }
                Text(
                    text = if (si) {
                        "පොදු YouTube Data API v3 දත්ත භාවිතයෙන් ඕනෑම තරඟකරු නාලිකාවක් (@handle හෝ Channel ID) ඔබේ නාලිකාව සමඟ සංසන්දනය කරන්න."
                    } else {
                        "Benchmark any public competitor (@handle or Channel ID) against your connected channel using real public YouTube Data API v3 statistics."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = state.competitorQuery,
                    onValueChange = onUpdateQuery,
                    label = { Text(if (si) "තරඟකරුගේ @handle හෝ UC Channel ID" else "Competitor @handle or UC Channel ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("competitor_query_input"),
                )
                Button(
                    onClick = onAnalyzeCompetitor,
                    enabled = !state.competitorBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("competitor_analyze_button"),
                ) {
                    if (state.competitorBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (si) "සොයමින්..." else "Fetching public data...")
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (si) "තරඟකරු විශ්ලේෂණය කරන්න" else "Analyze Competitor", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (!state.competitorNotice.isNullOrBlank()) {
            ConfigRequiredBanner(
                title = if (state.competitorNotConfigured) {
                    if (si) "YouTube Data API Backend අවශ්‍යයි" else "YouTube Data API Backend Required"
                } else {
                    if (si) "තරඟකරු විශ්ලේෂණ දැනුම්දීම" else "Competitor Lookup Notice"
                },
                message = state.competitorNotice,
                ctaLabel = strings.setupGuide,
                onOpenSetup = onOpenSetup,
            )
        }

        val result = state.competitorComparison
        if (result != null) {
            CompetitorResultSection(result = result, isSinhala = si)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompetitorResultSection(
    result: CompetitorComparisonResult,
    isSinhala: Boolean,
) {
    val comp = result.competitor
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!comp.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = comp.thumbnailUrl,
                        contentDescription = stringResource(R.string.cd_channel_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(CircleShape),
                    )
                } else {
                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(56.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(comp.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "${comp.handle ?: comp.channelId} • ${comp.country ?: "Global"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CompMiniStat(
                    label = if (isSinhala) "ග්‍රාහකයින්" else "Subscribers",
                    value = if (comp.hiddenSubscriberCount) "Hidden" else Formatters.formatCompactCount(comp.subscriberCount),
                    color = CrimsonRed,
                )
                CompMiniStat(
                    label = if (isSinhala) "මුළු නැරඹුම්" else "Total Views",
                    value = Formatters.formatCompactCount(comp.viewCount),
                    color = StudioBlue,
                )
                CompMiniStat(
                    label = if (isSinhala) "වීඩියෝ" else "Videos",
                    value = Formatters.formatCompactCount(comp.videoCount),
                    color = StudioEmerald,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                if (isSinhala) "ඔබේ නාලිකාව vs තරඟකරු" else "Your Channel vs Competitor",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            CompareRow(
                label = if (isSinhala) "සාමාන්‍ය නැරඹුම් / වීඩියෝව" else "Avg Views / Video",
                yours = result.yourAvgViewsPerVideo?.let { Formatters.formatCompactCount(it) } ?: "—",
                theirs = Formatters.formatCompactCount(result.competitorAvgViewsPerVideo),
            )
            CompareRow(
                label = if (isSinhala) "සාමාන්‍ය SEO ලකුණු" else "Avg SEO Score",
                yours = result.yourAvgSeoScore?.let { "$it/100" } ?: "—",
                theirs = "${result.competitorAvgSeoScore}/100",
            )
            CompareRow(
                label = if (isSinhala) "සාමාන්‍ය සම්බන්ධතාව" else "Avg Engagement",
                yours = result.yourAvgEngagementPercent?.let { "${String.format("%.2f", it)}%" } ?: "—",
                theirs = result.competitorAvgEngagementPercent?.let { "${String.format("%.2f", it)}%" } ?: "—",
            )
            if (result.subscriberGap != null) {
                val ahead = result.subscriberGap < 0
                val absGap = kotlin.math.abs(result.subscriberGap)
                Text(
                    text = if (ahead) {
                        if (isSinhala) "ඔබ ග්‍රාහකයින් ${Formatters.formatCompactCount(absGap)} කින් ඉදිරියෙන්!" else "You lead by ${Formatters.formatCompactCount(absGap)} subscribers."
                    } else {
                        if (isSinhala) "ග්‍රාහක පරතරය: තරඟකරු ${Formatters.formatCompactCount(absGap)} කින් ඉදිරියෙන්" else "Gap: competitor leads by ${Formatters.formatCompactCount(absGap)} subscribers."
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (ahead) StudioEmerald else StudioGold,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    if (result.contentGapKeywords.isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Tag, contentDescription = null, tint = StudioGold, modifier = Modifier.size(20.dp))
                    Text(
                        if (isSinhala) "මගහැරුණු මාතෘකා මූල පද" else "Content Gap Keywords",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    result.contentGapKeywords.forEach { kw ->
                        Surface(shape = CircleShape, color = StudioGold.copy(alpha = 0.16f)) {
                            Text(
                                text = kw,
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (result.recommendations(isSinhala).isNotEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(20.dp))
                    Text(
                        if (isSinhala) "තරඟකාරී වර්ධන උපදෙස්" else "Positioning Recommendations",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                result.recommendations(isSinhala).forEach { rec ->
                    Text("• $rec", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    if (result.topCompetitorVideos.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(20.dp))
            Text(
                if (isSinhala) "තරඟකරුගේ ප්‍රමුඛ වීඩියෝ" else "Top Public Competitor Videos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        result.topCompetitorVideos.forEach { v ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(v.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${Formatters.formatCompactCount(v.viewCount)} views • " +
                            "${v.likeCount?.let { Formatters.formatCompactCount(it) } ?: "—"} likes • " +
                            "SEO ${v.seoScore}/100",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompareRow(label: String, yours: String, theirs: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.3f))
        Text(yours, style = MaterialTheme.typography.labelLarge, color = StudioEmerald, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
        Text(theirs, style = MaterialTheme.typography.labelLarge, color = StudioBlue, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
    }
}

@Composable
private fun CompMiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
