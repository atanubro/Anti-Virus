package com.example.security.realtime

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.SentinelGuardApplication
import com.example.data.local.ScanRecordEntity
import com.example.data.local.SecurityAlertEntity
import com.example.data.preferences.ScanSchedule
import com.example.security.scanner.ScanMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

object SecurityNotificationManager {
    const val CHANNEL_THREATS = "sentinel_threats"
    const val CHANNEL_NETWORK = "sentinel_network"
    const val CHANNEL_SCANS = "protiron_scan_updates"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_THREATS, "Threat & Malware Alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Immediate alerts for confirmed malware, suspicious APKs, and ransomware indicators"
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_NETWORK, "Wi-Fi & Network Security", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Unsafe Wi-Fi and phishing/network warnings"
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_SCANS, "Background Scans & Results", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Notifications when scheduled or manual security scans complete"
                }
            )
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    fun postScanResultNotification(
        context: Context,
        record: ScanRecordEntity,
        isBackgroundScan: Boolean
    ) {
        val hasThreat = record.confirmedThreats > 0
        val hasSuspicious = record.suspiciousCount > 0
        val channel = if (hasThreat || hasSuspicious) CHANNEL_THREATS else CHANNEL_SCANS
        val title = when {
            hasThreat -> "Protiron Threat Alert: ${record.confirmedThreats} Threat(s) Found"
            hasSuspicious -> "Protiron Warning: ${record.suspiciousCount} Suspicious Item(s)"
            isBackgroundScan -> "Background Security Scan Complete"
            else -> "Security Scan Complete — Device Clean"
        }
        val body = when {
            hasThreat -> "Detected ${record.threatTypes}. ${record.summary}"
            hasSuspicious -> "Flagged ${record.threatTypes}. ${record.summary}"
            else -> "Checked ${record.itemsScanned} items with 0 threats detected."
        }
        val priority = if (hasThreat || hasSuspicious) {
            NotificationCompat.PRIORITY_HIGH
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        }
        postNotification(
            context = context,
            channelId = channel,
            notificationId = if (hasThreat) 5002 else 5001,
            title = title,
            message = body,
            priority = priority
        )
    }

    fun postNetworkWarningNotification(
        context: Context,
        title: String,
        message: String
    ) {
        postNotification(
            context = context,
            channelId = CHANNEL_NETWORK,
            notificationId = 5101,
            title = title,
            message = message,
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        message: String,
        priority: Int = NotificationCompat.PRIORITY_DEFAULT
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val openIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notificationId, notification) }
    }
}

/**
 * Monitors newly installed or updated packages when Real-Time Shield is active.
 */
class PackageChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_PACKAGE_ADDED && action != Intent.ACTION_PACKAGE_REPLACED) return
        val pkgName = intent.data?.schemeSpecificPart ?: return
        if (pkgName == context.packageName) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? SentinelGuardApplication ?: return@launch
                val settings = app.settingsRepository.settingsFlow.first()
                if (!settings.realTimeProtectionEnabled) return@launch

                val findings = app.scannerEngine.scanSinglePackage(pkgName)
                if (findings.isNotEmpty()) {
                    app.database.securityDao().insertThreats(findings)
                    val top = findings.first()
                    app.database.securityDao().insertSecurityAlert(
                        SecurityAlertEntity(
                            title = "Real-Time Shield Alert: $pkgName",
                            message = "${top.name} — ${top.detectionReason}",
                            severity = if (top.classification == "CONFIRMED_THREAT") "CRITICAL" else "WARNING",
                            module = "Real-Time Shield"
                        )
                    )
                    if (settings.notificationsEnabled) {
                        SecurityNotificationManager.postNotification(
                            context = context,
                            channelId = SecurityNotificationManager.CHANNEL_THREATS,
                            notificationId = pkgName.hashCode(),
                            title = "Suspicious App Installed: ${top.name}",
                            message = top.detectionReason,
                            priority = NotificationCompat.PRIORITY_HIGH
                        )
                    }
                } else {
                    app.database.securityDao().insertSecurityAlert(
                        SecurityAlertEntity(
                            title = "App Verified Clean",
                            message = "Real-Time Shield scanned '$pkgName' after install/update with 0 threats found.",
                            severity = "INFO",
                            module = "Real-Time Shield"
                        )
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * Battery-efficient scheduled background security scan worker powered by WorkManager.
 * Runs periodic security scans (Every 12h / Daily / Weekly) or on-demand background scans
 * and notifies the user when a scan completes or when any threat is detected.
 */
class ScheduledScanWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SentinelGuardApplication ?: return Result.success()
        val settings = app.settingsRepository.settingsFlow.first()
        val isManualTrigger = inputData.getBoolean(KEY_MANUAL_TRIGGER, false)
        if (!isManualTrigger && settings.scanSchedule == ScanSchedule.OFF) return Result.success()

        if (settings.autoUpdateDbEnabled) {
            runCatching { app.threatIntelManager.checkAndApplyUpdates() }
        }

        val requestedModeName = inputData.getString(KEY_SCAN_MODE) ?: settings.scheduledScanMode
        val mode = runCatching { ScanMode.valueOf(requestedModeName) }.getOrDefault(ScanMode.QUICK)
        val record = app.scannerEngine.runScan(mode, settings.scanSensitivity)

        app.database.securityDao().insertSecurityAlert(
            SecurityAlertEntity(
                title = when {
                    record.confirmedThreats > 0 ->
                        if (isManualTrigger) "Manual Background Scan Found ${record.confirmedThreats} Threat(s)"
                        else "Scheduled Scan Found ${record.confirmedThreats} Threat(s)"
                    isManualTrigger -> "Manual Background Scan Complete"
                    else -> "Scheduled Background Scan Complete"
                },
                message = record.summary,
                severity = when {
                    record.confirmedThreats > 0 -> "CRITICAL"
                    record.suspiciousCount > 0 -> "WARNING"
                    else -> "INFO"
                },
                module = if (isManualTrigger) "Manual WorkManager Scan" else "Scheduled WorkManager Scan"
            )
        )

        if (settings.notificationsEnabled) {
            SecurityNotificationManager.postScanResultNotification(
                context = applicationContext,
                record = record,
                isBackgroundScan = true
            )
        }
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "sentinel_scheduled_scan"
        const val ONE_TIME_WORK_NAME = "sentinel_immediate_background_scan"
        private const val KEY_MANUAL_TRIGGER = "manual_trigger"
        private const val KEY_SCAN_MODE = "scan_mode"

        fun applySchedule(
            context: Context,
            schedule: ScanSchedule,
            customIntervalHours: Int = 48,
            requiresCharging: Boolean = false,
            requiresUnmeteredWifi: Boolean = false
        ) {
            val wm = WorkManager.getInstance(context)
            val repeatHours = schedule.resolveIntervalHours(customIntervalHours)
            if (schedule == ScanSchedule.OFF || repeatHours <= 0L) {
                wm.cancelUniqueWork(UNIQUE_WORK_NAME)
                return
            }

            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .setRequiresCharging(requiresCharging)
                .setRequiredNetworkType(
                    if (requiresUnmeteredWifi) NetworkType.UNMETERED else NetworkType.NOT_REQUIRED
                )
                .build()

            val flexMinutes = (repeatHours * 10L).coerceIn(15L, 60L)
            val req = PeriodicWorkRequestBuilder<ScheduledScanWorker>(
                repeatHours,
                TimeUnit.HOURS,
                flexMinutes,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .addTag(UNIQUE_WORK_NAME)
                .build()

            wm.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                req
            )
        }

        fun enqueueImmediateBackgroundScan(
            context: Context,
            scanMode: ScanMode = ScanMode.QUICK
        ) {
            val wm = WorkManager.getInstance(context)
            val input = Data.Builder()
                .putBoolean(KEY_MANUAL_TRIGGER, true)
                .putString(KEY_SCAN_MODE, scanMode.name)
                .build()
            val req = OneTimeWorkRequestBuilder<ScheduledScanWorker>()
                .setInputData(input)
                .addTag(ONE_TIME_WORK_NAME)
                .build()
            wm.enqueueUniqueWork(
                ONE_TIME_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }

        fun observeScheduledWorkInfo(context: Context): Flow<WorkInfo?> {
            return WorkManager.getInstance(context)
                .getWorkInfosForUniqueWorkFlow(UNIQUE_WORK_NAME)
                .map { infos -> infos.firstOrNull() }
        }

        fun observeManualWorkInfo(context: Context): Flow<WorkInfo?> {
            return WorkManager.getInstance(context)
                .getWorkInfosForUniqueWorkFlow(ONE_TIME_WORK_NAME)
                .map { infos -> infos.firstOrNull() }
        }
    }
}
