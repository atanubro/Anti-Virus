package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.QuarantineItemEntity
import com.example.data.local.ThreatFindingEntity
import com.example.security.scanner.ScanMode
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.GoldenCircuitBackdrop
import com.example.ui.components.GoldenRadarCircularScanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SecurityPosture
import com.example.ui.components.SentinelTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.WorkManagerScheduleCard
import com.example.ui.components.formatBytes
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.GoldGlowLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.SentinelViewModel

@Composable
fun AntivirusScannerScreen(
    viewModel: SentinelViewModel,
    onNavigateLiveScan: () -> Unit,
    onOpenQuarantine: () -> Unit,
    onOpenDbUpdates: () -> Unit,
    onOpenScanResults: (Long) -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val quarantine by viewModel.quarantineItems.collectAsStateWithLifecycle()
    val latestScan by viewModel.latestScan.collectAsStateWithLifecycle()
    val sigCount by viewModel.signatureCount.collectAsStateWithLifecycle()
    val scheduledWork by viewModel.scheduledScanWorkInfo.collectAsStateWithLifecycle()
    val manualWork by viewModel.manualScanWorkInfo.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.startScan(ScanMode.CUSTOM_FILE, targetUri = uri)
            onNavigateLiveScan()
        }
    }
    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.startScan(ScanMode.APK_FILE, targetUri = uri)
            onNavigateLiveScan()
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            viewModel.startScan(ScanMode.CUSTOM_FOLDER, targetUri = uri)
            onNavigateLiveScan()
        }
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Antivirus Scanner", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Multi-layer SHA-256, YARA-compatible rules, static APK & permission heuristics ($sigCount active signatures).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Primary Scan Modes
            item {
                ScanModeCard(
                    title = "Quick Scan",
                    subtitle = "Scans user-installed apps, high-risk permission combos & accessible sandbox files.",
                    icon = Icons.Default.Radar,
                    badge = "FAST",
                    tag = "scan_mode_quick",
                    onClick = {
                        viewModel.startScan(ScanMode.QUICK)
                        onNavigateLiveScan()
                    }
                )
            }
            item {
                ScanModeCard(
                    title = "Full Device Scan",
                    subtitle = "Audits all visible apps (including system packages), certificates & sandbox files.",
                    icon = Icons.Default.Security,
                    badge = "THOROUGH",
                    tag = "scan_mode_full",
                    onClick = {
                        viewModel.startScan(ScanMode.FULL)
                        onNavigateLiveScan()
                    }
                )
            }
            item {
                ScanModeCard(
                    title = "Deep Static APK Scan",
                    subtitle = "Inspects installed APK SHA-256 hashes, ZIP-slip/bomb safety, YARA patterns & entropy.",
                    icon = Icons.Default.BugReport,
                    badge = "DEEP",
                    tag = "scan_mode_deep",
                    onClick = {
                        viewModel.startScan(ScanMode.DEEP)
                        onNavigateLiveScan()
                    }
                )
            }
            item {
                ScanModeCard(
                    title = "Installed Applications Scan",
                    subtitle = "Focuses on installed apps, installer sources, signing certificates & spyware heuristics.",
                    icon = Icons.Default.Apps,
                    badge = "APPS",
                    tag = "scan_mode_apps",
                    onClick = {
                        viewModel.startScan(ScanMode.INSTALLED_APPS)
                        onNavigateLiveScan()
                    }
                )
            }

            item { SectionHeader("Targeted File & Storage Scans (SAF)") }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scan_mode_apk_file"),
                        onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) }
                    ) {
                        Icon(Icons.Default.Android, contentDescription = null, tint = colors.cyanAccent)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("APK File Scan", style = MaterialTheme.typography.titleSmall)
                        Text("Inspect any .apk before install", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scan_mode_custom_file"),
                        onClick = { filePicker.launch(arrayOf("*/*")) }
                    ) {
                        Icon(Icons.Default.InsertDriveFile, contentDescription = null, tint = colors.cyanAccent)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Custom File", style = MaterialTheme.typography.titleSmall)
                        Text("Pick any document or archive", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                ScanModeCard(
                    title = "Downloads / Custom Folder Scan",
                    subtitle = "Pick your Downloads or External Storage folder via Android Storage Access Framework.",
                    icon = Icons.Default.FolderOpen,
                    badge = "SAF",
                    tag = "scan_mode_folder",
                    onClick = { folderPicker.launch(null) }
                )
            }

            // Customizable WorkManager Schedule & Manual Out-of-Schedule Scan
            item { SectionHeader("Scheduled & Manual Background Scans") }

            item {
                WorkManagerScheduleCard(
                    settings = settings,
                    scheduledWork = scheduledWork,
                    manualWork = manualWork,
                    onSelectSchedule = { viewModel.setScanSchedule(it) },
                    onSetCustomIntervalHours = { viewModel.setCustomScanIntervalHours(it) },
                    onSelectScanMode = { viewModel.setScheduledScanMode(it) },
                    onUpdateConstraints = { charging, wifi -> viewModel.setScheduledScanConstraints(charging, wifi) },
                    onTriggerManualBackgroundScan = { mode -> viewModel.triggerBackgroundScanNow(mode) },
                    onTriggerForegroundScan = {
                        val mode = runCatching { ScanMode.valueOf(settings.scheduledScanMode) }.getOrDefault(ScanMode.QUICK)
                        viewModel.startScan(mode)
                        onNavigateLiveScan()
                    }
                )
            }

            // Quick Actions: Quarantine, DB Updates, Last Results
            item { SectionHeader("Quarantine, Updates & Verification") }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scanner_quarantine_btn"),
                        onClick = onOpenQuarantine
                    ) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, tint = colors.warningAmber)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Quarantine (${quarantine.size})", style = MaterialTheme.typography.titleSmall)
                        Text("AES-256-GCM isolated", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    GlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scanner_db_updates_btn"),
                        onClick = onOpenDbUpdates
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = colors.protectedGreen)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("DB v${settings.dbVersion}", style = MaterialTheme.typography.titleSmall)
                        Text("Schedule: ${settings.scanSchedule.name}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Safe EICAR Verification Lab
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = colors.cyanAccent.copy(alpha = 0.45f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Science, contentDescription = null, tint = colors.cyanAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("EICAR Antivirus Verification Test", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Create the harmless industry-standard EICAR test file inside SentinelGuard's sandbox to genuinely verify real-time SHA-256 signature detection, encrypted quarantine, and restore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.createSafeEicarTestFileAndNotify() },
                            modifier = Modifier.testTag("create_eicar_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Create Safe EICAR File")
                        }
                        if (latestScan != null) {
                            TextButton(onClick = { onOpenScanResults(latestScan!!.id) }) {
                                Text("Last Results")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badge: String,
    tag: String,
    onClick: () -> Unit
) {
    val colors = LocalSentinelColors.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = title, tint = colors.cyanAccent, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(badge, colors.cyanAccent, MaterialTheme.colorScheme.primaryContainer)
        }
    }
}

@Composable
fun LiveScanProgressScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit,
    onOpenResults: (Long) -> Unit,
    onOpenThreatDetails: (Long) -> Unit
) {
    val progress by viewModel.scanProgress.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    val posture = when {
        progress.confirmedThreats > 0 -> SecurityPosture.THREAT
        progress.suspiciousCount > 0 -> SecurityPosture.ATTENTION
        else -> SecurityPosture.PROTECTED
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SentinelTopBar(
                title = progress.mode.displayName,
                subtitle = if (progress.isScanning) "Live multi-layer inspection" else "Scan finished",
                onBack = onBack
            )
        }
    ) { padding ->
        GoldenCircuitBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    GoldenRadarCircularScanner(
                        progressFraction = progress.progressFraction,
                        isScanning = progress.isScanning && !progress.isPaused,
                        posture = posture,
                        size = 232.dp
                    )
                }

                if (progress.isScanning) {
                    // Live current file/app path & telemetry (matches Protiron scanning screen)
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Current file path",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.accentGold,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = progress.currentTarget.ifBlank { progress.statusMessage },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            LinearProgressIndicator(
                                progress = { progress.progressFraction },
                                color = colors.accentGold,
                                trackColor = colors.accentGold.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MetricColumn("SCANNED", "${progress.itemsScanned}/${progress.totalEstimatedItems.coerceAtLeast(progress.itemsScanned)}")
                                MetricColumn("THREATS", "${progress.confirmedThreats}", if (progress.confirmedThreats > 0) colors.threatRed else colors.protectedGreen)
                                MetricColumn("SUSPICIOUS", "${progress.suspiciousCount}", if (progress.suspiciousCount > 0) colors.warningAmber else MaterialTheme.colorScheme.onSurface)
                                MetricColumn("ELAPSED", "${"%.1f".format(progress.elapsedMs / 1000.0)}s")
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { if (progress.isPaused) viewModel.resumeScan() else viewModel.pauseScan() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("scan_pause_resume_btn"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.6f))
                            ) {
                                Icon(
                                    if (progress.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = null,
                                    tint = colors.accentGold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (progress.isPaused) stringResource(R.string.btn_resume) else stringResource(R.string.btn_pause),
                                    color = colors.accentGoldText
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.cancelScan() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("scan_cancel_btn"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, colors.accentGold)
                            ) {
                                Icon(Icons.Default.Cancel, contentDescription = null, tint = colors.accentGold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Stop Scan", color = colors.accentGoldText, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    // Completion summary + verified inspection checklist + DONE golden button
                    item {
                        val headline = if (progress.confirmedThreats == 0) {
                            "Scanning Complete - 0 Threats Found"
                        } else {
                            "Scanning Complete - ${progress.confirmedThreats} Threat(s) Found"
                        }
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (progress.confirmedThreats > 0) colors.threatRed else colors.brandTitle,
                            textAlign = TextAlign.Center
                        )
                    }

                    item {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = colors.accentGold.copy(alpha = 0.45f)
                        ) {
                            ScanCheckRow(icon = Icons.Default.VerifiedUser, label = "App permissions & heuristics")
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            ScanCheckRow(icon = Icons.Default.InsertDriveFile, label = "Installed packages (${progress.itemsScanned} checked)")
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            ScanCheckRow(icon = Icons.Default.FolderOpen, label = "Sandbox & signature verification")
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GoldGradientButton(
                                text = "DONE",
                                onClick = { onOpenResults(progress.lastCompletedScanId ?: -1L) },
                                pillShape = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("view_scan_results_btn")
                            )
                            OutlinedButton(
                                onClick = { viewModel.startScan(progress.mode) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.55f))
                            ) {
                                Text(stringResource(R.string.btn_scan_again), color = colors.accentGoldText)
                            }
                        }
                    }
                }

                if (progress.liveFindings.isNotEmpty()) {
                    item { SectionHeader("Detected Items (${progress.liveFindings.size})") }
                    items(progress.liveFindings) { finding ->
                        ThreatRowCard(finding = finding, onClick = {
                            if (finding.id > 0) onOpenThreatDetails(finding.id)
                            else onOpenResults(progress.lastCompletedScanId ?: -1L)
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanCheckRow(icon: ImageVector, label: String) {
    val accent = LocalSentinelColors.current.accentGold
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = "Checked",
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun MetricColumn(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), color = valueColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ScanResultsScreen(
    scanId: Long,
    viewModel: SentinelViewModel,
    onBack: () -> Unit,
    onOpenThreatDetails: (Long) -> Unit,
    onScanAgain: () -> Unit
) {
    val scans by viewModel.scanHistory.collectAsStateWithLifecycle()
    val allThreats by viewModel.allThreats.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    val record = remember(scans, scanId) {
        if (scanId > 0) scans.firstOrNull { it.id == scanId } else scans.firstOrNull()
    }
    val findings = remember(allThreats, record) {
        if (record != null) allThreats.filter { it.scanId == record.id } else allThreats.filter { !it.isResolved }
    }

    val confirmed = findings.filter { it.classification == "CONFIRMED_THREAT" }
    val suspicious = findings.filter { it.classification == "SUSPICIOUS" }
    val potential = findings.filter { it.classification == "POTENTIAL_RISK" }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Scan Results",
                subtitle = record?.let { "${it.mode} • ${formatTimestamp(it.startedAt)}" } ?: "Latest findings",
                onBack = onBack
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
            item {
                val isClean = confirmed.isEmpty() && suspicious.isEmpty()
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (confirmed.isNotEmpty()) colors.threatRed else if (suspicious.isNotEmpty()) colors.warningAmber else colors.protectedGreen
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isClean) Icons.Default.CheckCircle else Icons.Default.GppBad,
                            contentDescription = null,
                            tint = if (confirmed.isNotEmpty()) colors.threatRed else if (suspicious.isNotEmpty()) colors.warningAmber else colors.protectedGreen,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    confirmed.isNotEmpty() -> "${confirmed.size} Confirmed Threat(s)"
                                    suspicious.isNotEmpty() -> "${suspicious.size} Suspicious Item(s)"
                                    potential.isNotEmpty() -> "No Malware • ${potential.size} Potential Risk(s)"
                                    else -> "Verified Clean"
                                },
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = record?.summary ?: "Review categorized results below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onScanAgain,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("results_scan_again_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.btn_scan_again))
                    }
                }
            }

            if (confirmed.isNotEmpty()) {
                item { SectionHeader("Confirmed Threats (${confirmed.size})") }
                items(confirmed, key = { it.id }) { finding ->
                    ThreatRowCard(finding) { onOpenThreatDetails(finding.id) }
                }
            }
            if (suspicious.isNotEmpty()) {
                item { SectionHeader("Suspicious Activities (${suspicious.size})") }
                items(suspicious, key = { it.id }) { finding ->
                    ThreatRowCard(finding) { onOpenThreatDetails(finding.id) }
                }
            }
            if (potential.isNotEmpty()) {
                item { SectionHeader("Potential Security Risks (${potential.size})") }
                items(potential, key = { it.id }) { finding ->
                    ThreatRowCard(finding) { onOpenThreatDetails(finding.id) }
                }
            }
        }
    }
}

