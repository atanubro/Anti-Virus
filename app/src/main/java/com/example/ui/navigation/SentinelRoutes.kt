package com.example.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation Compose routes covering all 25 SentinelGuard screens.
 */
object SentinelRoutes {
    @Serializable data object Splash
    @Serializable data object Onboarding
    @Serializable data object PermissionSetup

    // 5 Primary Bottom Navigation Destinations
    @Serializable data object Dashboard
    @Serializable data object Scanner
    @Serializable data object PrivacyDashboard
    @Serializable data object Protection
    @Serializable data object Tools
    @Serializable data object Settings

    // Scanner Flow
    @Serializable data object LiveScanProgress
    @Serializable data class ScanResults(val scanId: Long = -1L)
    @Serializable data class ThreatDetails(val threatId: Long)
    @Serializable data object Quarantine

    // Protection Modules
    @Serializable data object AppLock
    @Serializable data object BatteryOptimization
    @Serializable data object InternetSecurity
    @Serializable data object Firewall
    @Serializable data object WifiSecurity
    @Serializable data object PrivacyAdvisor
    @Serializable data object AppManager
    @Serializable data object AntiScam
    @Serializable data object QrScanner
    @Serializable data object DeviceAudit
    @Serializable data object RansomwareShield
    @Serializable data object SecurityAdvisor
    @Serializable data object SmartCleanup
    @Serializable data object VpnConfig

    // Tools, Updates, Reports, History & Info
    @Serializable data object DatabaseUpdates
    @Serializable data object SecurityLogs
    @Serializable data object SecurityHistory
    @Serializable data object Reports
    @Serializable data object HowToUse
    @Serializable data object PrivacyPolicy
    @Serializable data object About
}
