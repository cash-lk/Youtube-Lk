package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppStrings
import com.example.core.Formatters
import com.example.core.SecretConfig
import com.example.data.AiToolCatalog
import com.example.data.AiToolDefinition
import com.example.data.local.AiGenerationEntity
import com.example.data.local.ContentPlanEntity
import com.example.data.local.UserEntity
import com.example.data.local.YouTubeVideoEntity
import com.example.ui.AiToolUiState
import com.example.ui.ViralAnalyzerUiState
import com.example.ui.components.ConfigRequiredBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioGold
import java.io.File

@Composable
fun AiStudioScreen(
    strings: AppStrings,
    user: UserEntity,
    aiState: AiToolUiState,
    analyzerState: ViralAnalyzerUiState,
    videos: List<YouTubeVideoEntity>,
    aiHistory: List<AiGenerationEntity>,
    contentPlans: List<ContentPlanEntity>,
    aiRunsToday: Int,
    freeQuota: Int,
    onSelectTool: (String) -> Unit,
    onRunTool: (AiToolDefinition, String, String) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onAddPlan: (String, String, String, Long, String) -> Unit,
    onCyclePlanStatus: (ContentPlanEntity) -> Unit,
    onDeletePlan: (Long) -> Unit,
    onAnalyzerSetMode: (Int) -> Unit,
    onAnalyzerSelectVideo: (String, Boolean) -> Unit,
    onAnalyzerUpdateDraft: (String, String, String, String) -> Unit,
    onAnalyzerRunAudit: (String) -> Unit,
    onAnalyzerRunChannelAudit: () -> Unit,
    onAnalyzerLoadAnalytics: (String?) -> Unit,
    onCompetitorUpdateQuery: (String) -> Unit,
    onCompetitorAnalyze: () -> Unit,
    onConsumeRequestedSection: () -> Unit,
    onNavigatePlans: () -> Unit,
    onOpenSetup: () -> Unit,
    onToast: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var section by rememberSaveable { mutableStateOf(0) } // 0 = Analyzer, 1 = Tools, 2 = Planner, 3 = History
    LaunchedEffect(analyzerState.requestedStudioSection) {
        val target = analyzerState.requestedStudioSection
        if (target != null) {
            section = target
            onConsumeRequestedSection()
        }
    }
    var promptText by rememberSaveable(aiState.selectedToolId) { mutableStateOf("") }
    var outputLang by rememberSaveable { mutableStateOf(strings.langCode) }
    var showAddPlanDialog by rememberSaveable { mutableStateOf(false) }
    var newPlanTitle by rememberSaveable { mutableStateOf("") }
    var newPlanTopic by rememberSaveable { mutableStateOf("") }
    var newPlanFormat by rememberSaveable { mutableStateOf("LONG") }
    var newPlanNotes by rememberSaveable { mutableStateOf("") }

    val selectedTool = AiToolCatalog.byId(aiState.selectedToolId)
    val isPremium = user.plan == "PREMIUM" && user.subscriptionStatus == "ACTIVE" || user.role == "ADMIN"
    val locked = selectedTool.isPremiumOnly && !isPremium
    val bannerPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ai_studio_banner_1798656457135)
    } else null

    if (showAddPlanDialog) {
        AlertDialog(
            onDismissRequest = { showAddPlanDialog = false },
            title = { Text(strings.addPlanItem) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPlanTitle,
                        onValueChange = { newPlanTitle = it },
                        label = { Text("Video title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("planner_title_input"),
                    )
                    OutlinedTextField(
                        value = newPlanTopic,
                        onValueChange = { newPlanTopic = it },
                        label = { Text("Topic / Hook") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LONG", "SHORT", "LIVE").forEach { fmt ->
                            FilterChip(
                                selected = newPlanFormat == fmt,
                                onClick = { newPlanFormat = fmt },
                                label = { Text(fmt) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newPlanNotes,
                        onValueChange = { newPlanNotes = it },
                        label = { Text("Notes / B-roll ideas") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPlanTitle.isNotBlank()) {
                            onAddPlan(
                                newPlanTitle,
                                newPlanTopic,
                                newPlanFormat,
                                System.currentTimeMillis() + 86_400_000L * 2,
                                newPlanNotes,
                            )
                            newPlanTitle = ""
                            newPlanTopic = ""
                            newPlanNotes = ""
                            showAddPlanDialog = false
                        }
                    },
                    modifier = Modifier.testTag("planner_save_button"),
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPlanDialog = false }) { Text(strings.cancel) }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // AI Studio Banner
        item {
            Box(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .aspectRatio(2.35f)
                    .clip(RoundedCornerShape(22.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_ai_studio_banner_1798656457135,
                    contentDescription = stringResource(R.string.cd_ai_banner),
                    placeholder = bannerPreview,
                    error = bannerPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Black.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.25f)),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.aiStudioTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = strings.aiStudioSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatusPill(
                            label = if (SecretConfig.isGeminiConfigured) "Gemini Live" else "Setup Needed",
                            isConfigured = SecretConfig.isGeminiConfigured,
                        )
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
                            Text(
                                text = if (isPremium) "Unlimited" else "$aiRunsToday / $freeQuota today",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
            ) {
                SegmentedButton(
                    selected = section == 0,
                    onClick = { section = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 4),
                    modifier = Modifier.testTag("ai_tab_analyzer"),
                ) {
                    Text(
                        if (strings.isSinhala) "විශ්ලේෂක" else "Analyzer",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SegmentedButton(
                    selected = section == 1,
                    onClick = { section = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 4),
                    modifier = Modifier.testTag("ai_tab_tools"),
                ) {
                    Text("8 Tools", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = section == 2,
                    onClick = { section = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 4),
                    modifier = Modifier.testTag("ai_tab_planner"),
                ) {
                    Text("Plan (${contentPlans.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SegmentedButton(
                    selected = section == 3,
                    onClick = { section = 3 },
                    shape = SegmentedButtonDefaults.itemShape(3, 4),
                    modifier = Modifier.testTag("ai_tab_history"),
                ) {
                    Text(strings.history, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (section == 0) {
            item {
                ViralAnalyzerContent(
                    strings = strings,
                    videos = videos,
                    state = analyzerState,
                    onSetMode = onAnalyzerSetMode,
                    onSelectVideo = onAnalyzerSelectVideo,
                    onUpdateDraft = onAnalyzerUpdateDraft,
                    onRunAudit = onAnalyzerRunAudit,
                    onRunChannelAudit = onAnalyzerRunChannelAudit,
                    onLoadPrivateAnalytics = onAnalyzerLoadAnalytics,
                    onCompetitorUpdateQuery = onCompetitorUpdateQuery,
                    onCompetitorAnalyze = onCompetitorAnalyze,
                    onOpenSetup = onOpenSetup,
                    onToast = onToast,
                    modifier = Modifier.widthIn(max = 720.dp),
                )
            }
        } else if (section == 1) {
            if (!SecretConfig.isGeminiConfigured) {
                item {
                    ConfigRequiredBanner(
                        title = "Firebase AI Logic or Backend Required",
                        message = "Gemini AI features require Firebase AI Logic (zero API keys in the APK) or a deployed BACKEND_BASE_URL proxy keeping GEMINI_API_KEY server-side. No fake AI text is generated.",
                        ctaLabel = strings.setupGuide,
                        onOpenSetup = onOpenSetup,
                        modifier = Modifier.widthIn(max = 720.dp),
                    )
                }
            }

            // 8 Tool Selector Cards (2-column pairs)
            item {
                Column(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AiToolCatalog.allTools.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { tool ->
                                val isSelected = tool.id == selectedTool.id
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) CrimsonRed else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectTool(tool.id) }
                                        .testTag("ai_tool_${tool.id}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = tool.icon,
                                                contentDescription = tool.title(strings.isSinhala),
                                                tint = if (isSelected) CrimsonRed else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            if (tool.isPremiumOnly) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = StudioGold.copy(alpha = 0.2f),
                                                ) {
                                                    Text(
                                                        text = strings.premiumOnlyBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = StudioGold,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = tool.title(strings.isSinhala),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = tool.subtitle(strings.isSinhala),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Active Tool Generator Card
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(selectedTool.icon, contentDescription = null, tint = CrimsonRed)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedTool.title(strings.isSinhala),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = selectedTool.subtitle(strings.isSinhala),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (!selectedTool.isImageTool) {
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
                        }

                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            label = { Text("Video topic / prompt") },
                            placeholder = { Text(selectedTool.placeholder(strings.isSinhala)) },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_prompt_input"),
                        )

                        if (locked) {
                            Button(
                                onClick = onNavigatePlans,
                                colors = ButtonDefaults.buttonColors(containerColor = StudioGold, contentColor = Color.Black),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("ai_upgrade_button"),
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.upgradeToPremium, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = { onRunTool(selectedTool, promptText, outputLang) },
                                enabled = !aiState.isRunning,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("ai_generate_button"),
                            ) {
                                if (aiState.isRunning) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.generating)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.generateBtn, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (!aiState.errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                            ) {
                                Text(
                                    text = aiState.errorMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                )
                            }
                        }

                        val latest = aiState.latestOutput
                        if (latest != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (!latest.imageFilePath.isNullOrBlank()) {
                                        AsyncImage(
                                            model = File(latest.imageFilePath),
                                            contentDescription = "Generated AI thumbnail",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f)
                                                .clip(RoundedCornerShape(12.dp)),
                                        )
                                    }
                                    Text(
                                        text = latest.outputText,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(latest.outputText))
                                                onToast(strings.copied)
                                            },
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.copy)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val send = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, latest.outputText)
                                                }
                                                context.startActivity(Intent.createChooser(send, strings.share))
                                            },
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(strings.share)
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            newPlanTitle = promptText.take(60)
                                            newPlanTopic = latest.outputText.take(120)
                                            showAddPlanDialog = true
                                        },
                                    ) {
                                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.saveToPlanner)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (section == 2) {
            item {
                Row(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.planTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Button(
                        onClick = { showAddPlanDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = Color.White),
                        modifier = Modifier.height(48.dp).testTag("planner_add_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addPlanItem)
                    }
                }
            }
            if (contentPlans.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            text = "No videos planned yet. Add your next upload or save an output from the AI Content Planner tool.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(contentPlans, key = { it.id }) { plan ->
                    Surface(
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(plan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (plan.topic.isNotBlank()) {
                                    Text(
                                        plan.topic,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "${plan.format} • ${Formatters.formatShortDate(plan.scheduledDateMillis)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = CrimsonRed.copy(alpha = 0.14f),
                                        modifier = Modifier.clickable { onCyclePlanStatus(plan) },
                                    ) {
                                        Text(
                                            text = plan.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CrimsonRed,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { onDeletePlan(plan.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (aiHistory.isEmpty()) {
                item {
                    Text(
                        text = "No AI generations saved yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    )
                }
            } else {
                items(aiHistory, key = { it.id }) { item ->
                    val toolLabel = if (item.toolId == "viral_analyzer") {
                        if (strings.isSinhala) "වයිරල් වීඩියෝ විශ්ලේෂකය" else "Viral Video Analyzer"
                    } else {
                        AiToolCatalog.byId(item.toolId).title(strings.isSinhala)
                    }
                    Surface(
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "$toolLabel • ${item.language.uppercase()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CrimsonRed,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                IconButton(onClick = { onDeleteHistory(item.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete),
                                    )
                                }
                            }
                            if (!item.imageFilePath.isNullOrBlank()) {
                                AsyncImage(
                                    model = File(item.imageFilePath),
                                    contentDescription = "Saved AI thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                            }
                            Text(
                                text = item.prompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = item.outputText,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 6,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = Formatters.formatTimestamp(item.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
