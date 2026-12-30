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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppStrings
import com.example.core.Formatters
import com.example.data.local.AppSettingsEntity
import com.example.data.local.UserEntity
import com.example.ui.AdminOverviewState
import com.example.ui.components.MetricCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    strings: AppStrings,
    adminUser: UserEntity,
    state: AdminOverviewState,
    settings: AppSettingsEntity,
    onBack: () -> Unit,
    onToggleUserActive: (UserEntity) -> Unit,
    onUpdateSubscription: (UserEntity, String, String, String) -> Unit,
    onSaveSettings: (AppSettingsEntity) -> Unit,
) {
    if (adminUser.role != "ADMIN") {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(strings.adminPanel) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                    },
                )
            },
        ) { inner ->
            Column(
                modifier = Modifier.fillMaxSize().padding(inner).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Access denied. Administrator privileges required.")
            }
        }
        return
    }

    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var search by rememberSaveable { mutableStateOf("") }
    var quotaText by rememberSaveable(settings.freeDailyAiQuota) { mutableStateOf(settings.freeDailyAiQuota.toString()) }
    var monthlyLkr by rememberSaveable(settings.premiumMonthlyLkr) { mutableStateOf(settings.premiumMonthlyLkr.toString()) }
    var yearlyLkr by rememberSaveable(settings.premiumYearlyLkr) { mutableStateOf(settings.premiumYearlyLkr.toString()) }
    var monthlyUsd by rememberSaveable(settings.premiumMonthlyUsd) { mutableStateOf(settings.premiumMonthlyUsd.toString()) }
    var yearlyUsd by rememberSaveable(settings.premiumYearlyUsd) { mutableStateOf(settings.premiumYearlyUsd.toString()) }
    var maintenance by rememberSaveable(settings.maintenanceMode) { mutableStateOf(settings.maintenanceMode) }
    var supportEmail by rememberSaveable(settings.supportEmail) { mutableStateOf(settings.supportEmail) }

    val filteredUsers = state.users.filter {
        search.isBlank() ||
            it.email.contains(search, ignoreCase = true) ||
            it.displayName.contains(search, ignoreCase = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.adminPanel, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            ScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 12.dp) {
                listOf(
                    strings.usersTab,
                    strings.subscriptionsTab,
                    strings.paymentsTab,
                    strings.settingsTab,
                    strings.activityTab,
                ).forEachIndexed { idx, label ->
                    Tab(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        text = { Text(label) },
                        modifier = Modifier.testTag("admin_tab_$idx"),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Live Platform KPIs
                item {
                    Column(
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricCard("Total Users", state.totalUsers.toString(), Icons.Rounded.Group, Modifier.weight(1f), CrimsonRed)
                            MetricCard("Premium", state.premiumUsers.toString(), Icons.Rounded.WorkspacePremium, Modifier.weight(1f), StudioGold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricCard("Channels", state.connectedChannels.toString(), Icons.Rounded.Link, Modifier.weight(1f), StudioBlue)
                            MetricCard("AI Today", state.aiRunsToday.toString(), Icons.Rounded.AutoAwesome, Modifier.weight(1f), StudioEmerald)
                        }
                    }
                }

                when (tabIndex) {
                    0 -> {
                        item {
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                label = { Text(strings.search) },
                                singleLine = true,
                                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                            )
                        }
                        items(filteredUsers, key = { it.id }) { u ->
                            Surface(
                                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(u.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(u.role, u.role == "ADMIN")
                                            StatusPill(if (u.isActive) "Active" else "Suspended", u.isActive)
                                        }
                                    }
                                    if (u.id != adminUser.id) {
                                        OutlinedButton(
                                            onClick = { onToggleUserActive(u) },
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Text(if (u.isActive) "Suspend" else "Restore")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        items(state.users, key = { it.id }) { u ->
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
                                    Text("${u.displayName} (${u.email})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Current: ${u.plan} / ${u.billingCycle} / ${u.subscriptionStatus}", style = MaterialTheme.typography.bodyMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(
                                            selected = u.plan == "FREE",
                                            onClick = { onUpdateSubscription(u, "FREE", "NONE", "ACTIVE") },
                                            label = { Text("FREE") },
                                        )
                                        FilterChip(
                                            selected = u.plan == "PREMIUM" && u.billingCycle == "MONTHLY",
                                            onClick = { onUpdateSubscription(u, "PREMIUM", "MONTHLY", "ACTIVE") },
                                            label = { Text("PRO Monthly") },
                                        )
                                        FilterChip(
                                            selected = u.plan == "PREMIUM" && u.billingCycle == "YEARLY",
                                            onClick = { onUpdateSubscription(u, "PREMIUM", "YEARLY", "ACTIVE") },
                                            label = { Text("PRO Yearly") },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        if (state.payments.isEmpty()) {
                            item {
                                Text(
                                    "No payment transactions recorded yet. Payments require a live HTTPS webhook gateway.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                                )
                            }
                        } else {
                            items(state.payments, key = { it.id }) { p ->
                                Surface(
                                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("${p.userEmail} • ${p.plan} (${p.billingCycle})", fontWeight = FontWeight.Bold)
                                        Text("Ref: ${p.referenceId} • Status: ${p.status}", style = MaterialTheme.typography.bodyMedium)
                                        Text(Formatters.formatTimestamp(p.createdAt), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    3 -> {
                        item {
                            Surface(
                                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedTextField(
                                        value = quotaText,
                                        onValueChange = { quotaText = it },
                                        label = { Text("Free daily AI quota") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = monthlyLkr,
                                        onValueChange = { monthlyLkr = it },
                                        label = { Text("Premium Monthly (LKR)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = yearlyLkr,
                                        onValueChange = { yearlyLkr = it },
                                        label = { Text("Premium Yearly (LKR)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = monthlyUsd,
                                        onValueChange = { monthlyUsd = it },
                                        label = { Text("Premium Monthly (USD)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = yearlyUsd,
                                        onValueChange = { yearlyUsd = it },
                                        label = { Text("Premium Yearly (USD)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    OutlinedTextField(
                                        value = supportEmail,
                                        onValueChange = { supportEmail = it },
                                        label = { Text("Support email") },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("Maintenance Mode Banner")
                                        Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                                    }
                                    Button(
                                        onClick = {
                                            onSaveSettings(
                                                settings.copy(
                                                    freeDailyAiQuota = quotaText.toIntOrNull()?.coerceIn(1, 200) ?: 5,
                                                    premiumMonthlyLkr = monthlyLkr.toLongOrNull() ?: 2900L,
                                                    premiumYearlyLkr = yearlyLkr.toLongOrNull() ?: 29000L,
                                                    premiumMonthlyUsd = monthlyUsd.toDoubleOrNull() ?: 9.99,
                                                    premiumYearlyUsd = yearlyUsd.toDoubleOrNull() ?: 99.0,
                                                    maintenanceMode = maintenance,
                                                    supportEmail = supportEmail.trim(),
                                                ),
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = Color.White),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_settings_button"),
                                    ) {
                                        Text(strings.saveChanges)
                                    }
                                }
                            }
                        }
                    }
                    4 -> {
                        items(state.activity, key = { it.id }) { log ->
                            Surface(
                                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("[${log.category}] ${log.action}", fontWeight = FontWeight.SemiBold)
                                    Text("${log.actorEmail} — ${log.details}", style = MaterialTheme.typography.bodyMedium)
                                    Text(Formatters.formatTimestamp(log.timestamp), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
