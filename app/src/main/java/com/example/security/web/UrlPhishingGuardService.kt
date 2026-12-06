package com.example.security.web

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.example.SentinelGuardApplication
import com.example.data.local.SecurityAlertEntity
import com.example.data.local.SecurityLogEntity
import com.example.security.logs.ThreatOriginAndLogAggregator
import com.example.security.realtime.SecurityNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class IncomingUrlEvent(
    val id: Long = System.currentTimeMillis(),
    val url: String,
    val source: String,
    val analysis: UrlAnalysisResult,
    val scannedAt: Long = System.currentTimeMillis()
)

data class UrlGuardState(
    val isServiceRunning: Boolean = false,
    val totalScannedCount: Int = 0,
    val totalBlockedCount: Int = 0,
    val activeWarningEvent: IncomingUrlEvent? = null,
    val safeReadyUrl: String? = null,
    val recentEvents: List<IncomingUrlEvent> = emptyList()
)

/**
 * Real-time incoming URL phishing scanning service.
 * Inspects incoming HTTP/HTTPS links (from Android link intents, Share Sheet, or in-app access attempts)
 * against Protiron's phishing signature database & heuristics, logs alerts, and emits a live warning
 * dialog state whenever a user attempts to access a malicious or suspicious site.
 */
class UrlPhishingGuardService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                _state.value = _state.value.copy(isServiceRunning = false)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SCAN_URL -> {
                val url = intent.getStringExtra(EXTRA_URL).orEmpty()
                val source = intent.getStringExtra(EXTRA_SOURCE) ?: "Incoming Link"
                _state.value = _state.value.copy(isServiceRunning = true)
                if (url.isNotBlank()) {
                    serviceScope.launch {
                        scanAndDispatch(applicationContext, url, source)
                    }
                }
            }
            else -> {
                _state.value = _state.value.copy(isServiceRunning = true)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        _state.value = _state.value.copy(isServiceRunning = false)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.security.web.ACTION_START_URL_GUARD"
        const val ACTION_STOP = "com.example.security.web.ACTION_STOP_URL_GUARD"
        const val ACTION_SCAN_URL = "com.example.security.web.ACTION_SCAN_INCOMING_URL"
        const val EXTRA_URL = "extra_incoming_url"
        const val EXTRA_SOURCE = "extra_incoming_source"

        private val _state = MutableStateFlow(UrlGuardState())
        val state: StateFlow<UrlGuardState> = _state.asStateFlow()

        fun startService(context: Context) {
            val intent = Intent(context, UrlPhishingGuardService::class.java).apply {
                action = ACTION_START
            }
            runCatching { context.startService(intent) }
            _state.value = _state.value.copy(isServiceRunning = true)
        }

        fun stopService(context: Context) {
            val intent = Intent(context, UrlPhishingGuardService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
            _state.value = _state.value.copy(isServiceRunning = false)
        }

        fun submitIncomingUrl(context: Context, url: String, source: String = "Incoming Link") {
            val intent = Intent(context, UrlPhishingGuardService::class.java).apply {
                action = ACTION_SCAN_URL
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_SOURCE, source)
            }
            runCatching { context.startService(intent) }.onFailure {
                // Fallback direct coroutine scan if background service start is throttled
                CoroutineScope(Dispatchers.IO).launch {
                    scanAndDispatch(context.applicationContext, url, source)
                }
            }
        }

        fun dismissWarning() {
            _state.value = _state.value.copy(activeWarningEvent = null)
        }

        fun consumeSafeUrl() {
            _state.value = _state.value.copy(safeReadyUrl = null)
        }

        fun shouldTriggerBlockingWarning(result: UrlAnalysisResult): Boolean {
            return result.verdict == VerdictLevel.DANGEROUS || result.verdict == VerdictLevel.SUSPICIOUS
        }

        suspend fun scanAndDispatch(
            context: Context,
            rawUrl: String,
            source: String
        ): IncomingUrlEvent? {
            val app = context.applicationContext as? SentinelGuardApplication ?: return null
            val analysis = app.webAndScamAnalyzer.analyzeUrl(rawUrl, checkOnlineDns = true)
            val isMalicious = shouldTriggerBlockingWarning(analysis)
            val event = IncomingUrlEvent(
                url = analysis.normalizedUrl.ifBlank { rawUrl },
                source = source,
                analysis = analysis
            )

            val prev = _state.value
            _state.value = prev.copy(
                isServiceRunning = true,
                totalScannedCount = prev.totalScannedCount + 1,
                totalBlockedCount = prev.totalBlockedCount + if (isMalicious) 1 else 0,
                activeWarningEvent = if (isMalicious) event else prev.activeWarningEvent,
                safeReadyUrl = if (!isMalicious) event.url else null,
                recentEvents = (listOf(event) + prev.recentEvents).take(15)
            )

            if (isMalicious) {
                runCatching {
                    val hostOrUrl = analysis.host.ifBlank { rawUrl.take(48) }
                    val originHub = ThreatOriginAndLogAggregator.inferOriginHub(
                        indicator = hostOrUrl,
                        category = analysis.category,
                        reason = analysis.reasons.firstOrNull().orEmpty()
                    )
                    app.database.securityDao().insertSecurityAlert(
                        SecurityAlertEntity(
                            title = "Phishing Site Blocked: ${analysis.host.ifBlank { rawUrl.take(36) }}",
                            message = "${analysis.category} (Risk ${analysis.riskScore}/100) — ${analysis.reasons.firstOrNull().orEmpty()}",
                            severity = if (analysis.verdict == VerdictLevel.DANGEROUS) "CRITICAL" else "WARNING",
                            module = "Real-Time URL Phishing Guard"
                        )
                    )
                    app.database.securityDao().insertSecurityLog(
                        SecurityLogEntity(
                            eventType = "BLOCKED_WEBSITE",
                            title = "Blocked ${analysis.category}: $hostOrUrl",
                            target = analysis.normalizedUrl.ifBlank { rawUrl },
                            details = "Risk ${analysis.riskScore}/100 ($source) — ${analysis.reasons.firstOrNull().orEmpty()}",
                            severity = if (analysis.verdict == VerdictLevel.DANGEROUS) "CRITICAL" else "WARNING",
                            originCountryCode = originHub.code,
                            originRegionName = originHub.regionName
                        )
                    )
                }
                val settings = runCatching { app.settingsRepository.settingsFlow.first() }.getOrNull()
                if (settings?.notificationsEnabled == true) {
                    SecurityNotificationManager.postNetworkWarningNotification(
                        context = context,
                        title = "Malicious URL Blocked (${analysis.category})",
                        message = "Blocked access to ${analysis.host.ifBlank { rawUrl }} (Risk ${analysis.riskScore}/100)."
                    )
                }
            }
            return event
        }
    }
}
