package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.ChannelAuditSummary
import com.example.data.VideoAuditResult
import com.example.data.VideoSeoAnalyzer
import com.example.data.local.YouTubeVideoEntity
import com.example.data.remote.AiVideoDeepReport
import com.example.data.remote.PrivateAnalyticsReport
import com.example.ui.ViralAnalyzerUiState
import com.example.ui.components.ConfigRequiredBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ViralAnalyzerContent(
    strings: AppStrings,
    videos: List<YouTubeVideoEntity>,
    state: ViralAnalyzerUiState,
    onSetMode: (Int) -> Unit,
    onSelectVideo: (String, Boolean) -> Unit,
    onUpdateDraft: (String, String, String, String) -> Unit,
    onRunAudit: (String) -> Unit,
    onRunChannelAudit: () -> Unit,
    onLoadPrivateAnalytics: (String?) -> Unit,
    onCompetitorUpdateQuery: (String) -> Unit,
    onCompetitorAnalyze: () -> Unit,
    onOpenSetup: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val si = strings.isSinhala
    var outputLang by rememberSaveable { mutableStateOf(strings.langCode) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Mode switcher: Single Video vs Entire Channel vs Competitor
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = state.mode == 0,
                onClick = { onSetMode(0) },
                shape = SegmentedButtonDefaults.itemShape(0, 3),
                modifier = Modifier.testTag("analyzer_mode_single"),
            ) {
                Text(
                    if (si) "වීඩියෝව" else "Video",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SegmentedButton(
                selected = state.mode == 1,
                onClick = { onSetMode(1) },
                shape = SegmentedButtonDefaults.itemShape(1, 3),
                modifier = Modifier.testTag("analyzer_mode_channel"),
            ) {
                Text(
                    if (si) "නාලිකාව (${videos.size})" else "Channel (${videos.size})",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SegmentedButton(
                selected = state.mode == 2,
                onClick = { onSetMode(2) },
                shape = SegmentedButtonDefaults.itemShape(2, 3),
                modifier = Modifier.testTag("analyzer_mode_competitor"),
            ) {
                Text(
                    if (si) "තරඟකරු" else "Competitor",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (state.mode == 0) {
            // SINGLE VIDEO ANALYZER INPUT CARD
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
                            Icon(Icons.Rounded.Insights, contentDescription = null, tint = CrimsonRed)
                            Text(
                                text = if (si) "AI වයිරල් වීඩියෝ විශ්ලේෂකය" else "AI Viral Video Analyzer",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        StatusPill(
                            label = if (SecretConfig.isGeminiConfigured) "AI Live" else "SEO Local",
                            isConfigured = SecretConfig.isGeminiConfigured,
                        )
                    }

                    Text(
                        text = if (si) {
                            "සම්බන්ධිත YouTube වීඩියෝවක් තෝරන්න හෝ නව කෙටුම්පතක් ඇතුළත් කර SEO ලකුණු, දුර්වලතා සහ වර්ධන උපදෙස් ලබාගන්න."
                        } else {
                            "Pick a connected YouTube video or paste a draft to audit SEO score, weak points, hooks, script pacing, and growth actions."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    // Video selector chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = state.selectedVideoId == "draft",
                            onClick = { onSelectVideo("draft", false) },
                            label = { Text(if (si) "නව කෙටුම්පත" else "New Draft") },
                            modifier = Modifier.testTag("analyzer_chip_draft"),
                        )
                        videos.forEach { video ->
                            FilterChip(
                                selected = state.selectedVideoId == video.videoId,
                                onClick = { onSelectVideo(video.videoId, false) },
                                label = {
                                    Text(
                                        video.title.take(24).let { if (video.title.length > 24) "$it…" else it },
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag("analyzer_chip_${video.videoId}"),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.draftTitle,
                        onValueChange = {
                            onUpdateDraft(it, state.draftDescription, state.draftScript, state.thumbnailNotes)
                        },
                        label = { Text(if (si) "වීඩියෝ මාතෘකාව" else "Video title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("analyzer_title_input"),
                    )

                    OutlinedTextField(
                        value = state.draftDescription,
                        onValueChange = {
                            onUpdateDraft(state.draftTitle, it, state.draftScript, state.thumbnailNotes)
                        },
                        label = { Text(if (si) "විස්තරය සහ #හෑෂ්ටැග්" else "Description & #hashtags") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("analyzer_desc_input"),
                    )

                    OutlinedTextField(
                        value = state.draftScript,
                        onValueChange = {
                            onUpdateDraft(state.draftTitle, state.draftDescription, it, state.thumbnailNotes)
                        },
                        label = { Text(if (si) "වීඩියෝ පිටපත (විකල්ප)" else "Script draft (optional)") },
                        placeholder = {
                            Text(if (si) "මුල් තත්පර 15 hook සහ ප්‍රධාන කරුණු මෙහි අලවන්න..." else "Paste spoken hook & script for pacing audit...")
                        },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("analyzer_script_input"),
                    )

                    OutlinedTextField(
                        value = state.thumbnailNotes,
                        onValueChange = {
                            onUpdateDraft(state.draftTitle, state.draftDescription, state.draftScript, it)
                        },
                        label = { Text(if (si) "Thumbnail විස්තරය (විකල්ප)" else "Thumbnail concept / text (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("analyzer_thumb_input"),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${strings.outputLanguage}:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilterChip(
                            selected = outputLang == "en",
                            onClick = { outputLang = "en" },
                            label = { Text("English") },
                        )
                        FilterChip(
                            selected = outputLang == "si",
                            onClick = { outputLang = "si" },
                            label = { Text("සිංහල") },
                        )
                    }

                    Button(
                        onClick = { onRunAudit(outputLang) },
                        enabled = !state.isAnalyzing,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("analyzer_run_button"),
                    ) {
                        if (state.isAnalyzing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (si) "විශ්ලේෂණය වෙමින්..." else "Analyzing video...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (si) "වීඩියෝව විශ්ලේෂණය කරන්න" else "Analyze Video",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // AUDIT RESULTS
            val audit = state.currentAudit
            if (audit != null) {
                VideoAuditScoreCard(
                    audit = audit,
                    isSinhala = si,
                    onCopyAll = {
                        val report = VideoSeoAnalyzer.formatCopyAllReport(
                            audit = audit,
                            aiUpgrade = state.deepReport?.formatForCopy(),
                        )
                        copyToClipboard(context, "YouTube LK SEO Audit", report, strings.copied, onToast)
                    },
                )

                AuditInsightCard(
                    title = if (si) "දුර්වලතා සහ SEO ගැටළු" else "Weak Points & SEO Issues",
                    icon = Icons.Rounded.WarningAmber,
                    accent = CrimsonRed,
                ) {
                    val weaks = audit.weakPoints(si)
                    if (weaks.isEmpty()) {
                        Text(
                            if (si) "ප්‍රධාන metadata දුර්වලතා හමු නොවීය!" else "No major metadata weak points detected!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StudioEmerald,
                        )
                    } else {
                        weaks.forEach { BulletLine(it, CrimsonRed) }
                    }
                    if (audit.missingKeywordsInDescription.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            if (si) "විස්තරයේ අඩු මාතෘකා මූල පද:" else "Missing title keywords in description:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            audit.missingKeywordsInDescription.forEach { kw ->
                                Surface(
                                    shape = CircleShape,
                                    color = StudioGold.copy(alpha = 0.16f),
                                ) {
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
                    if (audit.detectedHashtags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = (if (si) "හඳුනාගත් හෑෂ්ටැග්: " else "Detected hashtags: ") +
                                audit.detectedHashtags.joinToString(" "),
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioBlue,
                        )
                    }
                }

                AuditInsightCard(
                    title = if (si) "Thumbnail සහ Hook විශ්ලේෂණය" else "Thumbnail & Hook Review",
                    icon = Icons.Rounded.Image,
                    accent = StudioBlue,
                ) {
                    if (!audit.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = audit.thumbnailUrl,
                            contentDescription = stringResource(R.string.cd_video_thumbnail),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                    Text(
                        text = if (si) "Thumbnail:" else "Thumbnail:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(audit.thumbnailFeedback(si), style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = if (si) "මුල් තත්පර 5–15 Hook:" else "Opening Hook:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(audit.hookFeedback(si), style = MaterialTheme.typography.bodyMedium)
                }

                if (audit.scriptWordCount > 0) {
                    AuditInsightCard(
                        title = if (si) "පිටපත් වේගය සහ ව්‍යුහය" else "Script Pacing Audit",
                        icon = Icons.Rounded.RecordVoiceOver,
                        accent = StudioGold,
                    ) {
                        Text(
                            text = if (si) {
                                "වචන ${audit.scriptWordCount} • කියවීමට මිනිත්තු ~${String.format("%.1f", audit.estimatedReadMinutes)}"
                            } else {
                                "${audit.scriptWordCount} words • ~${String.format("%.1f", audit.estimatedReadMinutes)} min speaking time (140 WPM)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = StudioGold,
                        )
                        audit.scriptFeedback(si).forEach { BulletLine(it, StudioGold) }
                    }
                }

                if (audit.suggestions(si).isNotEmpty()) {
                    AuditInsightCard(
                        title = if (si) "වැඩිදියුණු කිරීමේ යෝජනා" else "Actionable Suggestions",
                        icon = Icons.Rounded.Lightbulb,
                        accent = StudioEmerald,
                    ) {
                        audit.suggestions(si).forEach { BulletLine(it, StudioEmerald) }
                    }
                }
            }

            // LIVE AI OPTIMIZATION PACK (never shows fake AI text!)
            val deep = state.deepReport
            if (deep != null) {
                AiOptimizationPackCard(
                    report = deep,
                    isSinhala = si,
                    onCopy = { label, text -> copyToClipboard(context, label, text, strings.copied, onToast) },
                )
            } else if (!state.aiNoticeMessage.isNullOrBlank()) {
                ConfigRequiredBanner(
                    title = if (state.aiNotConfigured) {
                        if (si) "AI Optimization Pack සඳහා Backend අවශ්‍යයි" else "AI Optimization Pack Needs Backend"
                    } else {
                        if (si) "AI විශ්ලේෂණ දැනුම්දීම" else "AI Analyzer Notice"
                    },
                    message = state.aiNoticeMessage,
                    ctaLabel = strings.setupGuide,
                    onOpenSetup = onOpenSetup,
                )
            }

            // PRIVATE YOUTUBE ANALYTICS API CARD (real data only, never invented!)
            PrivateAnalyticsCard(
                isSinhala = si,
                report = state.privateAnalytics,
                loading = state.isLoadingAnalytics,
                notice = state.analyticsNotice,
                onFetch = { onLoadPrivateAnalytics(state.selectedVideoId) },
            )
        } else if (state.mode == 1) {
            // ENTIRE CHANNEL AUDIT MODE
            ChannelAuditContent(
                summary = state.channelAudit,
                isSinhala = si,
                hasVideos = videos.isNotEmpty(),
                onRefreshAudit = onRunChannelAudit,
                onSelectVideoToAudit = { videoId -> onSelectVideo(videoId, true) },
            )
        } else {
            // COMPETITOR CHANNEL ANALYSIS MODE (public YouTube Data API v3)
            CompetitorAnalysisContent(
                strings = strings,
                state = state,
                onUpdateQuery = onCompetitorUpdateQuery,
                onAnalyzeCompetitor = onCompetitorAnalyze,
                onOpenSetup = onOpenSetup,
            )
        }
    }
}

@Composable
private fun VideoAuditScoreCard(
    audit: VideoAuditResult,
    isSinhala: Boolean,
    onCopyAll: () -> Unit,
) {
    val scoreColor = scoreTint(audit.seoScore)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SeoScoreGauge(score = audit.seoScore, grade = audit.grade, color = scoreColor)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = audit.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isSinhala) "සත්‍ය YouTube දත්ත මත SEO ලකුණු" else "Score based strictly on real metadata & counts",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (audit.engagementRatePercent != null) {
                        Text(
                            text = (if (isSinhala) "සම්බන්ධතා අනුපාතය: " else "Engagement rate: ") +
                                "${String.format("%.2f", audit.engagementRatePercent)}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioEmerald,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Real video statistics (never fabricates missing likes/comments)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MiniStat(if (isSinhala) "නැරඹුම්" else "Views", audit.viewCount?.let { Formatters.formatCompactCount(it) } ?: "—", StudioBlue)
                MiniStat(if (isSinhala) "කැමති" else "Likes", audit.likeCount?.let { Formatters.formatCompactCount(it) } ?: "—", StudioEmerald)
                MiniStat(if (isSinhala) "අදහස්" else "Comments", audit.commentCount?.let { Formatters.formatCompactCount(it) } ?: "—", StudioGold)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 5 Score Breakdown Bars
            ScoreBar(if (isSinhala) "මාතෘකාව" else "Title Power", audit.breakdown.titleScore, 25)
            ScoreBar(if (isSinhala) "විස්තරය" else "Description SEO", audit.breakdown.descriptionScore, 25)
            ScoreBar(if (isSinhala) "මූල පද / #" else "Keywords & Hashtags", audit.breakdown.keywordTagScore, 15)
            ScoreBar(if (isSinhala) "සම්බන්ධතාව" else "Engagement", audit.breakdown.engagementScore, 20)
            ScoreBar(if (isSinhala) "Thumbnail / ආකෘතිය" else "Packaging & Format", audit.breakdown.packagingScore, 15)

            OutlinedButton(
                onClick = onCopyAll,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("analyzer_copy_report_button"),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isSinhala) "සම්පූර්ණ වාර්තාව පිටපත් කරන්න" else "Copy Full Audit Report")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiOptimizationPackCard(
    report: AiVideoDeepReport,
    isSinhala: Boolean,
    onCopy: (String, String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.45f)),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioEmerald)
                    Text(
                        text = if (isSinhala) "AI වයිරල් SEO පැකේජය" else "AI Optimization Pack",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(
                    onClick = { onCopy("SEO Kit", report.formatForCopy()) },
                    modifier = Modifier.testTag("analyzer_copy_ai_all"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = if (isSinhala) "සියල්ල පිටපත් කරන්න" else "Copy all AI outputs")
                }
            }

            if (report.betterTitles.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Title, contentDescription = null, modifier = Modifier.size(16.dp), tint = CrimsonRed)
                    Text(if (isSinhala) "වඩා හොඳ මාතෘකා යෝජනා" else "Better Viral Titles", fontWeight = FontWeight.Bold)
                }
                report.betterTitles.forEach { title ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onCopy("Title", title) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy title", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (report.improvedDescription.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp), tint = StudioBlue)
                        Text(if (isSinhala) "වැඩිදියුණු කළ විස්තරය" else "Improved Description", fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onCopy("Description", report.improvedDescription) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy description", modifier = Modifier.size(18.dp))
                    }
                }
                Text(report.improvedDescription, style = MaterialTheme.typography.bodyMedium)
            }

            if (report.recommendedTags.isNotEmpty()) {
                val joinedTags = report.recommendedTags.joinToString(", ")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Tag, contentDescription = null, modifier = Modifier.size(16.dp), tint = StudioGold)
                        Text(if (isSinhala) "නිර්දේශිත SEO Tags" else "Recommended SEO Tags", fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onCopy("Tags", joinedTags) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy tags", modifier = Modifier.size(18.dp))
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.recommendedTags.forEach { tag ->
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Text(tag, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    }
                }
            }

            if (report.trendingHashtags.isNotEmpty()) {
                val joinedHash = report.trendingHashtags.joinToString(" ")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (isSinhala) "Trending හෑෂ්ටැග්" else "Trending Hashtags", fontWeight = FontWeight.Bold)
                    IconButton(onClick = { onCopy("Hashtags", joinedHash) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy hashtags", modifier = Modifier.size(18.dp))
                    }
                }
                Text(joinedHash, style = MaterialTheme.typography.bodyMedium, color = StudioBlue)
            }

            if (report.hookRewrite.isNotBlank()) {
                Text(if (isSinhala) "නව Hook (පළමු තත්පර 15)" else "Rewritten Hook (First 15s)", fontWeight = FontWeight.Bold)
                Text(report.hookRewrite, style = MaterialTheme.typography.bodyMedium)
            }
            if (report.thumbnailCritique.isNotBlank()) {
                Text(if (isSinhala) "Thumbnail වැඩිදියුණු කිරීම්" else "Thumbnail Improvements", fontWeight = FontWeight.Bold)
                Text(report.thumbnailCritique, style = MaterialTheme.typography.bodyMedium)
            }
            if (report.scriptFeedback.isNotBlank()) {
                Text(if (isSinhala) "පිටපත් සහ අන්තර්ගත උපදෙස්" else "Script & Content Feedback", fontWeight = FontWeight.Bold)
                Text(report.scriptFeedback, style = MaterialTheme.typography.bodyMedium)
            }
            if (report.growthRecommendations.isNotEmpty()) {
                Text(if (isSinhala) "වර්ධන නිර්දේශ" else "Growth Recommendations", fontWeight = FontWeight.Bold)
                report.growthRecommendations.forEach { BulletLine(it, StudioEmerald) }
            }
            if (report.betterTitles.isEmpty() && report.improvedDescription.isBlank() && report.rawText.isNotBlank()) {
                Text(report.rawText, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun PrivateAnalyticsCard(
    isSinhala: Boolean,
    report: PrivateAnalyticsReport?,
    loading: Boolean,
    notice: String?,
    onFetch: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Analytics, contentDescription = null, tint = StudioBlue)
                Text(
                    text = if (isSinhala) "පෞද්ගලික YouTube Analytics (දින 28)" else "Private YouTube Analytics (28 Days)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            if (report != null) {
                Text(
                    text = "${report.startDate} → ${report.endDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiniStat(if (isSinhala) "Watch Min" else "Watch Min", report.estimatedMinutesWatched?.let { String.format("%.0f", it) } ?: "—", StudioBlue)
                    MiniStat(if (isSinhala) "Avg View" else "Avg Sec", report.averageViewDurationSec?.let { "${String.format("%.0f", it)}s" } ?: "—", StudioGold)
                    MiniStat(if (isSinhala) "Retention" else "Avg View %", report.averageViewPercentage?.let { "${String.format("%.1f", it)}%" } ?: "—", StudioEmerald)
                    MiniStat(if (isSinhala) "+Subs" else "+Subs", report.subscribersGained?.toString() ?: "—", CrimsonRed)
                }
            } else {
                Text(
                    text = if (isSinhala) {
                        "Watch-time සහ retention දත්ත YouTube Analytics API (yt-analytics.readonly) හරහා පමණක් ලබාගනී. ව්‍යාජ retention දත්ත නොපෙන්වයි."
                    } else {
                        "Watch time and average view percentage come strictly from YouTube Analytics API v2 (yt-analytics.readonly). Retention metrics are never invented."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!notice.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = StudioGold)
                        Text(notice, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            OutlinedButton(
                onClick = onFetch,
                enabled = !loading,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("analyzer_fetch_private_analytics"),
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isSinhala) "සත්‍ය Analytics ලබාගන්න" else "Load Authorized Analytics")
            }
        }
    }
}

@Composable
private fun ChannelAuditContent(
    summary: ChannelAuditSummary?,
    isSinhala: Boolean,
    hasVideos: Boolean,
    onRefreshAudit: () -> Unit,
    onSelectVideoToAudit: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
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
                        text = if (isSinhala) "සම්පූර්ණ නාලිකා SEO විශ්ලේෂණය" else "Full Channel SEO Audit",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = onRefreshAudit, modifier = Modifier.testTag("analyzer_channel_refresh")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh channel audit")
                    }
                }
                if (summary == null || summary.totalAnalyzed == 0) {
                    Text(
                        text = if (isSinhala) {
                            "සම්පූර්ණ නාලිකාව විශ්ලේෂණය කිරීමට මුලින්ම ඔබේ YouTube නාලිකාව සම්බන්ධ කරන්න."
                        } else {
                            "Connect your real YouTube channel first to audit every synced video at once."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (hasVideos) {
                        Button(
                            onClick = onRefreshAudit,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text(if (isSinhala) "විශ්ලේෂණය අරඹන්න" else "Run Channel Audit")
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        SeoScoreGauge(
                            score = summary.averageSeoScore,
                            grade = summary.grade,
                            color = scoreTint(summary.averageSeoScore),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${summary.totalAnalyzed} " + (if (isSinhala) "වීඩියෝ විශ්ලේෂණය කළා" else "videos analyzed"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = (if (isSinhala) "සාමාන්‍ය නැරඹුම්: " else "Avg views: ") + Formatters.formatCompactCount(summary.avgViewsPerVideo),
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioBlue,
                            )
                            summary.avgEngagementRatePercent?.let { eng ->
                                Text(
                                    text = (if (isSinhala) "සාමාන්‍ය සම්බන්ධතාව: " else "Avg engagement: ") + "${String.format("%.2f", eng)}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StudioEmerald,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (summary != null && summary.totalAnalyzed > 0) {
            val top = summary.topVideo
            val weak = summary.weakestVideo
            if (top != null && weak != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HighlightVideoCard(
                        label = if (isSinhala) "ඉහළම වීඩියෝව" else "Top Performer",
                        video = top,
                        accent = StudioEmerald,
                        onClick = { onSelectVideoToAudit(top.videoId) },
                        modifier = Modifier.weight(1f),
                    )
                    HighlightVideoCard(
                        label = if (isSinhala) "අඩුම SEO ලකුණු" else "Needs Refresh",
                        video = weak,
                        accent = CrimsonRed,
                        onClick = { onSelectVideoToAudit(weak.videoId) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val recurring = if (isSinhala) summary.recurringWeakPointsSi else summary.recurringWeakPointsEn
            if (recurring.isNotEmpty()) {
                AuditInsightCard(
                    title = if (isSinhala) "නැවත නැවත හමුවන දුර්වලතා" else "Recurring Weak Points",
                    icon = Icons.Rounded.WarningAmber,
                    accent = CrimsonRed,
                ) {
                    recurring.forEach { (issue, count) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(issue, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Surface(shape = CircleShape, color = CrimsonRed.copy(alpha = 0.14f)) {
                                Text(
                                    text = "$count/${summary.totalAnalyzed}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonRed,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            val opportunities = if (isSinhala) summary.growthOpportunitiesSi else summary.growthOpportunitiesEn
            AuditInsightCard(
                title = if (isSinhala) "වර්ධන අවස්ථා" else "Growth Opportunities",
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                accent = StudioEmerald,
            ) {
                opportunities.forEach { BulletLine(it, StudioEmerald) }
            }

            Text(
                text = if (isSinhala) "වීඩියෝ අනුව ලකුණු (විවෘත කිරීමට ඔබන්න)" else "Per-Video Scores (tap to inspect)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            summary.perVideoResults.forEach { item ->
                val badgeColor = scoreTint(item.seoScore)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectVideoToAudit(item.videoId) }
                        .testTag("channel_audit_video_${item.videoId}"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${Formatters.formatCompactCount(item.viewCount)} views • " +
                                    "${item.likeCount?.let { Formatters.formatCompactCount(it) } ?: "—"} likes • " +
                                    "${item.commentCount?.let { Formatters.formatCompactCount(it) } ?: "—"} cmts",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = badgeColor.copy(alpha = 0.16f),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("${item.seoScore}", style = MaterialTheme.typography.titleMedium, color = badgeColor, fontWeight = FontWeight.Bold)
                                Text(item.grade, style = MaterialTheme.typography.labelSmall, color = badgeColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeoScoreGauge(score: Int, grade: String, color: Color) {
    Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
        val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        Canvas(modifier = Modifier.size(92.dp)) {
            val stroke = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = track,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                color = color,
                startAngle = 135f,
                sweepAngle = 270f * (score.coerceIn(0, 100) / 100f),
                useCenter = false,
                style = stroke,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = color,
            )
            Text(
                text = grade,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ScoreBar(label: String, value: Int, max: Int) {
    val pct = (value.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("$value / $max", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { pct },
            color = scoreTint((pct * 100).toInt()),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
        )
    }
}

@Composable
private fun AuditInsightCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun HighlightVideoCard(
    label: String,
    video: VideoAuditResult,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
            Text(
                video.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "SEO ${video.seoScore}/100 • ${Formatters.formatCompactCount(video.viewCount)} views",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BulletLine(text: String, accent: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.padding(top = 2.dp).size(15.dp),
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun scoreTint(score: Int): Color = when {
    score >= 80 -> StudioEmerald
    score >= 60 -> StudioGold
    else -> CrimsonRed
}

private fun copyToClipboard(
    context: Context,
    label: String,
    text: String,
    toastMessage: String,
    onToast: (String) -> Unit,
) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    onToast(toastMessage)
}
