package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AppBlocking
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.security.logs.SecurityLogItem
import com.example.security.logs.SecurityLogType
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldenCircuitBackdrop
import com.example.ui.components.SectionHeader
import com.example.ui.components.SentinelTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.ThreatOriginWorldMapCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.SentinelViewModel
import com.example.ui.viewmodel.ThreatRemediationUiState

@Composable
fun SecurityLogsScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit,
    onOpenScanResults: (Long) -> Unit
) {
    val logs by viewModel.unifiedSecurityLogs.collectAsStateWithLifecycle()
    val originStats by viewModel.globalThreatOrigins.collectAsStateWithLifecycle()
    val remediationStates by viewModel.threatRemediationStates.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var selectedType by remember { mutableStateOf<SecurityLogType?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }
    val expandedLogIds = remember { mutableStateMapOf<String, Boolean>() }

    val threatsCount = remember(logs) { logs.count { it.type == SecurityLogType.DETECTED_THREAT } }
    val blockedSitesCount = remember(logs) { logs.count { it.type == SecurityLogType.BLOCKED_WEBSITE } }
    val blockedAppsCount = remember(logs) { logs.count { it.type == SecurityLogType.BLOCKED_APP } }
    val scansCount = remember(logs) { logs.count { it.type == SecurityLogType.SUCCESSFUL_SCAN } }

    val filteredLogs = remember(logs, selectedType) {
        if (selectedType == null) logs else logs.filter { it.type == selectedType }
    }

    GoldenCircuitBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                SentinelTopBar(
                    title = "Security Logs",
                    subtitle = "${logs.size} chronological entries • Tap threats for Gemini remediation",
                    onBack = onBack,
                    actions = {
                        if (logs.isNotEmpty()) {
                            IconButton(
                                onClick = { showClearDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("security_logs_clear_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = "Clear security logs",
                                    tint = colors.accentGold
                                )
                            }
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Summary Telemetry Strip
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_logs_summary_card"),
                        borderColor = colors.accentGold.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LogStatCounter("THREATS", threatsCount, colors.threatRed)
                            LogStatCounter("SITES", blockedSitesCount, colors.threatRed)
                            LogStatCounter("APPS", blockedAppsCount, colors.warningAmber)
                            LogStatCounter("SCANS", scansCount, colors.protectedGreen)
                        }
                    }
                }

                // 2. Interactive Global Threat Origins World Map
                item {
                    ThreatOriginWorldMapCard(originStats = originStats)
                }

                // 3. Category Filter Chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedType == null,
                                onClick = { selectedType = null },
                                label = { Text("All (${logs.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = colors.accentGold
                                ),
                                modifier = Modifier.testTag("logs_filter_all")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedType == SecurityLogType.DETECTED_THREAT,
                                onClick = { selectedType = SecurityLogType.DETECTED_THREAT },
                                label = { Text("Detected Threats ($threatsCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.threatContainer,
                                    selectedLabelColor = colors.threatRed
                                ),
                                modifier = Modifier.testTag("logs_filter_detected_threat")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedType == SecurityLogType.BLOCKED_WEBSITE,
                                onClick = { selectedType = SecurityLogType.BLOCKED_WEBSITE },
                                label = { Text("Blocked Sites ($blockedSitesCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.threatContainer,
                                    selectedLabelColor = colors.threatRed
                                ),
                                modifier = Modifier.testTag("logs_filter_blocked_website")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedType == SecurityLogType.BLOCKED_APP,
                                onClick = { selectedType = SecurityLogType.BLOCKED_APP },
                                label = { Text("Blocked Apps ($blockedAppsCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.warningContainer,
                                    selectedLabelColor = colors.warningAmber
                                ),
                                modifier = Modifier.testTag("logs_filter_blocked_app")
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedType == SecurityLogType.SUCCESSFUL_SCAN,
                                onClick = { selectedType = SecurityLogType.SUCCESSFUL_SCAN },
                                label = { Text("Security Scans ($scansCount)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.protectedContainer,
                                    selectedLabelColor = colors.protectedGreen
                                ),
                                modifier = Modifier.testTag("logs_filter_successful_scan")
                            )
                        }
                    }
                }

                // 4. Chronological Log Feed Header
                item {
                    SectionHeader(
                        title = "Chronological Events (${filteredLogs.size})",
                        actionLabel = "Tap to expand"
                    )
                }

                if (filteredLogs.isEmpty()) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("security_logs_empty_card")
                        ) {
                            Text(
                                text = "No matching security log entries yet. Run a security scan, test a phishing link in Internet Security, or block an app in the Firewall to populate chronological Room database logs with Gemini-guided remediation steps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filteredLogs, key = { it.id }) { entry ->
                        val isExpanded = expandedLogIds[entry.id] == true
                        val remediationState = remediationStates[entry.id]
                        ExpandableSecurityLogEntryCard(
                            entry = entry,
                            isExpanded = isExpanded,
                            remediationState = remediationState,
                            onToggleExpand = {
                                val next = !isExpanded
                                expandedLogIds[entry.id] = next
                                if (next && entry.isThreatLog && remediationState == null) {
                                    viewModel.requestThreatRemediation(entry)
                                }
                            },
                            onRequestRemediation = { force ->
                                viewModel.requestThreatRemediation(entry, forceRefresh = force)
                            },
                            onOpenScanResults = {
                                entry.scanId?.let { id -> onOpenScanResults(id) }
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }

        if (showClearDialog) {
            AlertDialog(
                onDismissRequest = { showClearDialog = false },
                title = { Text("Clear Security Logs?") },
                text = {
                    Text("This removes stored security log entries and firewall activity logs from the local Room database.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showClearDialog = false
                            viewModel.clearSecurityLogs()
                        },
                        modifier = Modifier.testTag("security_logs_confirm_clear_btn")
                    ) {
                        Text("Clear Logs")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun LogStatCounter(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExpandableSecurityLogEntryCard(
    entry: SecurityLogItem,
    isExpanded: Boolean,
    remediationState: ThreatRemediationUiState?,
    onToggleExpand: () -> Unit,
    onRequestRemediation: (forceRefresh: Boolean) -> Unit,
    onOpenScanResults: () -> Unit
) {
    val colors = LocalSentinelColors.current
    val completedSteps = remember(entry.id) { mutableStateMapOf<Int, Boolean>() }

    val (accent, badgeBg, icon) = when (entry.type) {
        SecurityLogType.DETECTED_THREAT -> Triple(colors.threatRed, colors.threatContainer, Icons.Default.GppBad)
        SecurityLogType.BLOCKED_WEBSITE -> Triple(colors.threatRed, colors.threatContainer, Icons.Default.Language)
        SecurityLogType.BLOCKED_APP -> Triple(colors.warningAmber, colors.warningContainer, Icons.Default.AppBlocking)
        SecurityLogType.SUCCESSFUL_SCAN -> Triple(
            if (entry.severity == "CRITICAL") colors.threatRed else colors.protectedGreen,
            if (entry.severity == "CRITICAL") colors.threatContainer else colors.protectedContainer,
            Icons.Default.CheckCircle
        )
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("security_log_card_${entry.id}"),
        borderColor = if (isExpanded) colors.accentGold else accent.copy(alpha = 0.45f),
        onClick = onToggleExpand
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = entry.type.label,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = if (isExpanded) 3 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatTimestamp(entry.timestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentGold
                    )
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill(
                    text = when (entry.type) {
                        SecurityLogType.DETECTED_THREAT -> "THREAT"
                        SecurityLogType.BLOCKED_WEBSITE -> "SITE BLOCKED"
                        SecurityLogType.BLOCKED_APP -> "APP BLOCKED"
                        SecurityLogType.SUCCESSFUL_SCAN -> entry.severity
                    },
                    color = accent,
                    containerColor = badgeBg
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse details" else "Expand remediation steps",
                    tint = colors.accentGold,
                    modifier = Modifier
                        .size(22.dp)
                        .testTag("log_expand_chevron_${entry.id}")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = entry.target,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
            fontWeight = FontWeight.SemiBold,
            maxLines = if (isExpanded) 4 else 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = entry.details,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (isExpanded) 6 else 2,
            overflow = TextOverflow.Ellipsis
        )

        entry.originHub?.let { hub ->
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    tint = colors.accentGold,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Threat Origin: ${hub.regionName} (${hub.countryLabel})",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentGold,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (!isExpanded && entry.isThreatLog) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accentGold,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Tap to expand Gemini-guided remediation steps",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accentGold,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Expandable Gemini Remediation Section
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .testTag("log_remediation_panel_${entry.id}"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = colors.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Gemini Remediation Guide",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.accentGold
                        )
                    }

                    if (remediationState is ThreatRemediationUiState.Success) {
                        IconButton(
                            onClick = { onRequestRemediation(true) },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("log_remediation_refresh_${entry.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Regenerate remediation steps",
                                tint = colors.accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                when (remediationState) {
                    null -> {
                        Button(
                            onClick = { onRequestRemediation(false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentGold,
                                contentColor = colors.goldInk
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("log_generate_remediation_btn_${entry.id}")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate Gemini Remediation Steps", fontWeight = FontWeight.Bold)
                        }
                    }

                    is ThreatRemediationUiState.Loading -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Analyzing '${entry.title}' with Gemini to build tailored remediation steps...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp)),
                                color = colors.accentGold
                            )
                        }
                    }

                    is ThreatRemediationUiState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, colors.threatRed.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .background(colors.threatContainer.copy(alpha = 0.35f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = colors.threatRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = remediationState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            OutlinedButton(
                                onClick = { onRequestRemediation(true) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("log_remediation_retry_${entry.id}")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry Gemini Analysis")
                            }
                        }
                    }

                    is ThreatRemediationUiState.Success -> {
                        val plan = remediationState.plan
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, colors.accentGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = plan.threatOverview,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = plan.riskExplanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text(
                                text = "REMEDIATION CHECKLIST",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.accentGold
                            )

                            plan.steps.forEachIndexed { idx, stepText ->
                                val isDone = completedSteps[idx] == true
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { completedSteps[idx] = !isDone }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Checkbox(
                                        checked = isDone,
                                        onCheckedChange = { completedSteps[idx] = it },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = colors.protectedGreen,
                                            uncheckedColor = colors.accentGold
                                        ),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${idx + 1}. $stepText",
                                        style = MaterialTheme.typography.bodySmall,
                                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(top = 6.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.protectedContainer.copy(alpha = 0.45f))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = colors.protectedGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Prevention: ${plan.preventionTip}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Text(
                                text = if (plan.isLiveGemini) "Guided by Gemini API via Firebase AI Logic" else "Sample remediation steps",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (entry.scanId != null) {
                    OutlinedButton(
                        onClick = onOpenScanResults,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("log_open_scan_results_${entry.id}")
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Inspect Full Scan Report")
                    }
                }
            }
        }
    }
}
