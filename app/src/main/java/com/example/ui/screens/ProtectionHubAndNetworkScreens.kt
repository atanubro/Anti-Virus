package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phishing
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.preferences.DnsProvider
import com.example.security.battery.EnergyImpactLevel
import com.example.security.web.VerdictLevel
import com.example.security.wifi.NetworkWarningSeverity
import com.example.security.wifi.RealTimeNetworkMonitor
import com.example.security.wifi.WifiRiskLevel
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldenCircuitBackdrop
import com.example.ui.components.LiveTrafficSparkline
import com.example.ui.components.ModuleStatusTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.SentinelTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.SentinelViewModel

@Composable
fun ProtectionHubScreen(
    viewModel: SentinelViewModel,
    onOpenBatteryOptimization: () -> Unit,
    onOpenInternetSecurity: () -> Unit,
    onOpenFirewall: () -> Unit,
    onOpenWifiSecurity: () -> Unit,
    onOpenPrivacyAdvisor: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenAntiScam: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenDeviceAudit: () -> Unit,
    onOpenRansomwareShield: () -> Unit,
    onOpenSecurityAdvisor: () -> Unit,
    onOpenSmartCleanup: () -> Unit,
    onOpenVpnConfig: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenSecurityLogs: () -> Unit,
    onOpenReports: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val vpn by viewModel.vpnState.collectAsStateWithLifecycle()
    val wifi by viewModel.wifiReport.collectAsStateWithLifecycle()
    val audit by viewModel.deviceAudit.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    val batteryReport by viewModel.batteryReport.collectAsStateWithLifecycle()
    val securityLogs by viewModel.unifiedSecurityLogs.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Protection Modules", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_network_grid_banner_1796373848753),
                        contentDescription = "Network and device protection mesh",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
                            .padding(16.dp),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Column {
                            Text("Multi-Layered Defense Suite", style = MaterialTheme.typography.titleLarge, color = androidx.compose.ui.graphics.Color.White)
                            Text(
                                "Web, Firewall, Wi-Fi, Privacy, Anti-Scam & Ransomware",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.cyanAccent
                            )
                        }
                    }
                }
            }

            item {
                ModuleStatusTile(
                    title = "Security Advisor",
                    subtitle = "Live Gemini AI guidance analyzing your recent scan results & threat posture",
                    icon = Icons.Default.AutoAwesome,
                    statusText = if (viewModel.isLiveGeminiAdvisorEnabled) "GEMINI" else "SAMPLE",
                    statusColor = colors.accentGold,
                    statusContainer = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenSecurityAdvisor,
                    testTag = "hub_security_advisor"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Smart Cleanup",
                    subtitle = "Identify junk files, app cache, residual APKs & exact duplicate photos",
                    icon = Icons.Default.CleaningServices,
                    statusText = "CLEANUP",
                    statusColor = colors.accentGold,
                    statusContainer = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenSmartCleanup,
                    testTag = "hub_smart_cleanup"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Secure VPN Tunnel",
                    subtitle = if (vpn.isActive) "${vpn.selectedServer.city}, ${vpn.selectedServer.country} • ${vpn.encryptionProtocol}" else "Select server location & toggle encrypted tunnel (${settings.vpnServerLocation.city})",
                    icon = Icons.Default.VpnLock,
                    statusText = if (vpn.isActive) "CONNECTED" else "VPN",
                    statusColor = if (vpn.isActive) colors.protectedGreen else colors.accentGold,
                    statusContainer = if (vpn.isActive) colors.protectedContainer else MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenVpnConfig,
                    testTag = "hub_vpn_config"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Internet & Web Security",
                    subtitle = "Real-time incoming URL phishing guard, reputation checker & ${settings.dnsProvider.label}",
                    icon = Icons.Default.Language,
                    statusText = if (settings.webShieldEnabled) "ACTIVE" else "OFF",
                    statusColor = if (settings.webShieldEnabled) colors.protectedGreen else colors.warningAmber,
                    statusContainer = if (settings.webShieldEnabled) colors.protectedContainer else colors.warningContainer,
                    onClick = onOpenInternetSecurity,
                    testTag = "hub_internet_security"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Advanced No-Root Firewall",
                    subtitle = if (vpn.isActive) vpn.modeDescription else "Per-app Wi-Fi/Mobile controls, domain/IP rules & VPN logs",
                    icon = Icons.Default.VpnLock,
                    statusText = if (vpn.isActive) "RUNNING" else "OFF",
                    statusColor = if (vpn.isActive) colors.protectedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    statusContainer = if (vpn.isActive) colors.protectedContainer else MaterialTheme.colorScheme.surfaceVariant,
                    onClick = onOpenFirewall,
                    testTag = "hub_firewall"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Wi-Fi Security Scanner",
                    subtitle = wifi?.let { "${it.transportType} • ${it.securityProtocol} • Score ${it.score}/100" } ?: "Inspect active Wi-Fi encryption, DNS & HTTPS",
                    icon = Icons.Default.Wifi,
                    statusText = wifi?.riskLevel?.name ?: "SCAN",
                    statusColor = if (wifi?.riskLevel == WifiRiskLevel.HIGH_RISK) colors.threatRed else colors.cyanAccent,
                    statusContainer = if (wifi?.riskLevel == WifiRiskLevel.HIGH_RISK) colors.threatContainer else MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenWifiSecurity,
                    testTag = "hub_wifi_security"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Anti-Scam Protection",
                    subtitle = "English, Hindi (हिन्दी) & Bengali (বাংলা) phishing SMS & payment scam analyzer",
                    icon = Icons.Default.Phishing,
                    statusText = "EN/HI/BN",
                    statusColor = colors.cyanAccent,
                    statusContainer = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenAntiScam,
                    testTag = "hub_anti_scam"
                )
            }
            item {
                ModuleStatusTile(
                    title = "QR Security Scanner",
                    subtitle = "Inspect URL, UPI payment & Wi-Fi QR codes safely before opening",
                    icon = Icons.Default.QrCodeScanner,
                    statusText = "CAMERA",
                    statusColor = colors.cyanAccent,
                    statusContainer = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenQrScanner,
                    testTag = "hub_qr_scanner"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Ransomware Protection",
                    subtitle = "Permission heuristics, file anomaly check & AES-256-GCM encrypted backups",
                    icon = Icons.Default.Lock,
                    statusText = if (settings.ransomwareShieldEnabled) "ACTIVE" else "OFF",
                    statusColor = if (settings.ransomwareShieldEnabled) colors.protectedGreen else colors.warningAmber,
                    statusContainer = if (settings.ransomwareShieldEnabled) colors.protectedContainer else colors.warningContainer,
                    onClick = onOpenRansomwareShield,
                    testTag = "hub_ransomware"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Privacy Advisor",
                    subtitle = "Audit apps accessing Camera, Mic, SMS, Location, Overlay & Accessibility",
                    icon = Icons.Default.PrivacyTip,
                    statusText = "${apps.size} APPS",
                    statusColor = colors.cyanAccent,
                    statusContainer = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenPrivacyAdvisor,
                    testTag = "hub_privacy_advisor"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Application Security Manager",
                    subtitle = "Certificates, installer origins, risk scores & confirmed uninstall",
                    icon = Icons.Default.Apps,
                    statusText = "AUDIT",
                    statusColor = colors.cyanAccent,
                    statusContainer = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenAppManager,
                    testTag = "hub_app_manager"
                )
            }
            item {
                val highEnergy = batteryReport?.highEnergyApps?.count { it.impactLevel == EnergyImpactLevel.HIGH } ?: 0
                ModuleStatusTile(
                    title = "Battery Optimization",
                    subtitle = batteryReport?.let {
                        "${it.batteryLevelPct}% • $highEnergy high-energy background app(s) • Efficiency ${it.efficiencyScore}/100"
                    } ?: "Optimize battery life & identify high-energy background apps",
                    icon = Icons.Default.BatteryChargingFull,
                    statusText = batteryReport?.let { "${it.efficiencyScore}/100" } ?: "OPTIMIZE",
                    statusColor = if (highEnergy > 0) colors.warningAmber else colors.protectedGreen,
                    statusContainer = if (highEnergy > 0) colors.warningContainer else colors.protectedContainer,
                    onClick = onOpenBatteryOptimization,
                    testTag = "hub_battery_optimization"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Device Security Audit",
                    subtitle = audit?.let { "Transparent score ${it.score}/100 • ${it.securityPatch}" } ?: "Check OS patch, encryption, root & ADB",
                    icon = Icons.Default.FactCheck,
                    statusText = "${audit?.score ?: 0}/100",
                    statusColor = if ((audit?.score ?: 0) >= 80) colors.protectedGreen else colors.warningAmber,
                    statusContainer = if ((audit?.score ?: 0) >= 80) colors.protectedContainer else colors.warningContainer,
                    onClick = onOpenDeviceAudit,
                    testTag = "hub_device_audit"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Security Logs & Threat Map",
                    subtitle = "Chronological blocked sites, blocked apps, scan logs & global threat origins map",
                    icon = Icons.Default.Public,
                    statusText = "${securityLogs.size} LOGS",
                    statusColor = colors.accentGold,
                    statusContainer = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenSecurityLogs,
                    testTag = "hub_security_logs"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Statistics & Monthly Trends",
                    subtitle = "Interactive monthly trend chart of scanned threats vs. safe files & PDF/CSV export",
                    icon = Icons.Default.BarChart,
                    statusText = "TRENDS",
                    statusColor = colors.accentGold,
                    statusContainer = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenReports,
                    testTag = "hub_statistics_reports"
                )
            }
            item {
                ModuleStatusTile(
                    title = "Security Tools & Vault",
                    subtitle = "Password generator, breach checker, file SHA-256 verifier & encrypted vault",
                    icon = Icons.Default.Build,
                    statusText = "TOOLS",
                    statusColor = colors.accentGold,
                    statusContainer = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenTools,
                    testTag = "hub_security_tools"
                )
            }
        }
    }
}

