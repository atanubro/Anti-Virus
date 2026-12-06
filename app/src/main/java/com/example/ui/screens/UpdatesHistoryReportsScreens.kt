package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldenCircuitBackdrop
import com.example.ui.components.MonthlySecurityTrendChart
import com.example.ui.components.ScanStatisticsAggregator
import com.example.ui.components.SectionHeader
import com.example.ui.components.SentinelTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.ThreatOriginWorldMapCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.SentinelViewModel

@Composable
fun DatabaseUpdatesScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val sigCount by viewModel.signatureCount.collectAsStateWithLifecycle()
    val isUpdating by viewModel.isUpdatingDb.collectAsStateWithLifecycle()
    val updateResult by viewModel.dbUpdateResult.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Malware Database",
                subtitle = "Signed integrity verification & rollback guard",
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
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = colors.protectedGreen) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudDone, contentDescription = null, tint = colors.protectedGreen, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Database Version ${settings.dbVersion}", style = MaterialTheme.typography.titleLarge)
                            Text("Last updated: ${formatTimestamp(settings.dbLastUpdatedAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Active Rules & Signatures: $sigCount (File SHA-256, YARA patterns, Malicious Domains, Phishing URLs, Botnet C2 IPs, Suspicious Certs)", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "SHA-256 Manifest Digest: ${settings.dbSignatureDigest.take(36).ifBlank { "Verified" }}…",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = colors.cyanAccent
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (isUpdating) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Button(
                        onClick = { viewModel.checkAndUpdateDatabase() },
                        enabled = !isUpdating,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("db_check_updates_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.btn_update_db))
                    }
                }
            }

            updateResult?.let { res ->
                item {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (res.success) colors.protectedGreen else colors.warningAmber
                    ) {
                        Text(if (res.success) "Update & Integrity Verification Passed" else "Update Status", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(res.message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Automatic Incremental Updates", style = MaterialTheme.typography.titleMedium)
                            Text("Verifies cryptographic manifest digest and blocks downgrade/rollback attempts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.autoUpdateDbEnabled,
                            onCheckedChange = { viewModel.toggleAutoUpdateDb(it) }
                        )
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Offline Resilience & Recovery", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "SentinelGuard continues full signature, YARA-compatible, and heuristic scanning offline using the last verified database (Rollback Floor: v${settings.lastKnownGoodDbVersion}). Corrupted updates automatically roll back to the verified baseline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SecurityHistoryScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit,
    onOpenScanResults: (Long) -> Unit
) {
    val scans by viewModel.scanHistory.collectAsStateWithLifecycle()
    val alerts by viewModel.securityAlerts.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current
    var tab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Security History & Alerts",
                subtitle = "${scans.size} scans • ${alerts.size} alerts",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Scan History (${scans.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1; viewModel.markAlertsRead() }, text = { Text("Notifications (${alerts.size})") })
            }

            if (tab == 0) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (scans.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No scans recorded yet. Run a Smart Scan to start building your device security audit trail.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        items(scans, key = { it.id }) { scan ->
                            val cColor = if (scan.confirmedThreats > 0) colors.threatRed else if (scan.suspiciousCount > 0) colors.warningAmber else colors.protectedGreen
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onOpenScanResults(scan.id) }
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(scan.mode, style = MaterialTheme.typography.titleMedium)
                                    StatusPill(
                                        text = if (scan.confirmedThreats > 0) "${scan.confirmedThreats} THREATS" else scan.status,
                                        color = cColor,
                                        containerColor = cColor.copy(alpha = 0.16f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(scan.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "Threat Types: ${scan.threatTypes.ifBlank { "None" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (scan.threatTypes != "None" && scan.threatTypes.isNotBlank()) cColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "${formatTimestamp(scan.startedAt)} • ${scan.itemsScanned} items • ${"%.1f".format(scan.durationMs / 1000.0)}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (alerts.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No security alerts logged yet.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    } else {
                        items(alerts, key = { it.id }) { alert ->
                            val tint = when (alert.severity) {
                                "CRITICAL" -> colors.threatRed
                                "WARNING" -> colors.warningAmber
                                else -> colors.cyanAccent
                            }
                            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = tint.copy(alpha = 0.45f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Notifications, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(alert.title, style = MaterialTheme.typography.titleSmall)
                                        Text(alert.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${alert.module} • ${formatTimestamp(alert.timestamp)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReportsScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val audit by viewModel.deviceAudit.collectAsStateWithLifecycle()
    val scans by viewModel.scanHistory.collectAsStateWithLifecycle()
    val threats by viewModel.allThreats.collectAsStateWithLifecycle()
    val quarantine by viewModel.quarantineItems.collectAsStateWithLifecycle()
    val globalThreatOrigins by viewModel.globalThreatOrigins.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    val monthlyPoints = remember(scans) {
        ScanStatisticsAggregator.buildMonthlyTrend(scans = scans, monthsCount = 6)
    }
    val totalSafeVerified = remember(scans) {
        scans.sumOf { (it.itemsScanned - it.confirmedThreats - it.suspiciousCount).coerceAtLeast(0) }
    }
    val totalFlagged = remember(scans) {
        scans.sumOf { (it.confirmedThreats + it.suspiciousCount).coerceAtLeast(0) }
    }
    val resolvedThreats = remember(threats) { threats.count { it.isResolved } }

    val pdfExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) viewModel.exportReportPdf(uri)
    }
    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) viewModel.exportReportCsv(uri)
    }

    GoldenCircuitBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                SentinelTopBar(
                    title = "Statistics & Reports",
                    subtitle = "Monthly threat trends & native PDF/CSV export",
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
                // 1. Device Security Snapshot KPI Strip
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("statistics_snapshot_card"),
                        borderColor = colors.accentGold.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = "Security Statistics Overview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.brandTitle
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SummaryStat("AUDIT SCORE", "${audit?.score ?: 0}/100", colors.accentGold)
                            SummaryStat("SAFE FILES", "$totalSafeVerified", colors.protectedGreen)
                            SummaryStat("THREATS", "$totalFlagged", if (totalFlagged > 0) colors.threatRed else colors.protectedGreen)
                            SummaryStat("SCANS", "${scans.size}", MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                // 2. Interactive Monthly Trend Chart: Scanned Threats vs. Safe Files
                item {
                    MonthlySecurityTrendChart(points = monthlyPoints)
                }

                // 3. Interactive Global Threat Origins World Map Overlay
                item {
                    ThreatOriginWorldMapCard(originStats = globalThreatOrigins)
                }

                // 3. Resolution & Quarantine Summary Card
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Threat Resolution Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val totalDetected = threats.size
                        val resolutionRatio = if (totalDetected > 0) resolvedThreats.toFloat() / totalDetected.toFloat() else 1f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Resolved / Mitigated",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$resolvedThreats of $totalDetected findings • ${quarantine.size} in Quarantine",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentGold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { resolutionRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp),
                            color = if (resolutionRatio >= 1f) colors.protectedGreen else colors.warningAmber
                        )
                    }
                }

                // 4. Native PDF & CSV Report Export
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Export Reports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Generated locally on-device using Android PdfDocument and standard CSV. Zero cloud upload.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { pdfExportLauncher.launch("Protiron_Security_Report.pdf") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("export_pdf_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.btn_export_pdf))
                            }
                            OutlinedButton(
                                onClick = { csvExportLauncher.launch("Protiron_Security_Report.csv") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("export_csv_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.btn_export_csv))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily), color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
