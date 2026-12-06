package com.example.security.battery

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.example.data.preferences.ScanSchedule
import com.example.data.preferences.UserSettings
import com.example.security.apps.InstalledAppSecurityInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class EnergyImpactLevel(val label: String) {
    HIGH("High Energy"),
    MODERATE("Moderate"),
    LOW("Low")
}

enum class BatteryActionType {
    OPEN_BATTERY_OPT,
    OPEN_BATTERY_SAVER,
    SET_DAILY_SCAN,
    NONE
}

data class BackgroundEnergyScore(
    val score: Int,
    val impactLevel: EnergyImpactLevel,
    val powerSignals: List<String>,
    val suggestion: String
)

data class HighEnergyAppInfo(
    val appName: String,
    val packageName: String,
    val energyScore: Int,
    val impactLevel: EnergyImpactLevel,
    val powerSignals: List<String>,
    val isIgnoringDoze: Boolean,
    val isSystemApp: Boolean,
    val suggestion: String
)

data class BatteryOptimizationTip(
    val id: String,
    val title: String,
    val detail: String,
    val impactLabel: String,
    val isOptimal: Boolean,
    val actionType: BatteryActionType
)

data class BatteryOptimizationReport(
    val batteryLevelPct: Int,
    val isCharging: Boolean,
    val temperatureCelsius: Float,
    val healthLabel: String,
    val isPowerSaveMode: Boolean,
    val isProtironBatteryOptimized: Boolean,
    val efficiencyScore: Int,
    val highEnergyApps: List<HighEnergyAppInfo>,
    val suggestions: List<BatteryOptimizationTip>,
    val analyzedAt: Long
)

/**
 * Play-compliant Battery Optimization & High Background Energy App Analyzer.
 *
 * Uses Android BatteryManager, PowerManager, and visible package permission signals
 * (no QUERY_ALL_PACKAGES, no REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, no fabricated mAh stats).
 */
class BatteryOptimizationAnalyzer(private val context: Context) {