@Composable
fun InternetSecurityScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit,
    onOpenFirewall: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val urlResult by viewModel.urlResult.collectAsStateWithLifecycle()
    val urlGuard by viewModel.urlGuardState.collectAsStateWithLifecycle()
    val allowlist by viewModel.allowlistItems.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var urlInput by remember { mutableStateOf("") }
    var trustedInput by remember { mutableStateOf("") }
    var useOnlineDns by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Internet & Web Security",
                subtitle = "Real-time URL phishing guard & Safe DNS",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("url_phishing_guard_card"),
                    borderColor = if (settings.webShieldEnabled) colors.protectedGreen.copy(alpha = 0.55f) else colors.warningAmber
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = if (settings.webShieldEnabled) colors.protectedGreen else colors.warningAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Real-Time Incoming URL Phishing Guard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "Scans incoming HTTP/HTTPS links in real time for phishing signatures and displays a blocking warning dialog before opening malicious sites.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.webShieldEnabled,
                            onCheckedChange = { viewModel.toggleUrlPhishingGuardService(it) },
                            modifier = Modifier.testTag("web_shield_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = if (urlGuard.isServiceRunning || settings.webShieldEnabled) "SERVICE ACTIVE" else "PAUSED",
                            color = if (urlGuard.isServiceRunning || settings.webShieldEnabled) colors.protectedGreen else colors.warningAmber,
                            containerColor = if (urlGuard.isServiceRunning || settings.webShieldEnabled) colors.protectedContainer else colors.warningContainer
                        )
                        StatusPill(
                            text = "Scanned: ${urlGuard.totalScannedCount}",
                            color = colors.accentGold,
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                        StatusPill(
                            text = "Blocked: ${urlGuard.totalBlockedCount}",
                            color = if (urlGuard.totalBlockedCount > 0) colors.threatRed else colors.protectedGreen,
                            containerColor = if (urlGuard.totalBlockedCount > 0) colors.threatContainer else colors.protectedContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.scanIncomingUrlInRealTime(
                                url = "http://sbi-kyc-update-verify.xyz/login",
                                source = "Link Access Test"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("url_guard_test_phish_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = colors.threatRed, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Attempt Malicious Link (Trigger Warning Dialog)", color = colors.threatRed)
                    }
                }
            }

            if (urlGuard.recentEvents.isNotEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("url_guard_recent_events_card")
                    ) {
                        Text("Recent Real-Time Scanned URLs", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        urlGuard.recentEvents.take(5).forEach { ev ->
                            val evColor = when (ev.analysis.verdict) {
                                VerdictLevel.DANGEROUS -> colors.threatRed
                                VerdictLevel.SUSPICIOUS -> colors.warningAmber
                                VerdictLevel.CAUTION -> colors.warningAmber
                                VerdictLevel.SAFE -> colors.protectedGreen
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.analysis.host.ifBlank { ev.url }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${ev.source} • ${ev.analysis.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(
                                    text = ev.analysis.verdict.name,
                                    color = evColor,
                                    containerColor = evColor.copy(alpha = 0.16f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("URL & Domain Reputation Checker", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Enter URL or domain (e.g., https://example.com)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("url_checker_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = useOnlineDns, onCheckedChange = { useOnlineDns = it })
                        Text("Verify with Quad9 DoH threat DNS when online", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.checkUrl(urlInput, useOnlineDns) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("check_url_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Inspect URL")
                        }
                        OutlinedButton(
                            onClick = {
                                val target = urlInput.ifBlank { "http://sbi-kyc-update-verify.xyz/login" }
                                urlInput = target
                                viewModel.scanIncomingUrlInRealTime(target, source = "Manual Link Access")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("url_guard_scan_access_btn")
                        ) {
                            Text("Safe Access")
                        }
                    }

                    urlResult?.let { res ->
                        Spacer(modifier = Modifier.height(12.dp))
                        val vColor = when (res.verdict) {
                            VerdictLevel.SAFE -> colors.protectedGreen
                            VerdictLevel.CAUTION -> colors.warningAmber
                            VerdictLevel.SUSPICIOUS -> colors.warningAmber
                            VerdictLevel.DANGEROUS -> colors.threatRed
                        }
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = vColor
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(res.category, style = MaterialTheme.typography.titleSmall, color = vColor)
                                StatusPill("${res.verdict.name} (${res.riskScore}/100)", vColor, vColor.copy(alpha = 0.16f))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            res.reasons.forEach { r ->
                                Text("• $r", style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(res.recommendation, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Secure Malware-Filtering DNS", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Applied locally when SentinelGuard Firewall/Safe DNS VPN is active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DnsProvider.entries.forEach { provider ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.dnsProvider == provider,
                                onClick = { viewModel.setDnsProvider(provider) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${if (provider.primaryIp.isNotBlank()) "${provider.primaryIp} • " else ""}${provider.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenFirewall,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Manage Local VPN DNS & Firewall")
                    }
                }
            }

            item {
                val trustedDomains = allowlist.filter { it.type == "DOMAIN" }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Trusted Websites (${trustedDomains.size})", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = trustedInput,
                            onValueChange = { trustedInput = it },
                            label = { Text("Add trusted domain") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            viewModel.addTrustedDomain(trustedInput)
                            trustedInput = ""
                        }) { Text("Add") }
                    }
                    trustedDomains.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.value, style = MaterialTheme.typography.bodyMedium)
                            IconButton(onClick = { viewModel.removeAllowlistItem(item.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove domain", tint = colors.threatRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FirewallScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val vpn by viewModel.vpnState.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    val rules by viewModel.firewallRules.collectAsStateWithLifecycle()
    val logs by viewModel.firewallLogs.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var showVpnConsentDialog by remember { mutableStateOf(false) }
    var ruleTargetInput by remember { mutableStateOf("") }
    var isIpRule by remember { mutableStateOf(false) }
    var isAllowRule by remember { mutableStateOf(false) }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            viewModel.onVpnConsentGrantedAndStart()
        } else {
            viewModel.showMessage("VPN consent declined. Firewall remains inactive.")
        }
    }

    val exportRulesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportFirewallRulesJson(uri)
    }
    val importRulesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importFirewallRulesJson(uri)
    }

    fun requestStartVpn() {
        val intent = VpnService.prepare(context)
        if (intent != null) {
            vpnPermissionLauncher.launch(intent)
        } else {
            viewModel.onVpnConsentGrantedAndStart()
        }
    }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "No-Root Firewall",
                subtitle = if (vpn.isActive) "Active • ${vpn.blockedAppsCount} blocked app(s)" else "Local Android VpnService",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { importRulesLauncher.launch(arrayOf("application/json", "*/*")) }) {
                        Icon(Icons.Default.Upload, contentDescription = "Import firewall rules")
                    }
                    IconButton(onClick = { exportRulesLauncher.launch("sentinelguard_firewall_rules.json") }) {
                        Icon(Icons.Default.Download, contentDescription = "Export firewall rules")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // VPN Control Banner + Single-Active-VPN Transparency Notice
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                borderColor = if (vpn.isActive) colors.protectedGreen else colors.cardBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (vpn.isActive) "Local Firewall Active" else "Local Firewall Standby",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (vpn.isActive) colors.protectedGreen else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (vpn.isActive) "${vpn.modeDescription} • Filtered pkts: ${vpn.blockedPacketsCount}" else "Requires explicit VPN permission.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = vpn.isActive,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable) showVpnConsentDialog = true else viewModel.stopFirewallVpn()
                        },
                        modifier = Modifier.testTag("firewall_master_switch")
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.vpn_single_limitation_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Apps (${apps.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Domains/IPs") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Logs (${logs.size})") })
            }

            when (selectedTab) {
                0 -> {
                    val appRuleMap = rules.filter { it.ruleType == "APP" }.associateBy { it.target }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(apps.filter { it.packageName != context.packageName }, key = { it.packageName }) { appInfo ->
                            val rule = appRuleMap[appInfo.packageName]
                            val blockWifi = rule?.blockWifi ?: false
                            val blockMobile = rule?.blockMobile ?: false
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(appInfo.appName, style = MaterialTheme.typography.titleSmall)
                                        Text(appInfo.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    FilterChip(
                                        selected = blockWifi,
                                        onClick = { viewModel.toggleAppFirewallRule(appInfo, !blockWifi, blockMobile) },
                                        label = { Text(if (blockWifi) "Wi-Fi Blocked" else "Wi-Fi") }
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    FilterChip(
                                        selected = blockMobile,
                                        onClick = { viewModel.toggleAppFirewallRule(appInfo, blockWifi, !blockMobile) },
                                        label = { Text(if (blockMobile) "Data Blocked" else "Data") }
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val customRules = rules.filter { it.ruleType != "APP" }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Add Custom Domain or IP Rule", style = MaterialTheme.typography.titleSmall)
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = ruleTargetInput,
                                    onValueChange = { ruleTargetInput = it },
                                    label = { Text(if (isIpRule) "IP Address (e.g., 203.0.113.66)" else "Domain (e.g., tracker.example.com)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("firewall_rule_input")
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = !isIpRule, onClick = { isIpRule = false }, label = { Text("Domain") })
                                    FilterChip(selected = isIpRule, onClick = { isIpRule = true }, label = { Text("IP Address") })
                                    FilterChip(selected = !isAllowRule, onClick = { isAllowRule = false }, label = { Text("Block") })
                                    FilterChip(selected = isAllowRule, onClick = { isAllowRule = true }, label = { Text("Allow") })
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        viewModel.addDomainOrIpFirewallRule(ruleTargetInput, isIpRule, isAllowRule)
                                        ruleTargetInput = ""
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("firewall_add_rule_btn")
                                ) {
                                    Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save Firewall Rule")
                                }
                            }
                        }
                        items(customRules, key = { it.id }) { rule ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rule.target, style = MaterialTheme.typography.titleSmall)
                                        Text("${rule.ruleType} • ${if (rule.isAllowRule) "ALLOWLIST" else "BLOCKLIST"}", style = MaterialTheme.typography.labelSmall, color = if (rule.isAllowRule) colors.protectedGreen else colors.threatRed)
                                    }
                                    IconButton(onClick = { viewModel.deleteFirewallRule(rule.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete rule", tint = colors.threatRed)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (logs.isEmpty()) {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("No firewall activity logged yet. Enable the firewall or check suspicious domains to populate logs.", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        } else {
                            items(logs, key = { it.id }) { log ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(log.target, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusPill(
                                            text = log.action,
                                            color = if (log.action == "BLOCKED") colors.threatRed else colors.cyanAccent,
                                            containerColor = if (log.action == "BLOCKED") colors.threatContainer else MaterialTheme.colorScheme.primaryContainer
                                        )
                                    }
                                    Text(log.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${log.protocol} • ${formatTimestamp(log.timestamp)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showVpnConsentDialog) {
            AlertDialog(
                onDismissRequest = { showVpnConsentDialog = false },
                title = { Text("Enable Local No-Root VPN Firewall?") },
                text = {
                    Text(
                        "SentinelGuard uses Android's built-in VpnService locally on your device to enforce per-app Wi-Fi/Mobile blocks and Safe DNS.\n\n" +
                            "• Does NOT intercept or decrypt HTTPS content.\n" +
                            "• Does NOT send browsing traffic to remote VPN servers.\n" +
                            "• Android permits only one active VPN service at a time."
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        showVpnConsentDialog = false
                        requestStartVpn()
                    }) { Text("Consent & Start") }
                },
                dismissButton = {
                    TextButton(onClick = { showVpnConsentDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
fun WifiSecurityScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit,
    onOpenFirewall: () -> Unit = {}
) {
    val context = LocalContext.current
    val report by viewModel.wifiReport.collectAsStateWithLifecycle()
    val netState by viewModel.networkMonitorState.collectAsStateWithLifecycle()
    val vpn by viewModel.vpnState.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzingWifi.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    val effectiveReport = netState.latestReport ?: report
    val activeWarning = netState.activeWarning

    val vpnPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            viewModel.onVpnConsentGrantedAndStart()
        } else {
            viewModel.showMessage("VPN consent declined. Consider disconnecting from insecure Wi-Fi.")
        }
    }

    fun startVpnProtection() {
        val intent = VpnService.prepare(context)
        if (intent != null) {
            vpnPermissionLauncher.launch(intent)
        } else {
            viewModel.onVpnConsentGrantedAndStart()
        }
    }

    GoldenCircuitBackdrop {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            topBar = {
                SentinelTopBar(
                    title = "Network Traffic & Wi-Fi",
                    subtitle = "Real-time traffic monitor & unsafe Wi-Fi guard",
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { viewModel.refreshWifiSecurity() },
                            modifier = Modifier.testTag("wifi_refresh_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Rescan Wi-Fi", tint = colors.accentGold)
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isAnalyzing) {
                    item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.accentGold) }
                }

                // 1. Insecure / Public Wi-Fi Safety Warning Card (if detected)
                if (activeWarning != null) {
                    val warnColor = if (activeWarning.severity == NetworkWarningSeverity.HIGH_RISK) colors.threatRed else colors.warningAmber
                    val warnBg = if (activeWarning.severity == NetworkWarningSeverity.HIGH_RISK) colors.threatContainer else colors.warningContainer
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wifi_insecure_warning_card"),
                            borderColor = warnColor
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = warnColor, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = activeWarning.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = warnColor
                                    )
                                }
                                StatusPill(
                                    text = if (activeWarning.severity == NetworkWarningSeverity.HIGH_RISK) "UNSAFE" else "PUBLIC",
                                    color = warnColor,
                                    containerColor = warnBg
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = activeWarning.message,
                                style = MaterialTheme.typography.bodySmall
                            )
                            activeWarning.reasons.forEach { reason ->
                                Text(
                                    text = "• $reason",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!vpn.isActive) {
                                    Button(
                                        onClick = { startVpnProtection() },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.accentGold,
                                            contentColor = colors.goldInk
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("wifi_enable_vpn_btn")
                                    ) {
                                        Icon(Icons.Default.VpnLock, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Enable VPN", fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { openWifiDisconnectPanel(context) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("wifi_disconnect_btn")
                                ) {
                                    Icon(Icons.Default.WifiOff, contentDescription = null, tint = colors.threatRed, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Disconnect", color = colors.threatRed)
                                }
                            }
                        }
                    }
                }

                // 2. Real-Time Network Traffic Monitor Card
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("realtime_traffic_monitor_card"),
                        borderColor = colors.accentGold.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Real-Time Network Traffic",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.brandTitle
                                )
                                Text(
                                    text = if (vpn.isActive) "Protected by Local VPN Firewall" else "Live device throughput monitor",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = if (netState.isMonitoring) "LIVE" else "IDLE",
                                color = colors.protectedGreen,
                                containerColor = colors.protectedContainer
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Download", tint = colors.protectedGreen, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Column {
                                    Text(
                                        text = RealTimeNetworkMonitor.formatTransferRate(netState.downloadBytesPerSec),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = colors.protectedGreen
                                    )
                                    Text(
                                        text = "Down • ${RealTimeNetworkMonitor.formatTotalBytes(netState.sessionRxBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Upload", tint = colors.accentGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Column {
                                    Text(
                                        text = RealTimeNetworkMonitor.formatTransferRate(netState.uploadBytesPerSec),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = colors.accentGold
                                    )
                                    Text(
                                        text = "Up • ${RealTimeNetworkMonitor.formatTotalBytes(netState.sessionTxBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        LiveTrafficSparkline(samples = netState.samples)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { if (vpn.isActive) onOpenFirewall() else startVpnProtection() },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("traffic_vpn_action_btn")
                            ) {
                                Icon(Icons.Default.VpnLock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (vpn.isActive) "Manage VPN" else "Enable VPN")
                            }
                            OutlinedButton(
                                onClick = { openWifiDisconnectPanel(context) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("traffic_wifi_settings_btn")
                            ) {
                                Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Wi-Fi Panel")
                            }
                        }
                    }
                }

                effectiveReport?.let { wifi ->
                    val riskColor = when (wifi.riskLevel) {
                        WifiRiskLevel.SECURE -> colors.protectedGreen
                        WifiRiskLevel.HIGH_RISK -> colors.threatRed
                        else -> colors.warningAmber
                    }

                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = riskColor) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(wifi.ssid, style = MaterialTheme.typography.headlineSmall)
                                    Text("${wifi.transportType} • ${wifi.securityProtocol}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill("${wifi.score}/100", riskColor, riskColor.copy(alpha = 0.16f))
                            }
                        }
                    }

                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Network Telemetry Dashboard", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            NetRow("Security Protocol", wifi.securityProtocol)
                            NetRow("IP Address", wifi.ipAddress)
                            NetRow("Default Gateway", wifi.gateway)
                            NetRow("DNS Servers", wifi.dnsServers.joinToString().ifBlank { "Not reported" })
                            NetRow("Link Speed", if (wifi.linkSpeedMbps > 0) "${wifi.linkSpeedMbps} Mbps" else "N/A")
                            NetRow("Captive Portal", if (wifi.hasCaptivePortal) "Detected (Public Login)" else "None")
                            NetRow("HTTPS TLS Check", if (wifi.httpsTlsVerified) "PASS — ${wifi.httpsDetails}" else "FAIL — ${wifi.httpsDetails}")
                        }
                    }

                    if (wifi.warnings.isNotEmpty()) {
                        item { SectionHeader("Detected Network Risks") }
                        items(wifi.warnings) { w ->
                            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = colors.warningAmber) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = colors.warningAmber, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(w, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    item { SectionHeader("Wi-Fi Security Recommendations") }
                    items(wifi.recommendations) { r ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = colors.protectedGreen, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(r, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun openWifiDisconnectPanel(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        Intent(Settings.Panel.ACTION_WIFI)
    } else {
        Intent(Settings.ACTION_WIFI_SETTINGS)
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
private fun NetRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
    }
}
