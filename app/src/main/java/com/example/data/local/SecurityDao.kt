package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SecurityDao {
    // Scan records
    @Query("SELECT * FROM scan_records ORDER BY startedAt DESC")
    fun observeScanRecords(): Flow<List<ScanRecordEntity>>

    @Query("SELECT * FROM scan_records ORDER BY startedAt DESC LIMIT :limit")
    fun observeRecentScanHistory(limit: Int = 10): Flow<List<ScanRecordEntity>>

    @Query("SELECT * FROM scan_records ORDER BY startedAt DESC")
    suspend fun getScanRecordsSnapshot(): List<ScanRecordEntity>

    @Query("SELECT * FROM scan_records ORDER BY startedAt DESC LIMIT 1")
    fun observeLatestScan(): Flow<ScanRecordEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScanRecord(record: ScanRecordEntity): Long

    @Query("DELETE FROM scan_records")
    suspend fun clearScanRecords()

    // Threat findings
    @Query("SELECT * FROM threat_findings ORDER BY detectedAt DESC")
    fun observeAllThreats(): Flow<List<ThreatFindingEntity>>

    @Query("SELECT * FROM threat_findings WHERE isResolved = 0 ORDER BY detectedAt DESC")
    fun observeActiveThreats(): Flow<List<ThreatFindingEntity>>

    @Query("SELECT * FROM threat_findings WHERE scanId = :scanId ORDER BY detectedAt DESC")
    suspend fun getThreatsForScan(scanId: Long): List<ThreatFindingEntity>

    @Query("SELECT * FROM threat_findings WHERE id = :id LIMIT 1")
    suspend fun getThreatById(id: Long): ThreatFindingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThreat(threat: ThreatFindingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThreats(threats: List<ThreatFindingEntity>)

    @Update
    suspend fun updateThreat(threat: ThreatFindingEntity)

    @Query("UPDATE threat_findings SET isResolved = 1 WHERE id = :id")
    suspend fun markThreatResolved(id: Long)

    @Query("UPDATE threat_findings SET isResolved = 1, isQuarantined = 1 WHERE id = :id")
    suspend fun markThreatQuarantined(id: Long)

    @Query("DELETE FROM threat_findings")
    suspend fun clearThreats()

    // Quarantine
    @Query("SELECT * FROM quarantine_items ORDER BY quarantinedAt DESC")
    fun observeQuarantineItems(): Flow<List<QuarantineItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuarantineItem(item: QuarantineItemEntity): Long

    @Query("DELETE FROM quarantine_items WHERE id = :id")
    suspend fun deleteQuarantineItemById(id: Long)

    @Query("DELETE FROM quarantine_items")
    suspend fun clearQuarantineItems()

    // Allowlist
    @Query("SELECT * FROM allowlist_items ORDER BY addedAt DESC")
    fun observeAllowlist(): Flow<List<AllowlistItemEntity>>

    @Query("SELECT * FROM allowlist_items")
    suspend fun getAllAllowlist(): List<AllowlistItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllowlistItem(item: AllowlistItemEntity): Long

    @Query("DELETE FROM allowlist_items WHERE id = :id")
    suspend fun deleteAllowlistItem(id: Long)

    @Query("DELETE FROM allowlist_items")
    suspend fun clearAllowlist()

    // Firewall rules & logs
    @Query("SELECT * FROM firewall_rules ORDER BY updatedAt DESC")
    fun observeFirewallRules(): Flow<List<FirewallRuleEntity>>

    @Query("SELECT * FROM firewall_rules")
    suspend fun getAllFirewallRules(): List<FirewallRuleEntity>

    @Query("SELECT * FROM firewall_rules WHERE ruleType = :type AND target = :target LIMIT 1")
    suspend fun findFirewallRule(type: String, target: String): FirewallRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFirewallRule(rule: FirewallRuleEntity): Long

    @Query("DELETE FROM firewall_rules WHERE id = :id")
    suspend fun deleteFirewallRule(id: Long)

    @Query("DELETE FROM firewall_rules")
    suspend fun clearFirewallRules()

    @Query("SELECT * FROM firewall_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeFirewallLogs(): Flow<List<FirewallLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFirewallLog(log: FirewallLogEntity)

    @Query("DELETE FROM firewall_logs")
    suspend fun clearFirewallLogs()

    // Security Alerts
    @Query("SELECT * FROM security_alerts ORDER BY timestamp DESC LIMIT 100")
    fun observeSecurityAlerts(): Flow<List<SecurityAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSecurityAlert(alert: SecurityAlertEntity)

    @Query("UPDATE security_alerts SET isRead = 1")
    suspend fun markAllAlertsRead()

    @Query("DELETE FROM security_alerts")
    suspend fun clearSecurityAlerts()

    // Secure File Vault
    @Query("SELECT * FROM vault_items ORDER BY addedAt DESC")
    fun observeVaultItems(): Flow<List<VaultItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaultItem(item: VaultItemEntity): Long

    @Query("DELETE FROM vault_items WHERE id = :id")
    suspend fun deleteVaultItem(id: Long)

    @Query("DELETE FROM vault_items")
    suspend fun clearVaultItems()

    // Threat Signatures
    @Query("SELECT * FROM threat_signatures")
    suspend fun getAllSignatures(): List<ThreatSignatureEntity>

    @Query("SELECT * FROM threat_signatures")
    fun observeAllSignatures(): Flow<List<ThreatSignatureEntity>>

    @Query("SELECT * FROM threat_signatures WHERE sigType = :type")
    suspend fun getSignaturesByType(type: String): List<ThreatSignatureEntity>

    @Query("SELECT COUNT(*) FROM threat_signatures")
    fun observeSignatureCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM threat_signatures")
    suspend fun getSignatureCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSignatures(signatures: List<ThreatSignatureEntity>)

    @Query("DELETE FROM threat_signatures")
    suspend fun clearSignatures()

    // App Lock protected applications
    @Query("SELECT * FROM locked_apps ORDER BY updatedAt DESC")
    fun observeLockedApps(): Flow<List<LockedAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLockedApp(item: LockedAppEntity)

    @Query("DELETE FROM locked_apps WHERE packageName = :packageName")
    suspend fun deleteLockedApp(packageName: String)

    @Query("DELETE FROM locked_apps")
    suspend fun clearLockedApps()

    // Unified Security Logs (Blocked Websites, Blocked Apps, Successful Security Scans)
    @Query("SELECT * FROM security_logs ORDER BY timestamp DESC LIMIT 300")
    fun observeSecurityLogs(): Flow<List<SecurityLogEntity>>

    @Query("SELECT * FROM security_logs WHERE eventType = :eventType ORDER BY timestamp DESC LIMIT 200")
    fun observeSecurityLogsByType(eventType: String): Flow<List<SecurityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSecurityLog(log: SecurityLogEntity): Long

    @Query("DELETE FROM security_logs")
    suspend fun clearSecurityLogs()
}
