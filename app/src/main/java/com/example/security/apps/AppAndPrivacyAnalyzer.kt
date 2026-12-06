package com.example.security.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.security.crypto.KeystoreCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PrivacyCategory(val label: String, val riskWeight: Int, val description: String) {
    CAMERA("Camera", 12, "Can capture photos and video"),
    MICROPHONE("Microphone", 15, "Can record audio conversations"),
    LOCATION("Location", 10, "Can access approximate or precise location"),
    BACKGROUND_LOCATION("Background Location", 18, "Tracks location even when app is closed"),
    CONTACTS("Contacts", 10, "Can read or modify your address book"),
    SMS("SMS Messages", 20, "Can read, intercept, or send SMS & OTPs"),
    CALL_LOGS("Call Logs", 16, "Can view incoming/outgoing phone call history"),
    STORAGE("Storage / Media", 8, "Requests access to device files or media"),
    NOTIFICATIONS("Notifications", 5, "Posts notifications or listens to alerts"),
    OVERLAY("Display Over Apps", 20, "Can draw overlays (tapjacking/phishing risk)"),
    ACCESSIBILITY("Accessibility Service", 25, "Can read screen content & automate clicks"),
    DEVICE_ADMIN("Device Administrator", 25, "Can enforce lock policies or prevent uninstall"),
    INSTALL_PACKAGES("Install Unknown Apps", 18, "Can trigger installation of external APKs"),
    VPN_SERVICE("VPN Service", 12, "Can route device network traffic through a VPN")
}

data class InstalledAppSecurityInfo(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val installedAt: Long,
    val updatedAt: Long,
    val installerSource: String,
    val isSystemApp: Boolean,
    val isDebuggable: Boolean,
    val requestedPermissions: List<String>,
    val privacyCategories: List<PrivacyCategory>,
    val certSha256: String,
    val riskScore: Int, // 0..100
    val riskLevel: String, // LOW, MEDIUM, HIGH
    val recommendations: List<String>
)

data class PrivacyCategorySummary(
    val category: PrivacyCategory,
    val apps: List<InstalledAppSecurityInfo>
)

/**
 * Inspects visible applications under Play-compliant Android Package Visibility rules
 * (<queries> launcher intent filter), computes genuine permission & certificate risk scores,
 * and powers both Privacy Advisor and Application Security Manager.
 */
