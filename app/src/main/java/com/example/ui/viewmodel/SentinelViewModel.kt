package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SentinelGuardApplication
import com.example.data.local.AllowlistItemEntity
import com.example.data.local.FirewallLogEntity
import com.example.data.local.FirewallRuleEntity
import com.example.data.local.QuarantineItemEntity
import com.example.data.local.ScanRecordEntity
import com.example.data.local.SecurityAlertEntity
import com.example.data.local.ThreatFindingEntity
import com.example.data.local.VaultItemEntity
import com.example.data.preferences.DnsProvider
import com.example.data.preferences.ScanSchedule
import com.example.data.preferences.ScanSensitivity
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserSettings
import com.example.security.apps.InstalledAppSecurityInfo
import com.example.security.apps.PrivacyCategorySummary
import com.example.security.audit.DeviceAuditReport
import com.example.security.ransomware.RansomwareAuditSummary
import com.example.security.realtime.ScheduledScanWorker
import com.example.security.scanner.ScanMode
import com.example.security.scanner.ScanProgressState
import com.example.security.threatintel.DbUpdateResult
import com.example.security.tools.BreachCheckResult
import com.example.security.tools.FileChecksumResult
import com.example.security.tools.PasswordStrengthReport
import com.example.security.vpn.SentinelVpnService
import com.example.security.vpn.VpnRuntimeState
import com.example.security.web.QrAnalysisResult
import com.example.security.web.ScamAnalysisResult
import com.example.security.web.UrlAnalysisResult
import com.example.security.wifi.WifiSecurityReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SentinelViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SentinelGuardApplication
    private val dao = app.database.securityDao()
    private val settingsRepo = app.settingsRepository
    private val scanner = app.scannerEngine
    private val threatIntel = app.threatIntelManager
    private val webAnalyzer = app.webAndScamAnalyzer
    private val wifiAnalyzer = app.wifiSecurityAnalyzer
    private val auditor = app.deviceSecurityAuditor
    private val appAnalyzer = app.appAndPrivacyAnalyzer
    private val ransomwareVault = app.ransomwareAndVaultManager
    private val toolsEngine = app.securityToolsEngine

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    // Core reactive flows
    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val scanProgress: StateFlow<ScanProgressState> = scanner.progress
    val vpnState: StateFlow<VpnRuntimeState> = SentinelVpnService.runtimeState

    val scanHistory: StateFlow<List<ScanRecordEntity>> = dao.observeScanRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestScan: StateFlow<ScanRecordEntity?> = dao.observeLatestScan()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allThreats: StateFlow<List<ThreatFindingEntity>> = dao.observeAllThreats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeThreats: StateFlow<List<ThreatFindingEntity>> = dao.observeActiveThreats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quarantineItems: StateFlow<List<QuarantineItemEntity>> = dao.observeQuarantineItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allowlistItems: StateFlow<List<AllowlistItemEntity>> = dao.observeAllowlist()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val firewallRules: StateFlow<List<FirewallRuleEntity>> = dao.observeFirewallRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val firewallLogs: StateFlow<List<FirewallLogEntity>> = dao.observeFirewallLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val securityAlerts: StateFlow<List<SecurityAlertEntity>> = dao.observeSecurityAlerts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vaultItems: StateFlow<List<VaultItemEntity>> = dao.observeVaultItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val signatureCount: StateFlow<Int> = dao.observeSignatureCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Module-specific live state
    private val _deviceAudit = MutableStateFlow<DeviceAuditReport?>(null)
    val deviceAudit: StateFlow<DeviceAuditReport?> = _deviceAudit.asStateFlow()

    private val _wifiReport = MutableStateFlow<WifiSecurityReport?>(null)
    val wifiReport: StateFlow<WifiSecurityReport?> = _wifiReport.asStateFlow()

    private val _isAnalyzingWifi = MutableStateFlow(false)
    val isAnalyzingWifi: StateFlow<Boolean> = _isAnalyzingWifi.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppSecurityInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppSecurityInfo>> = _installedApps.asStateFlow()

    private val _privacySummaries = MutableStateFlow<List<PrivacyCategorySummary>>(emptyList())
    val privacySummaries: StateFlow<List<PrivacyCategorySummary>> = _privacySummaries.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(false)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _urlResult = MutableStateFlow<UrlAnalysisResult?>(null)
    val urlResult: StateFlow<UrlAnalysisResult?> = _urlResult.asStateFlow()

    private val _scamResult = MutableStateFlow<ScamAnalysisResult?>(null)
    val scamResult: StateFlow<ScamAnalysisResult?> = _scamResult.asStateFlow()

    private val _qrResult = MutableStateFlow<QrAnalysisResult?>(null)
    val qrResult: StateFlow<QrAnalysisResult?> = _qrResult.asStateFlow()

    private val _ransomwareAudit = MutableStateFlow<RansomwareAuditSummary?>(null)
    val ransomwareAudit: StateFlow<RansomwareAuditSummary?> = _ransomwareAudit.asStateFlow()

    private val _dbUpdateResult = MutableStateFlow<DbUpdateResult?>(null)
    val dbUpdateResult: StateFlow<DbUpdateResult?> = _dbUpdateResult.asStateFlow()

    private val _isUpdatingDb = MutableStateFlow(false)
    val isUpdatingDb: StateFlow<Boolean> = _isUpdatingDb.asStateFlow()

    private val _breachResult = MutableStateFlow<BreachCheckResult?>(null)
    val breachResult: StateFlow<BreachCheckResult?> = _breachResult.asStateFlow()

    private val _isCheckingBreach = MutableStateFlow(false)
    val isCheckingBreach: StateFlow<Boolean> = _isCheckingBreach.asStateFlow()

    private val _checksumResult = MutableStateFlow<FileChecksumResult?>(null)
    val checksumResult: StateFlow<FileChecksumResult?> = _checksumResult.asStateFlow()

    private val _generatedPassword = MutableStateFlow(toolsEngine.generatePassword())
    val generatedPassword: StateFlow<String> = _generatedPassword.asStateFlow()

    private val _passwordStrength = MutableStateFlow<PasswordStrengthReport?>(null)
    val passwordStrength: StateFlow<PasswordStrengthReport?> = _passwordStrength.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _appUnlocked = MutableStateFlow(false)
    val appUnlocked: StateFlow<Boolean> = _appUnlocked.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _incomingSharedText = MutableStateFlow<String?>(null)
    val incomingSharedText: StateFlow<String?> = _incomingSharedText.asStateFlow()

    private var activeScanJob: Job? = null

    init {
        refreshDashboardTelemetry()
    }

    fun refreshDashboardTelemetry() {
        viewModelScope.launch {
            threatIntel.ensureBaselineDatabaseSeeded()
            runDeviceAudit()
            refreshWifiSecurity()
            refreshInstalledApps()
            refreshRansomwareAudit()
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setIncomingSharedText(text: String?) {
        _incomingSharedText.value = text
        if (!text.isNullOrBlank()) {
            analyzeScamText(text)
        }
    }

    fun setAppUnlocked(unlocked: Boolean) {
        _appUnlocked.value = unlocked
    }

    fun setVaultUnlocked(unlocked: Boolean) {
        _vaultUnlocked.value = unlocked
    }

    // --- Onboarding & Settings ---
    fun completeOnboarding() = viewModelScope.launch {
        settingsRepo.setOnboardingCompleted(true)
    }

    fun toggleRealTimeProtection(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setRealTimeProtection(enabled)
        dao.insertSecurityAlert(
            SecurityAlertEntity(
                title = if (enabled) "Real-Time Shield Enabled" else "Real-Time Shield Disabled",
                message = if (enabled) "Newly installed and updated apps will be scanned automatically." else "Real-time install monitoring is paused.",
                severity = if (enabled) "INFO" else "WARNING",
                module = "Real-Time Shield"
            )
        )
    }

    fun toggleWebShield(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setWebShield(enabled)
    }

    fun toggleRansomwareShield(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setRansomwareShield(enabled)
    }

    fun toggleNotifications(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setNotificationsEnabled(enabled)
    }

    fun toggleBiometricLock(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setBiometricLock(enabled)
        if (!enabled) _appUnlocked.value = true
    }

    fun toggleAutoUpdateDb(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setAutoUpdateDb(enabled)
    }

    fun setScanSchedule(schedule: ScanSchedule) = viewModelScope.launch {
        settingsRepo.setScanSchedule(schedule)
        ScheduledScanWorker.applySchedule(app, schedule)
    }

    fun setScanSensitivity(sensitivity: ScanSensitivity) = viewModelScope.launch {
        settingsRepo.setScanSensitivity(sensitivity)
    }

    fun setDnsProvider(provider: DnsProvider) = viewModelScope.launch {
        settingsRepo.setDnsProvider(provider)
        if (vpnState.value.isActive) {
            SentinelVpnService.startOrRefresh(app)
        }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        settingsRepo.setThemeMode(mode)
    }

    fun setLanguageCode(code: String) = viewModelScope.launch {
        settingsRepo.setLanguageCode(code)
    }

    fun resetSettings() = viewModelScope.launch {
        settingsRepo.resetAllSettings()
        showMessage("Settings reset to secure defaults.")
    }

    fun clearScanHistory() = viewModelScope.launch {
        dao.clearScanRecords()
        dao.clearSecurityAlerts()
        showMessage("Scan history & alert log cleared.")
    }

    fun deleteAllLocalUserData() = viewModelScope.launch {
        if (vpnState.value.isActive) SentinelVpnService.stop(app)
        dao.clearScanRecords()
        dao.clearThreats()
        dao.clearQuarantineItems()
        dao.clearAllowlist()
        dao.clearFirewallRules()
        dao.clearFirewallLogs()
        dao.clearSecurityAlerts()
        dao.clearVaultItems()
        scanner.removeSafeEicarTestFile()
        settingsRepo.resetAllSettings()
        showMessage("All locally stored user security data deleted.")
    }

    // --- Antivirus Scanner ---
    fun startScan(mode: ScanMode, targetUri: Uri? = null, onFinished: ((Long) -> Unit)? = null) {
        activeScanJob?.cancel()
        activeScanJob = viewModelScope.launch {
            val sensitivity = settings.value.scanSensitivity
            val record = scanner.runScan(mode, sensitivity, targetUri)
            onFinished?.invoke(record.id)
        }
    }

    fun pauseScan() = scanner.pauseScan()
    fun resumeScan() = scanner.resumeScan()
    fun cancelScan() = scanner.cancelScan()

    fun createSafeEicarTestFileAndNotify() = viewModelScope.launch {
        val file = scanner.createSafeEicarTestFile()
        showMessage("Safe EICAR test file created (${file.name}). Run Quick Scan to verify real detection & quarantine.")
    }

    // --- Threat Actions & Quarantine ---
    fun quarantineThreat(finding: ThreatFindingEntity) = viewModelScope.launch {
        val res = ransomwareVault.quarantineFinding(finding)
        res.onSuccess {
            showMessage("Encrypted and quarantined '${it.originalName}'.")
        }.onFailure {
            showMessage(it.message ?: "Unable to quarantine target.")
        }
    }

    fun restoreQuarantined(item: QuarantineItemEntity, destUri: Uri? = null) = viewModelScope.launch {
        val res = ransomwareVault.restoreQuarantinedItem(item, destUri)
        res.onSuccess { showMessage(it) }
            .onFailure { showMessage(it.message ?: "Restore failed.") }
    }

    fun deleteQuarantined(item: QuarantineItemEntity) = viewModelScope.launch {
        ransomwareVault.permanentlyDeleteQuarantinedItem(item)
        showMessage("Permanently wiped '${item.originalName}'.")
    }

    fun allowlistThreat(finding: ThreatFindingEntity) = viewModelScope.launch {
        val type = if (finding.packageName.isNotBlank()) "PACKAGE" else "FILE_HASH"
        val value = if (finding.packageName.isNotBlank()) finding.packageName else finding.sha256
        if (value.isNotBlank()) {
            dao.insertAllowlistItem(AllowlistItemEntity(type = type, value = value, label = finding.name))
        }
        dao.markThreatResolved(finding.id)
        showMessage("Added '${finding.name}' to Trusted Allowlist.")
    }

    fun reportFalsePositive(finding: ThreatFindingEntity) = viewModelScope.launch {
        dao.markThreatResolved(finding.id)
        dao.insertSecurityAlert(
            SecurityAlertEntity(
                title = "False Positive Logged",
                message = "Marked '${finding.name}' for local heuristic exclusion review.",
                severity = "INFO",
                module = "Threat Engine"
            )
        )
        showMessage("False-positive feedback logged locally and finding dismissed.")
    }

    fun addTrustedDomain(domain: String) = viewModelScope.launch {
        val clean = domain.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore("/")
        if (clean.isBlank()) return@launch
        dao.insertAllowlistItem(AllowlistItemEntity(type = "DOMAIN", value = clean, label = clean))
        showMessage("Trusted website '$clean' added to allowlist.")
    }

    fun removeAllowlistItem(id: Long) = viewModelScope.launch {
        dao.deleteAllowlistItem(id)
    }

    // --- Internet Security, Anti-Scam & QR ---
    fun checkUrl(input: String, checkOnlineDns: Boolean = true) = viewModelScope.launch {
        _urlResult.value = webAnalyzer.analyzeUrl(input, checkOnlineDns)
    }

    fun analyzeScamText(text: String) = viewModelScope.launch {
        _scamResult.value = webAnalyzer.analyzeScamMessage(text)
    }

    fun analyzeQrPayload(payload: String) = viewModelScope.launch {
        _qrResult.value = webAnalyzer.analyzeQrPayload(payload)
    }

    fun clearQrResult() {
        _qrResult.value = null
    }

    // --- Firewall & VpnService ---
    fun onVpnConsentGrantedAndStart() = viewModelScope.launch {
        settingsRepo.setFirewallEnabled(true)
        SentinelVpnService.startOrRefresh(app)
        showMessage("SentinelGuard Local Firewall & Safe DNS started.")
    }

    fun stopFirewallVpn() = viewModelScope.launch {
        settingsRepo.setFirewallEnabled(false)
        SentinelVpnService.stop(app)
        showMessage("Local Firewall stopped.")
    }

    fun toggleAppFirewallRule(appInfo: InstalledAppSecurityInfo, blockWifi: Boolean, blockMobile: Boolean) = viewModelScope.launch {
        val existing = dao.findFirewallRule("APP", appInfo.packageName)
        if (!blockWifi && !blockMobile) {
            if (existing != null) dao.deleteFirewallRule(existing.id)
        } else {
            dao.upsertFirewallRule(
                FirewallRuleEntity(
                    id = existing?.id ?: 0,
                    ruleType = "APP",
                    target = appInfo.packageName,
                    displayName = appInfo.appName,
                    blockWifi = blockWifi,
                    blockMobile = blockMobile,
                    isAllowRule = false
                )
            )
        }
        if (vpnState.value.isActive) {
            SentinelVpnService.startOrRefresh(app)
        }
    }

    fun addDomainOrIpFirewallRule(target: String, isIp: Boolean, isAllow: Boolean) = viewModelScope.launch {
        val clean = target.trim().lowercase().removePrefix("https://").removePrefix("http://").substringBefore("/")
        if (clean.isBlank()) return@launch
        val type = if (isIp) "IP" else "DOMAIN"
        val existing = dao.findFirewallRule(type, clean)
        dao.upsertFirewallRule(
            FirewallRuleEntity(
                id = existing?.id ?: 0,
                ruleType = type,
                target = clean,
                displayName = clean,
                blockWifi = !isAllow,
                blockMobile = !isAllow,
                isAllowRule = isAllow
            )
        )
        dao.insertFirewallLog(
            FirewallLogEntity(
                target = clean,
                action = if (isAllow) "ALLOWLISTED" else "BLOCKED",
                reason = "Custom $type firewall rule added",
                protocol = type
            )
        )
        showMessage("Saved ${if (isAllow) "Allow" else "Block"} rule for '$clean'.")
    }

    fun deleteFirewallRule(id: Long) = viewModelScope.launch {
        dao.deleteFirewallRule(id)
        if (vpnState.value.isActive) SentinelVpnService.startOrRefresh(app)
    }

    fun exportFirewallRulesJson(destUri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val rules = dao.getAllFirewallRules()
        val payload = json.encodeToString(rules)
        val ok = runCatching {
            app.contentResolver.openOutputStream(destUri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            } != null
        }.getOrDefault(false)
        showMessage(if (ok) "Exported ${rules.size} firewall rule(s) to JSON." else "Failed to export firewall rules.")
    }

    fun importFirewallRulesJson(srcUri: Uri) = viewModelScope.launch(Dispatchers.IO) {
        val res = runCatching {
            val content = app.contentResolver.openInputStream(srcUri)?.bufferedReader()?.use { it.readText() }
                ?: error("Cannot read file")
            val parsed = json.decodeFromString<List<FirewallRuleEntity>>(content)
            parsed.forEach { dao.upsertFirewallRule(it.copy(id = 0)) }
            parsed.size
        }
        res.onSuccess { count ->
            showMessage("Imported $count firewall rule(s).")
            if (vpnState.value.isActive) SentinelVpnService.startOrRefresh(app)
        }.onFailure {
            showMessage("Invalid firewall JSON file: ${it.message}")
        }
    }

    // --- Wi-Fi, Device Audit, Apps & Ransomware ---
    fun refreshWifiSecurity() = viewModelScope.launch {
        _isAnalyzingWifi.value = true
        _wifiReport.value = wifiAnalyzer.analyzeCurrentNetwork()
        _isAnalyzingWifi.value = false
    }

    fun runDeviceAudit() = viewModelScope.launch {
        _deviceAudit.value = auditor.runAudit()
    }

    fun refreshInstalledApps() = viewModelScope.launch {
        _isLoadingApps.value = true
        val apps = appAnalyzer.loadVisibleApps()
        _installedApps.value = apps
        _privacySummaries.value = appAnalyzer.groupByPrivacyCategory(apps)
        _isLoadingApps.value = false
    }

    fun refreshRansomwareAudit() = viewModelScope.launch {
        _ransomwareAudit.value = ransomwareVault.inspectAccessibleRansomwareIndicators()
    }

    // --- Threat Database Updates ---
    fun checkAndUpdateDatabase() = viewModelScope.launch {
        _isUpdatingDb.value = true
        val res = threatIntel.checkAndApplyUpdates()
        _dbUpdateResult.value = res
        _isUpdatingDb.value = false
        showMessage(res.message)
    }

    // --- Security Tools & Vault ---
    fun regeneratePassword(length: Int, upper: Boolean, lower: Boolean, digits: Boolean, symbols: Boolean) {
        val pwd = toolsEngine.generatePassword(length, upper, lower, digits, symbols)
        _generatedPassword.value = pwd
        _passwordStrength.value = toolsEngine.analyzePasswordStrength(pwd)
    }

    fun evaluatePasswordStrength(password: String) {
        _passwordStrength.value = toolsEngine.analyzePasswordStrength(password)
    }

    fun checkPasswordBreach(password: String) = viewModelScope.launch {
        _isCheckingBreach.value = true
        _breachResult.value = toolsEngine.checkPasswordBreachKAnonymity(password)
        _isCheckingBreach.value = false
    }

    fun checkFileIntegrity(uri: Uri, expectedSha256: String?) = viewModelScope.launch {
        toolsEngine.computeFileChecksum(uri, expectedSha256)
            .onSuccess { _checksumResult.value = it }
            .onFailure { showMessage(it.message ?: "Unable to hash file.") }
    }

    fun addFileToVault(uri: Uri, isRansomwareBackup: Boolean = false) = viewModelScope.launch {
        ransomwareVault.addFileToSecureVault(uri, isRansomwareBackup)
            .onSuccess {
                refreshRansomwareAudit()
                showMessage("Encrypted '${it.originalName}' with Android Keystore AES-256-GCM.")
            }
            .onFailure { showMessage(it.message ?: "Vault encryption failed.") }
    }

    fun exportVaultFile(item: VaultItemEntity, destUri: Uri) = viewModelScope.launch {
        ransomwareVault.exportVaultFile(item, destUri)
            .onSuccess { showMessage("Decrypted and exported '${item.originalName}'.") }
            .onFailure { showMessage(it.message ?: "Export failed.") }
    }

    fun deleteVaultFile(item: VaultItemEntity) = viewModelScope.launch {
        ransomwareVault.deleteVaultItem(item)
        refreshRansomwareAudit()
        showMessage("Deleted '${item.originalName}' from Secure Vault.")
    }

    fun exportReportPdf(destUri: Uri) = viewModelScope.launch {
        toolsEngine.exportSecurityReportPdf(destUri, _deviceAudit.value, scanHistory.value, allThreats.value)
            .onSuccess { showMessage("Security Report PDF exported successfully.") }
            .onFailure { showMessage("PDF export failed: ${it.message}") }
    }

    fun exportReportCsv(destUri: Uri) = viewModelScope.launch {
        toolsEngine.exportSecurityReportCsv(destUri, _deviceAudit.value, scanHistory.value, allThreats.value)
            .onSuccess { showMessage("Security Report CSV exported successfully.") }
            .onFailure { showMessage("CSV export failed: ${it.message}") }
    }

    fun markAlertsRead() = viewModelScope.launch {
        dao.markAllAlertsRead()
    }

    /**
     * Computes genuine composite device security score (0..100) directly from:
     * - Active unresolved threats (penalized strongly for confirmed / suspicious findings)
     * - Real Device Security Audit score (OS patch, encryption, screen lock, root, ADB, etc.)
     * - Active protection modules (Real-time shield, Web shield, Ransomware shield)
     */
    fun computeCompositeSecurityScore(): Int {
        val auditScore = _deviceAudit.value?.score ?: 70
        val unresolved = activeThreats.value
        val confirmedPenalty = unresolved.count { it.classification == "CONFIRMED_THREAT" } * 35
        val suspiciousPenalty = unresolved.count { it.classification == "SUSPICIOUS" } * 15
        val potentialPenalty = unresolved.count { it.classification == "POTENTIAL_RISK" } * 4
        val cfg = settings.value
        val modulePenalty = (if (!cfg.realTimeProtectionEnabled) 8 else 0) +
            (if (!cfg.webShieldEnabled) 5 else 0) +
            (if (!cfg.ransomwareShieldEnabled) 5 else 0)
        return (auditScore - confirmedPenalty - suspiciousPenalty - potentialPenalty - modulePenalty).coerceIn(0, 100)
    }

    suspend fun getThreatById(id: Long): ThreatFindingEntity? = withContext(Dispatchers.IO) {
        dao.getThreatById(id)
    }
}
