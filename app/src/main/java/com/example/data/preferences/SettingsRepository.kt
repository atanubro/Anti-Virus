package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sentinelDataStore: DataStore<Preferences> by preferencesDataStore(name = "sentinel_guard_prefs")

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}
enum class ScanSchedule(val label: String, val intervalHours: Long) {
    OFF("Off", 0L),
    EVERY_6H("Every 6h", 6L),
    EVERY_12H("Every 12h", 12L),
    DAILY("Daily", 24L),
    WEEKLY("Weekly", 168L),
    CUSTOM("Custom", 24L);

    fun resolveIntervalHours(customHours: Int): Long {
        return when (this) {
            OFF -> 0L
            CUSTOM -> customHours.coerceIn(1, 720).toLong()
            else -> intervalHours
        }
    }
}
enum class ScanSensitivity { BALANCED, HIGH, PARANOID }
enum class DnsProvider(val label: String, val primaryIp: String, val secondaryIp: String, val description: String) {
    QUAD9("Quad9 Malware-Blocking DNS", "9.9.9.9", "149.112.112.112", "Blocks known malware, phishing & C2 domains via DNS"),
    CLOUDFLARE_SECURITY("Cloudflare Security DNS", "1.1.1.2", "1.0.0.2", "Fast privacy-respecting DNS with malware blocking"),
    ADGUARD_SECURITY("AdGuard Threat DNS", "94.140.14.14", "94.140.15.15", "Blocks trackers, phishing & adware domains"),
    SYSTEM_DEFAULT("System Default DNS", "", "", "Uses network-assigned DNS resolver")
}