class AppAndPrivacyAnalyzer(
    private val context: Context,
    private val crypto: KeystoreCryptoManager
) {
    suspend fun loadVisibleApps(): List<InstalledAppSecurityInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val pkgNames = pm.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .toMutableSet()
        pkgNames.add(context.packageName)

        val certFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

        pkgNames.mapNotNull { pkg ->
            runCatching {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS or certFlag)
                buildAppSecurityInfo(pm, info)
            }.getOrNull()
        }.sortedByDescending { it.riskScore }
    }

    fun groupByPrivacyCategory(apps: List<InstalledAppSecurityInfo>): List<PrivacyCategorySummary> {
        return PrivacyCategory.entries.map { cat ->
            PrivacyCategorySummary(
                category = cat,
                apps = apps.filter { cat in it.privacyCategories }
            )
        }
    }

    private fun buildAppSecurityInfo(pm: PackageManager, info: PackageInfo): InstalledAppSecurityInfo {
        val appInfo = info.applicationInfo
        val label = appInfo?.loadLabel(pm)?.toString() ?: info.packageName
        val isSystem = ((appInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM) != 0
        val isDebuggable = ((appInfo?.flags ?: 0) and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val perms = info.requestedPermissions?.toList() ?: emptyList()

        val categories = mapPermissionsToCategories(perms)
        val installer = resolveInstallerLabel(pm, info.packageName, isSystem)
        val certSha = extractCertSha256(info)

        var score = categories.sumOf { it.riskWeight }
        if (isSystem) score = (score * 0.45f).toInt()
        if (isDebuggable && !isSystem) score += 20
        if (!isSystem && installer.startsWith("Sideloaded")) score += 15
        val clamped = score.coerceIn(0, 100)
        val level = when {
            clamped >= 60 -> "HIGH"
            clamped >= 30 -> "MEDIUM"
            else -> "LOW"
        }

        val recs = mutableListOf<String>()
        if (PrivacyCategory.OVERLAY in categories && !isSystem) {
            recs.add("Verify 'Display over other apps' permission in Android Settings to guard against tapjacking.")
        }
        if (PrivacyCategory.SMS in categories || PrivacyCategory.CALL_LOGS in categories) {
            recs.add("Sensitive SMS/Call Log permission requested — confirm this is essential for the app's core purpose.")
        }
        if (PrivacyCategory.BACKGROUND_LOCATION in categories) {
            recs.add("Consider changing location access to 'Only while using the app'.")
        }
        if (isDebuggable && !isSystem) {
            recs.add("App is built with debuggable flag enabled.")
        }
        if (recs.isEmpty()) {
            recs.add("No critical privacy risks detected; review permissions periodically.")
        }

        return InstalledAppSecurityInfo(
            appName = label,
            packageName = info.packageName,
            versionName = info.versionName ?: "1.0",
            installedAt = info.firstInstallTime,
            updatedAt = info.lastUpdateTime,
            installerSource = installer,
            isSystemApp = isSystem,
            isDebuggable = isDebuggable,
            requestedPermissions = perms,
            privacyCategories = categories,
            certSha256 = certSha,
            riskScore = clamped,
            riskLevel = level,
            recommendations = recs
        )
    }

    private fun mapPermissionsToCategories(perms: List<String>): List<PrivacyCategory> {
        val cats = mutableSetOf<PrivacyCategory>()
        perms.forEach { p ->
            when {
                p == "android.permission.CAMERA" -> cats.add(PrivacyCategory.CAMERA)
                p == "android.permission.RECORD_AUDIO" -> cats.add(PrivacyCategory.MICROPHONE)
                p == "android.permission.ACCESS_BACKGROUND_LOCATION" -> cats.add(PrivacyCategory.BACKGROUND_LOCATION)
                p.contains("ACCESS_FINE_LOCATION") || p.contains("ACCESS_COARSE_LOCATION") -> cats.add(PrivacyCategory.LOCATION)
                p.contains("CONTACTS") -> cats.add(PrivacyCategory.CONTACTS)
                p.contains("_SMS") || p.contains("RECEIVE_WAP_PUSH") -> cats.add(PrivacyCategory.SMS)
                p.contains("CALL_LOG") -> cats.add(PrivacyCategory.CALL_LOGS)
                p.contains("EXTERNAL_STORAGE") || p.contains("READ_MEDIA_") || p.contains("MANAGE_EXTERNAL_STORAGE") -> cats.add(PrivacyCategory.STORAGE)
                p.contains("NOTIFICATIONS") || p.contains("NOTIFICATION_LISTENER") -> cats.add(PrivacyCategory.NOTIFICATIONS)
                p == "android.permission.SYSTEM_ALERT_WINDOW" -> cats.add(PrivacyCategory.OVERLAY)
                p == "android.permission.BIND_ACCESSIBILITY_SERVICE" -> cats.add(PrivacyCategory.ACCESSIBILITY)
                p == "android.permission.BIND_DEVICE_ADMIN" -> cats.add(PrivacyCategory.DEVICE_ADMIN)
                p == "android.permission.REQUEST_INSTALL_PACKAGES" -> cats.add(PrivacyCategory.INSTALL_PACKAGES)
                p == "android.permission.BIND_VPN_SERVICE" -> cats.add(PrivacyCategory.VPN_SERVICE)
            }
        }
        return cats.sortedByDescending { it.riskWeight }
    }

    private fun resolveInstallerLabel(pm: PackageManager, pkg: String, isSystem: Boolean): String {
        val installer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(pkg).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(pkg)
            }
        }.getOrNull()
        return when {
            installer == "com.android.vending" -> "Google Play Store"
            installer == "com.sec.android.app.samsungapps" -> "Galaxy Store"
            installer == "com.amazon.venezia" -> "Amazon Appstore"
            installer != null -> "Installer: $installer"
            isSystem -> "Pre-installed System"
            else -> "Sideloaded / Direct Install"
        }
    }

    private fun extractCertSha256(info: PackageInfo): String {
        return runCatching {
            val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                if (info.signingInfo?.hasMultipleSigners() == true) info.signingInfo?.apkContentsSigners
                else info.signingInfo?.signingCertificateHistory
            } else {
                @Suppress("DEPRECATION")
                info.signatures
            }
            val raw = sigs?.firstOrNull()?.toByteArray() ?: return "Unavailable"
            crypto.computeSha256(raw)
        }.getOrDefault("Unavailable")
    }

    companion object {
        val SENSITIVE_SENSOR_CATEGORIES: Set<PrivacyCategory> = setOf(
            PrivacyCategory.CAMERA,
            PrivacyCategory.MICROPHONE,
            PrivacyCategory.LOCATION,
            PrivacyCategory.BACKGROUND_LOCATION
        )

        fun filterSensitiveApps(
            apps: List<InstalledAppSecurityInfo>,
            requiredCategory: PrivacyCategory? = null
        ): List<InstalledAppSecurityInfo> {
            return apps.filter { app ->
                when (requiredCategory) {
                    null -> app.privacyCategories.any { it in SENSITIVE_SENSOR_CATEGORIES }
                    PrivacyCategory.LOCATION -> PrivacyCategory.LOCATION in app.privacyCategories ||
                        PrivacyCategory.BACKGROUND_LOCATION in app.privacyCategories
                    else -> requiredCategory in app.privacyCategories
                }
            }
        }
    }
}
