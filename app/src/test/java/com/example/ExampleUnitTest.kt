package com.example

import com.example.data.local.FirewallLogEntity
import com.example.data.local.FirewallRuleEntity
import com.example.data.local.ScanRecordEntity
import com.example.data.local.SecurityLogEntity
import com.example.data.local.ThreatFindingEntity
import com.example.data.local.ThreatSignatureEntity
import com.example.data.preferences.ScanSchedule
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserSettings
import com.example.data.preferences.VpnServerLocation
import com.example.security.advisor.AdvicePriority
import com.example.security.advisor.AdvisorScanContext
import com.example.security.advisor.FirebaseGeminiSecurityAdvisorRepository
import com.example.security.advisor.PlaceholderSecurityAdvisorRepository
import com.example.security.apps.AppAndPrivacyAnalyzer
import com.example.security.apps.InstalledAppSecurityInfo
import com.example.security.apps.PrivacyCategory
import com.example.security.audit.DeviceAuditReport
import com.example.security.battery.BatteryOptimizationAnalyzer
import com.example.security.battery.EnergyImpactLevel
import com.example.security.cleanup.PhotoHashCandidate
import com.example.security.cleanup.SmartCleanupEngine
import com.example.security.health.SecurityHealthLevel
import com.example.security.health.SecurityHealthScoreCalculator
import com.example.security.logs.SecurityLogItem
import com.example.security.logs.SecurityLogType
import com.example.security.logs.ThreatOriginAndLogAggregator
import com.example.security.logs.ThreatOriginHub
import com.example.security.web.UrlAnalysisResult
import com.example.security.web.UrlPhishingGuardService
import com.example.security.web.VerdictLevel
import com.example.security.wifi.NetworkWarningSeverity
import com.example.security.wifi.RealTimeNetworkMonitor
import com.example.security.wifi.WifiRiskLevel
import com.example.security.wifi.WifiSecurityReport
import com.example.ui.components.ScanStatisticsAggregator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * Pure JVM unit tests for Protiron defaults, WorkManager scan intervals, theme modes,
 * battery background-energy scoring, Privacy Dashboard filtering, real-time Wi-Fi safety
 * evaluation, and monthly scanned threats vs. safe files aggregation.
 */
class ExampleUnitTest {
    @Test
    fun defaultSettingsUseSystemThemeAndPeriodicDailyScan() {
        val defaults = UserSettings()
        assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
        assertEquals(ScanSchedule.DAILY, defaults.scanSchedule)
        assertTrue(defaults.notificationsEnabled)
    }

    @Test
    fun scanScheduleIntervalsAreValidForWorkManager() {
        assertEquals(0L, ScanSchedule.OFF.resolveIntervalHours(48))
        assertEquals(6L, ScanSchedule.EVERY_6H.resolveIntervalHours(48))
        assertEquals(12L, ScanSchedule.EVERY_12H.resolveIntervalHours(48))
        assertEquals(24L, ScanSchedule.DAILY.resolveIntervalHours(48))
        assertEquals(168L, ScanSchedule.WEEKLY.resolveIntervalHours(48))
        assertEquals(72L, ScanSchedule.CUSTOM.resolveIntervalHours(72))
        assertEquals(1L, ScanSchedule.CUSTOM.resolveIntervalHours(0))
        assertEquals(720L, ScanSchedule.CUSTOM.resolveIntervalHours(999))
    }

