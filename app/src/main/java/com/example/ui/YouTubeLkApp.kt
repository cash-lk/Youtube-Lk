package com.example.ui

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.AppStrings
import com.example.ui.components.ConfigRequiredDialog
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.YouTubeLkBrandBadge
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChannelScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SetupGuideScreen
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.YouTubeLkTheme

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_CHANNEL = "channel"
const val ROUTE_AI_STUDIO = "ai_studio"
const val ROUTE_PLANS = "plans"
const val ROUTE_PROFILE = "profile"
const val ROUTE_ADMIN = "admin"
const val ROUTE_SETUP = "setup"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouTubeLkApp(viewModel: YouTubeLkViewModel) {
    val context = LocalContext.current
    val prefs by viewModel.appPrefs.collectAsStateWithLifecycle()
    val isSessionLoaded by viewModel.isSessionLoaded.collectAsStateWithLifecycle()
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val channels by viewModel.connectedChannels.collectAsStateWithLifecycle()
    val channel by viewModel.activeChannel.collectAsStateWithLifecycle()
    val snapshots by viewModel.channelSnapshots.collectAsStateWithLifecycle()
    val videos by viewModel.videos.collectAsStateWithLifecycle()
    val aiState by viewModel.aiUiState.collectAsStateWithLifecycle()
    val analyzerState by viewModel.analyzerState.collectAsStateWithLifecycle()
    val aiHistory by viewModel.aiHistory.collectAsStateWithLifecycle()
    val aiRunsToday by viewModel.aiRunsToday.collectAsStateWithLifecycle()
    val contentPlans by viewModel.contentPlans.collectAsStateWithLifecycle()
    val payments by viewModel.userPayments.collectAsStateWithLifecycle()
    val activity by viewModel.userActivity.collectAsStateWithLifecycle()
    val adminState by viewModel.adminState.collectAsStateWithLifecycle()
    val hasOwnerAccount by viewModel.hasOwnerAccount.collectAsStateWithLifecycle()
    val authBusy by viewModel.authBusy.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val resetBanner by viewModel.resetCodeBanner.collectAsStateWithLifecycle()
    val channelBusy by viewModel.channelBusy.collectAsStateWithLifecycle()
    val channelError by viewModel.channelError.collectAsStateWithLifecycle()
    val backendHealth by viewModel.backendHealth.collectAsStateWithLifecycle()
    val backendCheckBusy by viewModel.backendCheckBusy.collectAsStateWithLifecycle()
    val backendStatusMessage by viewModel.backendStatusMessage.collectAsStateWithLifecycle()

    val strings = remember(prefs.languageCode) { AppStrings.forCode(prefs.languageCode) }
    val snackbarHostState = remember { SnackbarHostState() }
    var configDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Toast -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.ConfigRequired -> configDialog = event.serviceName to event.message
                is UiEvent.OpenExternalUrl -> {
                    val scheme = event.uri.scheme?.lowercase()
                    if (scheme == "https") {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, event.uri).apply {
                                addCategory(Intent.CATEGORY_BROWSABLE)
                            }
                            context.startActivity(intent)
                        }.onFailure {
                            snackbarHostState.showSnackbar("No browser available to open secure link.")
                        }
                    } else {
                        snackbarHostState.showSnackbar("Blocked non-HTTPS external link.")
                    }
                }
            }
        }
    }

    YouTubeLkTheme(
        darkTheme = prefs.darkTheme,
        isSinhala = strings.isSinhala,
    ) {
        if (!isSessionLoaded) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CrimsonRed)
            }
            return@YouTubeLkTheme
        }

        val activeUser = user
        if (activeUser == null) {
            AuthScreen(
                strings = strings,
                busy = authBusy,
                errorMessage = authError,
                resetBanner = resetBanner,
                hasOwnerAccount = hasOwnerAccount,
                onToggleLanguage = viewModel::toggleLanguage,
                onClearMessages = viewModel::clearAuthMessages,
                onSignIn = viewModel::signIn,
                onRegisterOwner = viewModel::registerOwner,
                onRequestReset = viewModel::requestPasswordReset,
                onApplyReset = viewModel::applyPasswordReset,
            )
            return@YouTubeLkTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD
        val isTopLevel = currentRoute in setOf(
            ROUTE_DASHBOARD, ROUTE_CHANNEL, ROUTE_AI_STUDIO, ROUTE_PLANS, ROUTE_PROFILE,
        )

        val destinations = remember(strings) {
            listOf(
                NavDestinationItem(ROUTE_DASHBOARD, strings.navDashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
                NavDestinationItem(ROUTE_CHANNEL, strings.navChannel, Icons.Rounded.Subscriptions, Icons.Outlined.Subscriptions),
                NavDestinationItem(ROUTE_AI_STUDIO, strings.navAiStudio, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
                NavDestinationItem(ROUTE_PLANS, strings.navPlans, Icons.Rounded.WorkspacePremium, Icons.Outlined.WorkspacePremium),
                NavDestinationItem(ROUTE_PROFILE, strings.navProfile, Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle),
            )
        }

        fun navigateTopLevel(route: String) {
            navController.navigate(route) {
                popUpTo(ROUTE_DASHBOARD) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        if (configDialog != null) {
            val (svc, msg) = configDialog!!
            ConfigRequiredDialog(
                serviceName = svc,
                message = msg,
                onDismiss = { configDialog = null },
                onOpenSetup = { navController.navigate(ROUTE_SETUP) },
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (isTopLevel) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                            ),
                            title = { YouTubeLkBrandBadge(compact = true) },
                            actions = {
                                if (activeUser.role == "ADMIN") {
                                    IconButton(
                                        onClick = { navController.navigate(ROUTE_ADMIN) },
                                        modifier = Modifier.testTag("topbar_admin_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = strings.adminPanel,
                                            tint = CrimsonRed,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = viewModel::toggleDarkTheme,
                                    modifier = Modifier.testTag("topbar_theme_button"),
                                ) {
                                    Icon(
                                        imageVector = if (prefs.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = stringResource(R.string.cd_theme),
                                    )
                                }
                                LanguageTogglePill(
                                    currentCode = strings.langCode,
                                    onToggle = viewModel::toggleLanguage,
                                    modifier = Modifier.padding(end = 10.dp),
                                )
                            },
                        )
                    }
                },
                bottomBar = {
                    if (isTopLevel && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${dest.route}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (isTopLevel && useRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    },
                                    modifier = Modifier.testTag("rail_${dest.route}"),
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                strings = strings,
                                user = activeUser,
                                settings = settings,
                                channels = channels,
                                channel = channel,
                                snapshots = snapshots,
                                videos = videos,
                                aiRunsToday = aiRunsToday,
                                recentActivity = activity,
                                channelBusy = channelBusy,
                                onSelectChannel = viewModel::selectActiveChannel,
                                onNavigateChannel = { navigateTopLevel(ROUTE_CHANNEL) },
                                onNavigateAiStudio = { navigateTopLevel(ROUTE_AI_STUDIO) },
                                onOpenAnalyzer = {
                                    viewModel.openAnalyzerTab(mode = if (videos.isNotEmpty()) 1 else 0)
                                    navigateTopLevel(ROUTE_AI_STUDIO)
                                },
                                onSyncNow = { viewModel.syncChannelNow() },
                                onSyncAll = viewModel::syncAllChannels,
                                onOpenSetup = { navController.navigate(ROUTE_SETUP) },
                            )
                        }
                        composable(ROUTE_CHANNEL) {
                            ChannelScreen(
                                strings = strings,
                                channels = channels,
                                activeChannel = channel,
                                videos = videos,
                                busy = channelBusy,
                                errorMessage = channelError,
                                onConnectOAuth = viewModel::launchGoogleOAuth,
                                onConnectHandle = viewModel::connectByHandleOrId,
                                onSelectActiveChannel = viewModel::selectActiveChannel,
                                onSyncChannel = { channelId -> viewModel.syncChannelNow(channelId) },
                                onSyncAll = viewModel::syncAllChannels,
                                onDisconnectChannel = { channelId -> viewModel.disconnectChannel(channelId) },
                                onAnalyzeVideo = { videoId ->
                                    viewModel.selectVideoForAnalyzer(videoId, autoAudit = true)
                                    navigateTopLevel(ROUTE_AI_STUDIO)
                                },
                                onOpenSetup = { navController.navigate(ROUTE_SETUP) },
                            )
                        }
                        composable(ROUTE_AI_STUDIO) {
                            AiStudioScreen(
                                strings = strings,
                                user = activeUser,
                                aiState = aiState,
                                analyzerState = analyzerState,
                                videos = videos,
                                aiHistory = aiHistory,
                                contentPlans = contentPlans,
                                aiRunsToday = aiRunsToday,
                                freeQuota = settings.freeDailyAiQuota,
                                onSelectTool = viewModel::selectAiTool,
                                onRunTool = viewModel::runAiTool,
                                onDeleteHistory = viewModel::deleteAiHistory,
                                onAddPlan = viewModel::addContentPlan,
                                onCyclePlanStatus = viewModel::cyclePlanStatus,
                                onDeletePlan = viewModel::deleteContentPlan,
                                onAnalyzerSetMode = viewModel::setAnalyzerMode,
                                onAnalyzerSelectVideo = viewModel::selectVideoForAnalyzer,
                                onAnalyzerUpdateDraft = { title, desc, script, thumb ->
                                    viewModel.updateAnalyzerDraft(title, desc, script, thumb)
                                },
                                onAnalyzerRunAudit = viewModel::runSingleVideoAudit,
                                onAnalyzerRunChannelAudit = viewModel::runChannelAudit,
                                onAnalyzerLoadAnalytics = viewModel::loadPrivateAnalytics,
                                onCompetitorUpdateQuery = viewModel::updateCompetitorQuery,
                                onCompetitorAnalyze = { viewModel.analyzeCompetitorChannel() },
                                onConsumeRequestedSection = viewModel::consumeRequestedStudioSection,
                                onNavigatePlans = { navigateTopLevel(ROUTE_PLANS) },
                                onOpenSetup = { navController.navigate(ROUTE_SETUP) },
                                onToast = { msg -> viewModel.showMessage(msg) },
                            )
                        }
                        composable(ROUTE_PLANS) {
                            PlansScreen(
                                strings = strings,
                                user = activeUser,
                                settings = settings,
                                payments = payments,
                                onStartCheckout = viewModel::startCheckout,
                                onRequestCancel = viewModel::requestCancelSubscription,
                                onOpenSetup = { navController.navigate(ROUTE_SETUP) },
                            )
                        }
                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                strings = strings,
                                user = activeUser,
                                darkTheme = prefs.darkTheme,
                                connectedChannelCount = channels.size,
                                onSaveProfile = viewModel::saveProfile,
                                onToggleTheme = viewModel::toggleDarkTheme,
                                onSetLanguage = viewModel::setLanguage,
                                onOpenAdmin = { navController.navigate(ROUTE_ADMIN) },
                                onOpenSetup = { navController.navigate(ROUTE_SETUP) },
                                onSignOut = viewModel::signOut,
                            )
                        }
                        composable(ROUTE_ADMIN) {
                            AdminPanelScreen(
                                strings = strings,
                                adminUser = activeUser,
                                state = adminState,
                                settings = settings,
                                onBack = { navController.popBackStack() },
                                onToggleUserActive = viewModel::adminToggleUserActive,
                                onUpdateSubscription = viewModel::adminChangeSubscription,
                                onSaveSettings = viewModel::adminSaveSettings,
                            )
                        }
                        composable(ROUTE_SETUP) {
                            SetupGuideScreen(
                                strings = strings,
                                customBackendUrl = prefs.customBackendUrl,
                                ownerAccessToken = prefs.ownerAccessToken,
                                backendHealth = backendHealth,
                                backendCheckBusy = backendCheckBusy,
                                backendStatusMessage = backendStatusMessage,
                                onTestConnection = viewModel::testBackendConnection,
                                onSaveBackendUrl = { url, token -> viewModel.saveBackendUrl(url, token) },
                                onClearBackendUrl = viewModel::clearBackendUrl,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}
