package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SentinelGuardApplication
import com.example.data.local.AllowlistItemEntity
import com.example.data.local.FirewallLogEntity
import com.example.data.local.FirewallRuleEntity
import com.example.data.local.LockedAppEntity
import com.example.data.local.QuarantineItemEntity
import com.example.data.local.ScanRecordEntity
import com.example.data.local.SecurityAlertEntity
import com.example.data.local.SecurityLogEntity
import com.example.data.local.ThreatFindingEntity
import com.example.data.local.ThreatSignatureEntity
import com.example.data.local.VaultItemEntity
import com.example.data.preferences.DnsProvider
import com.example.data.preferences.ScanSchedule
import com.example.data.preferences.ScanSensitivity
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserSettings
import com.example.data.preferences.VpnServerLocation
import com.example.security.advisor.AdvisorResponse
import com.example.security.advisor.AdvisorScanContext
import com.example.security.advisor.ThreatRemediationPlan
import com.example.security.apps.InstalledAppSecurityInfo
import com.example.security.apps.PrivacyCategorySummary
import com.example.security.audit.DeviceAuditReport
import com.example.security.battery.BatteryOptimizationReport
import com.example.security.cleanup.CleanupItem
import com.example.security.cleanup.SmartCleanupEngine
import com.example.security.cleanup.SmartCleanupReport
import com.example.security.health.SecurityHealthReport
import com.example.security.health.SecurityHealthScoreCalculator
import com.example.security.logs.SecurityLogItem
import com.example.security.logs.ThreatOriginAndLogAggregator
import com.example.security.logs.ThreatOriginNodeStats
import androidx.work.WorkInfo
import com.example.security.ransomware.RansomwareAuditSummary
import com.example.security.realtime.ScheduledScanWorker
import com.example.security.realtime.SecurityNotificationManager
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
import com.example.security.web.UrlGuardState
import com.example.security.web.UrlPhishingGuardService
import com.example.security.wifi.NetworkMonitorState
import com.example.security.wifi.WifiSecurityReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface AdvisorUiState {
    data object Idle : AdvisorUiState
    data object Loading : AdvisorUiState
    data class Success(val response: AdvisorResponse) : AdvisorUiState
    data class Error(val message: String) : AdvisorUiState
}

sealed interface ThreatRemediationUiState {
    data object Loading : ThreatRemediationUiState
    data class Success(val plan: ThreatRemediationPlan) : ThreatRemediationUiState
    data class Error(val message: String) : ThreatRemediationUiState
}

class SentinelViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SentinelGuardApplication
    val biometricAuthService = app.biometricAuthService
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
    private val batteryAnalyzer = app.batteryOptimizationAnalyzer
    private val networkMonitor = app.realTimeNetworkMonitor
    private val advisorRepository = app.securityAdvisorRepository
    private val cleanupEngine = app.smartCleanupEngine

    val isLiveGeminiAdvisorEnabled: Boolean = advisorRepository.isLiveGeminiEnabled

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    // Core reactive flows
    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val scanProgress: StateFlow<ScanProgressState> = scanner.progress
    val vpnState: StateFlow<VpnRuntimeState> = SentinelVpnService.runtimeState
    val networkMonitorState: StateFlow<NetworkMonitorState> = networkMonitor.state
    val urlGuardState: StateFlow<UrlGuardState> = UrlPhishingGuardService.state

    val scanHistory: StateFlow<List<ScanRecordEntity>> = dao.observeScanRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentScanHistory: StateFlow<List<ScanRecordEntity>> = dao.observeRecentScanHistory(10)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lockedApps: StateFlow<List<LockedAppEntity>> = dao.observeLockedApps()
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

    val securityLogs: StateFlow<List<SecurityLogEntity>> = dao.observeSecurityLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSignatures: StateFlow<List<ThreatSignatureEntity>> = dao.observeAllSignatures()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unifiedSecurityLogs: StateFlow<List<SecurityLogItem>> = combine(
        securityLogs,
        scanHistory,
        firewallLogs,
        firewallRules,
        allThreats
    ) { dbLogs, scans, fwLogs, fwRules, threats ->
        ThreatOriginAndLogAggregator.buildUnifiedSecurityLogs(dbLogs, scans, fwLogs, fwRules, threats)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val globalThreatOrigins: StateFlow<List<ThreatOriginNodeStats>> = combine(
        allThreats,
        unifiedSecurityLogs,
        allSignatures
    ) { threats, logs, sigs ->
        ThreatOriginAndLogAggregator.buildGlobalThreatOriginStats(threats, logs, sigs)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ThreatOriginAndLogAggregator.buildGlobalThreatOriginStats(emptyList(), emptyList(), emptyList())
    )

    val vaultItems: StateFlow<List<VaultItemEntity>> = dao.observeVaultItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val signatureCount: StateFlow<Int> = dao.observeSignatureCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val scheduledScanWorkInfo: StateFlow<WorkInfo?> = ScheduledScanWorker.observeScheduledWorkInfo(app)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val manualScanWorkInfo: StateFlow<WorkInfo?> = ScheduledScanWorker.observeManualWorkInfo(app)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val auditedPrivacyApps: StateFlow<Set<String>> = settingsRepo.auditedPrivacyAppsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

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

    private val _batteryReport = MutableStateFlow<BatteryOptimizationReport?>(null)
    val batteryReport: StateFlow<BatteryOptimizationReport?> = _batteryReport.asStateFlow()

    private val _isAnalyzingBattery = MutableStateFlow(false)
    val isAnalyzingBattery: StateFlow<Boolean> = _isAnalyzingBattery.asStateFlow()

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

    private val _advisorUiState = MutableStateFlow<AdvisorUiState>(AdvisorUiState.Idle)
    val advisorUiState: StateFlow<AdvisorUiState> = _advisorUiState.asStateFlow()

    private val _threatRemediationStates = MutableStateFlow<Map<String, ThreatRemediationUiState>>(emptyMap())
    val threatRemediationStates: StateFlow<Map<String, ThreatRemediationUiState>> = _threatRemediationStates.asStateFlow()

    private val _cleanupReport = MutableStateFlow<SmartCleanupReport?>(null)
    val cleanupReport: StateFlow<SmartCleanupReport?> = _cleanupReport.asStateFlow()

    private val _isScanningCleanup = MutableStateFlow(false)
    val isScanningCleanup: StateFlow<Boolean> = _isScanningCleanup.asStateFlow()

    val securityHealthReport: StateFlow<SecurityHealthReport> = combine(
        combine(activeThreats, _installedApps, auditedPrivacyApps) { threats, apps, audited ->
            Triple(threats, apps, audited)
        },
        combine(_deviceAudit, settings, vpnState) { audit, cfg, vpn ->
            Triple(audit, cfg, vpn)
        }
    ) { (threats, apps, audited), (audit, cfg, vpn) ->
        SecurityHealthScoreCalculator.calculate(
            activeThreats = threats,
            installedApps = apps,
            auditedPrivacyApps = audited,
            deviceAudit = audit,
            settings = cfg,
            vpnActive = vpn.isActive
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        SecurityHealthScoreCalculator.calculate(
            activeThreats = emptyList(),
            installedApps = emptyList(),
            auditedPrivacyApps = emptySet(),
            deviceAudit = null,
            settings = UserSettings(),
            vpnActive = false
        )
    )

    private var lastPickedPhotoUris: List<Uri> = emptyList()
    private var lastSafCleanupUri: Uri? = null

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
        if (enabled) {
            UrlPhishingGuardService.startService(app)
            showMessage("Real-Time URL Phishing Guard started.")
        } else {
            UrlPhishingGuardService.stopService(app)
            showMessage("Real-Time URL Phishing Guard paused.")
        }
    }

    fun toggleUrlPhishingGuardService(enabled: Boolean) = toggleWebShield(enabled)

    fun scanIncomingUrlInRealTime(url: String, source: String = "Manual Access") {
        val trimmed = url.trim()
        if (trimmed.isBlank()) {
            showMessage("Enter a valid URL to scan.")
            return
        }
        UrlPhishingGuardService.submitIncomingUrl(app, trimmed, source)
    }

    fun dismissUrlPhishingWarning() {
        UrlPhishingGuardService.dismissWarning()
    }

    fun consumeSafeUrlToOpen() {
        UrlPhishingGuardService.consumeSafeUrl()
    }

    fun requestSecurityAdvice(userQuestion: String? = null) {
        viewModelScope.launch {
            _advisorUiState.value = AdvisorUiState.Loading
            try {
                val cfg = settings.value
                val wifiRisk = (networkMonitor.state.value.latestReport ?: _wifiReport.value)?.riskLevel?.name ?: "UNKNOWN"
                val context = AdvisorScanContext(
                    recentScans = recentScanHistory.value,
                    activeThreats = activeThreats.value,
                    deviceAuditScore = _deviceAudit.value?.score ?: computeCompositeSecurityScore(),
                    wifiRiskLabel = wifiRisk,
                    highRiskPrivacyAppsCount = _installedApps.value.count { it.riskLevel == "HIGH" },
                    realTimeShieldEnabled = cfg.realTimeProtectionEnabled,
                    biometricLockEnabled = cfg.biometricLockEnabled
                )
                val response = advisorRepository.generatePersonalizedAdvice(context, userQuestion)
                _advisorUiState.value = AdvisorUiState.Success(response)
            } catch (e: TimeoutCancellationException) {
                Log.e("SentinelViewModel", "Gemini Security Advisor timed out", e)
                _advisorUiState.value = AdvisorUiState.Error("Gemini Security Advisor timed out. Please check your connection and retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SentinelViewModel", "Gemini Security Advisor failed", e)
                _advisorUiState.value = AdvisorUiState.Error(e.localizedMessage ?: "Unable to generate security advice right now.")
            }
        }
    }

    fun requestThreatRemediation(entry: SecurityLogItem, forceRefresh: Boolean = false) {
        val existing = _threatRemediationStates.value[entry.id]
        if (!forceRefresh && (existing is ThreatRemediationUiState.Loading || existing is ThreatRemediationUiState.Success)) {
            return
        }
        viewModelScope.launch {
            _threatRemediationStates.value = _threatRemediationStates.value + (entry.id to ThreatRemediationUiState.Loading)
            try {
                val plan = advisorRepository.generateThreatRemediation(entry)
                _threatRemediationStates.value = _threatRemediationStates.value + (entry.id to ThreatRemediationUiState.Success(plan))
            } catch (e: TimeoutCancellationException) {
                Log.e("SentinelViewModel", "Gemini threat remediation timed out for ${entry.id}", e)
                _threatRemediationStates.value = _threatRemediationStates.value + (
                    entry.id to ThreatRemediationUiState.Error("Gemini remediation timed out. Tap Retry to try again.")
                    )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SentinelViewModel", "Gemini threat remediation failed for ${entry.id}", e)
                _threatRemediationStates.value = _threatRemediationStates.value + (
                    entry.id to ThreatRemediationUiState.Error(
                        e.localizedMessage ?: "Unable to fetch Gemini remediation steps right now."
                    )
                    )
            }
        }
    }

    // --- Smart Cleanup (Junk Files, Cache & Duplicate Photos) ---
    fun refreshSmartCleanup() = viewModelScope.launch {
        _isScanningCleanup.value = true
        val prevFreed = _cleanupReport.value?.lastFreedBytes ?: 0L
        val report = cleanupEngine.scanStorage(
            pickedPhotoUris = lastPickedPhotoUris,
            safFolderUri = lastSafCleanupUri
        )
        _cleanupReport.value = report.copy(lastFreedBytes = prevFreed)
        _isScanningCleanup.value = false
    }

    fun scanPhotosForDuplicates(uris: List<Uri>) = viewModelScope.launch {
        lastPickedPhotoUris = uris
        _isScanningCleanup.value = true
        val prevFreed = _cleanupReport.value?.lastFreedBytes ?: 0L
        val report = cleanupEngine.scanStorage(
            pickedPhotoUris = lastPickedPhotoUris,
            safFolderUri = lastSafCleanupUri
        )
        _cleanupReport.value = report.copy(lastFreedBytes = prevFreed)
        _isScanningCleanup.value = false
        val dupCount = report.duplicateGroups.sumOf { it.duplicates.size }
        showMessage(
            if (dupCount > 0) "Checked ${uris.size} photo(s): found $dupCount exact duplicate(s)."
            else "Checked ${uris.size} photo(s): no exact duplicates found."
        )
    }

    fun scanSafFolderForCleanup(treeUri: Uri) = viewModelScope.launch {
        lastSafCleanupUri = treeUri
        _isScanningCleanup.value = true
        val prevFreed = _cleanupReport.value?.lastFreedBytes ?: 0L
        val report = cleanupEngine.scanStorage(
            pickedPhotoUris = lastPickedPhotoUris,
            safFolderUri = lastSafCleanupUri
        )
        _cleanupReport.value = report.copy(lastFreedBytes = prevFreed)
        _isScanningCleanup.value = false
        showMessage("Folder scanned: found ${report.items.size} reclaimable item(s).")
    }

    fun executeSmartCleanup(itemsToClean: List<CleanupItem>) = viewModelScope.launch {
        _isScanningCleanup.value = true
        val result = cleanupEngine.cleanSelectedItems(itemsToClean)
        val prevFreed = _cleanupReport.value?.lastFreedBytes ?: 0L
        val refreshed = cleanupEngine.scanStorage(
            pickedPhotoUris = lastPickedPhotoUris,
            safFolderUri = lastSafCleanupUri
        )
        _cleanupReport.value = refreshed.copy(lastFreedBytes = prevFreed + result.bytesFreed)
        _isScanningCleanup.value = false
        val msg = when {
            result.deletedCount > 0 -> "Cleaned ${result.deletedCount} file(s), freed ${SmartCleanupEngine.formatBytes(result.bytesFreed)}."
            result.readOnlyClearedCount > 0 -> "Reviewed ${result.readOnlyClearedCount} Photo Picker duplicate(s). Select their folder via 'Scan Folder' to delete directly."
            else -> "Selected storage categories are already clean."
        }
        showMessage(msg)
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

    fun toggleLockedApp(packageName: String, appName: String, locked: Boolean) = viewModelScope.launch {
        if (locked) {
            dao.upsertLockedApp(LockedAppEntity(packageName = packageName, appName = appName, isLocked = true))
        } else {
            dao.deleteLockedApp(packageName)
        }
    }

    fun toggleAutoUpdateDb(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setAutoUpdateDb(enabled)
    }

    fun setScanSchedule(schedule: ScanSchedule) = viewModelScope.launch {
        settingsRepo.setScanSchedule(schedule)
        val cfg = settings.value
        ScheduledScanWorker.applySchedule(
            context = app,
            schedule = schedule,
            customIntervalHours = cfg.customScanIntervalHours,
            requiresCharging = cfg.scheduledRequiresCharging,
            requiresUnmeteredWifi = cfg.scheduledRequiresUnmeteredWifi
        )
        val msg = when (schedule) {
            ScanSchedule.OFF -> "Periodic background scans paused."
            ScanSchedule.CUSTOM -> "Custom background scan scheduled (Every ${cfg.customScanIntervalHours}h)."
            else -> "Background security scan scheduled (${schedule.label})."
        }
        showMessage(msg)
        refreshBatteryOptimization()
    }

    fun setCustomScanIntervalHours(hours: Int) = viewModelScope.launch {
        val clamped = hours.coerceIn(1, 720)
        settingsRepo.setCustomScanIntervalHours(clamped)
        settingsRepo.setScanSchedule(ScanSchedule.CUSTOM)
        val cfg = settings.value
        ScheduledScanWorker.applySchedule(
            context = app,
            schedule = ScanSchedule.CUSTOM,
            customIntervalHours = clamped,
            requiresCharging = cfg.scheduledRequiresCharging,
            requiresUnmeteredWifi = cfg.scheduledRequiresUnmeteredWifi
        )
        showMessage("Custom scan frequency set to every ${clamped}h.")
        refreshBatteryOptimization()
    }

    fun setScheduledScanMode(mode: ScanMode) = viewModelScope.launch {
        settingsRepo.setScheduledScanMode(mode.name)
        showMessage("Background scan depth set to ${mode.name.lowercase().replaceFirstChar { it.uppercase() }}.")
    }

    fun setScheduledScanConstraints(requiresCharging: Boolean, requiresUnmeteredWifi: Boolean) = viewModelScope.launch {
        settingsRepo.setScheduledScanConstraints(requiresCharging, requiresUnmeteredWifi)
        val cfg = settings.value
        ScheduledScanWorker.applySchedule(
            context = app,
            schedule = cfg.scanSchedule,
            customIntervalHours = cfg.customScanIntervalHours,
            requiresCharging = requiresCharging,
            requiresUnmeteredWifi = requiresUnmeteredWifi
        )
        showMessage("Updated WorkManager scan constraints.")
    }

    fun triggerBackgroundScanNow(scanMode: ScanMode? = null) {
        val effectiveMode = scanMode ?: runCatching {
            ScanMode.valueOf(settings.value.scheduledScanMode)
        }.getOrDefault(ScanMode.QUICK)
        ScheduledScanWorker.enqueueImmediateBackgroundScan(app, effectiveMode)
        showMessage("Manual ${effectiveMode.name.lowercase()} background scan queued outside the automatic schedule.")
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

    fun setVpnServerLocation(location: VpnServerLocation) = viewModelScope.launch {
        settingsRepo.setVpnServerLocation(location)
        if (vpnState.value.isActive) {
            SentinelVpnService.startOrRefresh(app)
            showMessage("Switched VPN tunnel to ${location.city}, ${location.country}.")
        } else {
            showMessage("Selected VPN server: ${location.city}, ${location.country}.")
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

    fun clearSecurityLogs() = viewModelScope.launch {
        dao.clearSecurityLogs()
        dao.clearFirewallLogs()
        showMessage("Security logs cleared.")
    }

    fun clearScanHistory() = viewModelScope.launch {
        dao.clearScanRecords()
        dao.clearSecurityAlerts()
        dao.clearSecurityLogs()
        showMessage("Scan history & security logs cleared.")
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
        dao.clearSecurityLogs()
        dao.clearVaultItems()
        dao.clearLockedApps()
        scanner.removeSafeEicarTestFile()
        settingsRepo.resetAllSettings()
        showMessage("All locally stored user security data deleted.")
    }

    // --- Antivirus Scanner ---
    fun startScan(mode: ScanMode, targetUri: Uri? = null, onFinished: ((Long) -> Unit)? = null) {
        activeScanJob?.cancel()
        activeScanJob = viewModelScope.launch {
            val cfg = settings.value
            val record = scanner.runScan(mode, cfg.scanSensitivity, targetUri)
            if (cfg.notificationsEnabled && record.status != "CANCELLED") {
                SecurityNotificationManager.postScanResultNotification(
                    context = app,
                    record = record,
                    isBackgroundScan = false
                )
            }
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
        networkMonitor.refreshNow()
        showMessage("Protiron Local VPN & Safe DNS started.")
    }

    fun stopFirewallVpn() = viewModelScope.launch {
        settingsRepo.setFirewallEnabled(false)
        SentinelVpnService.stop(app)
        networkMonitor.refreshNow()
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
            val channels = listOfNotNull(
                if (blockWifi) "Wi-Fi" else null,
                if (blockMobile) "Mobile Data" else null
            ).joinToString(" & ")
            dao.insertSecurityLog(
                SecurityLogEntity(
                    eventType = "BLOCKED_APP",
                    title = "Blocked App: ${appInfo.appName}",
                    target = appInfo.packageName,
                    details = "Blocked network traffic on $channels via No-Root Firewall.",
                    severity = "WARNING"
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
        if (!isAllow) {
            val originHub = ThreatOriginAndLogAggregator.inferOriginHub(clean, type, "Firewall domain block")
            dao.insertSecurityLog(
                SecurityLogEntity(
                    eventType = "BLOCKED_WEBSITE",
                    title = "Blocked $type: $clean",
                    target = clean,
                    details = "Added custom block rule in Protiron Firewall.",
                    severity = "CRITICAL",
                    originCountryCode = originHub.code,
                    originRegionName = originHub.regionName
                )
            )
        }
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
        networkMonitor.refreshNow()
        _isAnalyzingWifi.value = false
    }

    fun dismissNetworkWarning() {
        networkMonitor.dismissCurrentWarning()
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
        refreshBatteryOptimization(apps)
    }

    fun refreshBatteryOptimization(appsOverride: List<InstalledAppSecurityInfo>? = null) = viewModelScope.launch {
        _isAnalyzingBattery.value = true
        val appsList = appsOverride ?: _installedApps.value.ifEmpty {
            val loaded = appAnalyzer.loadVisibleApps()
            _installedApps.value = loaded
            _privacySummaries.value = appAnalyzer.groupByPrivacyCategory(loaded)
            loaded
        }
        _batteryReport.value = batteryAnalyzer.analyze(
            visibleApps = appsList,
            settings = settings.value,
            vpnActive = vpnState.value.isActive
        )
        _isAnalyzingBattery.value = false
    }

    fun setPrivacyAppAudited(packageName: String, audited: Boolean, appName: String? = null) = viewModelScope.launch {
        settingsRepo.setPrivacyAppAudited(packageName, audited)
        if (appName != null) {
            showMessage(
                if (audited) "Marked '$appName' as audited."
                else "Marked '$appName' for re-audit."
            )
        }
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
     * Computes genuine composite device security health score (0..100%) directly from:
     * - Current unresolved threats (40% weight)
     * - App permissions risk & audit status (30% weight)
     * - System settings & real Device Security Audit (30% weight)
     */
    fun computeCompositeSecurityScore(): Int {
        return SecurityHealthScoreCalculator.calculate(
            activeThreats = activeThreats.value,
            installedApps = _installedApps.value,
            auditedPrivacyApps = auditedPrivacyApps.value,
            deviceAudit = _deviceAudit.value,
            settings = settings.value,
            vpnActive = vpnState.value.isActive
        ).overallPercentage
    }

    suspend fun getThreatById(id: Long): ThreatFindingEntity? = withContext(Dispatchers.IO) {
        dao.getThreatById(id)
    }
}
