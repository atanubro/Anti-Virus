package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.work.WorkInfo
import com.example.data.preferences.ScanSchedule
import com.example.data.preferences.UserSettings
import com.example.security.realtime.SecurityNotificationManager
import com.example.security.scanner.ScanMode
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

/**
 * Reusable WorkManager Scan Scheduler & Manual Out-of-Schedule Scan control card.
 * Allows users to customize automatic scan frequency (Off / 6h / 12h / Daily / Weekly / Custom hours),
 * pick scan depth (Quick / Full / Deep), toggle battery & Wi-Fi constraints, and trigger an immediate
 * manual WorkManager scan outside the automatic schedule.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkManagerScheduleCard(
    settings: UserSettings,
    scheduledWork: WorkInfo?,
    manualWork: WorkInfo?,
    onSelectSchedule: (ScanSchedule) -> Unit,
    onSetCustomIntervalHours: (Int) -> Unit,
    onSelectScanMode: (ScanMode) -> Unit,
    onUpdateConstraints: (requiresCharging: Boolean, requiresUnmeteredWifi: Boolean) -> Unit,
    onTriggerManualBackgroundScan: (ScanMode) -> Unit,
    onTriggerForegroundScan: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalSentinelColors.current

    val selectedMode = remember(settings.scheduledScanMode) {
        runCatching { ScanMode.valueOf(settings.scheduledScanMode) }.getOrDefault(ScanMode.QUICK)
    }

    var customHoursSlider by remember(settings.customScanIntervalHours) {
        mutableFloatStateOf(settings.customScanIntervalHours.coerceIn(1, 168).toFloat())
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        onTriggerManualBackgroundScan(selectedMode)
    }

    fun launchManualBackgroundScan() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SecurityNotificationManager.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onTriggerManualBackgroundScan(selectedMode)
        }
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("workmanager_schedule_card"),
        borderColor = colors.accentGold.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = colors.accentGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Automatic Scan Schedule",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatScheduleSummary(settings),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            val workActive = settings.scanSchedule != ScanSchedule.OFF
            StatusPill(
                text = if (!workActive) "PAUSED" else scheduledWork?.state?.name ?: "SCHEDULED",
                color = if (workActive) colors.protectedGreen else colors.warningAmber,
                containerColor = if (workActive) colors.protectedContainer else colors.warningContainer
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Scan Frequency",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.accentGold
        )
        Spacer(modifier = Modifier.height(6.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ScanSchedule.entries.forEach { sched ->
                val isSelected = settings.scanSchedule == sched
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectSchedule(sched) },
                    label = {
                        Text(
                            if (sched == ScanSchedule.CUSTOM && isSelected) {
                                "Custom (${settings.customScanIntervalHours}h)"
                            } else {
                                sched.label
                            }
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = colors.accentGold
                    ),
                    modifier = Modifier.testTag("schedule_${sched.name.lowercase()}")
                )
            }
        }

        // Custom Frequency Stepper + Slider when CUSTOM is selected
        if (settings.scanSchedule == ScanSchedule.CUSTOM) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Custom Interval: Every ${customHoursSlider.roundToInt()} hour(s)",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = colors.accentGold,
                    modifier = Modifier.testTag("custom_interval_label")
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val next = (customHoursSlider.roundToInt() - 6).coerceAtLeast(1)
                            customHoursSlider = next.toFloat()
                            onSetCustomIntervalHours(next)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("custom_interval_minus_btn")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease scan interval")
                    }
                    IconButton(
                        onClick = {
                            val next = (customHoursSlider.roundToInt() + 6).coerceAtMost(168)
                            customHoursSlider = next.toFloat()
                            onSetCustomIntervalHours(next)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("custom_interval_plus_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase scan interval")
                    }
                }
            }
            Slider(
                value = customHoursSlider,
                onValueChange = { customHoursSlider = it },
                onValueChangeFinished = { onSetCustomIntervalHours(customHoursSlider.roundToInt()) },
                valueRange = 1f..168f,
                colors = SliderDefaults.colors(
                    thumbColor = colors.accentGold,
                    activeTrackColor = colors.accentGold
                ),
                modifier = Modifier.testTag("custom_interval_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("1h", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("24h (1d)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("72h (3d)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("168h (7d)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Background Scan Depth",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = colors.accentGold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(ScanMode.QUICK, ScanMode.FULL, ScanMode.DEEP).forEach { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { onSelectScanMode(mode) },
                    label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = colors.accentGold
                    ),
                    modifier = Modifier.testTag("bg_scan_mode_${mode.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = colors.accentGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Only run automatic scans while charging", style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                checked = settings.scheduledRequiresCharging,
                onCheckedChange = { onUpdateConstraints(it, settings.scheduledRequiresUnmeteredWifi) },
                modifier = Modifier.testTag("schedule_charging_switch")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Wifi, contentDescription = null, tint = colors.accentGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Only update signatures & scan on Wi-Fi", style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                checked = settings.scheduledRequiresUnmeteredWifi,
                onCheckedChange = { onUpdateConstraints(settings.scheduledRequiresCharging, it) },
                modifier = Modifier.testTag("schedule_wifi_switch")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Manual On-Demand Scan outside the automatic WorkManager schedule
        manualWork?.let { work ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Manual Background Job",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(
                    text = work.state.name,
                    color = if (work.state == WorkInfo.State.SUCCEEDED) colors.protectedGreen else colors.accentGold,
                    containerColor = if (work.state == WorkInfo.State.SUCCEEDED) colors.protectedContainer else MaterialTheme.colorScheme.primaryContainer
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Button(
            onClick = { launchManualBackgroundScan() },
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accentGold,
                contentColor = colors.goldInk
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("run_bg_scan_now_btn")
        ) {
            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Trigger Manual Background Scan Now",
                fontWeight = FontWeight.Bold
            )
        }

        if (onTriggerForegroundScan != null) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onTriggerForegroundScan,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("run_manual_live_scan_btn")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = colors.accentGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Run Manual Live Scan Outside Schedule", color = colors.accentGold)
            }
        }
    }
}

private fun formatScheduleSummary(settings: UserSettings): String {
    if (settings.scanSchedule == ScanSchedule.OFF) {
        return "Automatic scans paused • You can still trigger manual scans anytime."
    }
    val freq = if (settings.scanSchedule == ScanSchedule.CUSTOM) {
        "Every ${settings.customScanIntervalHours}h"
    } else {
        settings.scanSchedule.label
    }
    val extras = buildList {
        add("${settings.scheduledScanMode.lowercase().replaceFirstChar { it.uppercase() }} scan")
        if (settings.scheduledRequiresCharging) add("Charging")
        if (settings.scheduledRequiresUnmeteredWifi) add("Wi-Fi only")
    }
    return "$freq • ${extras.joinToString(" • ")}"
}
