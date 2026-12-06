package com.example.security.health

import com.example.data.local.ThreatFindingEntity
import com.example.data.preferences.UserSettings
import com.example.security.apps.InstalledAppSecurityInfo
import com.example.security.audit.DeviceAuditReport
import kotlin.math.roundToInt

enum class SecurityHealthLevel(val label: String) {
    OPTIMAL("Optimal"),
    PROTECTED("Protected"),
    ATTENTION("Needs Attention"),
    CRITICAL("At Risk")
}

data class HealthPillarScore(
    val title: String,
    val percentage: Int, // 0..100
    val weightPercent: Int,
    val detail: String
)

data class SecurityHealthReport(
    val overallPercentage: Int, // 0..100
    val level: SecurityHealthLevel,
    val summary: String,
    val threatsPillar: HealthPillarScore,
    val permissionsPillar: HealthPillarScore,
    val systemSettingsPillar: HealthPillarScore
)

/**
 * Holistic Security Health Score calculator (0..100%) weighted across:
 * - Current Threats (40%): unresolved confirmed threats, suspicious items, and potential risks
 * - App Permissions (30%): un-audited high/medium-risk apps requesting sensitive permissions
 * - System Settings (30%): real Android device audit score + Protiron protection switches & VPN
 */
object SecurityHealthScoreCalculator {

    fun calculate(
        activeThreats: List<ThreatFindingEntity>,
        installedApps: List<InstalledAppSecurityInfo>,
        auditedPrivacyApps: Set<String>,
        deviceAudit: DeviceAuditReport?,
        settings: UserSettings,
        vpnActive: Boolean
    ): SecurityHealthReport {
        // 1. Threats Pillar (40% weight)
        val confirmedCount = activeThreats.count { it.classification == "CONFIRMED_THREAT" }
        val suspiciousCount = activeThreats.count { it.classification == "SUSPICIOUS" }
        val potentialCount = activeThreats.count { it.classification == "POTENTIAL_RISK" }

        val threatsScore = (100 - confirmedCount * 45 - suspiciousCount * 18 - potentialCount * 6)
            .coerceIn(0, 100)
        val threatsDetail = when {
            confirmedCount > 0 -> "$confirmedCount confirmed threat(s) active"
            suspiciousCount > 0 -> "$suspiciousCount suspicious finding(s) pending"
            potentialCount > 0 -> "$potentialCount low-risk item(s) flagged"
            else -> "No active malware or phishing threats"
        }

        // 2. App Permissions Pillar (30% weight)
        val unauditedHighRiskApps = installedApps.count {
            it.riskLevel == "HIGH" && it.packageName !in auditedPrivacyApps
        }
        val unauditedMediumRiskApps = installedApps.count {
            it.riskLevel == "MEDIUM" && it.packageName !in auditedPrivacyApps
        }
        val auditedBonus = (auditedPrivacyApps.size * 2).coerceAtMost(8)
        val permissionsScore = (
            100 - (unauditedHighRiskApps * 12) - (unauditedMediumRiskApps * 3) + auditedBonus
            ).coerceIn(15, 100)
        val permissionsDetail = when {
            installedApps.isEmpty() -> "Auditing installed app permissions..."
            unauditedHighRiskApps > 0 -> "$unauditedHighRiskApps high-risk app(s) need review"
            unauditedMediumRiskApps > 0 -> "$unauditedMediumRiskApps moderate-permission app(s)"
            else -> "All sensitive app permissions reviewed"
        }

        // 3. System Settings Pillar (30% weight)
        val baseAudit = deviceAudit?.score ?: 80
        var settingsAdjust = 0
        if (!settings.realTimeProtectionEnabled) settingsAdjust -= 14
        if (!settings.webShieldEnabled) settingsAdjust -= 10
        if (!settings.ransomwareShieldEnabled) settingsAdjust -= 8
        if (!settings.biometricLockEnabled) settingsAdjust -= 6
        if (vpnActive) settingsAdjust += 6

        val systemSettingsScore = (baseAudit + settingsAdjust).coerceIn(0, 100)
        val disabledShields = buildList {
            if (!settings.realTimeProtectionEnabled) add("Real-Time")
            if (!settings.webShieldEnabled) add("Web Shield")
            if (!settings.ransomwareShieldEnabled) add("Ransomware")
            if (!settings.biometricLockEnabled) add("App Lock")
        }
        val systemDetail = when {
            disabledShields.isNotEmpty() -> "Off: ${disabledShields.take(2).joinToString(", ")}"
            vpnActive -> "Device audit $baseAudit/100 • VPN encrypted"
            else -> "Device audit $baseAudit/100 • Core shields on"
        }

        // Weighted aggregate (40% Threats, 30% App Permissions, 30% System Settings)
        val rawWeighted = (threatsScore * 0.40) + (permissionsScore * 0.30) + (systemSettingsScore * 0.30)
        // Hard cap if confirmed malware is currently active so overall health never looks "Optimal"
        val cappedScore = if (confirmedCount > 0) {
            rawWeighted.roundToInt().coerceAtMost(54)
        } else {
            rawWeighted.roundToInt()
        }.coerceIn(0, 100)

        val level = when {
            confirmedCount > 0 || cappedScore < 55 -> SecurityHealthLevel.CRITICAL
            cappedScore < 75 -> SecurityHealthLevel.ATTENTION
            cappedScore < 90 -> SecurityHealthLevel.PROTECTED
            else -> SecurityHealthLevel.OPTIMAL
        }

        val summary = when (level) {
            SecurityHealthLevel.OPTIMAL -> "All security pillars are strong across threats, permissions, and system settings."
            SecurityHealthLevel.PROTECTED -> "Device is well protected; review minor permission or setting optimizations."
            SecurityHealthLevel.ATTENTION -> "Security gaps detected in permissions or system hardening—review below."
            SecurityHealthLevel.CRITICAL -> "Immediate attention required to resolve active threats or critical settings."
        }

        return SecurityHealthReport(
            overallPercentage = cappedScore,
            level = level,
            summary = summary,
            threatsPillar = HealthPillarScore(
                title = "Threats",
                percentage = threatsScore,
                weightPercent = 40,
                detail = threatsDetail
            ),
            permissionsPillar = HealthPillarScore(
                title = "App Permissions",
                percentage = permissionsScore,
                weightPercent = 30,
                detail = permissionsDetail
            ),
            systemSettingsPillar = HealthPillarScore(
                title = "System Settings",
                percentage = systemSettingsScore,
                weightPercent = 30,
                detail = systemDetail
            )
        )
    }
}
