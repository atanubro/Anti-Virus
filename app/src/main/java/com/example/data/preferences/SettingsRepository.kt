package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sentinelDataStore: DataStore<Preferences> by preferencesDataStore(name = "sentinel_guard_prefs")

enum class ThemeMode { DARK, LIGHT, SYSTEM }
enum class ScanSchedule { OFF, DAILY, WEEKLY }
enum class ScanSensitivity { BALANCED, HIGH, PARANOID }
enum class DnsProvider(val label: String, val primaryIp: String, val secondaryIp: String, val description: String) {
    QUAD9("Quad9 Malware-Blocking DNS", "9.9.9.9", "149.112.112.112", "Blocks known malware, phishing & C2 domains via DNS"),
    CLOUDFLARE_SECURITY("Cloudflare Security DNS", "1.1.1.2", "1.0.0.2", "Fast privacy-respecting DNS with malware blocking"),
    ADGUARD_SECURITY("AdGuard Threat DNS", "94.140.14.14", "94.140.15.15", "Blocks trackers, phishing & adware domains"),
    SYSTEM_DEFAULT("System Default DNS", "", "", "Uses network-assigned DNS resolver")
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
    val scanSensitivity: ScanSensitivity = ScanSensitivity.BALANCED,
    val dnsProvider: DnsProvider = DnsProvider.QUAD9,
    val themeMode: ThemeMode = ThemeMode.DARK,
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
        val SCAN_SENSITIVITY = stringPreferencesKey("scan_sensitivity")
        val DNS_PROVIDER = stringPreferencesKey("dns_provider")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val DB_VERSION = intPreferencesKey("db_version")
        val DB_LAST_UPDATED = longPreferencesKey("db_last_updated")
        val DB_SIGNATURE_DIGEST = stringPreferencesKey("db_signature_digest")
        val LAST_GOOD_DB_VERSION = intPreferencesKey("last_good_db_version")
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
            scanSensitivity = prefs[Keys.SCAN_SENSITIVITY]?.let { runCatching { ScanSensitivity.valueOf(it) }.getOrNull() } ?: ScanSensitivity.BALANCED,
            dnsProvider = prefs[Keys.DNS_PROVIDER]?.let { runCatching { DnsProvider.valueOf(it) }.getOrNull() } ?: DnsProvider.QUAD9,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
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

    suspend fun setScanSensitivity(sensitivity: ScanSensitivity) {
        context.sentinelDataStore.edit { it[Keys.SCAN_SENSITIVITY] = sensitivity.name }
    }

    suspend fun setDnsProvider(provider: DnsProvider) {
        context.sentinelDataStore.edit { it[Keys.DNS_PROVIDER] = provider.name }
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

    suspend fun resetAllSettings() {
        context.sentinelDataStore.edit { prefs ->
            val onboarded = prefs[Keys.ONBOARDING_COMPLETED] ?: true
            prefs.clear()
            prefs[Keys.ONBOARDING_COMPLETED] = onboarded
        }
    }
}
