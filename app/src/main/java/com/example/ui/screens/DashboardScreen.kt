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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.security.scanner.ScanMode
import com.example.security.wifi.WifiRiskLevel
import com.example.ui.components.AnimatedSecurityShieldGauge
import com.example.ui.components.GlassCard
import com.example.ui.components.ModuleStatusTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.SecurityPosture
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.viewmodel.SentinelViewModel

@Composable
fun DashboardScreen(
    viewModel: SentinelViewModel,
    onStartSmartScan: () -> Unit,
    onOpenInternetSecurity: () -> Unit,
    onOpenFirewall: () -> Unit,
    onOpenWifiSecurity: () -> Unit,
    onOpenPrivacyAdvisor: () -> Unit,
    onOpenDeviceAudit: () -> Unit,
    onOpenDbUpdates: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenThreatDetails: (Long) -> Unit,
    onOpenQuarantine: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val latestScan by viewModel.latestScan.collectAsStateWithLifecycle()
    val activeThreats by viewModel.activeThreats.collectAsStateWithLifecycle()
    val audit by viewModel.deviceAudit.collectAsStateWithLifecycle()
    val wifi by viewModel.wifiReport.collectAsStateWithLifecycle()
    val vpn by viewModel.vpnState.collectAsStateWithLifecycle()
    val alerts by viewModel.securityAlerts.collectAsStateWithLifecycle()
    val sigCount by viewModel.signatureCount.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    val confirmedCount = activeThreats.count { it.classification == "CONFIRMED_THREAT" }
    val suspiciousCount = activeThreats.count { it.classification == "SUSPICIOUS" }
    val compositeScore = viewModel.computeCompositeSecurityScore()

    val posture = when {
        confirmedCount > 0 -> SecurityPosture.THREAT
        suspiciousCount > 0 || latestScan == null || compositeScore < 75 -> SecurityPosture.ATTENTION
        else -> SecurityPosture.PROTECTED
    }

    val statusHeadline = when {
        confirmedCount > 0 -> "$confirmedCount Confirmed Threat(s) Detected"
        suspiciousCount > 0 -> "$suspiciousCount Suspicious Item(s) Need Review"
        latestScan == null -> "Initial Device Scan Recommended"
        compositeScore < 75 -> "Security Configuration Needs Attention"
        else -> "Core Shields Active & Clean"
    }

    val statusSubtitle = when {
        confirmedCount > 0 -> "Immediate action recommended: inspect or quarantine flagged items."
        latestScan == null -> "No antivirus scan recorded yet. Tap Smart Scan to inspect visible apps & files."
        else -> "Based on real audit (${audit?.score ?: 0}/100), latest scan & active modules."
    }

    val statusColor = when (posture) {
        SecurityPosture.PROTECTED -> colors.protectedGreen
        SecurityPosture.ATTENTION -> colors.warningAmber
        SecurityPosture.THREAT -> colors.threatRed
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.cyanAccent
                        )
                    }
                    Row {
                        IconButton(
                            onClick = onOpenHistory,
                            modifier = Modifier.testTag("dashboard_history_btn")
                        ) {
                            Icon(Icons.Default.History, contentDescription = "Security History")
                        }
                        IconButton(
                            onClick = onOpenDbUpdates,
                            modifier = Modifier.testTag("dashboard_db_btn")
                        ) {
                            Icon(Icons.Default.CloudDone, contentDescription = "Malware Database Updates")
                        }
                    }
                }
            }

            // Hero Shield Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = statusColor.copy(alpha = 0.55f),
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedSecurityShieldGauge(
                            score = compositeScore,
                            posture = posture,
                            size = 184.dp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = statusHeadline,
                            style = MaterialTheme.typography.titleLarge,
                            color = statusColor,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = statusSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                viewModel.startScan(ScanMode.QUICK)
                                onStartSmartScan()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("smart_scan_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Default.Radar, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.smart_scan),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (activeThreats.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { onOpenThreatDetails(activeThreats.first().id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("review_active_threats_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.GppBad, contentDescription = null, tint = colors.threatRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Review ${activeThreats.size} Unresolved Finding(s)", color = colors.threatRed)
                            }
                        }
                    }
                }
            }

            // Telemetry Strip: Last Scan & Threat Database
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_last_scan_card"),
                        onClick = onOpenHistory
                    ) {
                        Text("LAST SCAN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = latestScan?.let { formatTimestamp(it.startedAt) } ?: "Not scanned",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = latestScan?.let { "${it.itemsScanned} items • ${it.confirmedThreats} threats" } ?: "Tap Smart Scan",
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
                        Text("THREAT DB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "v${settings.dbVersion}",
                            style = MaterialTheme.typography.titleMedium,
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
                    title = "Protection Status",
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
                        statusColor = if (settings.webShieldEnabled) colors.cyanAccent else colors.warningAmber,
                        statusContainer = if (settings.webShieldEnabled) MaterialTheme.colorScheme.primaryContainer else colors.warningContainer,
                        onClick = onOpenInternetSecurity,
                        testTag = "tile_internet_security"
                    )

                    ModuleStatusTile(
                        title = stringResource(R.string.module_firewall),
                        subtitle = if (vpn.isActive) vpn.modeDescription else "No-root local VpnService firewall (tap to configure)",
                        icon = Icons.Default.VpnLock,
                        statusText = if (vpn.isActive) "VPN ON" else "STANDBY",
                        statusColor = if (vpn.isActive) colors.protectedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        statusContainer = if (vpn.isActive) colors.protectedContainer else MaterialTheme.colorScheme.surfaceVariant,
                        onClick = onOpenFirewall,
                        testTag = "tile_firewall"
                    )

                    val wifiColor = when (wifi?.riskLevel) {
                        WifiRiskLevel.SECURE -> colors.protectedGreen
                        WifiRiskLevel.HIGH_RISK -> colors.threatRed
                        else -> colors.warningAmber
                    }
                    val wifiContainer = when (wifi?.riskLevel) {
                        WifiRiskLevel.SECURE -> colors.protectedContainer
                        WifiRiskLevel.HIGH_RISK -> colors.threatContainer
                        else -> colors.warningContainer
                    }
                    ModuleStatusTile(
                        title = stringResource(R.string.module_wifi),
                        subtitle = wifi?.let { "${it.transportType} • ${it.securityProtocol}" } ?: "Analyzing active connection…",
                        icon = Icons.Default.Wifi,
                        statusText = wifi?.riskLevel?.name ?: "CHECK",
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
                }
            }

            // Recommended Actions derived genuinely from Device Audit & Threats
            val recommendations = buildList {
                if (confirmedCount > 0) add("Quarantine or uninstall $confirmedCount confirmed threat finding(s)" to { onOpenThreatDetails(activeThreats.first().id) })
                if (latestScan == null) add("Run your first Smart Scan to verify apps & sandbox files" to { viewModel.startScan(ScanMode.QUICK); onStartSmartScan() })
                audit?.checks?.filter { it.status.name in listOf("CRITICAL", "WARNING") }?.take(2)?.forEach { chk ->
                    add("${chk.title}: ${chk.recommendation}" to onOpenDeviceAudit)
                }
                if (!vpn.isActive) add("Optional: Activate No-Root Firewall & Safe DNS for network filtering" to onOpenFirewall)
            }
            if (recommendations.isNotEmpty()) {
                item { SectionHeader(title = "Recommended Actions") }
                items(recommendations) { (text, action) ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = action
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = colors.cyanAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Recent Security Alerts
            item {
                SectionHeader(
                    title = "Recent Security Alerts",
                    actionLabel = "View All",
                    onActionClick = onOpenHistory
                )
            }

            if (alerts.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(colors.protectedContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = colors.protectedGreen)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "No security alerts logged yet. Real-time protection events and scan alerts will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(alerts.take(4)) { alert ->
                    val aColor = when (alert.severity) {
                        "CRITICAL" -> colors.threatRed
                        "WARNING" -> colors.warningAmber
                        else -> colors.cyanAccent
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

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
