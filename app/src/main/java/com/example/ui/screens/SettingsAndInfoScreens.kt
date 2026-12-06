package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.LocalHostActivity
import com.example.data.preferences.ScanSchedule
import com.example.data.preferences.ScanSensitivity
import com.example.data.preferences.ThemeMode
import com.example.security.realtime.SecurityNotificationManager
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SentinelTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkManagerScheduleCard
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.viewmodel.SentinelViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SentinelViewModel,
    onOpenQuarantineAllowlist: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenHowToUse: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val hostActivity = LocalHostActivity.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val scheduledWork by viewModel.scheduledScanWorkInfo.collectAsStateWithLifecycle()
    val manualWork by viewModel.manualScanWorkInfo.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    fun requireAuthForSensitiveSetting(title: String, subtitle: String, action: () -> Unit) {
        viewModel.biometricAuthService.verifySensitiveAction(
            activity = hostActivity,
            actionTitle = title,
            actionSubtitle = subtitle,
            onAuthorized = action,
            onDenied = { msg -> viewModel.showMessage("Authentication required: $msg") }
        )
    }

    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }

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
                Text("Settings & Privacy Controls", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }

            // Protection Modules
            item { SectionHeader("Protection Modules") }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    SettingToggleRow(
                        title = "Real-Time App Install Shield",
                        subtitle = "Automatically scans newly installed & updated applications",
                        checked = settings.realTimeProtectionEnabled,
                        tag = "setting_realtime_switch",
                        onCheckedChange = { enable ->
                            if (!enable) {
                                requireAuthForSensitiveSetting(
                                    "Disable Real-Time Shield?",
                                    "Verify identity to turn off real-time app protection"
                                ) { viewModel.toggleRealTimeProtection(false) }
                            } else {
                                viewModel.toggleRealTimeProtection(true)
                            }
                        }
                    )
                    SettingToggleRow(
                        title = "Web & Anti-Phishing Shield",
                        subtitle = "Enables domain & phishing heuristics",
                        checked = settings.webShieldEnabled,
                        tag = "setting_web_switch",
                        onCheckedChange = { viewModel.toggleWebShield(it) }
                    )
                    SettingToggleRow(
                        title = "Ransomware Indicator Watch",
                        subtitle = "Monitors ransomware permission patterns & extension anomalies",
                        checked = settings.ransomwareShieldEnabled,
                        tag = "setting_ransomware_switch",
                        onCheckedChange = { viewModel.toggleRansomwareShield(it) }
                    )
                    SettingToggleRow(
                        title = "Security Alert Notifications",
                        subtitle = "Immediate alerts for threats & scheduled scan results",
                        checked = settings.notificationsEnabled,
                        tag = "setting_notif_switch",
                        onCheckedChange = { viewModel.toggleNotifications(it) }
                    )
                    SettingToggleRow(
                        title = "Biometric App Lock",
                        subtitle = "Require fingerprint, face, or device PIN when opening Protiron (প্রতিরন)",
                        checked = settings.biometricLockEnabled,
                        tag = "setting_biometric_switch",
                        onCheckedChange = { enable ->
                            requireAuthForSensitiveSetting(
                                if (enable) "Enable Biometric App Lock" else "Disable Biometric App Lock",
                                "Verify your identity to update Protiron App Lock settings"
                            ) { viewModel.toggleBiometricLock(enable) }
                        }
                    )
                }
            }

            // Scanner Schedule & Sensitivity
            item { SectionHeader("Periodic Background Scan (WorkManager)") }
            item {
                WorkManagerScheduleCard(
                    settings = settings,
                    scheduledWork = scheduledWork,
                    manualWork = manualWork,
                    onSelectSchedule = { viewModel.setScanSchedule(it) },
                    onSetCustomIntervalHours = { viewModel.setCustomScanIntervalHours(it) },
                    onSelectScanMode = { viewModel.setScheduledScanMode(it) },
                    onUpdateConstraints = { charging, wifi -> viewModel.setScheduledScanConstraints(charging, wifi) },
                    onTriggerManualBackgroundScan = { mode -> viewModel.triggerBackgroundScanNow(mode) }
                )
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Heuristic Scan Sensitivity", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScanSensitivity.entries.forEach { sens ->
                            FilterChip(
                                selected = settings.scanSensitivity == sens,
                                onClick = { viewModel.setScanSensitivity(sens) },
                                label = { Text(sens.name) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = onOpenQuarantineAllowlist, shape = RoundedCornerShape(12.dp)) {
                        Text("Manage Scan Exclusions & Trusted Allowlist")
                    }
                }
            }

            // Appearance & Language (EN / HI / BN)
            item { SectionHeader("Theme & Language") }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Appearance Mode", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = when (settings.themeMode) {
                            ThemeMode.SYSTEM -> "Adapts automatically to your Android system setting (currently ${if (colors.isDark) "Dark" else "Light"})."
                            ThemeMode.LIGHT -> "Always uses Protiron Ivory & Antique Gold Light theme."
                            ThemeMode.DARK -> "Always uses Protiron Obsidian Black & Gold Dark theme."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val icon = when (mode) {
                                ThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                ThemeMode.LIGHT -> Icons.Default.LightMode
                                ThemeMode.DARK -> Icons.Default.DarkMode
                            }
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Application Language", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("en" to "English", "hi" to "हिन्दी", "bn" to "বাংলা").forEach { (code, label) ->
                            FilterChip(
                                selected = settings.languageCode == code,
                                onClick = { viewModel.setLanguageCode(code) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("lang_$code")
                            )
                        }
                    }
                }
            }

            // Data, Reports & Battery
            item { SectionHeader("Data Management & Battery") }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.BatteryChargingFull, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Android Battery Optimization Settings")
                        }
                        OutlinedButton(
                            onClick = onOpenReports,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Export Security Reports (PDF & CSV)")
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showClearHistoryDialog = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Clear History") }
                            OutlinedButton(
                                onClick = { viewModel.resetSettings() },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset")
                            }
                        }
                        Button(
                            onClick = {
                                requireAuthForSensitiveSetting(
                                    "Authorize Data Erasure",
                                    "Verify identity before deleting all locally stored security data"
                                ) { showDeleteAllDialog = true }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("delete_all_local_data_btn"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.threatRed)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete All Locally Stored User Data")
                        }
                    }
                }
            }

            // Help, Privacy Policy & About
            item { SectionHeader("Documentation & Legal") }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        InfoNavRow("How to Use Protiron (প্রতিরন)", Icons.Default.HelpOutline, "nav_how_to_use", onOpenHowToUse)
                        InfoNavRow("Privacy Policy & Play Data Safety", Icons.Default.Policy, "nav_privacy_policy", onOpenPrivacyPolicy)
                        InfoNavRow("About Protiron & Feature Matrix", Icons.Default.Info, "nav_about", onOpenAbout)
                    }
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Clear Scan History?") },
            text = { Text("Deletes past scan records and security alerts from local storage. Quarantined files and Vault items are untouched.") },
            confirmButton = {
                Button(onClick = { viewModel.clearScanHistory(); showClearHistoryDialog = false }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearHistoryDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("Delete All Local User Data?") },
            text = { Text("Permanently clears all scan logs, threat records, quarantined files, firewall rules, allowlist entries, encrypted vault backups, and resets settings.") },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteAllLocalUserData(); showDeleteAllDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.threatRed)
                ) { Text("Delete Everything") }
            },
            dismissButton = { TextButton(onClick = { showDeleteAllDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}

@Composable
private fun InfoNavRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
fun HowToUseScreen(onBack: () -> Unit) {
    Scaffold(topBar = { SentinelTopBar("How to Use SentinelGuard", "Quick start & feature guide", onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val sections = listOf(
                "1. Running Antivirus Scans" to "Tap Smart Scan on the Home Dashboard for a fast check of user-installed apps and sandbox files. Open the Scan tab for Full Device Scan, Deep Static APK Scan, or pick any downloaded .apk or folder via Android Storage Access Framework.",
                "2. Verifying Detection Safely (EICAR)" to "In the Scan tab, tap 'Create Safe EICAR File' and run a Quick Scan. SentinelGuard detects the industry-standard EICAR SHA-256 signature, lets you encrypt it into Quarantine, restore it, or permanently wipe it.",
                "3. No-Root Firewall & Safe DNS" to "Open Protection > No-Root Firewall, toggle individual apps' Wi-Fi or Mobile Data blocks, choose Quad9 or Cloudflare Security DNS in Internet Security, then grant Android's VPN consent. Remember Android supports only one active VPN at a time.",
                "4. Anti-Scam & QR Code Safety" to "Share any suspicious SMS or WhatsApp/Email text directly to SentinelGuard via Android's Share menu—or paste it in Anti-Scam Protection—to analyze English, Hindi, and Bengali scam lures. Use QR Security Scanner before opening unfamiliar payment or Wi-Fi QR codes.",
                "5. Encrypted File Vault & Biometrics" to "Open Tools > Vault to encrypt sensitive documents using Android Keystore AES-256-GCM. Enable Biometric App Lock in Settings to guard SentinelGuard behind your fingerprint or device PIN."
            )
            items(sections.size) { idx ->
                val (title, body) = sections[idx]
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    Scaffold(topBar = { SentinelTopBar("Privacy Policy", "Google Play Data Safety compliant", onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val clauses = listOf(
                "On-Device First Processing" to "All antivirus scanning, SHA-256 hashing, YARA rule evaluation, static APK inspection, device security audits, password strength checks, and firewall filtering execute locally on your Android device.",
                "Zero Personal File or Credential Uploads" to "SentinelGuard never uploads your personal files, photos, installed APKs, clipboard contents, SMS messages, or raw passwords. The optional data breach checker uses Have I Been Pwned k-Anonymity, transmitting only the first 5 characters of a locally computed SHA-1 hash.",
                "VpnService Disclosure" to "The optional No-Root Firewall and Safe DNS use Android's VpnService strictly for local on-device traffic filtering and DNS configuration. SentinelGuard never decrypts HTTPS traffic, never installs root CA certificates, and never routes browsing data through third-party commercial VPN servers.",
                "Minimal Permissions & Package Visibility" to "SentinelGuard avoids broad storage permissions (using Storage Access Framework), avoids READ_SMS/READ_CALL_LOG (using user share/paste), and inspects visible apps under Android's standard package visibility rules.",
                "User Data Control & Encryption" to "Quarantined files and Secure Vault documents are encrypted with hardware-backed Android Keystore AES-256-GCM. You can export reports or permanently delete all locally stored data at any time from Settings."
            )
            items(clauses.size) { idx ->
                val (heading, text) = clauses[idx]
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(heading, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(topBar = { SentinelTopBar("About Protiron (প্রতিরন)", "Version 1.0.0 • Architecture & Limits", onBack) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Protiron (প্রতিরন) – Antivirus & Internet Security", style = MaterialTheme.typography.titleLarge)
                    Text("Advanced Protection. Safer Digital Life.", style = MaterialTheme.typography.bodySmall, color = LocalSentinelColors.current.cyanAccent)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Version: 1.0.0 (ARM64 & Universal Android 7.0–16 / Target SDK 36)", style = MaterialTheme.typography.bodySmall)
                    Text("Architecture: Kotlin, Jetpack Compose, Material 3, Room, DataStore, WorkManager, Android Keystore AES-256-GCM, VpnService, CameraX & ML Kit.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Supported Features & Transparent Android Sandbox Limits", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    listOf(
                        "Supported Offline: SHA-256 & YARA file/APK scanning, static manifest/certificate heuristics, Device Security Audit, Password Generator/Strength, File Checksum, Encrypted Vault & Quarantine, Local Firewall rules.",
                        "Supported Online: Quad9 DoH DNS check, HTTPS TLS validation, HIBP k-Anonymity breach check, signed DB integrity check.",
                        "Android OS Limitations (No-Root): Cannot inspect private data directories of other apps, cannot decrypt third-party HTTPS streams, cannot enforce more than one active VPN simultaneously, and certain bootloader properties may be SELinux-restricted."
                    ).forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Open-Source & Third-Party Libraries", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "AndroidX Jetpack (Compose, Navigation, Room, WorkManager, DataStore, Biometric, CameraX) — Apache 2.0\n" +
                            "Kotlin Coroutines & Serialization — Apache 2.0\n" +
                            "OkHttp — Apache 2.0\n" +
                            "Google ML Kit Barcode Scanning — Android SDK Terms\n" +
                            "Google Fonts (Space Grotesk, Plus Jakarta Sans, JetBrains Mono) — SIL Open Font License",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
