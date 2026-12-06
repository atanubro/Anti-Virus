package com.example.security.logs

import com.example.data.local.FirewallLogEntity
import com.example.data.local.FirewallRuleEntity
import com.example.data.local.ScanRecordEntity
import com.example.data.local.SecurityLogEntity
import com.example.data.local.ThreatFindingEntity
import com.example.data.local.ThreatSignatureEntity
import java.util.Locale

enum class SecurityLogType(val label: String) {
    DETECTED_THREAT("Detected Threats"),
    BLOCKED_WEBSITE("Blocked Websites"),
    BLOCKED_APP("Blocked Apps"),
    SUCCESSFUL_SCAN("Security Scans")
}

enum class ThreatOriginHub(
    val code: String,
    val regionName: String,
    val countryLabel: String,
    val latitude: Double,
    val longitude: Double
) {
    NORTH_AMERICA("US", "North America", "United States / Canada", 39.0, -98.0),
    SOUTH_AMERICA("BR", "South America", "Brazil / LATAM", -14.2, -51.9),
    WESTERN_EUROPE("DE", "Western Europe", "Germany / Netherlands / UK", 51.1, 10.4),
    EASTERN_EUROPE("RU", "Eastern Europe", "Eastern Europe / CIS", 55.7, 37.6),
    AFRICA("NG", "Africa", "Nigeria / South Africa", 9.0, 8.7),
    SOUTH_ASIA("IN", "South Asia", "India / South Asia", 21.1, 79.0),
    EAST_ASIA("CN", "East Asia", "China / East Asia", 35.8, 104.1),
    OCEANIA("AU", "APAC & Oceania", "Singapore / Australia", -22.0, 134.0)
}

data class SecurityLogItem(
    val id: String,
    val type: SecurityLogType,
    val title: String,
    val target: String,
    val details: String,
    val severity: String, // CRITICAL, WARNING, SAFE
    val originHub: ThreatOriginHub?,
    val timestamp: Long,
    val scanId: Long? = null,
    val threatId: Long? = null,
    val category: String = "",
    val localRecommendation: String = ""
) {
    val isThreatLog: Boolean
        get() = type == SecurityLogType.DETECTED_THREAT ||
            type == SecurityLogType.BLOCKED_WEBSITE ||
            type == SecurityLogType.BLOCKED_APP ||
            severity == "CRITICAL" ||
            severity == "WARNING"
}

data class ThreatOriginNodeStats(
    val hub: ThreatOriginHub,
    val detectedCount: Int,
    val globalIntelCount: Int,
    val topCategories: List<String>,
    val sampleIndicators: List<String>
) {
    val totalWeight: Int
        get() = detectedCount * 3 + globalIntelCount
}

/**
 * Pure Kotlin aggregator that unifies Room database security events (blocked malicious websites,
 * blocked apps, and completed security scans) and maps detected threats & threat-intel signatures
 * to global geographic origin hubs for world map visualization.
 */
object ThreatOriginAndLogAggregator {

    fun inferOriginHub(
        indicator: String,
        category: String = "",
        reason: String = ""
    ): ThreatOriginHub {
        val text = "$indicator $category $reason".lowercase(Locale.US)
        return when {
            text.contains(".ru") || text.contains(".su") || text.contains(".by") ||
                text.contains("ransom") || text.contains("botnet") || text.contains("c2") ->
                ThreatOriginHub.EASTERN_EUROPE

            text.contains(".in") || text.contains(".bd") || text.contains(".pk") ||
                text.contains("sbi") || text.contains("kyc") || text.contains("upi") ||
                text.contains("paytm") || text.contains("aadhaar") || text.contains("hdfc") ->
                ThreatOriginHub.SOUTH_ASIA

            text.contains(".cn") || text.contains(".hk") || text.contains(".tw") ||
                text.contains("adware") || text.contains("dropper") || text.contains("miner") ->
                ThreatOriginHub.EAST_ASIA

            text.contains(".br") || text.contains(".ar") || text.contains(".mx") ||
                text.contains("boleto") || text.contains("pix") ->
                ThreatOriginHub.SOUTH_AMERICA

            text.contains(".ng") || text.contains(".za") || text.contains(".ke") ||
                text.contains("lottery") || text.contains("prize") || text.contains("inheritance") ->
                ThreatOriginHub.AFRICA

            text.contains(".de") || text.contains(".nl") || text.contains(".uk") ||
                text.contains(".fr") || text.contains("sepa") || text.contains("dhl") ||
                text.contains("eicar") ->
                ThreatOriginHub.WESTERN_EUROPE

            text.contains(".au") || text.contains(".sg") || text.contains(".nz") ||
                text.contains(".id") || text.contains("auspost") ->
                ThreatOriginHub.OCEANIA

            text.contains(".us") || text.contains("paypal") || text.contains("amazon") ||
                text.contains("apple") || text.contains("microsoft") || text.contains("irs") ||
                text.contains("usps") || text.contains("fedex") || text.contains("bank") ->
                ThreatOriginHub.NORTH_AMERICA

            else -> {
                val hubs = ThreatOriginHub.entries
                val idx = (indicator.lowercase(Locale.US).hashCode().and(Int.MAX_VALUE)) % hubs.size
                hubs[idx]
            }
        }
    }

