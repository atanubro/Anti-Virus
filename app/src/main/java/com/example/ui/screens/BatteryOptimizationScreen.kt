package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.ScanSchedule
import com.example.security.battery.BatteryActionType
import com.example.security.battery.BatteryOptimizationTip
import com.example.security.battery.EnergyImpactLevel
import com.example.security.battery.HighEnergyAppInfo
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldenCircuitBackdrop
import com.example.ui.components.SectionHeader
import com.example.ui.components.SentinelTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.viewmodel.SentinelViewModel

private enum class EnergyAppFilter(val label: String) {
    ALL("All"),
    HIGH("High Energy"),
    MODERATE("Moderate"),
    DOZE_EXEMPT("Doze-Exempt")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatteryOptimizationScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val report by viewModel.batteryReport.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzingBattery.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var selectedFilter by remember { mutableStateOf(EnergyAppFilter.ALL) }

    LaunchedEffect(Unit) {
        viewModel.refreshBatteryOptimization()
    }

    GoldenCircuitBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                SentinelTopBar(
                    title = "Battery Optimization",
                    subtitle = "Extend battery life while maintaining security",
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { viewModel.refreshBatteryOptimization() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("battery_refresh_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh battery analysis",
                                tint = colors.accentGold
                            )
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isAnalyzing && report == null) {
                    item {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.accentGold
                        )
                    }
                }

