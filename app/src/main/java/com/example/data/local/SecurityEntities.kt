package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "scan_records")
data class ScanRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val startedAt: Long,
    val durationMs: Long,
    val itemsScanned: Int,
    val confirmedThreats: Int,
    val suspiciousCount: Int,
    val potentialRiskCount: Int,
    val status: String, // CLEAN, THREATS_FOUND, SUSPICIOUS, CANCELLED
    val summary: String,
    val threatTypes: String = "None"
)

@Entity(tableName = "threat_findings")
data class ThreatFindingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scanId: Long = 0,
    val name: String,
    val targetPath: String,
    val packageName: String = "",
    val sha256: String = "",
    val category: String, // MALWARE, TROJAN, RANSOMWARE, SPYWARE, ADWARE, PUA, PHISHING, EXPLOIT_RISK, TEST_SIGNATURE
    val classification: String, // CONFIRMED_THREAT, SUSPICIOUS, POTENTIAL_RISK
    val severity: String, // CRITICAL, HIGH, MEDIUM, LOW
    val detectionReason: String,
    val recommendedAction: String,
    val isResolved: Boolean = false,
    val isQuarantined: Boolean = false,
    val detectedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quarantine_items")
data class QuarantineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originalName: String,
    val originalPath: String,
    val encryptedFileName: String,
    val sha256: String,
    val threatName: String,
    val threatCategory: String,
    val fileSizeBytes: Long,
    val quarantinedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "allowlist_items")
data class AllowlistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // PACKAGE, FILE_HASH, DOMAIN
    val value: String,
    val label: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "firewall_rules")
data class FirewallRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleType: String, // APP, DOMAIN, IP
    val target: String, // packageName, domain, or IP
    val displayName: String,
    val blockWifi: Boolean = false,
    val blockMobile: Boolean = false,
    val isAllowRule: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "firewall_logs")
data class FirewallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val target: String,
    val action: String, // BLOCKED, ALLOWED, DNS_FILTERED
    val reason: String,
    val protocol: String = "DNS/TCP",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "security_alerts")
data class SecurityAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val severity: String, // CRITICAL, WARNING, INFO
    val module: String,
    val isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_items")
data class VaultItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val originalName: String,
    val encryptedFileName: String,
    val sha256: String,
    val fileSizeBytes: Long,
    val mimeType: String,
    val isRansomwareBackup: Boolean = false,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "threat_signatures")
data class ThreatSignatureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sigType: String, // FILE_HASH, YARA_PATTERN, MALICIOUS_DOMAIN, PHISHING_URL, MALICIOUS_IP, SUSPICIOUS_CERT
    val indicator: String,
    val threatName: String,
    val category: String,
    val severity: String,
    val description: String,
    val dbVersion: Int
)

@Entity(tableName = "locked_apps")
data class LockedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isLocked: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "security_logs")
data class SecurityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventType: String, // BLOCKED_WEBSITE, BLOCKED_APP, SUCCESSFUL_SCAN
    val title: String,
    val target: String,
    val details: String,
    val severity: String, // CRITICAL, WARNING, SAFE
    val originCountryCode: String = "",
    val originRegionName: String = "",
    val scanId: Long? = null,
    val timestamp: Long = System.currentTimeMillis()
)
