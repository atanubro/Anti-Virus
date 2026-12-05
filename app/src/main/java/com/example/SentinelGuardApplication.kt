package com.example

import android.app.Application
import com.example.data.local.SentinelDatabase
import com.example.data.preferences.SettingsRepository
import com.example.security.apps.AppAndPrivacyAnalyzer
import com.example.security.audit.DeviceSecurityAuditor
import com.example.security.crypto.KeystoreCryptoManager
import com.example.security.ransomware.RansomwareAndVaultManager
import com.example.security.realtime.ScheduledScanWorker
import com.example.security.realtime.SecurityNotificationManager
import com.example.security.scanner.AntivirusScannerEngine
import com.example.security.threatintel.ThreatIntelligenceManager
import com.example.security.tools.SecurityToolsEngine
import com.example.security.web.WebAndScamAnalyzer
import com.example.security.wifi.WifiSecurityAnalyzer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SentinelGuardApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: SentinelDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var cryptoManager: KeystoreCryptoManager
        private set
    lateinit var threatIntelManager: ThreatIntelligenceManager
        private set
    lateinit var scannerEngine: AntivirusScannerEngine
        private set
    lateinit var webAndScamAnalyzer: WebAndScamAnalyzer
        private set
    lateinit var wifiSecurityAnalyzer: WifiSecurityAnalyzer
        private set
    lateinit var deviceSecurityAuditor: DeviceSecurityAuditor
        private set
    lateinit var appAndPrivacyAnalyzer: AppAndPrivacyAnalyzer
        private set
    lateinit var ransomwareAndVaultManager: RansomwareAndVaultManager
        private set
    lateinit var securityToolsEngine: SecurityToolsEngine
        private set

    override fun onCreate() {
        super.onCreate()
        SecurityNotificationManager.ensureChannels(this)

        database = SentinelDatabase.getInstance(this)
        val dao = database.securityDao()
        settingsRepository = SettingsRepository(this)
        cryptoManager = KeystoreCryptoManager()
        threatIntelManager = ThreatIntelligenceManager(dao, settingsRepository)
        scannerEngine = AntivirusScannerEngine(this, dao, cryptoManager, threatIntelManager)
        webAndScamAnalyzer = WebAndScamAnalyzer(dao)
        wifiSecurityAnalyzer = WifiSecurityAnalyzer(this)
        deviceSecurityAuditor = DeviceSecurityAuditor(this)
        appAndPrivacyAnalyzer = AppAndPrivacyAnalyzer(this, cryptoManager)
        ransomwareAndVaultManager = RansomwareAndVaultManager(this, dao, cryptoManager)
        securityToolsEngine = SecurityToolsEngine(this, cryptoManager)

        appScope.launch {
            threatIntelManager.ensureBaselineDatabaseSeeded()
            val settings = settingsRepository.settingsFlow.first()
            ScheduledScanWorker.applySchedule(this@SentinelGuardApplication, settings.scanSchedule)
        }
    }
}
