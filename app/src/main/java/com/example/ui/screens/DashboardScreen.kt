package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.LocalHostActivity
import com.example.R
import com.example.data.local.ScanRecordEntity
import com.example.data.preferences.ScanSchedule
import com.example.data.preferences.ThemeMode
import com.example.security.battery.EnergyImpactLevel
import com.example.security.cleanup.SmartCleanupEngine
import com.example.security.scanner.ScanMode
import com.example.security.wifi.NetworkWarningSeverity
import com.example.security.wifi.RealTimeNetworkMonitor
import com.example.security.wifi.WifiRiskLevel
import com.example.ui.components.DashboardQuickActionsBar
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldenCircuitBackdrop
import com.example.ui.components.ModuleStatusTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.SecurityHealthScoreGaugeCard
import com.example.ui.components.SecurityPosture
import com.example.ui.components.SecurityStatusDashboardSection
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.viewmodel.SentinelViewModel

@Composable
fun DashboardScreen(
    viewModel: SentinelViewModel,
    onStartSmartScan: () -> Unit,
    onOpenAppLock: () -> Unit,
    onOpenBatteryOptimization: () -> Unit,
    onOpenInternetSecurity: () -> Unit,
    onOpenFirewall: () -> Unit,
    onOpenWifiSecurity: () -> Unit,
    onOpenPrivacyAdvisor: () -> Unit,
    onOpenDeviceAudit: () -> Unit,
    onOpenDbUpdates: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSecurityLogs: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenScanResults: (Long) -> Unit,
    onOpenThreatDetails: (Long) -> Unit,
    onOpenQuarantine: () -> Unit,
    onOpenSecurityAdvisor: () -> Unit,
    onOpenSmartCleanup: () -> Unit,
    onOpenVpnConfig: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val hostActivity = LocalHostActivity.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val latestScan by viewModel.latestScan.collectAsStateWithLifecycle()
    val recentScans by viewModel.recentScanHistory.collectAsStateWithLifecycle()
    val scanProgress by viewModel.scanProgress.collectAsStateWithLifecycle()
    val lockedApps by viewModel.lockedApps.collectAsStateWithLifecycle()
    val activeThreats by viewModel.activeThreats.collectAsStateWithLifecycle()
    val audit by viewModel.deviceAudit.collectAsStateWithLifecycle()
    val wifi by viewModel.wifiReport.collectAsStateWithLifecycle()
    val netMonitor by viewModel.networkMonitorState.collectAsStateWithLifecycle()
    val vpn by viewModel.vpnState.collectAsStateWithLifecycle()
    val alerts by viewModel.securityAlerts.collectAsStateWithLifecycle()
    val sigCount by viewModel.signatureCount.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    val batteryReport by viewModel.batteryReport.collectAsStateWithLifecycle()
    val scheduledWork by viewModel.scheduledScanWorkInfo.collectAsStateWithLifecycle()
    val securityLogs by viewModel.unifiedSecurityLogs.collectAsStateWithLifecycle()
    val securityHealth by viewModel.securityHealthReport.collectAsStateWithLifecycle()
    val cleanupReport by viewModel.cleanupReport.collectAsStateWithLifecycle()
    val auditedPrivacyApps by viewModel.auditedPrivacyApps.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var showThemeMenu by remember { mutableStateOf(false) }

    val confirmedCount = activeThreats.count { it.classification == "CONFIRMED_THREAT" }
    val suspiciousCount = activeThreats.count { it.classification == "SUSPICIOUS" }
    val compositeScore = securityHealth.overallPercentage
    val highRiskUnauditedPermissionsCount = remember(apps, auditedPrivacyApps) {
        apps.count { it.riskLevel == "HIGH" && it.packageName !in auditedPrivacyApps }
    }
    val reclaimableSummary = remember(cleanupReport) {
        cleanupReport?.takeIf { it.totalReclaimableBytes > 0L }?.let {
            SmartCleanupEngine.formatBytes(it.totalReclaimableBytes)
        }
    }

    val posture = when {
        confirmedCount > 0 -> SecurityPosture.THREAT
        suspiciousCount > 0 || latestScan == null || compositeScore < 75 -> SecurityPosture.ATTENTION
        else -> SecurityPosture.PROTECTED
    }

    val statusHeadline = when {
        confirmedCount > 0 -> "$confirmedCount Threat(s) Detected"
        suspiciousCount > 0 -> "$suspiciousCount Suspicious Item(s)"
        latestScan == null -> "Scan Recommended"
        compositeScore < 75 -> "Review Recommended"
        else -> "Device Protected"
    }

    val statusSubtitle = when {
        confirmedCount > 0 -> "Immediate action recommended: inspect or quarantine flagged items."
        latestScan == null -> "Tap QUICK SCAN to run Protiron's real multi-layer antivirus engine."
        else -> "Audit ${audit?.score ?: 0}/100 • ${latestScan?.itemsScanned ?: 0} items checked • $sigCount verified rules"
    }

    GoldenCircuitBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Luxury Gold Protiron Header Bar with quick Theme Switcher (System / Light / Dark)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.brandTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accentGold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            val themeIcon = when (settings.themeMode) {
                                ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                ThemeMode.LIGHT -> Icons.Default.LightMode
                                ThemeMode.DARK -> Icons.Default.DarkMode
                            }
                            IconButton(
                                onClick = { showThemeMenu = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_theme_switcher_btn")
                            ) {
                                Icon(
                                    imageVector = themeIcon,
                                    contentDescription = "Switch Theme (${settings.themeMode.label})",
                                    tint = colors.accentGold
                                )
                            }
                            DropdownMenu(
                                expanded = showThemeMenu,
                                onDismissRequest = { showThemeMenu = false }
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    val icon = when (mode) {
                                        ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                        ThemeMode.LIGHT -> Icons.Default.LightMode
                                        ThemeMode.DARK -> Icons.Default.DarkMode
                                    }
                                    val label = when (mode) {
                                        ThemeMode.SYSTEM -> "System (Auto)"
                                        ThemeMode.LIGHT -> "Light Mode"
                                        ThemeMode.DARK -> "Dark Mode"
                                    }
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        leadingIcon = { Icon(icon, contentDescription = null, tint = colors.accentGold) },
                                        trailingIcon = {
                                            if (settings.themeMode == mode) {
                                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = colors.accentGold)
                                            }
                                        },
                                        onClick = {
                                            showThemeMenu = false
                                            viewModel.setThemeMode(mode)
                                        },
                                        modifier = Modifier.testTag("dashboard_theme_option_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onOpenReports,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_statistics_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = "Statistics & Monthly Trends",
                                tint = colors.accentGold
                            )
                        }
                        IconButton(
                            onClick = onOpenHistory,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_history_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Security History",
                                tint = colors.accentGold
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = colors.accentGold
                            )
                        }
                    }
                }
            }

            // Quick Actions Horizontal Scroll Bar at top of dashboard (Clean Junk, Start VPN, Manage Permissions, etc.)
            item {
                DashboardQuickActionsBar(
                    isVpnActive = vpn.isActive,
                    highRiskPermissionsCount = highRiskUnauditedPermissionsCount,
                    reclaimableSummary = reclaimableSummary,
                    securityLogsCount = securityLogs.size,
                    onCleanJunkClick = onOpenSmartCleanup,
                    onStartVpnClick = onOpenVpnConfig,
                    onManagePermissionsClick = onOpenPrivacyAdvisor,
                    onSecurityLogsClick = onOpenSecurityLogs,
                    onAppLockClick = {
                        viewModel.biometricAuthService.verifySensitiveAction(
                            activity = hostActivity,
                            actionTitle = "Authenticate for App Lock",
                            actionSubtitle = "Verify your identity to open Protiron PIN/Fingerprint App Lock",
                            onAuthorized = { onOpenAppLock() },
                            onDenied = { msg -> viewModel.showMessage("Biometric verification required: $msg") }
                        )
                    },
                    onAiAdvisorClick = onOpenSecurityAdvisor,
                    onBatteryGuardClick = onOpenBatteryOptimization
                )
            }

            // Real-Time Insecure / Public Wi-Fi Safety Warning Banner
            netMonitor.activeWarning?.let { warning ->
                val warnColor = if (warning.severity == NetworkWarningSeverity.HIGH_RISK) colors.threatRed else colors.warningAmber
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_insecure_wifi_banner"),
                        borderColor = warnColor
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = warnColor, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = warning.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = warnColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { viewModel.dismissNetworkWarning() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss warning", modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = warning.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenVpnConfig,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentGold,
                                    contentColor = colors.goldInk
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_wifi_warn_vpn_btn")
                            ) {
                                Icon(Icons.Default.VpnLock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Enable VPN", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { openWifiDisconnectPanel(context) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_wifi_warn_disconnect_btn")
                            ) {
                                Icon(Icons.Default.WifiOff, contentDescription = null, tint = colors.threatRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Disconnect", color = colors.threatRed)
                            }
                        }
                    }
                }
            }

            // Central Security Status Hero (Shield <-> Animated Circular Radar Scanner) + 2x2 Gold Feature Grid
            item {
                SecurityStatusDashboardSection(
                    securityScore = compositeScore,
                    posture = posture,
                    statusTitle = statusHeadline,
                    statusSubtitle = statusSubtitle,
                    activeThreatsCount = activeThreats.size,
                    isAppLockEnabled = settings.biometricLockEnabled,
                    lockedAppsCount = lockedApps.count { it.isLocked },
                    isSafeBrowsingEnabled = settings.webShieldEnabled,
                    wifiStatusLabel = wifi?.let { "${it.transportType} • ${it.riskLevel.name}" } ?: "Check Network",
                    lastScanSummary = latestScan?.let { "${it.itemsScanned} checked" } ?: "Tap to Scan",
                    scanProgress = scanProgress,
                    onQuickScanClick = {
                        viewModel.startScan(ScanMode.QUICK)
                    },
                    onStopScanClick = {
                        viewModel.cancelScan()
                    },
                    onOpenLiveScanDetailClick = onStartSmartScan,
                    onReviewThreatsClick = {
                        activeThreats.firstOrNull()?.let { onOpenThreatDetails(it.id) }
                    },
                    onScanTileClick = {
                        if (!scanProgress.isScanning) {
                            viewModel.startScan(ScanMode.QUICK)
                        } else {
                            onStartSmartScan()
                        }
                    },
                    onAppLockTileClick = {
                        viewModel.biometricAuthService.verifySensitiveAction(
                            activity = hostActivity,
                            actionTitle = "Authenticate for App Lock",
                            actionSubtitle = "Verify your identity to open Protiron PIN/Fingerprint App Lock",
                            onAuthorized = { onOpenAppLock() },
                            onDenied = { msg -> viewModel.showMessage("Biometric verification required: $msg") }
                        )
                    },
                    onSafeBrowsingTileClick = onOpenInternetSecurity,
                    onWifiTileClick = onOpenWifiSecurity
                )
            }

            // Holistic Security Health Score Gauge (Threats • App Permissions • System Settings)
            item {
                SecurityHealthScoreGaugeCard(
                    report = securityHealth,
                    onInspectThreats = {
                        val firstThreat = activeThreats.firstOrNull()
                        if (firstThreat != null) {
                            onOpenThreatDetails(firstThreat.id)
                        } else {
                            onOpenQuarantine()
                        }
                    },
                    onInspectPermissions = onOpenPrivacyAdvisor,
                    onInspectSystemSettings = onOpenDeviceAudit
                )
            }

            // Recent Scan History (Room DB reactive list directly on Dashboard)
            item {
                SectionHeader(
                    title = "Recent Scan History",
                    actionLabel = if (recentScans.isNotEmpty()) "All (${recentScans.size})" else "DB v${settings.dbVersion}",
                    onActionClick = if (recentScans.isNotEmpty()) onOpenHistory else onOpenDbUpdates,
                    modifier = Modifier.testTag("dashboard_recent_scan_history")
                )
            }

            if (recentScans.isEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_scan_history_empty"),
                        onClick = { viewModel.startScan(ScanMode.QUICK) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Radar, contentDescription = null, tint = colors.accentGold)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No Scans Recorded Yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tap QUICK SCAN above to save scan timestamps, threat types, and status to your local Room history.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(recentScans.take(5), key = { it.id }) { scan ->
                    RecentScanHistoryCard(
                        scan = scan,
                        onClick = { onOpenScanResults(scan.id) }
                    )
                }
            }

            // Telemetry Strip: Background Schedule & Threat Database
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_last_scan_card"),
                        onClick = onOpenSettings
                    ) {
                        Text("AUTO SCAN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (settings.scanSchedule) {
                                ScanSchedule.OFF -> "Paused"
                                ScanSchedule.CUSTOM -> "Every ${settings.customScanIntervalHours}h"
                                else -> settings.scanSchedule.label
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.brandTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val workLabel = when {
                            settings.scanSchedule == ScanSchedule.OFF -> "Tap to schedule"
                            scheduledWork != null -> "WorkManager: ${scheduledWork!!.state.name}"
                            else -> "WorkManager ready"
                        }
                        Text(
                            text = workLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_db_status_card"),
                        onClick = onOpenDbUpdates
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("THREAT DB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Icon(Icons.Default.CloudDone, contentDescription = null, tint = colors.accentGold, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "v${settings.dbVersion}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.brandTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$sigCount verified rules",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.protectedGreen,
                            maxLines = 1
                        )
                    }
                }
            }

            // Live Protection Modules Status
            item {
                SectionHeader(
                    title = "Protection Modules",
                    actionLabel = "Device Audit",
                    onActionClick = onOpenDeviceAudit
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleStatusTile(
                        title = stringResource(R.string.module_realtime),
                        subtitle = if (settings.realTimeProtectionEnabled) "Monitoring app installs & updates" else "Paused — enable in Settings",
                        icon = Icons.Default.Shield,
                        statusText = if (settings.realTimeProtectionEnabled) "ACTIVE" else "PAUSED",
                        statusColor = if (settings.realTimeProtectionEnabled) colors.protectedGreen else colors.warningAmber,
                        statusContainer = if (settings.realTimeProtectionEnabled) colors.protectedContainer else colors.warningContainer,
                        onClick = onOpenQuarantine,
                        testTag = "tile_realtime_shield"
                    )

                    ModuleStatusTile(
                        title = stringResource(R.string.module_internet),
                        subtitle = "${settings.dnsProvider.label} • URL & phishing guard",
                        icon = Icons.Default.Language,
                        statusText = if (settings.webShieldEnabled) "READY" else "OFF",
                        statusColor = if (settings.webShieldEnabled) colors.accentGold else colors.warningAmber,
                        statusContainer = if (settings.webShieldEnabled) MaterialTheme.colorScheme.primaryContainer else colors.warningContainer,
                        onClick = onOpenInternetSecurity,
                        testTag = "tile_internet_security"
                    )

                    ModuleStatusTile(
                        title = "Secure VPN Tunnel",
                        subtitle = if (vpn.isActive) {
                            "${vpn.selectedServer.city}, ${vpn.selectedServer.country} • ${vpn.encryptionProtocol}"
                        } else {
                            "Server: ${settings.vpnServerLocation.city} • Tap to configure & connect"
                        },
                        icon = Icons.Default.VpnLock,
                        statusText = if (vpn.isActive) "VPN ON" else "STANDBY",
                        statusColor = if (vpn.isActive) colors.protectedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        statusContainer = if (vpn.isActive) colors.protectedContainer else MaterialTheme.colorScheme.surfaceVariant,
                        onClick = onOpenVpnConfig,
                        testTag = "tile_vpn_config"
                    )

                    ModuleStatusTile(
                        title = "Smart Cleanup",
                        subtitle = "Clean app cache, junk/temp files, residual APKs & duplicate photos",
                        icon = Icons.Default.CleaningServices,
                        statusText = "CLEAN",
                        statusColor = colors.accentGold,
                        statusContainer = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onOpenSmartCleanup,
                        testTag = "tile_smart_cleanup"
                    )

                    val activeWifi = netMonitor.latestReport ?: wifi
                    val wifiColor = when (activeWifi?.riskLevel) {
                        WifiRiskLevel.SECURE -> colors.protectedGreen
                        WifiRiskLevel.HIGH_RISK -> colors.threatRed
                        else -> colors.warningAmber
                    }
                    val wifiContainer = when (activeWifi?.riskLevel) {
                        WifiRiskLevel.SECURE -> colors.protectedContainer
                        WifiRiskLevel.HIGH_RISK -> colors.threatContainer
                        else -> colors.warningContainer
                    }
                    val trafficSnippet = "↓ ${RealTimeNetworkMonitor.formatTransferRate(netMonitor.downloadBytesPerSec)} • ↑ ${RealTimeNetworkMonitor.formatTransferRate(netMonitor.uploadBytesPerSec)}"
                    ModuleStatusTile(
                        title = stringResource(R.string.module_wifi),
                        subtitle = activeWifi?.let { "${it.transportType} • $trafficSnippet" } ?: trafficSnippet,
                        icon = Icons.Default.Wifi,
                        statusText = activeWifi?.riskLevel?.name ?: "LIVE",
                        statusColor = wifiColor,
                        statusContainer = wifiContainer,
                        onClick = onOpenWifiSecurity,
                        testTag = "tile_wifi_security"
                    )

                    val highRiskApps = apps.count { it.riskLevel == "HIGH" }
                    ModuleStatusTile(
                        title = stringResource(R.string.module_privacy),
                        subtitle = "${apps.size} visible apps audited • $highRiskApps elevated-permission app(s)",
                        icon = Icons.Default.PrivacyTip,
                        statusText = if (highRiskApps > 0) "$highRiskApps REVIEW" else "CLEAN",
                        statusColor = if (highRiskApps > 0) colors.warningAmber else colors.protectedGreen,
                        statusContainer = if (highRiskApps > 0) colors.warningContainer else colors.protectedContainer,
                        onClick = onOpenPrivacyAdvisor,
                        testTag = "tile_privacy_advisor"
                    )

                    val highEnergyCount = batteryReport?.highEnergyApps?.count { it.impactLevel == EnergyImpactLevel.HIGH } ?: 0
                    val batterySub = batteryReport?.let {
                        "${it.batteryLevelPct}% • Efficiency ${it.efficiencyScore}/100 • $highEnergyCount high-energy app(s)"
                    } ?: "Monitor high background energy apps & Doze settings"
                    ModuleStatusTile(
                        title = stringResource(R.string.module_battery),
                        subtitle = batterySub,
                        icon = Icons.Default.BatteryChargingFull,
                        statusText = batteryReport?.let { "${it.efficiencyScore}/100" } ?: "CHECK",
                        statusColor = if (highEnergyCount > 0) colors.warningAmber else colors.protectedGreen,
                        statusContainer = if (highEnergyCount > 0) colors.warningContainer else colors.protectedContainer,
                        onClick = onOpenBatteryOptimization,
                        testTag = "tile_battery_optimization"
                    )

                    ModuleStatusTile(
                        title = "Security Logs & Threat Map",
                        subtitle = "Chronological blocked sites, blocked apps, scan logs & global threat origin map",
                        icon = Icons.Default.Public,
                        statusText = "${securityLogs.size} LOGS",
                        statusColor = colors.accentGold,
                        statusContainer = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onOpenSecurityLogs,
                        testTag = "tile_security_logs"
                    )

                    ModuleStatusTile(
                        title = "Statistics & Monthly Trends",
                        subtitle = "Monthly trend chart of scanned threats vs. safe files & PDF/CSV reports",
                        icon = Icons.Default.BarChart,
                        statusText = "${recentScans.size} SCANS",
                        statusColor = colors.accentGold,
                        statusContainer = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onOpenReports,
                        testTag = "tile_statistics_trends"
                    )

                    ModuleStatusTile(
                        title = "Security Advisor",
                        subtitle = "Personalized security tips based on your recent scans & threat posture",
                        icon = Icons.Default.AutoAwesome,
                        statusText = if (viewModel.isLiveGeminiAdvisorEnabled) "GEMINI" else "SAMPLE",
                        statusColor = colors.accentGold,
                        statusContainer = MaterialTheme.colorScheme.primaryContainer,
                        onClick = onOpenSecurityAdvisor,
                        testTag = "tile_security_advisor"
                    )
                }
            }

            // Recommended Actions derived genuinely from Device Audit & Threats
            val recommendations = buildList {
                if (confirmedCount > 0) add("Quarantine or uninstall $confirmedCount confirmed threat finding(s)" to { onOpenThreatDetails(activeThreats.first().id) })
                if (latestScan == null) add("Run your first Quick Scan to verify visible apps & sandbox files" to { viewModel.startScan(ScanMode.QUICK) })
                if (!settings.biometricLockEnabled) add("Enable PIN/Fingerprint App Lock to protect Protiron & sensitive controls" to onOpenAppLock)
                audit?.checks?.filter { it.status.name in listOf("CRITICAL", "WARNING") }?.take(2)?.forEach { chk ->
                    add("${chk.title}: ${chk.recommendation}" to onOpenDeviceAudit)
                }
            }
            if (recommendations.isNotEmpty()) {
                item { SectionHeader(title = "Recommended Actions") }
                items(recommendations) { (text, action) ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = action
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = colors.accentGold, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Recent Security Alerts
            if (alerts.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recent Security Alerts",
                        actionLabel = "View All",
                        onActionClick = onOpenHistory
                    )
                }
                items(alerts.take(3)) { alert ->
                    val aColor = when (alert.severity) {
                        "CRITICAL" -> colors.threatRed
                        "WARNING" -> colors.warningAmber
                        else -> colors.accentGold
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (alert.severity == "INFO") Icons.Default.Notifications else Icons.Default.Warning,
                                contentDescription = null,
                                tint = aColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(alert.title, style = MaterialTheme.typography.titleSmall)
                                Text(alert.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(formatTimestamp(alert.timestamp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun RecentScanHistoryCard(
    scan: ScanRecordEntity,
    onClick: () -> Unit
) {
    val colors = LocalSentinelColors.current
    val (statusColor, statusBg, statusIcon) = when {
        scan.status == "THREATS_FOUND" || scan.confirmedThreats > 0 ->
            Triple(colors.threatRed, colors.threatContainer, Icons.Default.GppBad)
        scan.status == "SUSPICIOUS" || scan.suspiciousCount > 0 ->
            Triple(colors.warningAmber, colors.warningContainer, Icons.Default.GppMaybe)
        scan.status == "CANCELLED" ->
            Triple(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant, Icons.Default.History)
        else ->
            Triple(colors.protectedGreen, colors.protectedContainer, Icons.Default.CheckCircle)
    }

    val readableMode = scan.mode.replace('_', ' ').lowercase()
        .replaceFirstChar { it.uppercase() }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recent_scan_card_${scan.id}"),
        borderColor = statusColor.copy(alpha = 0.45f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(statusBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = scan.status,
                        tint = statusColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$readableMode Scan",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatTimestamp(scan.startedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentGold
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = scan.status.replace('_', ' '),
                color = statusColor,
                containerColor = statusBg
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Threats: ${scan.threatTypes.ifBlank { "None" }}",
                style = MaterialTheme.typography.bodySmall,
                color = if (scan.threatTypes != "None" && scan.threatTypes.isNotBlank()) statusColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${scan.itemsScanned} items • ${"%.1f".format(scan.durationMs / 1000.0)}s",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