    fun buildUnifiedSecurityLogs(
        dbLogs: List<SecurityLogEntity>,
        scans: List<ScanRecordEntity>,
        firewallLogs: List<FirewallLogEntity>,
        firewallRules: List<FirewallRuleEntity>,
        threats: List<ThreatFindingEntity> = emptyList()
    ): List<SecurityLogItem> {
        val result = mutableListOf<SecurityLogItem>()
        val seenKeys = mutableSetOf<String>()

        // 0. Identified threats from Room threat_findings (for direct Gemini remediation steps)
        threats.forEach { threat ->
            val targetLabel = threat.packageName.ifBlank { threat.targetPath.ifBlank { threat.name } }
            val dedupKey = "${SecurityLogType.DETECTED_THREAT.name}:${threat.id}"
            if (seenKeys.add(dedupKey)) {
                val statusSuffix = when {
                    threat.isQuarantined -> " (Quarantined)"
                    threat.isResolved -> " (Resolved)"
                    else -> ""
                }
                result.add(
                    SecurityLogItem(
                        id = "threat_${threat.id}",
                        type = SecurityLogType.DETECTED_THREAT,
                        title = "${threat.name}$statusSuffix",
                        target = targetLabel,
                        details = "${threat.category} • ${threat.detectionReason}",
                        severity = if (threat.classification == "CONFIRMED_THREAT" || threat.severity == "CRITICAL") "CRITICAL" else "WARNING",
                        originHub = inferOriginHub(
                            indicator = "${threat.name} ${threat.packageName} ${threat.targetPath}",
                            category = threat.category,
                            reason = threat.detectionReason
                        ),
                        timestamp = threat.detectedAt,
                        scanId = threat.scanId.takeIf { it > 0L },
                        threatId = threat.id,
                        category = threat.category,
                        localRecommendation = threat.recommendedAction
                    )
                )
            }
        }

        // 1. Dedicated Room security_logs rows first (richest metadata)
        dbLogs.forEach { row ->
            val type = when (row.eventType) {
                "BLOCKED_WEBSITE" -> SecurityLogType.BLOCKED_WEBSITE
                "BLOCKED_APP" -> SecurityLogType.BLOCKED_APP
                else -> SecurityLogType.SUCCESSFUL_SCAN
            }
            val hub = ThreatOriginHub.entries.firstOrNull { it.code == row.originCountryCode }
                ?: if (type == SecurityLogType.BLOCKED_WEBSITE) inferOriginHub(row.target, row.title, row.details) else null
            val dedupKey = "${type.name}:${row.target.lowercase(Locale.US)}:${row.timestamp / 5_000L}"
            if (seenKeys.add(dedupKey)) {
                result.add(
                    SecurityLogItem(
                        id = "log_${row.id}",
                        type = type,
                        title = row.title,
                        target = row.target,
                        details = row.details,
                        severity = row.severity,
                        originHub = hub,
                        timestamp = row.timestamp,
                        scanId = row.scanId
                    )
                )
            }
        }

        // 2. Backfill completed security scans from scan_records
        scans.filter { it.status != "CANCELLED" }.forEach { scan ->
            val modeLabel = scan.mode.replace('_', ' ').lowercase(Locale.US)
                .replaceFirstChar { it.uppercase() }
            val dedupKey = "${SecurityLogType.SUCCESSFUL_SCAN.name}:${scan.mode.lowercase(Locale.US)}:${scan.startedAt / 5_000L}"
            if (seenKeys.add(dedupKey)) {
                val severity = when {
                    scan.confirmedThreats > 0 -> "CRITICAL"
                    scan.suspiciousCount > 0 -> "WARNING"
                    else -> "SAFE"
                }
                result.add(
                    SecurityLogItem(
                        id = "scan_${scan.id}",
                        type = SecurityLogType.SUCCESSFUL_SCAN,
                        title = "$modeLabel Scan Completed (${scan.status.replace('_', ' ')})",
                        target = "${scan.itemsScanned} items checked • ${"%.1f".format(Locale.US, scan.durationMs / 1000.0)}s",
                        details = "${scan.summary} Threat types: ${scan.threatTypes.ifBlank { "None" }}",
                        severity = severity,
                        originHub = null,
                        timestamp = scan.startedAt,
                        scanId = scan.id
                    )
                )
            }
        }

        // 3. Backfill blocked websites & firewall blocks from firewall_logs
        firewallLogs.filter { it.action == "BLOCKED" || it.action == "FLAGGED" }.forEach { fw ->
            val isApp = fw.protocol.equals("APP", ignoreCase = true)
            val type = if (isApp) SecurityLogType.BLOCKED_APP else SecurityLogType.BLOCKED_WEBSITE
            val dedupKey = "${type.name}:${fw.target.lowercase(Locale.US)}:${fw.timestamp / 5_000L}"
            if (seenKeys.add(dedupKey)) {
                result.add(
                    SecurityLogItem(
                        id = "fw_${fw.id}",
                        type = type,
                        title = if (isApp) "Blocked App Traffic: ${fw.target}" else "Blocked Malicious Website",
                        target = fw.target,
                        details = "${fw.reason} (${fw.protocol})",
                        severity = if (fw.action == "BLOCKED") "CRITICAL" else "WARNING",
                        originHub = if (!isApp) inferOriginHub(fw.target, fw.protocol, fw.reason) else null,
                        timestamp = fw.timestamp
                    )
                )
            }
        }

        // 4. Include currently active blocked app firewall rules if not already logged
        firewallRules
            .filter { it.ruleType == "APP" && !it.isAllowRule && (it.blockWifi || it.blockMobile) }
            .forEach { rule ->
                val dedupKey = "${SecurityLogType.BLOCKED_APP.name}:${rule.target.lowercase(Locale.US)}:${rule.updatedAt / 5_000L}"
                if (seenKeys.add(dedupKey)) {
                    val channels = listOfNotNull(
                        if (rule.blockWifi) "Wi-Fi" else null,
                        if (rule.blockMobile) "Mobile Data" else null
                    ).joinToString(" & ")
                    result.add(
                        SecurityLogItem(
                            id = "rule_${rule.id}",
                            type = SecurityLogType.BLOCKED_APP,
                            title = "Blocked App: ${rule.displayName}",
                            target = rule.target,
                            details = "Network access blocked on $channels via Protiron No-Root Firewall.",
                            severity = "WARNING",
                            originHub = null,
                            timestamp = rule.updatedAt
                        )
                    )
                }
            }

        return result.sortedByDescending { it.timestamp }
    }

