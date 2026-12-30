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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.core.Formatters
import com.example.core.SecretConfig
import com.example.data.local.AppSettingsEntity
import com.example.data.local.PaymentRecordEntity
import com.example.data.local.UserEntity
import com.example.ui.components.ConfigRequiredBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioGold

@Composable
fun PlansScreen(
    strings: AppStrings,
    user: UserEntity,
    settings: AppSettingsEntity,
    payments: List<PaymentRecordEntity>,
    onStartCheckout: (String, String) -> Unit,
    onRequestCancel: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    var cycle by rememberSaveable { mutableStateOf("MONTHLY") }
    var currency by rememberSaveable { mutableStateOf("LKR") }
    val isPremium = user.plan == "PREMIUM" && user.subscriptionStatus == "ACTIVE"

    val priceLabel = if (currency == "LKR") {
        if (cycle == "YEARLY") Formatters.formatCurrencyLkr(settings.premiumYearlyLkr)
        else Formatters.formatCurrencyLkr(settings.premiumMonthlyLkr)
    } else {
        if (cycle == "YEARLY") Formatters.formatCurrencyUsd(settings.premiumYearlyUsd)
        else Formatters.formatCurrencyUsd(settings.premiumMonthlyUsd)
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
                Text(
                    text = strings.navPlans,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                StatusPill(
                    label = if (SecretConfig.isPaymentConfigured) "Gateway Ready" else "No Gateway",
                    isConfigured = SecretConfig.isPaymentConfigured,
                )
            }
        }

        if (!SecretConfig.isPaymentConfigured) {
            item {
                ConfigRequiredBanner(
                    title = "Payment Backend Not Connected",
                    message = "Deploy /backend/server.js with your Stripe or PayHere server secrets and set the public HTTPS BACKEND_BASE_URL. No mock payment confirmations are created inside the app.",
                    ctaLabel = strings.setupGuide,
                    onOpenSetup = onOpenSetup,
                    modifier = Modifier.widthIn(max = 720.dp),
                )
            }
        }

        item {
            Surface(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(strings.currentPlan, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (isPremium) "${strings.premiumPlan} (${user.billingCycle})" else strings.freePlan,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Status: ${user.subscriptionStatus}" +
                            (user.subscriptionExpiresAt?.let { " • Renews ${Formatters.formatShortDate(it)}" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isPremium && user.subscriptionStatus == "ACTIVE") {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = onRequestCancel,
                            modifier = Modifier.height(48.dp).testTag("plans_cancel_button"),
                        ) {
                            Text("Request Cancellation")
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = cycle == "MONTHLY",
                        onClick = { cycle = "MONTHLY" },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("plans_cycle_monthly"),
                    ) { Text(strings.monthly) }
                    SegmentedButton(
                        selected = cycle == "YEARLY",
                        onClick = { cycle = "YEARLY" },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("plans_cycle_yearly"),
                    ) { Text("${strings.yearly} (Save)") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = currency == "LKR", onClick = { currency = "LKR" }, label = { Text("LKR (Sri Lanka)") })
                    FilterChip(selected = currency == "USD", onClick = { currency = "USD" }, label = { Text("USD (Global)") })
                }
            }
        }

        // Free Plan Card
        item {
            Surface(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(strings.freePlan, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (currency == "LKR") "LKR 0 / month" else "$0 / month",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    PlanBenefit("Real YouTube channel analytics & growth snapshots", included = true)
                    PlanBenefit("${settings.freeDailyAiQuota} AI tool runs per day (Title, Desc, SEO, Ideas, Hashtags, Planner)", included = true)
                    PlanBenefit("AI Script Writer & 16:9 Thumbnail Generator", included = false)
                    PlanBenefit("Unlimited daily AI generations", included = false)
                }
            }
        }

        // Premium Plan Card
        item {
            Surface(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(2.dp, CrimsonRed),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = StudioGold)
                        Text(strings.premiumPlan, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "$priceLabel / ${if (cycle == "YEARLY") "year" else "month"}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrimsonRed,
                        fontWeight = FontWeight.Bold,
                    )
                    PlanBenefit("Unlimited daily AI runs across all 8 Creator Tools", included = true)
                    PlanBenefit("AI Script Writer (English & සිංහල)", included = true)
                    PlanBenefit("AI 16:9 Thumbnail Image Generator", included = true)
                    PlanBenefit("Priority multi-channel snapshots & exports", included = true)

                    Button(
                        onClick = { onStartCheckout(cycle, currency) },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed, contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("plans_checkout_button"),
                    ) {
                        Text(strings.subscribeNow, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = "Subscriptions activate strictly after server-verified payment webhook confirmation.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Payment Records
        item {
            Text(
                text = strings.billingHistory,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
            )
        }

        if (payments.isEmpty()) {
            item {
                Text(
                    text = strings.noPaymentsYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                )
            }
        } else {
            items(payments, key = { it.id }) { p ->
                Surface(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("${p.plan} (${p.billingCycle})", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${p.referenceId} • ${Formatters.formatTimestamp(p.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                if (p.currency == "USD") Formatters.formatCurrencyUsd(p.amountUsd)
                                else Formatters.formatCurrencyLkr(p.amountLkr),
                                fontWeight = FontWeight.Bold,
                            )
                            Text(p.status, style = MaterialTheme.typography.labelSmall, color = StudioGold)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PlanBenefit(text: String, included: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (included) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
            contentDescription = null,
            tint = if (included) StudioEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (included) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
