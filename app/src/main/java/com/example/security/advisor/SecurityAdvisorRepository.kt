package com.example.security.advisor

import com.example.data.local.ScanRecordEntity
import com.example.data.local.ThreatFindingEntity
import com.example.security.logs.SecurityLogItem
import com.example.security.logs.SecurityLogType
import kotlinx.coroutines.delay

enum class AdvicePriority(val label: String) {
    HIGH("High Priority"),
    MEDIUM("Recommended"),
    TIP("Best Practice")
}

data class SecurityAdviceTip(
    val id: String,
    val title: String,
    val summary: String,
    val actionStep: String,
    val priority: AdvicePriority
)

data class AdvisorScanContext(
    val recentScans: List<ScanRecordEntity>,
    val activeThreats: List<ThreatFindingEntity>,
    val deviceAuditScore: Int,
    val wifiRiskLabel: String,
    val highRiskPrivacyAppsCount: Int,
    val realTimeShieldEnabled: Boolean,
    val biometricLockEnabled: Boolean
)

data class AdvisorResponse(
    val headline: String,
    val summary: String,
    val tips: List<SecurityAdviceTip>,
    val isPlaceholder: Boolean,
    val notice: String,
    val generatedAt: Long = System.currentTimeMillis()
)

data class ThreatRemediationPlan(
    val logId: String,
    val threatOverview: String,
    val riskExplanation: String,
    val steps: List<String>,
    val preventionTip: String,
    val isLiveGemini: Boolean,
    val generatedAt: Long = System.currentTimeMillis()
)

/**
 * Single repository interface for AI-powered Security Advisor insights & threat remediation.
 * Backed by Firebase AI Logic (Gemini) via [FirebaseGeminiSecurityAdvisorRepository].
 */
interface SecurityAdvisorRepository {
    val isLiveGeminiEnabled: Boolean
    suspend fun generatePersonalizedAdvice(
        context: AdvisorScanContext,
        userQuestion: String? = null
    ): AdvisorResponse

    suspend fun generateThreatRemediation(entry: SecurityLogItem): ThreatRemediationPlan
}

/**
 * Placeholder implementation used when Firebase AI Logic is not enabled.
 * Returns clearly labeled sample security advice grounded in the user's local scan summary,
 * with a transparent notice that live Gemini responses require Firebase.
 */
class PlaceholderSecurityAdvisorRepository : SecurityAdvisorRepository {

    override val isLiveGeminiEnabled: Boolean = false