    fun buildGlobalThreatOriginStats(
        threats: List<ThreatFindingEntity>,
        logs: List<SecurityLogItem>,
        signatures: List<ThreatSignatureEntity>
    ): List<ThreatOriginNodeStats> {
        val detectedByHub = mutableMapOf<ThreatOriginHub, MutableList<Pair<String, String>>>()
        val intelByHub = mutableMapOf<ThreatOriginHub, MutableList<Pair<String, String>>>()

        // Local device detections from ThreatFindingEntity
        threats.forEach { t ->
            val hub = inferOriginHub(
                indicator = "${t.name} ${t.packageName} ${t.targetPath}",
                category = t.category,
                reason = t.detectionReason
            )
            detectedByHub.getOrPut(hub) { mutableListOf() }.add(t.category to t.name)
        }

        // Blocked malicious websites & blocked threat apps from unified Security Logs
        logs.filter { it.type == SecurityLogType.BLOCKED_WEBSITE }.forEach { log ->
            val hub = log.originHub ?: inferOriginHub(log.target, log.title, log.details)
            detectedByHub.getOrPut(hub) { mutableListOf() }.add("Phishing / Malicious URL" to log.target)
        }

        // Global threat-intelligence signatures seeded/updated in Protiron's Room DB
        signatures.forEach { sig ->
            val hub = inferOriginHub(sig.indicator, sig.category, sig.description)
            intelByHub.getOrPut(hub) { mutableListOf() }.add(sig.category to sig.indicator)
        }

        return ThreatOriginHub.entries.map { hub ->
            val detectedEntries = detectedByHub[hub].orEmpty()
            val intelEntries = intelByHub[hub].orEmpty()
            val allCats = (detectedEntries.map { it.first } + intelEntries.map { it.first })
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(3)
                .map { it.key }
            val samples = (detectedEntries.map { it.second } + intelEntries.map { it.second })
                .distinct()
                .take(4)

            ThreatOriginNodeStats(
                hub = hub,
                detectedCount = detectedEntries.size,
                globalIntelCount = intelEntries.size,
                topCategories = allCats.ifEmpty { listOf("Phishing", "Malware") },
                sampleIndicators = samples
            )
        }.sortedByDescending { it.totalWeight }
    }
}