    suspend fun analyze(
        visibleApps: List<InstalledAppSecurityInfo>,
        settings: UserSettings,
        vpnActive: Boolean
    ): BatteryOptimizationReport = withContext(Dispatchers.IO) {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100

        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = if (rawTemp > 0) rawTemp / 10f else 0f

        val healthInt = batteryIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
            ?: BatteryManager.BATTERY_HEALTH_GOOD
        val healthLabel = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheating"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Normal"
        }

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = pm?.isPowerSaveMode == true
        val isProtironOptimized = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && pm != null) {
            !pm.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }

        val analyzedApps = visibleApps
            .filter { it.packageName != context.packageName }
            .map { app ->
                val ignoringDoze = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && pm != null) {
                    runCatching { pm.isIgnoringBatteryOptimizations(app.packageName) }.getOrDefault(false)
                } else {
                    false
                }
                val eval = scoreAppBackgroundEnergy(
                    requestedPermissions = app.requestedPermissions,
                    isIgnoringDoze = ignoringDoze,
                    isSystemApp = app.isSystemApp
                )
                HighEnergyAppInfo(
                    appName = app.appName,
                    packageName = app.packageName,
                    energyScore = eval.score,
                    impactLevel = eval.impactLevel,
                    powerSignals = eval.powerSignals,
                    isIgnoringDoze = ignoringDoze,
                    isSystemApp = app.isSystemApp,
                    suggestion = eval.suggestion
                )
            }
            .filter { it.energyScore > 0 }
            .sortedByDescending { it.energyScore }

        val highCount = analyzedApps.count { it.impactLevel == EnergyImpactLevel.HIGH }
        val dozeExemptCount = analyzedApps.count { it.isIgnoringDoze && !it.isSystemApp }

        val suggestions = buildList {
            // 1. Protiron's own Doze / Battery Optimization posture
            if (isProtironOptimized) {
                add(
                    BatteryOptimizationTip(
                        id = "protiron_doze",
                        title = "Protiron Battery Optimization Active",
                        detail = "Protiron respects Android Doze windows and schedules periodic scans via WorkManager with low-battery constraints.",
                        impactLabel = "Optimal",
                        isOptimal = true,
                        actionType = BatteryActionType.OPEN_BATTERY_OPT
                    )
                )
            } else {
                add(
                    BatteryOptimizationTip(
                        id = "protiron_doze",
                        title = "Keep Protiron Battery-Optimized",
                        detail = "Protiron is currently excluded from Android battery optimization. Switching back to 'Optimized' extends battery life while WorkManager keeps daily protection reliable.",
                        impactLabel = "Save Power",
                        isOptimal = false,
                        actionType = BatteryActionType.OPEN_BATTERY_OPT
                    )
                )
            }

            // 2. WorkManager periodic scan interval balance
            if (settings.scanSchedule == ScanSchedule.EVERY_12H) {
                add(
                    BatteryOptimizationTip(
                        id = "scan_interval",
                        title = "Switch Auto-Scan to Daily Interval",
                        detail = "Background scans run every 12 hours. Moving to Daily reduces background wakeups by 50% while keeping real-time install monitoring active.",
                        impactLabel = "Balanced",
                        isOptimal = false,
                        actionType = BatteryActionType.SET_DAILY_SCAN
                    )
                )
            } else {
                add(
                    BatteryOptimizationTip(
                        id = "scan_interval",
                        title = "Battery-Friendly Scan Schedule (${settings.scanSchedule.label})",
                        detail = "Scheduled WorkManager scans only run when battery is not low, balancing security and endurance.",
                        impactLabel = "Optimal",
                        isOptimal = true,
                        actionType = BatteryActionType.NONE
                    )
                )
            }

            // 3. High-energy background apps advisory
            if (highCount > 0 || dozeExemptCount > 0) {
                add(
                    BatteryOptimizationTip(
                        id = "restrict_bg_apps",
                        title = "Restrict $highCount High-Energy Background App(s)",
                        detail = if (dozeExemptCount > 0) {
                            "$dozeExemptCount non-system app(s) bypass Android Doze. Set Battery usage to 'Restricted' or 'Optimized' in App Info for apps you rarely use."
                        } else {
                            "Apps below combine Wake Locks, Background Location, or Boot Auto-Start. Open App Info to restrict background battery usage."
                        },
                        impactLabel = "High Impact",
                        isOptimal = false,
                        actionType = BatteryActionType.OPEN_BATTERY_OPT
                    )
                )
            } else {
                add(
                    BatteryOptimizationTip(
                        id = "restrict_bg_apps",
                        title = "No Aggressive Background Drainers Detected",
                        detail = "Visible installed apps show reasonable background power signals.",
                        impactLabel = "Optimal",
                        isOptimal = true,
                        actionType = BatteryActionType.NONE
                    )
                )
            }

            // 4. Device Battery Saver / Thermal check
            if (!isPowerSave && !isCharging && batteryPct <= 30) {
                add(
                    BatteryOptimizationTip(
                        id = "battery_saver",
                        title = "Enable Android Battery Saver ($batteryPct%)",
                        detail = "Battery is running low. Turning on Battery Saver limits background syncs while Protiron real-time install alerts remain available.",
                        impactLabel = "Recommended",
                        isOptimal = false,
                        actionType = BatteryActionType.OPEN_BATTERY_SAVER
                    )
                )
            } else if (tempC >= 40f) {
                add(
                    BatteryOptimizationTip(
                        id = "thermal_advisory",
                        title = "Elevated Battery Temperature (${"%.1f".format(tempC)}°C)",
                        detail = "Close heavy background apps or pause continuous scanning until the device cools down.",
                        impactLabel = "Thermal",
                        isOptimal = false,
                        actionType = BatteryActionType.OPEN_BATTERY_SAVER
                    )
                )
            }

            // 5. Local VPN Firewall note
            if (vpnActive) {
                add(
                    BatteryOptimizationTip(
                        id = "vpn_note",
                        title = "Local Firewall VPN Active",
                        detail = "Protiron's on-device VPN firewall filters traffic locally with low overhead. If you need maximum standby time on critical battery, you can pause it temporarily.",
                        impactLabel = "Info",
                        isOptimal = true,
                        actionType = BatteryActionType.NONE
                    )
                )
            }
        }

        // Transparent, deterministic efficiency score (0..100)
        var efficiency = 96
        if (!isProtironOptimized) efficiency -= 12
        if (settings.scanSchedule == ScanSchedule.EVERY_12H) efficiency -= 6
        efficiency -= (highCount * 7).coerceAtMost(35)
        efficiency -= (dozeExemptCount * 6).coerceAtMost(18)
        if (!isPowerSave && !isCharging && batteryPct <= 20) efficiency -= 8
        if (tempC >= 40f) efficiency -= 8

        BatteryOptimizationReport(
            batteryLevelPct = batteryPct,
            isCharging = isCharging,
            temperatureCelsius = tempC,
            healthLabel = healthLabel,
            isPowerSaveMode = isPowerSave,
            isProtironBatteryOptimized = isProtironOptimized,
            efficiencyScore = efficiency.coerceIn(15, 100),
            highEnergyApps = analyzedApps,
            suggestions = suggestions,
            analyzedAt = System.currentTimeMillis()
        )
    }

    companion object {
        /**
         * Pure deterministic scorer evaluating background energy signals from real Android
         * manifest permissions and PowerManager Doze exemption state.
         */
        fun scoreAppBackgroundEnergy(
            requestedPermissions: List<String>,
            isIgnoringDoze: Boolean,
            isSystemApp: Boolean
        ): BackgroundEnergyScore {
            val signals = mutableListOf<String>()
            var rawScore = 0

            val permSet = requestedPermissions.toSet()
            if (isIgnoringDoze) {
                rawScore += 24
                signals.add("Exempt from Doze")
            }
            if ("android.permission.ACCESS_BACKGROUND_LOCATION" in permSet) {
                rawScore += 24
                signals.add("Background Location")
            }
            if ("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" in permSet) {
                rawScore += 18
                signals.add("Requests Doze Bypass")
            }
            if ("android.permission.WAKE_LOCK" in permSet) {
                rawScore += 16
                signals.add("Wake Lock")
            }
            if (permSet.any { it.startsWith("android.permission.FOREGROUND_SERVICE") }) {
                rawScore += 15
                signals.add("Foreground Service")
            }
            if ("android.permission.RECEIVE_BOOT_COMPLETED" in permSet) {
                rawScore += 12
                signals.add("Boot Auto-Start")
            }
            if ("android.permission.SCHEDULE_EXACT_ALARM" in permSet || "android.permission.USE_EXACT_ALARM" in permSet) {
                rawScore += 12
                signals.add("Exact Wake Alarms")
            }
            if ("android.permission.SYSTEM_ALERT_WINDOW" in permSet) {
                rawScore += 8
                signals.add("Overlay")
            }
            if ("android.permission.BLUETOOTH_SCAN" in permSet || "android.permission.CHANGE_WIFI_STATE" in permSet) {
                rawScore += 8
                signals.add("Radio Scanning")
            }

            val adjusted = if (isSystemApp && !isIgnoringDoze) {
                (rawScore * 0.72f).toInt()
            } else {
                rawScore
            }.coerceIn(0, 100)

            val level = when {
                adjusted >= 55 -> EnergyImpactLevel.HIGH
                adjusted >= 28 -> EnergyImpactLevel.MODERATE
                else -> EnergyImpactLevel.LOW
            }

            val suggestion = when {
                isIgnoringDoze -> "Remove unrestricted battery exemption in App Info → Battery to let Android Doze save power."
                "Background Location" in signals -> "Change Location access to 'Allow only while using the app' to cut GPS drain."
                level == EnergyImpactLevel.HIGH -> "Open App Info → Battery and select 'Restricted' if you do not need constant background sync."
                level == EnergyImpactLevel.MODERATE -> "Keep set to 'Optimized' in Android Battery settings for balanced background activity."
                else -> "Low background energy footprint."
            }

            return BackgroundEnergyScore(
                score = adjusted,
                impactLevel = level,
                powerSignals = signals,
                suggestion = suggestion
            )
        }
    }
}