@Composable
fun ThreatRowCard(finding: ThreatFindingEntity, onClick: () -> Unit) {
    val colors = LocalSentinelColors.current
    val (tint, bg) = when (finding.classification) {
        "CONFIRMED_THREAT" -> colors.threatRed to colors.threatContainer
        "SUSPICIOUS" -> colors.warningAmber to colors.warningContainer
        else -> colors.cyanAccent to MaterialTheme.colorScheme.primaryContainer
    }
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("threat_card_${finding.id}"),
        borderColor = tint.copy(alpha = 0.5f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = finding.name,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = if (finding.isResolved) "RESOLVED" else finding.severity,
                color = if (finding.isResolved) colors.protectedGreen else tint,
                containerColor = if (finding.isResolved) colors.protectedContainer else bg
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = finding.detectionReason,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${finding.classification} • ${finding.category}",
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}

@Composable
fun ThreatDetailsScreen(
    threatId: Long,
    viewModel: SentinelViewModel,
    onBack: () -> Unit,
    onOpenQuarantine: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalSentinelColors.current
    var finding by remember { mutableStateOf<ThreatFindingEntity?>(null) }
    var showUninstallConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(threatId) {
        finding = viewModel.getThreatById(threatId)
    }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Threat Details",
                subtitle = finding?.category ?: "Inspection",
                onBack = onBack
            )
        }
    ) { padding ->
        val item = finding
        if (item == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Finding record not found.")
            }
            return@Scaffold
        }

        val severityColor = when (item.classification) {
            "CONFIRMED_THREAT" -> colors.threatRed
            "SUSPICIOUS" -> colors.warningAmber
            else -> colors.cyanAccent
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = severityColor) {
                    StatusPill(
                        text = "${item.classification} • ${item.severity}",
                        color = severityColor,
                        containerColor = severityColor.copy(alpha = 0.16f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(item.name, style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(item.detectionReason, style = MaterialTheme.typography.bodyMedium)
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Technical Forensics", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailMetaRow("Category", item.category)
                    DetailMetaRow("Detected", formatTimestamp(item.detectedAt))
                    if (item.packageName.isNotBlank()) DetailMetaRow("Package", item.packageName)
                    DetailMetaRow("Location", item.targetPath)
                    if (item.sha256.isNotBlank()) DetailMetaRow("SHA-256", item.sha256)
                    DetailMetaRow("Recommendation", item.recommendedAction)
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (item.packageName.isBlank() && !item.isQuarantined) {
                        Button(
                            onClick = {
                                viewModel.quarantineThreat(item)
                                onOpenQuarantine()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("threat_quarantine_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.threatRed)
                        ) {
                            Icon(Icons.Default.Inventory2, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Encrypt & Quarantine File")
                        }
                    }

                    if (item.packageName.isNotBlank()) {
                        Button(
                            onClick = { showUninstallConfirm = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("threat_uninstall_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.threatRed)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.btn_uninstall))
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.allowlistThreat(item)
                            onBack()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("threat_allowlist_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.btn_allowlist))
                    }

                    TextButton(
                        onClick = {
                            viewModel.reportFalsePositive(item)
                            onBack()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("threat_fp_btn")
                    ) {
                        Text(stringResource(R.string.btn_report_fp))
                    }
                }
            }
        }

        if (showUninstallConfirm && item.packageName.isNotBlank()) {
            AlertDialog(
                onDismissRequest = { showUninstallConfirm = false },
                title = { Text("Confirm Uninstall") },
                text = { Text("Open Android's system uninstall dialog for '${item.packageName}'? SentinelGuard never removes applications without your confirmation.") },
                confirmButton = {
                    Button(onClick = {
                        showUninstallConfirm = false
                        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${item.packageName}"))
                        runCatching { context.startActivity(intent) }
                    }) {
                        Text("Uninstall")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showUninstallConfirm = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
    }
}

@Composable
fun QuarantineScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val quarantined by viewModel.quarantineItems.collectAsStateWithLifecycle()
    val allowlist by viewModel.allowlistItems.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<QuarantineItemEntity?>(null) }
    var pendingRestore by remember { mutableStateOf<QuarantineItemEntity?>(null) }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Quarantine & Allowlist",
                subtitle = "AES-256-GCM Keystore-encrypted isolation",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Quarantined (${quarantined.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Trusted Allowlist (${allowlist.size})") })
            }

            if (selectedTab == 0) {
                if (quarantined.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        GlassCard {
                            Text("Quarantine Vault is Empty", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Isolated threat files are encrypted with Android Keystore AES-256-GCM so they cannot execute. No files are currently isolated.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(quarantined, key = { it.id }) { item ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(item.originalName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${item.threatName} • ${formatBytes(item.fileSizeBytes)} • ${formatTimestamp(item.quarantinedAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.warningAmber
                                )
                                Text(
                                    "SHA-256: ${item.sha256.take(24)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { pendingRestore = item },
                                        modifier = Modifier.weight(1f).testTag("quarantine_restore_${item.id}")
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.btn_restore))
                                    }
                                    Button(
                                        onClick = { pendingDelete = item },
                                        modifier = Modifier.weight(1f).testTag("quarantine_delete_${item.id}"),
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.threatRed)
                                    ) {
                                        Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.btn_delete))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (allowlist.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No trusted exclusions yet. Add trusted apps, file hashes, or domains from Threat Details or Internet Security.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        items(allowlist, key = { it.id }) { entry ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.label, style = MaterialTheme.typography.titleSmall)
                                        Text("${entry.type}: ${entry.value}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick = { viewModel.removeAllowlistItem(entry.id) }) {
                                        Text("Remove", color = colors.threatRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        pendingDelete?.let { item ->
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text("Permanently Delete File?") },
                text = { Text("This will securely overwrite and permanently erase '${item.originalName}'. This action cannot be undone.") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteQuarantined(item)
                            pendingDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.threatRed)
                    ) { Text("Delete Permanently") }
                },
                dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
            )
        }

        pendingRestore?.let { item ->
            AlertDialog(
                onDismissRequest = { pendingRestore = null },
                title = { Text("Restore Quarantined File?") },
                text = { Text("Decrypt and restore '${item.originalName}'? Only restore files you believe are safe or false positives.") },
                confirmButton = {
                    Button(onClick = {
                        viewModel.restoreQuarantined(item)
                        pendingRestore = null
                    }) { Text("Restore") }
                },
                dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("Cancel") } }
            )
        }
    }
}
