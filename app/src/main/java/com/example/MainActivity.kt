package com.example

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.ui.screens.AppManagerScreen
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
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ProtectionHubScreen
import com.example.ui.screens.QrSecurityScannerScreen
import com.example.ui.screens.QuarantineScreen
import com.example.ui.screens.RansomwareShieldScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ScanResultsScreen
import com.example.ui.screens.SecurityHistoryScreen
import com.example.ui.screens.SecurityToolsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ThreatDetailsScreen
import com.example.ui.screens.WifiSecurityScreen
import com.example.ui.theme.SentinelGuardTheme
import com.example.ui.viewmodel.SentinelViewModel
import java.util.Locale

class MainActivity : FragmentActivity() {

    private val viewModel: SentinelViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

            CompositionLocalProvider(LocalContext provides localizedContext) {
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
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                viewModel.setIncomingSharedText(shared)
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
    val navController = rememberNavController()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val appUnlocked by viewModel.appUnlocked.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val sharedText by viewModel.incomingSharedText.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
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
            title = "SentinelGuard Locked",
            subtitle = "Authenticate with biometrics or your device lock to protect security settings.",
            onAuthenticated = { viewModel.setAppUnlocked(true) }
        )
        return
    }

    val navItems = remember {
        listOf(
            BottomNavItem(SentinelRoutes.Dashboard, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            BottomNavItem(SentinelRoutes.Scanner, R.string.nav_scan, Icons.Filled.Radar, Icons.Outlined.Radar, "nav_scan"),
            BottomNavItem(SentinelRoutes.Protection, R.string.nav_protection, Icons.Filled.Shield, Icons.Outlined.Shield, "nav_protection"),
            BottomNavItem(SentinelRoutes.Tools, R.string.nav_tools, Icons.Filled.Build, Icons.Outlined.Build, "nav_tools"),
            BottomNavItem(SentinelRoutes.Settings, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showTopLevelNav = currentDestination != null && (
        currentDestination.hasRoute<SentinelRoutes.Dashboard>() ||
            currentDestination.hasRoute<SentinelRoutes.Scanner>() ||
            currentDestination.hasRoute<SentinelRoutes.Protection>() ||
            currentDestination.hasRoute<SentinelRoutes.Tools>() ||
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
                    NavigationBar {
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
                            onOpenInternetSecurity = { navController.navigate(SentinelRoutes.InternetSecurity) },
                            onOpenFirewall = { navController.navigate(SentinelRoutes.Firewall) },
                            onOpenWifiSecurity = { navController.navigate(SentinelRoutes.WifiSecurity) },
                            onOpenPrivacyAdvisor = { navController.navigate(SentinelRoutes.PrivacyAdvisor) },
                            onOpenDeviceAudit = { navController.navigate(SentinelRoutes.DeviceAudit) },
                            onOpenDbUpdates = { navController.navigate(SentinelRoutes.DatabaseUpdates) },
                            onOpenHistory = { navController.navigate(SentinelRoutes.SecurityHistory) },
                            onOpenThreatDetails = { id -> navController.navigate(SentinelRoutes.ThreatDetails(id)) },
                            onOpenQuarantine = { navController.navigate(SentinelRoutes.Quarantine) }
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

                    // 3. Protection Hub & Sub-modules
                    composable<SentinelRoutes.Protection> {
                        ProtectionHubScreen(
                            viewModel = viewModel,
                            onOpenInternetSecurity = { navController.navigate(SentinelRoutes.InternetSecurity) },
                            onOpenFirewall = { navController.navigate(SentinelRoutes.Firewall) },
                            onOpenWifiSecurity = { navController.navigate(SentinelRoutes.WifiSecurity) },
                            onOpenPrivacyAdvisor = { navController.navigate(SentinelRoutes.PrivacyAdvisor) },
                            onOpenAppManager = { navController.navigate(SentinelRoutes.AppManager) },
                            onOpenAntiScam = { navController.navigate(SentinelRoutes.AntiScam) },
                            onOpenQrScanner = { navController.navigate(SentinelRoutes.QrScanner) },
                            onOpenDeviceAudit = { navController.navigate(SentinelRoutes.DeviceAudit) },
                            onOpenRansomwareShield = { navController.navigate(SentinelRoutes.RansomwareShield) }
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
                        WifiSecurityScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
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

                    // 4. Security Tools
                    composable<SentinelRoutes.Tools> {
                        SecurityToolsScreen(
                            viewModel = viewModel,
                            onOpenReports = { navController.navigate(SentinelRoutes.Reports) },
                            onOpenHistory = { navController.navigate(SentinelRoutes.SecurityHistory) },
                            onOpenDbUpdates = { navController.navigate(SentinelRoutes.DatabaseUpdates) },
                            onOpenInternetSecurity = { navController.navigate(SentinelRoutes.InternetSecurity) },
                            onOpenPrivacyAdvisor = { navController.navigate(SentinelRoutes.PrivacyAdvisor) }
                        )
                    }

                    composable<SentinelRoutes.DatabaseUpdates> {
                        DatabaseUpdatesScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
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
    }
}
