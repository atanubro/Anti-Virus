package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.security.apps.AppAndPrivacyAnalyzer
import com.example.security.apps.InstalledAppSecurityInfo
import com.example.security.apps.PrivacyCategory
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldenCircuitBackdrop
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.SentinelViewModel

private enum class PrivacyDashboardFilter(val label: String) {
    ALL("All Sensitive"),
    CAMERA("Camera"),
    MICROPHONE("Microphone"),
    LOCATION("Location"),
    UNAUDITED("Needs Audit")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacyDashboardScreen(
    viewModel: SentinelViewModel,
    onOpenFullPrivacyAdvisor: () -> Unit,
    onOpenBatteryOptimization: () -> Unit
) {
    val context = LocalContext.current
    val allApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val auditedPackages by viewModel.auditedPrivacyApps.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var selectedFilter by remember { mutableStateOf(PrivacyDashboardFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var inspectingApp by remember { mutableStateOf<InstalledAppSecurityInfo?>(null) }

    LaunchedEffect(Unit) {
        if (allApps.isEmpty()) {
            viewModel.refreshInstalledApps()
        }
    }

    val sensitiveApps = remember(allApps) {
        AppAndPrivacyAnalyzer.filterSensitiveApps(allApps, requiredCategory = null)
    }
    val cameraAppsCount = remember(allApps) {
        AppAndPrivacyAnalyzer.filterSensitiveApps(allApps, PrivacyCategory.CAMERA).size
    }
    val micAppsCount = remember(allApps) {
        AppAndPrivacyAnalyzer.filterSensitiveApps(allApps, PrivacyCategory.MICROPHONE).size
    }
    val locationAppsCount = remember(allApps) {
        AppAndPrivacyAnalyzer.filterSensitiveApps(allApps, PrivacyCategory.LOCATION).size
    }
    val auditedSensitiveCount = remember(sensitiveApps, auditedPackages) {
        sensitiveApps.count { it.packageName in auditedPackages }
    }

    val displayedApps = remember(sensitiveApps, selectedFilter, searchQuery, auditedPackages) {
        val byFilter = when (selectedFilter) {
            PrivacyDashboardFilter.ALL -> sensitiveApps
            PrivacyDashboardFilter.CAMERA -> AppAndPrivacyAnalyzer.filterSensitiveApps(sensitiveApps, PrivacyCategory.CAMERA)
            PrivacyDashboardFilter.MICROPHONE -> AppAndPrivacyAnalyzer.filterSensitiveApps(sensitiveApps, PrivacyCategory.MICROPHONE)
            PrivacyDashboardFilter.LOCATION -> AppAndPrivacyAnalyzer.filterSensitiveApps(sensitiveApps, PrivacyCategory.LOCATION)
            PrivacyDashboardFilter.UNAUDITED -> sensitiveApps.filter { it.packageName !in auditedPackages }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) byFilter
        else byFilter.filter {
            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    GoldenCircuitBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Privacy Dashboard",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.brandTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Camera, Microphone & Location permission audit",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accentGold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenBatteryOptimization,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("privacy_open_battery_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.BatteryChargingFull,
                                contentDescription = "Battery Optimization",
                                tint = colors.accentGold
                            )
                        }
                        IconButton(
                            onClick = { viewModel.refreshInstalledApps() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("privacy_refresh_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh app permissions",
                                tint = colors.accentGold
                            )
                        }
                    }
                }
            }

            if (isLoading && allApps.isEmpty()) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.accentGold
                    )
                }
            }

            // 2. Interactive Sensor Summary Cards (Camera / Microphone / Location)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SensorSummaryCard(
                        label = "Camera",
                        count = cameraAppsCount,
                        icon = Icons.Default.PhotoCamera,
                        accentColor = colors.accentGold,
                        selected = selectedFilter == PrivacyDashboardFilter.CAMERA,
                        onClick = {
                            selectedFilter = if (selectedFilter == PrivacyDashboardFilter.CAMERA) {
                                PrivacyDashboardFilter.ALL
                            } else {
                                PrivacyDashboardFilter.CAMERA
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("privacy_summary_camera")
                    )
                    SensorSummaryCard(
                        label = "Microphone",
                        count = micAppsCount,
                        icon = Icons.Default.Mic,
                        accentColor = colors.warningAmber,
                        selected = selectedFilter == PrivacyDashboardFilter.MICROPHONE,
                        onClick = {
                            selectedFilter = if (selectedFilter == PrivacyDashboardFilter.MICROPHONE) {
                                PrivacyDashboardFilter.ALL
                            } else {
                                PrivacyDashboardFilter.MICROPHONE
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("privacy_summary_mic")
                    )
                    SensorSummaryCard(
                        label = "Location",
                        count = locationAppsCount,
                        icon = Icons.Default.LocationOn,
                        accentColor = colors.threatRed,
                        selected = selectedFilter == PrivacyDashboardFilter.LOCATION,
                        onClick = {
                            selectedFilter = if (selectedFilter == PrivacyDashboardFilter.LOCATION) {
                                PrivacyDashboardFilter.ALL
                            } else {
                                PrivacyDashboardFilter.LOCATION
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("privacy_summary_location")
                    )
                }
            }

            // 3. Audit Progress & Full Advisor Strip
            item {
                val progress = if (sensitiveApps.isEmpty()) 1f
                else (auditedSensitiveCount.toFloat() / sensitiveApps.size.toFloat()).coerceIn(0f, 1f)

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("privacy_audit_progress_card"),
                    borderColor = colors.accentGold.copy(alpha = 0.55f)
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
                            Icon(
                                imageVector = Icons.Default.PrivacyTip,
                                contentDescription = null,
                                tint = colors.accentGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Permission Audit Progress",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$auditedSensitiveCount of ${sensitiveApps.size} sensitive apps reviewed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = onOpenFullPrivacyAdvisor,
                            modifier = Modifier.testTag("privacy_open_full_advisor_btn")
                        ) {
                            Text("All 14 Categories", color = colors.accentGold)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (progress >= 1f) colors.protectedGreen else colors.accentGold
                    )
                }
            }

            // 4. Search & Filter Chips
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search apps with Camera, Mic, or Location…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("privacy_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PrivacyDashboardFilter.entries) { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("privacy_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            // 5. Apps List Header & Cards
            item {
                SectionHeader(
                    title = "Sensitive Permission Apps (${displayedApps.size})"
                )
            }

            if (displayedApps.isEmpty()) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("privacy_empty_list_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = colors.protectedGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (selectedFilter == PrivacyDashboardFilter.UNAUDITED && sensitiveApps.isNotEmpty()) {
                                    "All visible apps with Camera, Microphone, or Location access have been audited."
                                } else {
                                    "No visible apps match this sensitive permission filter."
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                items(displayedApps, key = { it.packageName }) { app ->
                    val isAudited = app.packageName in auditedPackages
                    SensitivePermissionAppCard(
                        app = app,
                        isAudited = isAudited,
                        onRevokeClick = {
                            openAppPermissionsSettings(context, app.packageName)
                            viewModel.showMessage("Open Permissions for ${app.appName} to revoke Camera, Microphone, or Location.")
                        },
                        onAuditClick = { inspectingApp = app }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    // Quick Audit & Permission Inspection Dialog
    inspectingApp?.let { app ->
        val isAudited = app.packageName in auditedPackages
        AlertDialog(
            onDismissRequest = { inspectingApp = null },
            title = {
                Column {
                    Text(app.appName, fontWeight = FontWeight.Bold)
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Origin: ${app.installerSource} • Risk ${app.riskScore}/100 (${app.riskLevel})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Sensitive Access:",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentGold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        app.privacyCategories.forEach { cat ->
                            StatusPill(
                                text = cat.label,
                                color = if (cat in AppAndPrivacyAnalyzer.SENSITIVE_SENSOR_CATEGORIES) colors.threatRed else colors.accentGold,
                                containerColor = if (cat in AppAndPrivacyAnalyzer.SENSITIVE_SENSOR_CATEGORIES) colors.threatContainer else MaterialTheme.colorScheme.primaryContainer
                            )
                        }
                    }
                    app.recommendations.forEach { rec ->
                        Text(
                            text = "• $rec",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Cert SHA-256: ${app.certSha256.take(24)}…",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setPrivacyAppAudited(app.packageName, !isAudited, app.appName)
                        inspectingApp = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAudited) MaterialTheme.colorScheme.surfaceVariant else colors.accentGold,
                        contentColor = if (isAudited) MaterialTheme.colorScheme.onSurface else colors.goldInk
                    ),
                    modifier = Modifier.testTag("privacy_dialog_toggle_audit_btn")
                ) {
                    Text(if (isAudited) "Mark Unaudited" else "Mark Audited")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        openAppPermissionsSettings(context, app.packageName)
                        viewModel.showMessage("Open Permissions for ${app.appName} to revoke access.")
                        inspectingApp = null
                    },
                    modifier = Modifier.testTag("privacy_dialog_revoke_btn")
                ) {
                    Text("Revoke in Settings", color = colors.threatRed)
                }
            }
        )
    }
}

@Composable
private fun SensorSummaryCard(
    label: String,
    count: Int,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSentinelColors.current
    GlassCard(
        modifier = modifier,
        borderColor = if (selected) colors.accentGold else colors.cardBorder,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = colors.brandTitle
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SensitivePermissionAppCard(
    app: InstalledAppSecurityInfo,
    isAudited: Boolean,
    onRevokeClick: () -> Unit,
    onAuditClick: () -> Unit
) {
    val colors = LocalSentinelColors.current
    val (statusText, statusColor, statusBg) = when {
        isAudited -> Triple("AUDITED", colors.protectedGreen, colors.protectedContainer)
        app.riskLevel == "HIGH" -> Triple("HIGH RISK", colors.threatRed, colors.threatContainer)
        app.riskLevel == "MEDIUM" -> Triple("MEDIUM", colors.warningAmber, colors.warningContainer)
        else -> Triple("REVIEW", colors.accentGold, MaterialTheme.colorScheme.primaryContainer)
    }

    val sensorCats = app.privacyCategories.filter { it in AppAndPrivacyAnalyzer.SENSITIVE_SENSOR_CATEGORIES }
    val otherCats = app.privacyCategories.filter { it !in AppAndPrivacyAnalyzer.SENSITIVE_SENSOR_CATEGORIES }.take(2)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("privacy_app_card_${app.packageName}"),
        borderColor = if (isAudited) colors.protectedGreen.copy(alpha = 0.45f) else statusColor.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.installerSource} • v${app.versionName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(text = statusText, color = statusColor, containerColor = statusBg)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Sensitive Sensor Pills (Camera, Microphone, Location, Background Location)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sensorCats.forEach { cat ->
                val (icon, tint, bg) = when (cat) {
                    PrivacyCategory.CAMERA -> Triple(Icons.Default.PhotoCamera, colors.accentGold, MaterialTheme.colorScheme.primaryContainer)
                    PrivacyCategory.MICROPHONE -> Triple(Icons.Default.Mic, colors.warningAmber, colors.warningContainer)
                    PrivacyCategory.BACKGROUND_LOCATION -> Triple(Icons.Default.LocationOn, colors.threatRed, colors.threatContainer)
                    else -> Triple(Icons.Default.LocationOn, colors.threatRed, colors.threatContainer)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = bg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tint
                        )
                    }
                }
            }
            otherCats.forEach { cat ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quick Revoke & Audit Actions (>= 48.dp touch target)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onRevokeClick,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("privacy_revoke_${app.packageName}")
            ) {
                Icon(
                    imageVector = Icons.Default.Block,
                    contentDescription = null,
                    tint = colors.threatRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Revoke", color = colors.threatRed, maxLines = 1)
            }

            Button(
                onClick = onAuditClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAudited) colors.protectedContainer else colors.accentGold,
                    contentColor = if (isAudited) colors.protectedGreen else colors.goldInk
                ),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("privacy_audit_${app.packageName}")
            ) {
                Icon(
                    imageVector = if (isAudited) Icons.Default.CheckCircle else Icons.Default.FactCheck,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isAudited) "Audited" else "Audit",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

private fun openAppPermissionsSettings(context: Context, packageName: String) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
