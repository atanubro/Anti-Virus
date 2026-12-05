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
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.SentinelGuardApplication
import com.example.data.local.SecurityAlertEntity
import com.example.data.preferences.ScanSchedule
import com.example.security.scanner.ScanMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

object SecurityNotificationManager {
    const val CHANNEL_THREATS = "sentinel_threats"
    const val CHANNEL_NETWORK = "sentinel_network"
    const val CHANNEL_SCANS = "sentinel_scans"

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
                NotificationChannel(CHANNEL_SCANS, "Scheduled Scans & Updates", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Scheduled scan completion and signature database updates"
                }
            )
        }
    }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        message: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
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
                            message = top.detectionReason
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
 * Battery-efficient scheduled background scan worker via WorkManager.
 */
class ScheduledScanWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SentinelGuardApplication ?: return Result.success()
        val settings = app.settingsRepository.settingsFlow.first()
        if (settings.scanSchedule == ScanSchedule.OFF) return Result.success()

        if (settings.autoUpdateDbEnabled) {
            runCatching { app.threatIntelManager.checkAndApplyUpdates() }
        }

        val record = app.scannerEngine.runScan(ScanMode.QUICK, settings.scanSensitivity)
        if (settings.notificationsEnabled) {
            val channel = if (record.confirmedThreats > 0) SecurityNotificationManager.CHANNEL_THREATS else SecurityNotificationManager.CHANNEL_SCANS
            SecurityNotificationManager.postNotification(
                context = applicationContext,
                channelId = channel,
                notificationId = 5001,
                title = if (record.confirmedThreats > 0) "Scheduled Scan Found Threats" else "Scheduled Security Scan Complete",
                message = record.summary
            )
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "sentinel_scheduled_scan"

        fun applySchedule(context: Context, schedule: ScanSchedule) {
            val wm = WorkManager.getInstance(context)
            when (schedule) {
                ScanSchedule.OFF -> wm.cancelUniqueWork(UNIQUE_WORK_NAME)
                ScanSchedule.DAILY, ScanSchedule.WEEKLY -> {
                    val repeatHours = if (schedule == ScanSchedule.DAILY) 24L else 168L
                    val constraints = Constraints.Builder()
                        .setRequiresBatteryNotLow(true)
                        .build()
                    val req = PeriodicWorkRequestBuilder<ScheduledScanWorker>(repeatHours, TimeUnit.HOURS)
                        .setConstraints(constraints)
                        .build()
                    wm.enqueueUniquePeriodicWork(
                        UNIQUE_WORK_NAME,
                        ExistingPeriodicWorkPolicy.UPDATE,
                        req
                    )
                }
            }
        }
    }
}