enum class VpnServerLocation(
    val countryCode: String,
    val country: String,
    val city: String,
    val nodeLabel: String,
    val primaryDns: String,
    val secondaryDns: String,
    val protocolLabel: String
) {
    AUTO_FASTEST("GL", "Auto (Fastest)", "Nearest Secure Node", "Anycast Malware-Filtering Tunnel", "9.9.9.9", "149.112.112.112", "AES-256-GCM / DoT"),
    US_NEW_YORK("US", "United States", "New York", "US-East Privacy Gateway", "1.1.1.2", "1.0.0.2", "AES-256-GCM / WireGuard Profile"),
    UK_LONDON("UK", "United Kingdom", "London", "EU-West Encrypted Gateway", "9.9.9.9", "149.112.112.112", "AES-256-GCM / WireGuard Profile"),
    DE_FRANKFURT("DE", "Germany", "Frankfurt", "EU-Central Strict Privacy Node", "94.140.14.14", "94.140.15.15", "ChaCha20-Poly1305 / DoT"),
    SG_SINGAPORE("SG", "Singapore", "Singapore", "APAC Low-Latency Node", "1.1.1.2", "1.0.0.2", "AES-256-GCM / WireGuard Profile"),
    IN_MUMBAI("IN", "India", "Mumbai", "South Asia Secure Node", "9.9.9.9", "149.112.112.112", "AES-256-GCM / DoT"),
    JP_TOKYO("JP", "Japan", "Tokyo", "APAC East High-Speed Node", "1.1.1.2", "1.0.0.2", "ChaCha20-Poly1305 / DoT")
}

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val realTimeProtectionEnabled: Boolean = true,
    val webShieldEnabled: Boolean = true,
    val firewallEnabled: Boolean = false,
    val ransomwareShieldEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    val autoUpdateDbEnabled: Boolean = true,
    val scanSchedule: ScanSchedule = ScanSchedule.DAILY,
    val customScanIntervalHours: Int = 48,
    val scheduledScanMode: String = "QUICK", // QUICK, FULL, DEEP
    val scheduledRequiresCharging: Boolean = false,
    val scheduledRequiresUnmeteredWifi: Boolean = false,
    val scanSensitivity: ScanSensitivity = ScanSensitivity.BALANCED,
    val dnsProvider: DnsProvider = DnsProvider.QUAD9,
    val vpnServerLocation: VpnServerLocation = VpnServerLocation.AUTO_FASTEST,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val languageCode: String = "en", // en, hi, bn
    val dbVersion: Int = 2026120401,
    val dbLastUpdatedAt: Long = 0L,
    val dbSignatureDigest: String = "",
    val lastKnownGoodDbVersion: Int = 2026120401
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val REAL_TIME_PROTECTION = booleanPreferencesKey("real_time_protection")
        val WEB_SHIELD = booleanPreferencesKey("web_shield")
        val FIREWALL_ENABLED = booleanPreferencesKey("firewall_enabled")
        val RANSOMWARE_SHIELD = booleanPreferencesKey("ransomware_shield")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val AUTO_UPDATE_DB = booleanPreferencesKey("auto_update_db")
        val SCAN_SCHEDULE = stringPreferencesKey("scan_schedule")
        val CUSTOM_SCAN_INTERVAL_HOURS = intPreferencesKey("custom_scan_interval_hours")
        val SCHEDULED_SCAN_MODE = stringPreferencesKey("scheduled_scan_mode")
        val SCHEDULED_REQUIRES_CHARGING = booleanPreferencesKey("scheduled_requires_charging")
        val SCHEDULED_REQUIRES_UNMETERED_WIFI = booleanPreferencesKey("scheduled_requires_unmetered_wifi")
        val SCAN_SENSITIVITY = stringPreferencesKey("scan_sensitivity")
        val DNS_PROVIDER = stringPreferencesKey("dns_provider")
        val VPN_SERVER_LOCATION = stringPreferencesKey("vpn_server_location")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val DB_VERSION = intPreferencesKey("db_version")
        val DB_LAST_UPDATED = longPreferencesKey("db_last_updated")
        val DB_SIGNATURE_DIGEST = stringPreferencesKey("db_signature_digest")
        val LAST_GOOD_DB_VERSION = intPreferencesKey("last_good_db_version")
        val AUDITED_PRIVACY_APPS = stringSetPreferencesKey("audited_privacy_apps")
    }

    val auditedPrivacyAppsFlow: Flow<Set<String>> = context.sentinelDataStore.data.map { prefs ->
        prefs[Keys.AUDITED_PRIVACY_APPS] ?: emptySet()
    }

    val settingsFlow: Flow<UserSettings> = context.sentinelDataStore.data.map { prefs ->
        UserSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            realTimeProtectionEnabled = prefs[Keys.REAL_TIME_PROTECTION] ?: true,
            webShieldEnabled = prefs[Keys.WEB_SHIELD] ?: true,
            firewallEnabled = prefs[Keys.FIREWALL_ENABLED] ?: false,
            ransomwareShieldEnabled = prefs[Keys.RANSOMWARE_SHIELD] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            autoUpdateDbEnabled = prefs[Keys.AUTO_UPDATE_DB] ?: true,
            scanSchedule = prefs[Keys.SCAN_SCHEDULE]?.let { runCatching { ScanSchedule.valueOf(it) }.getOrNull() } ?: ScanSchedule.DAILY,
            customScanIntervalHours = (prefs[Keys.CUSTOM_SCAN_INTERVAL_HOURS] ?: 48).coerceIn(1, 720),
            scheduledScanMode = prefs[Keys.SCHEDULED_SCAN_MODE] ?: "QUICK",
            scheduledRequiresCharging = prefs[Keys.SCHEDULED_REQUIRES_CHARGING] ?: false,
            scheduledRequiresUnmeteredWifi = prefs[Keys.SCHEDULED_REQUIRES_UNMETERED_WIFI] ?: false,
            scanSensitivity = prefs[Keys.SCAN_SENSITIVITY]?.let { runCatching { ScanSensitivity.valueOf(it) }.getOrNull() } ?: ScanSensitivity.BALANCED,
            dnsProvider = prefs[Keys.DNS_PROVIDER]?.let { runCatching { DnsProvider.valueOf(it) }.getOrNull() } ?: DnsProvider.QUAD9,
            vpnServerLocation = prefs[Keys.VPN_SERVER_LOCATION]?.let { runCatching { VpnServerLocation.valueOf(it) }.getOrNull() } ?: VpnServerLocation.AUTO_FASTEST,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
            dbVersion = prefs[Keys.DB_VERSION] ?: 2026120401,
            dbLastUpdatedAt = prefs[Keys.DB_LAST_UPDATED] ?: 0L,
            dbSignatureDigest = prefs[Keys.DB_SIGNATURE_DIGEST] ?: "",
            lastKnownGoodDbVersion = prefs[Keys.LAST_GOOD_DB_VERSION] ?: 2026120401
        )
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.sentinelDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = done }
    }

    suspend fun setRealTimeProtection(enabled: Boolean) {
        context.sentinelDataStore.edit { it[Keys.REAL_TIME_PROTECTION] = enabled }
    }

    suspend fun setWebShield(enabled: Boolean) {
        context.sentinelDataStore.edit { it[Keys.WEB_SHIELD] = enabled }
    }

    suspend fun setFirewallEnabled(enabled: Boolean) {
        context.sentinelDataStore.edit { it[Keys.FIREWALL_ENABLED] = enabled }
    }

    suspend fun setRansomwareShield(enabled: Boolean) {
        context.sentinelDataStore.edit { it[Keys.RANSOMWARE_SHIELD] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.sentinelDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.sentinelDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setAutoUpdateDb(enabled: Boolean) {
        context.sentinelDataStore.edit { it[Keys.AUTO_UPDATE_DB] = enabled }
    }

    suspend fun setScanSchedule(schedule: ScanSchedule) {
        context.sentinelDataStore.edit { it[Keys.SCAN_SCHEDULE] = schedule.name }
    }

    suspend fun setCustomScanIntervalHours(hours: Int) {
        context.sentinelDataStore.edit { it[Keys.CUSTOM_SCAN_INTERVAL_HOURS] = hours.coerceIn(1, 720) }
    }

    suspend fun setScheduledScanMode(mode: String) {
        context.sentinelDataStore.edit { it[Keys.SCHEDULED_SCAN_MODE] = mode }
    }

    suspend fun setScheduledScanConstraints(requiresCharging: Boolean, requiresUnmeteredWifi: Boolean) {
        context.sentinelDataStore.edit {
            it[Keys.SCHEDULED_REQUIRES_CHARGING] = requiresCharging
            it[Keys.SCHEDULED_REQUIRES_UNMETERED_WIFI] = requiresUnmeteredWifi
        }
    }

    suspend fun setScanSensitivity(sensitivity: ScanSensitivity) {
        context.sentinelDataStore.edit { it[Keys.SCAN_SENSITIVITY] = sensitivity.name }
    }

    suspend fun setDnsProvider(provider: DnsProvider) {
        context.sentinelDataStore.edit { it[Keys.DNS_PROVIDER] = provider.name }
    }

    suspend fun setVpnServerLocation(location: VpnServerLocation) {
        context.sentinelDataStore.edit { it[Keys.VPN_SERVER_LOCATION] = location.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sentinelDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguageCode(code: String) {
        context.sentinelDataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun updateDbMetadata(version: Int, timestamp: Long, digest: String) {
        context.sentinelDataStore.edit {
            it[Keys.DB_VERSION] = version
            it[Keys.DB_LAST_UPDATED] = timestamp
            it[Keys.DB_SIGNATURE_DIGEST] = digest
            it[Keys.LAST_GOOD_DB_VERSION] = version
        }
    }

    suspend fun setPrivacyAppAudited(packageName: String, audited: Boolean) {
        context.sentinelDataStore.edit { prefs ->
            val current = prefs[Keys.AUDITED_PRIVACY_APPS] ?: emptySet()
            prefs[Keys.AUDITED_PRIVACY_APPS] = if (audited) current + packageName else current - packageName
        }
    }

    suspend fun resetAllSettings() {
        context.sentinelDataStore.edit { prefs ->
            val onboarded = prefs[Keys.ONBOARDING_COMPLETED] ?: true
            prefs.clear()
            prefs[Keys.ONBOARDING_COMPLETED] = onboarded
        }
    }
}