    override suspend fun generatePersonalizedAdvice(
        context: AdvisorScanContext,
        userQuestion: String?
    ): AdvisorResponse {
        delay(450L)

        val latest = context.recentScans.firstOrNull()
        val confirmed = context.activeThreats.count { it.classification == "CONFIRMED_THREAT" }
        val suspicious = context.activeThreats.count { it.classification == "SUSPICIOUS" }
        val tips = mutableListOf<SecurityAdviceTip>()

        if (confirmed > 0 || suspicious > 0) {
            val topThreat = context.activeThreats.first()
            tips.add(
                SecurityAdviceTip(
                    id = "sample_threat_remediation",
                    title = "[Sample] Resolve ${context.activeThreats.size} Flagged Scan Finding(s)",
                    summary = "Your recent scan flagged '${topThreat.name}' (${topThreat.category}). Leaving unresolved findings increases exposure to credential theft or unwanted background activity.",
                    actionStep = "Open Scanner → Scan Results to quarantine or uninstall flagged items immediately.",
                    priority = AdvicePriority.HIGH
                )
            )
        } else if (latest == null) {
            tips.add(
                SecurityAdviceTip(
                    id = "sample_first_scan",
                    title = "[Sample] Establish Your Security Baseline",
                    summary = "No scans have been recorded in local history yet. Running an initial Quick Scan verifies installed apps and sandbox files against known malware signatures.",
                    actionStep = "Tap QUICK SCAN on the Home dashboard to create your first scan report.",
                    priority = AdvicePriority.HIGH
                )
            )
        } else {
            tips.add(
                SecurityAdviceTip(
                    id = "sample_clean_posture",
                    title = "[Sample] Latest Scan Clean (${latest.itemsScanned} Items Checked)",
                    summary = "Your most recent ${latest.mode.lowercase()} scan completed cleanly with 0 confirmed threats. Keep WorkManager periodic scans enabled to catch newly downloaded APKs early.",
                    actionStep = "Keep Daily automatic scanning active in Settings.",
                    priority = AdvicePriority.TIP
                )
            )
        }

        if (context.highRiskPrivacyAppsCount > 0) {
            tips.add(
                SecurityAdviceTip(
                    id = "sample_privacy_audit",
                    title = "[Sample] Audit ${context.highRiskPrivacyAppsCount} Elevated-Permission App(s)",
                    summary = "Apps requesting Camera, Microphone, or Background Location can drain battery and expose sensitive sensor data when left unreviewed.",
                    actionStep = "Open the Privacy tab to review and revoke unused sensor permissions.",
                    priority = AdvicePriority.MEDIUM
                )
            )
        }

        if (context.wifiRiskLabel != "SECURE") {
            tips.add(
                SecurityAdviceTip(
                    id = "sample_network_defense",
                    title = "[Sample] Strengthen Network & Phishing Protection",
                    summary = "Current network posture is '${context.wifiRiskLabel}'. Public or unencrypted Wi-Fi increases exposure to DNS tampering and credential phishing.",
                    actionStep = "Enable Protiron's Local VPN Safe DNS and keep Real-Time URL Phishing Guard active.",
                    priority = AdvicePriority.MEDIUM
                )
            )
        }

        if (!context.biometricLockEnabled) {
            tips.add(
                SecurityAdviceTip(
                    id = "sample_biometric_lock",
                    title = "[Sample] Protect Security Settings with Biometric Lock",
                    summary = "Enabling biometric/PIN app lock prevents unauthorized changes to quarantine, firewall rules, and real-time shield toggles.",
                    actionStep = "Open App Lock from the Dashboard to activate fingerprint or device PIN lock.",
                    priority = AdvicePriority.TIP
                )
            )
        }

        val questionNote = if (!userQuestion.isNullOrBlank()) {
            "Sample guidance for your question (\"${userQuestion.trim().take(72)}\"): "
        } else {
            "Sample analysis based on ${context.recentScans.size} recent scan(s) and audit score ${context.deviceAuditScore}/100: "
        }

        return AdvisorResponse(
            headline = "[Sample Response] Personalized Security Briefing",
            summary = questionNote + if (confirmed > 0) {
                "Immediate remediation of $confirmed confirmed threat(s) is recommended."
            } else {
                "Your device shows a solid baseline; follow the prioritized steps below to further reduce attack surface."
            },
            tips = tips,
            isPlaceholder = true,
            notice = "AI Security Advisor requires Firebase AI Logic to connect to Gemini. Currently displaying clearly labeled sample responses — enable Firebase to activate live Gemini analysis."
        )
    }

    override suspend fun generateThreatRemediation(entry: SecurityLogItem): ThreatRemediationPlan {
        delay(350L)
        val steps = when (entry.type) {
            SecurityLogType.BLOCKED_WEBSITE -> listOf(
                "[Sample] Keep '${entry.target}' blocked and avoid entering any passwords or OTPs on similar lookalike domains.",
                "[Sample] Clear browser cookies and cached site data if you opened this link earlier.",
                "[Sample] Enable Protiron's Secure VPN Safe DNS to block related phishing domains automatically."
            )
            SecurityLogType.BLOCKED_APP -> listOf(
                "[Sample] Review why '${entry.target}' attempted unauthorized background network connections.",
                "[Sample] Open Android App Info to revoke unnecessary Camera, Microphone, or Location permissions.",
                "[Sample] Uninstall the app if you do not recognize or trust its publisher."
            )
            SecurityLogType.DETECTED_THREAT -> listOf(
                "[Sample] Quarantine or uninstall '${entry.target}' immediately from Protiron Scanner.",
                "[Sample] Run a Full Device Scan to confirm no residual APK or payload files remain.",
                "[Sample] Change passwords for any banking or email accounts used since the threat appeared."
            )
            SecurityLogType.SUCCESSFUL_SCAN -> listOf(
                "[Sample] Review the scan summary for '${entry.title}' and resolve any flagged items.",
                "[Sample] Keep WorkManager automatic background scans scheduled to catch new threats early."
            )
        }
        return ThreatRemediationPlan(
            logId = entry.id,
            threatOverview = "[Sample] Remediation guide for ${entry.title}",
            riskExplanation = "Sample guidance based on log details: ${entry.details}. Enable Firebase AI Logic for live Gemini remediation.",
            steps = steps,
            preventionTip = "[Sample] Keep Real-Time Shield and URL Phishing Guard active.",
            isLiveGemini = false
        )
    }
}
