package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.navigation.SentinelRoutes
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AntiScamScreen
import com.example.ui.screens.AntivirusScannerScreen
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.AppManagerScreen
import com.example.ui.screens.BatteryOptimizationScreen
import com.example.ui.screens.BiometricLockGate
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DatabaseUpdatesScreen
import com.example.ui.screens.DeviceAuditScreen
import com.example.ui.screens.FirewallScreen
import com.example.ui.screens.HowToUseScreen
import com.example.ui.screens.InternetSecurityScreen
import com.example.ui.screens.LiveScanProgressScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionSetupScreen
import com.example.ui.screens.PrivacyAdvisorScreen
import com.example.ui.screens.PrivacyDashboardScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ProtectionHubScreen
import com.example.ui.screens.QrSecurityScannerScreen
import com.example.ui.screens.QuarantineScreen
import com.example.ui.screens.RansomwareShieldScreen
import com.example.ui.screens.ReportsScreen
import com.example.security.advisor.configureAppCheck
import com.example.security.web.IncomingUrlEvent
import com.example.security.web.VerdictLevel
import com.example.ui.components.StatusPill
import com.example.ui.screens.ScanResultsScreen
import com.example.ui.screens.SecurityAdvisorScreen
import com.example.ui.screens.SecurityHistoryScreen
import com.example.ui.screens.SecurityLogsScreen
import com.example.ui.screens.SecurityToolsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SmartCleanupScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ThreatDetailsScreen
import com.example.ui.screens.VpnConfigurationScreen
import com.example.ui.screens.WifiSecurityScreen
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.SentinelGuardTheme
import com.example.ui.theme.resolveDarkTheme
import com.example.ui.viewmodel.SentinelViewModel
import java.util.Locale

val LocalHostActivity = staticCompositionLocalOf<FragmentActivity?> { null }

class MainActivity : FragmentActivity() {

    private val viewModel: SentinelViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase operations.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        handleIncomingShareIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val baseContext = LocalContext.current
            val localizedContext = remember(settings.languageCode, baseContext) {
                val locale = Locale.forLanguageTag(settings.languageCode)
                val config = Configuration(baseContext.resources.configuration)
                config.setLocale(locale)
                baseContext.createConfigurationContext(config)
            }

            val isDark = resolveDarkTheme(settings.themeMode)
            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalHostActivity provides this@MainActivity
            ) {
                SentinelGuardTheme(themeMode = settings.themeMode) {
                    SentinelGuardAppRoot(viewModel = viewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_VIEW -> {
                val url = intent.dataString?.trim()
                if (!url.isNullOrBlank() && (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true))) {
                    viewModel.scanIncomingUrlInRealTime(url, source = "Incoming Link")
                }
            }
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                    if (!shared.isNullOrBlank()) {
                        if (shared.startsWith("http://", ignoreCase = true) || shared.startsWith("https://", ignoreCase = true)) {
                            viewModel.scanIncomingUrlInRealTime(shared, source = "Shared Link")
                        } else {
                            viewModel.setIncomingSharedText(shared)
                        }
                    }
                }
            }
        }
    }
}

