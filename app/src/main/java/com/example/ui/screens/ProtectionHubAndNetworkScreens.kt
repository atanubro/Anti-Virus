package com.example.ui.screens

import android.app.Activity
import android.net.VpnService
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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phishing
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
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
import com.example.security.web.VerdictLevel
import com.example.security.wifi.WifiRiskLevel
import com.example.ui.components.GlassCard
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
    onOpenInternetSecurity: () -> Unit,
    onOpenFirewall: () -> Unit,
    onOpenWifiSecurity: () -> Unit,
    onOpenPrivacyAdvisor: () -> Unit,
    onOpenAppManager: () -> Unit,
    onOpenAntiScam: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenDeviceAudit: () -> Unit,
    onOpenRansomwareShield: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val vpn by viewModel.vpnState.collectAsStateWithLifecycle()
    val wifi by viewModel.wifiReport.collectAsStateWithLifecycle()
    val audit by viewModel.deviceAudit.collectAsStateWithLifecycle()
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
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
                    title = "Internet & Web Security",
                    subtitle = "Safe URL checker, phishing/C2 domain shield & ${settings.dnsProvider.label}",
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
    val allowlist by viewModel.allowlistItems.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var urlInput by remember { mutableStateOf("") }
    var trustedInput by remember { mutableStateOf("") }
    var useOnlineDns by remember { mutableStateOf(true) }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Internet & Web Security",
                subtitle = "Anti-phishing, URL reputation & Safe DNS",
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
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Web & Phishing Protection", style = MaterialTheme.typography.titleMedium)
                            Text("Analyzes URLs without intercepting encrypted HTTPS traffic.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.webShieldEnabled,
                            onCheckedChange = { viewModel.toggleWebShield(it) },
                            modifier = Modifier.testTag("web_shield_switch")
                        )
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
                                urlInput = "http://sbi-kyc-update-verify.xyz/login"
                                viewModel.checkUrl(urlInput, false)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Test Phish")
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
    onBack: () -> Unit
) {
    val report by viewModel.wifiReport.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzingWifi.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Wi-Fi Security Scanner",
                subtitle = "Passive network encryption, DNS & HTTPS inspection",
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshWifiSecurity() },
                        modifier = Modifier.testTag("wifi_refresh_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Rescan Wi-Fi")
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
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            report?.let { wifi ->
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