                report?.let { data ->
                    val highAppsCount = data.highEnergyApps.count { it.impactLevel == EnergyImpactLevel.HIGH }
                    val scoreColor = when {
                        data.efficiencyScore >= 80 -> colors.protectedGreen
                        data.efficiencyScore >= 60 -> colors.warningAmber
                        else -> colors.threatRed
                    }

                    // 1. Battery Health & Security Efficiency Hero Card
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("battery_hero_card"),
                            borderColor = colors.accentGold.copy(alpha = 0.65f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Circular Battery / Efficiency Gauge
                                Box(
                                    modifier = Modifier.size(92.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val sweep = (data.batteryLevelPct.coerceIn(0, 100) / 100f) * 360f
                                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val strokePx = 8.dp.toPx()
                                        drawArc(
                                            color = trackColor,
                                            startAngle = -90f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            color = scoreColor,
                                            startAngle = -90f,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = if (data.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                                            contentDescription = "Battery level",
                                            tint = colors.accentGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "${data.batteryLevelPct}%",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = colors.brandTitle
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(16.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Efficiency ${data.efficiencyScore}/100",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = buildString {
                                            append(if (data.isCharging) "Charging" else "On Battery")
                                            if (data.temperatureCelsius > 0f) {
                                                append(" • ${"%.1f".format(data.temperatureCelsius)}°C")
                                            }
                                            append(" • ${data.healthLabel}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StatusPill(
                                            text = if (data.isProtironBatteryOptimized) "Protiron Optimized" else "Unrestricted",
                                            color = if (data.isProtironBatteryOptimized) colors.protectedGreen else colors.warningAmber,
                                            containerColor = if (data.isProtironBatteryOptimized) colors.protectedContainer else colors.warningContainer
                                        )
                                        if (data.isPowerSaveMode) {
                                            StatusPill(
                                                text = "Battery Saver ON",
                                                color = colors.accentGold,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer
                                            )
                                        }
                                        StatusPill(
                                            text = "$highAppsCount High-Energy",
                                            color = if (highAppsCount > 0) colors.warningAmber else colors.protectedGreen,
                                            containerColor = if (highAppsCount > 0) colors.warningContainer else colors.protectedContainer
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        openBatteryOptimizationSettings(context)
                                        viewModel.showMessage("Review battery optimization settings for Protiron and installed apps.")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("battery_open_opt_settings_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Optimization", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                OutlinedButton(
                                    onClick = { openBatterySaverSettings(context) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("battery_open_saver_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.BatterySaver, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Battery Saver", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    // 2. Suggested Battery Optimizations
                    item {
                        SectionHeader(title = "Suggested Battery Optimizations")
                    }

                    items(data.suggestions, key = { it.id }) { tip ->
                        BatteryTipCard(
                            tip = tip,
                            onAction = {
                                when (tip.actionType) {
                                    BatteryActionType.OPEN_BATTERY_OPT -> openBatteryOptimizationSettings(context)
                                    BatteryActionType.OPEN_BATTERY_SAVER -> openBatterySaverSettings(context)
                                    BatteryActionType.SET_DAILY_SCAN -> viewModel.setScanSchedule(ScanSchedule.DAILY)
                                    BatteryActionType.NONE -> Unit
                                }
                            }
                        )
                    }

                    // 3. High Background Energy Apps Section
                    item {
                        SectionHeader(
                            title = "High Background Energy Apps (${data.highEnergyApps.size})"
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(EnergyAppFilter.entries) { filter ->
                                val count = when (filter) {
                                    EnergyAppFilter.ALL -> data.highEnergyApps.size
                                    EnergyAppFilter.HIGH -> data.highEnergyApps.count { it.impactLevel == EnergyImpactLevel.HIGH }
                                    EnergyAppFilter.MODERATE -> data.highEnergyApps.count { it.impactLevel == EnergyImpactLevel.MODERATE }
                                    EnergyAppFilter.DOZE_EXEMPT -> data.highEnergyApps.count { it.isIgnoringDoze }
                                }
                                FilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
                                    label = { Text("${filter.label} ($count)") },
                                    modifier = Modifier.testTag("battery_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    val filteredApps = when (selectedFilter) {
                        EnergyAppFilter.ALL -> data.highEnergyApps
                        EnergyAppFilter.HIGH -> data.highEnergyApps.filter { it.impactLevel == EnergyImpactLevel.HIGH }
                        EnergyAppFilter.MODERATE -> data.highEnergyApps.filter { it.impactLevel == EnergyImpactLevel.MODERATE }
                        EnergyAppFilter.DOZE_EXEMPT -> data.highEnergyApps.filter { it.isIgnoringDoze }
                    }

                    if (filteredApps.isEmpty()) {
                        item {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("battery_empty_apps_card")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.protectedGreen,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "No visible apps match this energy impact filter.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredApps, key = { it.packageName }) { app ->
                            HighEnergyAppCard(
                                app = app,
                                onOpenAppBatterySettings = {
                                    openAppDetailsForBattery(context, app.packageName)
                                    viewModel.showMessage("Open Battery → Restricted or Optimized for ${app.appName}.")
                                }
                            )
                        }
                    }

                    // Transparency Footnote
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "How background energy impact is measured",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.brandTitle
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Protiron evaluates live Android PowerManager Doze exemptions alongside visible app background power permissions (Background Location, Wake Locks, Foreground Services, Boot Auto-Start, and Exact Alarms) without requiring root or restricted permissions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun BatteryTipCard(
    tip: BatteryOptimizationTip,
    onAction: () -> Unit
) {
    val colors = LocalSentinelColors.current
    val accent = if (tip.isOptimal) colors.protectedGreen else colors.warningAmber
    val bg = if (tip.isOptimal) colors.protectedContainer else colors.warningContainer

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("battery_tip_${tip.id}"),
        borderColor = accent.copy(alpha = 0.45f)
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
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (tip.isOptimal) Icons.Default.CheckCircle else Icons.Default.Bolt,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = tip.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(text = tip.impactLabel, color = accent, containerColor = bg)
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = tip.detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!tip.isOptimal && tip.actionType != BatteryActionType.NONE) {
            Spacer(modifier = Modifier.height(10.dp))
            val btnLabel = when (tip.actionType) {
                BatteryActionType.SET_DAILY_SCAN -> "Switch to Daily Scan"
                BatteryActionType.OPEN_BATTERY_OPT -> "Open Battery Optimization"
                BatteryActionType.OPEN_BATTERY_SAVER -> "Open Battery Saver"
                BatteryActionType.NONE -> ""
            }
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accentGold,
                    contentColor = colors.goldInk
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("battery_tip_action_${tip.id}")
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(btnLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HighEnergyAppCard(
    app: HighEnergyAppInfo,
    onOpenAppBatterySettings: () -> Unit
) {
    val colors = LocalSentinelColors.current
    val (impactColor, impactBg) = when (app.impactLevel) {
        EnergyImpactLevel.HIGH -> colors.threatRed to colors.threatContainer
        EnergyImpactLevel.MODERATE -> colors.warningAmber to colors.warningContainer
        EnergyImpactLevel.LOW -> colors.protectedGreen to colors.protectedContainer
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("battery_app_card_${app.packageName}"),
        borderColor = impactColor.copy(alpha = 0.4f)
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
                    text = "${app.packageName}${if (app.isSystemApp) " • System" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = "${app.impactLevel.label} (${app.energyScore})",
                color = impactColor,
                containerColor = impactBg
            )
        }

        if (app.powerSignals.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                app.powerSignals.forEach { signal ->
                    val isCriticalSignal = signal == "Exempt from Doze" || signal == "Background Location"
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isCriticalSignal) colors.threatContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isCriticalSignal) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = colors.threatRed,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = signal,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCriticalSignal) colors.threatRed else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = app.suggestion,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenAppBatterySettings,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("battery_restrict_${app.packageName}")
        ) {
            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Manage Background Battery")
        }
    }
}

private fun openBatteryOptimizationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    } else {
        Intent(Settings.ACTION_SETTINGS)
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    runCatching { context.startActivity(intent) }.onFailure {
        openAppDetailsForBattery(context, context.packageName)
    }
}

private fun openBatterySaverSettings(context: Context) {
    val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

private fun openAppDetailsForBattery(context: Context, packageName: String) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