    @Test
    fun themeModesIncludeSystemLightAndDark() {
        assertEquals(listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK), ThemeMode.entries)
    }

    @Test
    fun batteryAnalyzerFlagsHighEnergyBackgroundAppAndPassesLowEnergyApp() {
        val highEnergy = BatteryOptimizationAnalyzer.scoreAppBackgroundEnergy(
            requestedPermissions = listOf(
                "android.permission.ACCESS_BACKGROUND_LOCATION",
                "android.permission.WAKE_LOCK",
                "android.permission.FOREGROUND_SERVICE_LOCATION",
                "android.permission.RECEIVE_BOOT_COMPLETED"
            ),
            isIgnoringDoze = true,
            isSystemApp = false
        )
        assertEquals(EnergyImpactLevel.HIGH, highEnergy.impactLevel)
        assertTrue(highEnergy.score >= 55)
        assertTrue("Exempt from Doze" in highEnergy.powerSignals)
        assertTrue("Background Location" in highEnergy.powerSignals)

        val lowEnergy = BatteryOptimizationAnalyzer.scoreAppBackgroundEnergy(
            requestedPermissions = listOf("android.permission.INTERNET"),
            isIgnoringDoze = false,
            isSystemApp = false
        )
        assertEquals(EnergyImpactLevel.LOW, lowEnergy.impactLevel)
        assertEquals(0, lowEnergy.score)
        assertTrue(lowEnergy.powerSignals.isEmpty())
    }

    @Test
    fun privacyDashboardFiltersSensitiveCameraMicAndLocationApps() {
        fun fakeApp(pkg: String, cats: List<PrivacyCategory>) = InstalledAppSecurityInfo(
            appName = pkg,
            packageName = pkg,
            versionName = "1.0",
            installedAt = 0L,
            updatedAt = 0L,
            installerSource = "Google Play Store",
            isSystemApp = false,
            isDebuggable = false,
            requestedPermissions = emptyList(),
            privacyCategories = cats,
            certSha256 = "abc123",
            riskScore = 40,
            riskLevel = "MEDIUM",
            recommendations = emptyList()
        )

        val apps = listOf(
            fakeApp("com.cam.app", listOf(PrivacyCategory.CAMERA)),
            fakeApp("com.mic.app", listOf(PrivacyCategory.MICROPHONE)),
            fakeApp("com.loc.app", listOf(PrivacyCategory.BACKGROUND_LOCATION)),
            fakeApp("com.safe.calc", listOf(PrivacyCategory.NOTIFICATIONS))
        )

        val allSensitive = AppAndPrivacyAnalyzer.filterSensitiveApps(apps, null)
        assertEquals(3, allSensitive.size)
        assertEquals(1, AppAndPrivacyAnalyzer.filterSensitiveApps(apps, PrivacyCategory.CAMERA).size)
        assertEquals(1, AppAndPrivacyAnalyzer.filterSensitiveApps(apps, PrivacyCategory.MICROPHONE).size)
        assertEquals(1, AppAndPrivacyAnalyzer.filterSensitiveApps(apps, PrivacyCategory.LOCATION).size)
    }

    @Test
    fun realTimeNetworkMonitorWarnsOnOpenOrPublicWifiAndClearsOnSecureWpa3() {
        val openPublicWifi = WifiSecurityReport(
            isConnected = true,
            transportType = "Wi-Fi",
            ssid = "Airport_Free_WiFi",
            securityProtocol = "OPEN (Unencrypted)",
            ipAddress = "192.168.1.44",
            gateway = "192.168.1.1",
            dnsServers = listOf("8.8.8.8"),
            linkSpeedMbps = 72,
            hasCaptivePortal = true,
            isValidatedInternet = true,
            isMetered = false,
            httpsTlsVerified = true,
            httpsDetails = "Verified (TLSv1.3)",
            riskLevel = WifiRiskLevel.HIGH_RISK,
            score = 35,
            warnings = listOf("Open Wi-Fi detected"),
            recommendations = emptyList()
        )
        val alert = RealTimeNetworkMonitor.evaluateNetworkSafety(openPublicWifi, vpnActive = false)
        assertNotNull(alert)
        assertEquals(NetworkWarningSeverity.HIGH_RISK, alert!!.severity)
        assertTrue(alert.message.contains("VPN", ignoreCase = true))

        val secureHomeWifi = openPublicWifi.copy(
            ssid = "HomeFiber5G",
            securityProtocol = "WPA3-SAE (Strong)",
            hasCaptivePortal = false,
            riskLevel = WifiRiskLevel.SECURE,
            score = 100,
            warnings = emptyList()
        )
        assertNull(RealTimeNetworkMonitor.evaluateNetworkSafety(secureHomeWifi, vpnActive = false))
    }

    @Test
    fun monthlyTrendAggregatorSeparatesSafeFilesAndThreatsAcrossMonths() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 6, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val prevMonthCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 14, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val scans = listOf(
            ScanRecordEntity(
                mode = "QUICK",
                startedAt = nowCal.timeInMillis,
                durationMs = 2000L,
                itemsScanned = 120,
                confirmedThreats = 2,
                suspiciousCount = 3,
                potentialRiskCount = 0,
                threatTypes = "Trojan, Adware",
                status = "THREATS_FOUND",
                summary = "5 findings"
            ),
            ScanRecordEntity(
                mode = "FULL",
                startedAt = prevMonthCal.timeInMillis,
                durationMs = 5000L,
                itemsScanned = 80,
                confirmedThreats = 0,
                suspiciousCount = 0,
                potentialRiskCount = 0,
                threatTypes = "None",
                status = "CLEAN",
                summary = "Clean"
            )
        )

        val trend = ScanStatisticsAggregator.buildMonthlyTrend(scans, nowMillis = nowCal.timeInMillis, monthsCount = 6)
        assertEquals(6, trend.size)
        val dec = trend.last()
        val nov = trend[trend.size - 2]

        assertEquals("Dec", dec.monthLabel)
        assertEquals(115, dec.safeFilesCount)
        assertEquals(5, dec.threatsCount)
        assertEquals(1, dec.scanCount)

        assertEquals("Nov", nov.monthLabel)
        assertEquals(80, nov.safeFilesCount)
        assertEquals(0, nov.threatsCount)
    }

    @Test
    fun urlPhishingGuardTriggersWarningOnlyOnDangerousOrSuspiciousVerdicts() {
        fun sampleResult(verdict: VerdictLevel) = UrlAnalysisResult(
            originalInput = "http://example-phish.xyz/login",
            normalizedUrl = "http://example-phish.xyz/login",
            host = "example-phish.xyz",
            verdict = verdict,
            riskScore = if (verdict == VerdictLevel.DANGEROUS) 92 else 10,
            category = "Phishing",
            reasons = listOf("Matched phishing signature"),
            recommendation = "Do not open"
        )

        assertTrue(UrlPhishingGuardService.shouldTriggerBlockingWarning(sampleResult(VerdictLevel.DANGEROUS)))
        assertTrue(UrlPhishingGuardService.shouldTriggerBlockingWarning(sampleResult(VerdictLevel.SUSPICIOUS)))
        assertFalse(UrlPhishingGuardService.shouldTriggerBlockingWarning(sampleResult(VerdictLevel.CAUTION)))
        assertFalse(UrlPhishingGuardService.shouldTriggerBlockingWarning(sampleResult(VerdictLevel.SAFE)))
    }

    @Test
    fun placeholderSecurityAdvisorReturnsLabeledSampleTipsAndFirebaseNotice() = runTest {
        val repo = PlaceholderSecurityAdvisorRepository()
        assertFalse(repo.isLiveGeminiEnabled)

        val threat = ThreatFindingEntity(
            scanId = 1L,
            name = "FakeBankingTrojan.apk",
            targetPath = "/downloads/fake.apk",
            packageName = "com.fake.bank",
            sha256 = "deadbeef",
            category = "TROJAN",
            classification = "CONFIRMED_THREAT",
            severity = "CRITICAL",
            detectionReason = "Known phishing banker signature",
            recommendedAction = "Uninstall immediately"
        )
        val context = AdvisorScanContext(
            recentScans = emptyList(),
            activeThreats = listOf(threat),
            deviceAuditScore = 72,
            wifiRiskLabel = "HIGH_RISK",
            highRiskPrivacyAppsCount = 2,
            realTimeShieldEnabled = true,
            biometricLockEnabled = false
        )

        val response = repo.generatePersonalizedAdvice(context, "How do I stay safe?")
        assertTrue(response.isPlaceholder)
        assertTrue(response.headline.contains("Sample", ignoreCase = true))
        assertTrue(response.notice.contains("Firebase", ignoreCase = true))
        assertTrue(response.tips.isNotEmpty())
        assertTrue(response.tips.all { it.title.contains("[Sample]") })
    }

    @Test
    fun geminiAdvisorPromptIncludesScanContextAndServerLocationsAreConfigured() {
        val context = AdvisorScanContext(
            recentScans = emptyList(),
            activeThreats = emptyList(),
            deviceAuditScore = 92,
            wifiRiskLabel = "SECURE",
            highRiskPrivacyAppsCount = 1,
            realTimeShieldEnabled = true,
            biometricLockEnabled = true
        )
        val prompt = FirebaseGeminiSecurityAdvisorRepository.buildAdvisorPrompt(context, "How safe is my Wi-Fi?")
        assertTrue(prompt.contains("Device Audit Score: 92/100"))
        assertTrue(prompt.contains("How safe is my Wi-Fi?"))

        assertEquals(VpnServerLocation.AUTO_FASTEST, UserSettings().vpnServerLocation)
        assertTrue(VpnServerLocation.entries.size >= 5)
        assertTrue(VpnServerLocation.entries.all { it.primaryDns.isNotBlank() && it.city.isNotBlank() })
    }

    @Test
    fun smartCleanupDetectsExactDuplicatePhotosBySha256AndFormatsBytes() {
        val candidates = listOf(
            PhotoHashCandidate("1", "IMG_001.jpg", "/a/1.jpg", 2_500_000L, "hash_dup", false, true),
            PhotoHashCandidate("2", "IMG_001_copy.jpg", "/a/2.jpg", 2_500_000L, "hash_dup", false, true),
            PhotoHashCandidate("3", "IMG_001_copy2.jpg", "/a/3.jpg", 2_500_000L, "hash_dup", false, true),
            PhotoHashCandidate("4", "IMG_002.jpg", "/a/4.jpg", 1_200_000L, "hash_unique", false, true)
        )
        val groups = SmartCleanupEngine.findDuplicateGroups(candidates)
        assertEquals(1, groups.size)
        assertEquals("IMG_001.jpg", groups.first().original.name)
        assertEquals(2, groups.first().duplicates.size)
        assertEquals(5_000_000L, groups.first().reclaimableBytes)

        assertEquals("0 B", SmartCleanupEngine.formatBytes(0L))
        assertEquals("1.0 KB", SmartCleanupEngine.formatBytes(1024L))
        assertEquals("1.0 MB", SmartCleanupEngine.formatBytes(1024L * 1024L))
    }

    @Test
    fun unifiedSecurityLogsCombineBlockedWebsitesBlockedAppsAndScansChronologically() {
        val dbLogs = listOf(
            SecurityLogEntity(
                id = 1L,
                eventType = "BLOCKED_WEBSITE",
                title = "Phishing Site Blocked",
                target = "sbi-kyc-update-verify.xyz",
                details = "Matched banking phishing signature",
                severity = "CRITICAL",
                originCountryCode = "IN",
                originRegionName = "South Asia",
                timestamp = 300_000L
            )
        )
        val scans = listOf(
            ScanRecordEntity(
                id = 10L,
                mode = "QUICK",
                startedAt = 200_000L,
                durationMs = 1500L,
                itemsScanned = 64,
                confirmedThreats = 0,
                suspiciousCount = 0,
                potentialRiskCount = 0,
                threatTypes = "None",
                status = "CLEAN",
                summary = "All clear"
            ),
            ScanRecordEntity(
                id = 11L,
                mode = "FULL",
                startedAt = 150_000L,
                durationMs = 500L,
                itemsScanned = 5,
                confirmedThreats = 0,
                suspiciousCount = 0,
                potentialRiskCount = 0,
                threatTypes = "None",
                status = "CANCELLED",
                summary = "Stopped"
            )
        )
        val fwLogs = listOf(
            FirewallLogEntity(
                id = 20L,
                target = "com.shady.adware",
                protocol = "APP",
                action = "BLOCKED",
                reason = "Blocked by per-app firewall",
                timestamp = 250_000L
            )
        )
        val fwRules = listOf(
            FirewallRuleEntity(
                id = 30L,
                ruleType = "APP",
                target = "com.tracker.sdk",
                displayName = "Tracker App",
                blockWifi = true,
                blockMobile = true,
                isAllowRule = false,
                updatedAt = 100_000L
            )
        )

        val unified = ThreatOriginAndLogAggregator.buildUnifiedSecurityLogs(
            dbLogs = dbLogs,
            scans = scans,
            firewallLogs = fwLogs,
            firewallRules = fwRules
        )

        // Cancelled scan is excluded; remaining 4 items sorted newest first
        assertEquals(4, unified.size)
        assertEquals(SecurityLogType.BLOCKED_WEBSITE, unified[0].type)
        assertEquals(ThreatOriginHub.SOUTH_ASIA, unified[0].originHub)
        assertEquals(SecurityLogType.BLOCKED_APP, unified[1].type)
        assertEquals(SecurityLogType.SUCCESSFUL_SCAN, unified[2].type)
        assertEquals(10L, unified[2].scanId)
        assertEquals(SecurityLogType.BLOCKED_APP, unified[3].type)
    }

    @Test
    fun threatOriginAggregatorMapsThreatsAndIndicatorsToGlobalHubs() {
        assertEquals(
            ThreatOriginHub.SOUTH_ASIA,
            ThreatOriginAndLogAggregator.inferOriginHub("http://sbi-kyc-verify.in/login", "Phishing")
        )
        assertEquals(
            ThreatOriginHub.EASTERN_EUROPE,
            ThreatOriginAndLogAggregator.inferOriginHub("c2-ransom-dropper.ru", "Ransomware")
        )
        assertEquals(
            ThreatOriginHub.WESTERN_EUROPE,
            ThreatOriginAndLogAggregator.inferOriginHub("eicar.com.txt", "Test Virus")
        )

        val threat = ThreatFindingEntity(
            scanId = 1L,
            name = "RansomLock.apk",
            targetPath = "/downloads/ransom.apk",
            packageName = "com.evil.ransom",
            sha256 = "abcd",
            category = "RANSOMWARE",
            classification = "CONFIRMED_THREAT",
            severity = "CRITICAL",
            detectionReason = "Ransomware C2 signature",
            recommendedAction = "Quarantine"
        )
        val signatures = listOf(
            ThreatSignatureEntity(
                sigType = "MALICIOUS_DOMAIN",
                indicator = "paytm-kyc-alert.in",
                threatName = "Paytm KYC Phishing",
                category = "Phishing",
                severity = "CRITICAL",
                description = "UPI phishing domain",
                dbVersion = 202612
            )
        )

        val stats = ThreatOriginAndLogAggregator.buildGlobalThreatOriginStats(
            threats = listOf(threat),
            logs = emptyList(),
            signatures = signatures
        )

        assertEquals(ThreatOriginHub.entries.size, stats.size)
        val easternEurope = stats.first { it.hub == ThreatOriginHub.EASTERN_EUROPE }
        val southAsia = stats.first { it.hub == ThreatOriginHub.SOUTH_ASIA }
        assertEquals(1, easternEurope.detectedCount)
        assertEquals(1, southAsia.globalIntelCount)
        assertTrue(easternEurope.totalWeight >= southAsia.totalWeight)
    }

    @Test
    fun securityHealthScoreCalculatorWeightsThreatsPermissionsAndSystemSettings() {
        val strongAudit = DeviceAuditReport(
            score = 96,
            maxPossiblePoints = 100,
            earnedPoints = 96,
            androidVersion = "15",
            securityPatch = "2026-11-05",
            deviceModel = "Pixel",
            checks = emptyList()
        )
        val hardenedSettings = UserSettings(
            realTimeProtectionEnabled = true,
            webShieldEnabled = true,
            ransomwareShieldEnabled = true,
            biometricLockEnabled = true
        )

        val optimal = SecurityHealthScoreCalculator.calculate(
            activeThreats = emptyList(),
            installedApps = emptyList(),
            auditedPrivacyApps = emptySet(),
            deviceAudit = strongAudit,
            settings = hardenedSettings,
            vpnActive = true
        )
        assertEquals(SecurityHealthLevel.OPTIMAL, optimal.level)
        assertTrue(optimal.overallPercentage >= 95)
        assertEquals(100, optimal.threatsPillar.percentage)
        assertEquals(100, optimal.systemSettingsPillar.percentage)

        val riskyApp = InstalledAppSecurityInfo(
            appName = "RiskyCam",
            packageName = "com.risky.cam",
            versionName = "1.0",
            installedAt = 0L,
            updatedAt = 0L,
            installerSource = "Unknown",
            isSystemApp = false,
            isDebuggable = false,
            requestedPermissions = listOf("android.permission.CAMERA"),
            privacyCategories = listOf(PrivacyCategory.CAMERA, PrivacyCategory.MICROPHONE),
            certSha256 = "abc",
            riskScore = 80,
            riskLevel = "HIGH",
            recommendations = emptyList()
        )
        val activeMalware = ThreatFindingEntity(
            scanId = 1L,
            name = "TrojanStealer.apk",
            targetPath = "/downloads/stealer.apk",
            packageName = "com.evil.stealer",
            sha256 = "beef",
            category = "TROJAN",
            classification = "CONFIRMED_THREAT",
            severity = "CRITICAL",
            detectionReason = "Known trojan hash",
            recommendedAction = "Uninstall"
        )

        val critical = SecurityHealthScoreCalculator.calculate(
            activeThreats = listOf(activeMalware),
            installedApps = listOf(riskyApp),
            auditedPrivacyApps = emptySet(),
            deviceAudit = strongAudit.copy(score = 60),
            settings = hardenedSettings.copy(realTimeProtectionEnabled = false, webShieldEnabled = false),
            vpnActive = false
        )
        assertEquals(SecurityHealthLevel.CRITICAL, critical.level)
        assertTrue(critical.overallPercentage <= 54)
        assertTrue(critical.threatsPillar.percentage < optimal.threatsPillar.percentage)
        assertTrue(critical.permissionsPillar.percentage < optimal.permissionsPillar.percentage)
        assertTrue(critical.systemSettingsPillar.percentage < optimal.systemSettingsPillar.percentage)
    }

    @Test
    fun geminiThreatRemediationBuildsPromptAndParsesStructuredJsonSteps() {
        val threatLog = SecurityLogItem(
            id = "threat_7",
            type = SecurityLogType.DETECTED_THREAT,
            title = "FakeBankingTrojan.apk",
            target = "com.fake.banker",
            details = "TROJAN • Matched known credential-stealer signature",
            severity = "CRITICAL",
            originHub = ThreatOriginHub.SOUTH_ASIA,
            timestamp = 500_000L,
            threatId = 7L,
            category = "TROJAN",
            localRecommendation = "Uninstall immediately"
        )
        assertTrue(threatLog.isThreatLog)

        val prompt = FirebaseGeminiSecurityAdvisorRepository.buildRemediationPrompt(threatLog)
        assertTrue(prompt.contains("FakeBankingTrojan.apk"))
        assertTrue(prompt.contains("com.fake.banker"))
        assertTrue(prompt.contains("South Asia"))

        val sampleJson = """
            {
              "threatOverview": "FakeBankingTrojan.apk is a credential-stealing banking trojan.",
              "riskExplanation": "It can overlay fake login pages to capture banking PINs and OTPs.",
              "steps": [
                "Quarantine or uninstall com.fake.banker via Protiron Scanner.",
                "Revoke Accessibility and Overlay permissions in Android Settings.",
                "Change your mobile banking password and enable 2FA."
              ],
              "preventionTip": "Install banking apps only from Google Play Store."
            }
        """.trimIndent()

        val plan = FirebaseGeminiSecurityAdvisorRepository.parseRemediationJson(threatLog.id, sampleJson)
        assertTrue(plan.isLiveGemini)
        assertEquals("threat_7", plan.logId)
        assertEquals(3, plan.steps.size)
        assertTrue(plan.steps.first().contains("com.fake.banker"))
        assertTrue(plan.preventionTip.contains("Google Play"))
    }
}