private data class BottomNavItem(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun SentinelGuardAppRoot(viewModel: SentinelViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val appUnlocked by viewModel.appUnlocked.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val sharedText by viewModel.incomingSharedText.collectAsStateWithLifecycle()
    val urlGuardState by viewModel.urlGuardState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(urlGuardState.safeReadyUrl) {
        val safeUrl = urlGuardState.safeReadyUrl
        if (!safeUrl.isNullOrBlank()) {
            viewModel.consumeSafeUrlToOpen()
            snackbarHostState.showSnackbar("Verified safe by Protiron URL Guard: $safeUrl")
        }
    }

    // If user shared suspicious text via Android Share Sheet, route straight to Anti-Scam analyzer
    LaunchedEffect(sharedText, settings.onboardingCompleted) {
        if (!sharedText.isNullOrBlank() && settings.onboardingCompleted) {
            navController.navigate(SentinelRoutes.AntiScam)
        }
    }

    // Biometric App Lock gate when enabled and user has completed onboarding
    if (settings.biometricLockEnabled && settings.onboardingCompleted && !appUnlocked) {
        BiometricLockGate(
            title = "Protiron (প্রতিরন) Locked",
            subtitle = "Authenticate with biometrics or your device lock to protect app launch & security settings.",
            onAuthenticated = { viewModel.setAppUnlocked(true) }
        )
        return
    }

    val navItems = remember {
        listOf(
            BottomNavItem(SentinelRoutes.Dashboard, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            BottomNavItem(SentinelRoutes.Scanner, R.string.nav_scan, Icons.Filled.Radar, Icons.Outlined.Radar, "nav_scan"),
            BottomNavItem(SentinelRoutes.PrivacyDashboard, R.string.nav_privacy, Icons.Filled.PrivacyTip, Icons.Outlined.PrivacyTip, "nav_privacy"),
            BottomNavItem(SentinelRoutes.Protection, R.string.nav_protection, Icons.Filled.Shield, Icons.Outlined.Shield, "nav_protection"),
            BottomNavItem(SentinelRoutes.Settings, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showTopLevelNav = currentDestination != null && (
        currentDestination.hasRoute<SentinelRoutes.Dashboard>() ||
            currentDestination.hasRoute<SentinelRoutes.Scanner>() ||
            currentDestination.hasRoute<SentinelRoutes.PrivacyDashboard>() ||
            currentDestination.hasRoute<SentinelRoutes.Protection>() ||
            currentDestination.hasRoute<SentinelRoutes.Settings>()
        )

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp && showTopLevelNav

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                    selectedIconColor = LocalSentinelColors.current.accentGold,
                                    selectedTextColor = LocalSentinelColors.current.accentGold,
                                    indicatorColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = SentinelRoutes.Splash,
                    modifier = Modifier.weight(1f)
                ) {
                    composable<SentinelRoutes.Splash> {
                        SplashScreen(
                            onboardingCompleted = settings.onboardingCompleted,
                            onNavigateOnboarding = {
                                navController.navigate(SentinelRoutes.Onboarding) {
                                    popUpTo<SentinelRoutes.Splash> { inclusive = true }
                                }
                            },
                            onNavigateDashboard = {
                                navController.navigate(SentinelRoutes.Dashboard) {
                                    popUpTo<SentinelRoutes.Splash> { inclusive = true }
                                }
                            }
                        )
                    }

                    composable<SentinelRoutes.Onboarding> {
                        OnboardingScreen(
                            onFinished = { navController.navigate(SentinelRoutes.PermissionSetup) },
                            onSkip = {
                                viewModel.completeOnboarding()
                                navController.navigate(SentinelRoutes.Dashboard) {
                                    popUpTo<SentinelRoutes.Onboarding> { inclusive = true }
                                }
                            }
                        )
                    }

                    composable<SentinelRoutes.PermissionSetup> {
                        PermissionSetupScreen(
                            onCompleteSetup = {
                                viewModel.completeOnboarding()
                                navController.navigate(SentinelRoutes.Dashboard) {
                                    popUpTo<SentinelRoutes.Onboarding> { inclusive = true }
                                }
                            }
                        )
                    }

                    // 1. Home Dashboard
                    composable<SentinelRoutes.Dashboard> {
                        DashboardScreen(
                            viewModel = viewModel,
                            onStartSmartScan = { navController.navigate(SentinelRoutes.LiveScanProgress) },
                            onOpenAppLock = { navController.navigate(SentinelRoutes.AppLock) },
                            onOpenBatteryOptimization = { navController.navigate(SentinelRoutes.BatteryOptimization) },
                            onOpenInternetSecurity = { navController.navigate(SentinelRoutes.InternetSecurity) },
                            onOpenFirewall = { navController.navigate(SentinelRoutes.Firewall) },
                            onOpenWifiSecurity = { navController.navigate(SentinelRoutes.WifiSecurity) },
                            onOpenPrivacyAdvisor = { navigateTopLevel(SentinelRoutes.PrivacyDashboard) },
                            onOpenDeviceAudit = { navController.navigate(SentinelRoutes.DeviceAudit) },
                            onOpenDbUpdates = { navController.navigate(SentinelRoutes.DatabaseUpdates) },
                            onOpenHistory = { navController.navigate(SentinelRoutes.SecurityHistory) },
                            onOpenSecurityLogs = { navController.navigate(SentinelRoutes.SecurityLogs) },
                            onOpenReports = { navController.navigate(SentinelRoutes.Reports) },
                            onOpenScanResults = { id -> navController.navigate(SentinelRoutes.ScanResults(id)) },
                            onOpenThreatDetails = { id -> navController.navigate(SentinelRoutes.ThreatDetails(id)) },
                            onOpenQuarantine = { navController.navigate(SentinelRoutes.Quarantine) },
                            onOpenSecurityAdvisor = { navController.navigate(SentinelRoutes.SecurityAdvisor) },
                            onOpenSmartCleanup = { navController.navigate(SentinelRoutes.SmartCleanup) },
                            onOpenVpnConfig = { navController.navigate(SentinelRoutes.VpnConfig) },
                            onOpenSettings = { navigateTopLevel(SentinelRoutes.Settings) }
                        )
                    }

                    // 2. Scanner Hub
                    composable<SentinelRoutes.Scanner> {
                        AntivirusScannerScreen(
                            viewModel = viewModel,
                            onNavigateLiveScan = { navController.navigate(SentinelRoutes.LiveScanProgress) },
                            onOpenQuarantine = { navController.navigate(SentinelRoutes.Quarantine) },
                            onOpenDbUpdates = { navController.navigate(SentinelRoutes.DatabaseUpdates) },
                            onOpenScanResults = { id -> navController.navigate(SentinelRoutes.ScanResults(id)) }
                        )
                    }

                    composable<SentinelRoutes.LiveScanProgress> {
                        LiveScanProgressScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenResults = { id ->
                                navController.navigate(SentinelRoutes.ScanResults(id)) {
                                    popUpTo<SentinelRoutes.LiveScanProgress> { inclusive = true }
                                }
                            },
                            onOpenThreatDetails = { id -> navController.navigate(SentinelRoutes.ThreatDetails(id)) }
                        )
                    }

                    composable<SentinelRoutes.ScanResults> { entry ->
                        val args = entry.toRoute<SentinelRoutes.ScanResults>()
                        ScanResultsScreen(
                            scanId = args.scanId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenThreatDetails = { id -> navController.navigate(SentinelRoutes.ThreatDetails(id)) },
                            onScanAgain = {
                                viewModel.startScan(com.example.security.scanner.ScanMode.QUICK)
                                navController.navigate(SentinelRoutes.LiveScanProgress)
                            }
                        )
                    }

                    composable<SentinelRoutes.ThreatDetails> { entry ->
                        val args = entry.toRoute<SentinelRoutes.ThreatDetails>()
                        ThreatDetailsScreen(
                            threatId = args.threatId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenQuarantine = { navController.navigate(SentinelRoutes.Quarantine) }
                        )
                    }

                    composable<SentinelRoutes.Quarantine> {
                        QuarantineScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }

                    // 3. Privacy Dashboard (Top-Level Tab)
                    composable<SentinelRoutes.PrivacyDashboard> {
                        PrivacyDashboardScreen(
                            viewModel = viewModel,
                            onOpenFullPrivacyAdvisor = { navController.navigate(SentinelRoutes.PrivacyAdvisor) },
                            onOpenBatteryOptimization = { navController.navigate(SentinelRoutes.BatteryOptimization) }
                        )
                    }

                    // 4. Protection Hub & Sub-modules
                    composable<SentinelRoutes.Protection> {
                        ProtectionHubScreen(
                            viewModel = viewModel,
                            onOpenBatteryOptimization = { navController.navigate(SentinelRoutes.BatteryOptimization) },
                            onOpenInternetSecurity = { navController.navigate(SentinelRoutes.InternetSecurity) },
                            onOpenFirewall = { navController.navigate(SentinelRoutes.Firewall) },
                            onOpenWifiSecurity = { navController.navigate(SentinelRoutes.WifiSecurity) },
                            onOpenPrivacyAdvisor = { navController.navigate(SentinelRoutes.PrivacyAdvisor) },
                            onOpenAppManager = { navController.navigate(SentinelRoutes.AppManager) },
                            onOpenAntiScam = { navController.navigate(SentinelRoutes.AntiScam) },
                            onOpenQrScanner = { navController.navigate(SentinelRoutes.QrScanner) },
                            onOpenDeviceAudit = { navController.navigate(SentinelRoutes.DeviceAudit) },
                            onOpenRansomwareShield = { navController.navigate(SentinelRoutes.RansomwareShield) },
                            onOpenSecurityAdvisor = { navController.navigate(SentinelRoutes.SecurityAdvisor) },
                            onOpenSmartCleanup = { navController.navigate(SentinelRoutes.SmartCleanup) },
                            onOpenVpnConfig = { navController.navigate(SentinelRoutes.VpnConfig) },
                            onOpenTools = { navController.navigate(SentinelRoutes.Tools) },
                            onOpenSecurityLogs = { navController.navigate(SentinelRoutes.SecurityLogs) },
                            onOpenReports = { navController.navigate(SentinelRoutes.Reports) }
                        )
                    }

                    composable<SentinelRoutes.AppLock> {
                        AppLockScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<SentinelRoutes.BatteryOptimization> {
                        BatteryOptimizationScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<SentinelRoutes.InternetSecurity> {
                        InternetSecurityScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenFirewall = { navController.navigate(SentinelRoutes.Firewall) }
                        )
                    }

                    composable<SentinelRoutes.Firewall> {
                        FirewallScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }

                    composable<SentinelRoutes.WifiSecurity> {
                        WifiSecurityScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenFirewall = { navController.navigate(SentinelRoutes.Firewall) }
                        )
                    }

                    composable<SentinelRoutes.PrivacyAdvisor> {
                        PrivacyAdvisorScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }

                    composable<SentinelRoutes.AppManager> {
                        AppManagerScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }

                    composable<SentinelRoutes.AntiScam> {
                        AntiScamScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenQrScanner = { navController.navigate(SentinelRoutes.QrScanner) }
                        )
                    }

                    composable<SentinelRoutes.QrScanner> {
                        QrSecurityScannerScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }

                    composable<SentinelRoutes.DeviceAudit> {
                        DeviceAuditScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }

                    composable<SentinelRoutes.RansomwareShield> {
                        RansomwareShieldScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }

                    composable<SentinelRoutes.SecurityAdvisor> {
                        SecurityAdvisorScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }

                    composable<SentinelRoutes.SmartCleanup> {
                        SmartCleanupScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }

                    composable<SentinelRoutes.VpnConfig> {
                        VpnConfigurationScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenAdvancedFirewall = { navController.navigate(SentinelRoutes.Firewall) }
                        )
                    }

                    // 4. Security Tools
                    composable<SentinelRoutes.Tools> {
                        SecurityToolsScreen(
                            viewModel = viewModel,
                            onOpenReports = { navController.navigate(SentinelRoutes.Reports) },
                            onOpenHistory = { navController.navigate(SentinelRoutes.SecurityHistory) },
                            onOpenDbUpdates = { navController.navigate(SentinelRoutes.DatabaseUpdates) },
                            onOpenInternetSecurity = { navController.navigate(SentinelRoutes.InternetSecurity) },
                            onOpenPrivacyAdvisor = { navController.navigate(SentinelRoutes.PrivacyAdvisor) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable<SentinelRoutes.DatabaseUpdates> {
                        DatabaseUpdatesScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }

                    composable<SentinelRoutes.SecurityLogs> {
                        SecurityLogsScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenScanResults = { id -> navController.navigate(SentinelRoutes.ScanResults(id)) }
                        )
                    }

                    composable<SentinelRoutes.SecurityHistory> {
                        SecurityHistoryScreen(
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenScanResults = { id -> navController.navigate(SentinelRoutes.ScanResults(id)) }
                        )
                    }

                    composable<SentinelRoutes.Reports> {
                        ReportsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                    }

                    // 5. Settings & Info Screens
                    composable<SentinelRoutes.Settings> {
                        SettingsScreen(
                            viewModel = viewModel,
                            onOpenQuarantineAllowlist = { navController.navigate(SentinelRoutes.Quarantine) },
                            onOpenReports = { navController.navigate(SentinelRoutes.Reports) },
                            onOpenHowToUse = { navController.navigate(SentinelRoutes.HowToUse) },
                            onOpenPrivacyPolicy = { navController.navigate(SentinelRoutes.PrivacyPolicy) },
                            onOpenAbout = { navController.navigate(SentinelRoutes.About) }
                        )
                    }

                    composable<SentinelRoutes.HowToUse> {
                        HowToUseScreen(onBack = { navController.popBackStack() })
                    }

                    composable<SentinelRoutes.PrivacyPolicy> {
                        PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                    }

                    composable<SentinelRoutes.About> {
                        AboutScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }

        // Global Real-Time Phishing / Malicious Site Warning Dialog
        urlGuardState.activeWarningEvent?.let { warningEvent ->
            PhishingWarningDialog(
                event = warningEvent,
                onBlockAndStaySafe = {
                    viewModel.dismissUrlPhishingWarning()
                    viewModel.showMessage("Blocked malicious site: ${warningEvent.analysis.host.ifBlank { warningEvent.url }}")
                },
                onTrustDomain = {
                    val domain = warningEvent.analysis.host.ifBlank { warningEvent.url }
                    viewModel.addTrustedDomain(domain)
                    viewModel.dismissUrlPhishingWarning()
                },
                onProceedUnsafe = {
                    viewModel.dismissUrlPhishingWarning()
                    openUrlInExternalBrowser(context, warningEvent.url)
                }
            )
        }
    }
}

@Composable
private fun PhishingWarningDialog(
    event: IncomingUrlEvent,
    onBlockAndStaySafe: () -> Unit,
    onTrustDomain: () -> Unit,
    onProceedUnsafe: () -> Unit
) {
    val colors = LocalSentinelColors.current
    val isDangerous = event.analysis.verdict == VerdictLevel.DANGEROUS
    val accent = if (isDangerous) colors.threatRed else colors.warningAmber
    val badgeBg = if (isDangerous) colors.threatContainer else colors.warningContainer

    AlertDialog(
        onDismissRequest = onBlockAndStaySafe,
        modifier = Modifier.testTag("phishing_warning_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.GppBad,
                contentDescription = "Malicious URL warning",
                tint = accent,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (isDangerous) "Phishing Site Blocked" else "Suspicious Link Detected",
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = event.analysis.category,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    StatusPill(
                        text = "Risk ${event.analysis.riskScore}/100",
                        color = accent,
                        containerColor = badgeBg
                    )
                }

                Text(
                    text = event.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                event.analysis.reasons.take(4).forEach { reason ->
                    Text(
                        text = "• $reason",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = event.analysis.recommendation,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onBlockAndStaySafe,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentGold,
                    contentColor = colors.goldInk
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("phishing_dialog_block_btn")
            ) {
                Text("Block & Stay Safe", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onTrustDomain,
                    modifier = Modifier.testTag("phishing_dialog_trust_btn")
                ) {
                    Text("Trust Domain")
                }
                OutlinedButton(
                    onClick = onProceedUnsafe,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("phishing_dialog_open_anyway_btn")
                ) {
                    Text("Open Anyway", color = accent)
                }
            }
        }
    )
}

private fun openUrlInExternalBrowser(context: Context, rawUrl: String) {
    val uri = Uri.parse(rawUrl)
    val baseIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val candidates = runCatching {
        context.packageManager.queryIntentActivities(baseIntent, PackageManager.MATCH_DEFAULT_ONLY)
    }.getOrDefault(emptyList())
        .mapNotNull { it.activityInfo?.packageName }
        .filter { it != context.packageName }

    val targetPkg = candidates.firstOrNull()
    runCatching {
        if (targetPkg != null) {
            baseIntent.setPackage(targetPkg)
            context.startActivity(baseIntent)
        } else {
            context.startActivity(Intent.createChooser(baseIntent, "Open link externally").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }
}
