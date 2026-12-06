package com.example.security.wifi

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.TrafficStats
import com.example.data.local.SecurityAlertEntity
import com.example.data.local.SecurityDao
import com.example.data.preferences.SettingsRepository
import com.example.security.realtime.SecurityNotificationManager
import com.example.security.vpn.SentinelVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class NetworkTrafficSample(
    val timestampMs: Long,
    val downloadBytesPerSec: Long,
    val uploadBytesPerSec: Long
)

enum class NetworkWarningSeverity { CAUTION, HIGH_RISK }

data class NetworkSafetyAlert(
    val networkKey: String,
    val ssid: String,
    val severity: NetworkWarningSeverity,
    val title: String,
    val message: String,
    val reasons: List<String>,
    val detectedAt: Long = System.currentTimeMillis()
)

data class NetworkMonitorState(
    val isMonitoring: Boolean = false,
    val downloadBytesPerSec: Long = 0L,
    val uploadBytesPerSec: Long = 0L,
    val sessionRxBytes: Long = 0L,
    val sessionTxBytes: Long = 0L,
    val peakDownloadBytesPerSec: Long = 0L,
    val samples: List<NetworkTrafficSample> = emptyList(),
    val latestReport: WifiSecurityReport? = null,
    val activeWarning: NetworkSafetyAlert? = null
)

/**
 * Real-time network traffic & Wi-Fi safety monitor backed by Android ConnectivityManager.NetworkCallback
 * and TrafficStats. Detects insecure or public Wi-Fi networks immediately on connection/change,
 * warns the user in-app & via notification, and recommends enabling VPN or disconnecting.
 */
class RealTimeNetworkMonitor(
    private val context: Context,
    private val wifiAnalyzer: WifiSecurityAnalyzer,
    private val dao: SecurityDao,
    private val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(NetworkMonitorState())
    val state: StateFlow<NetworkMonitorState> = _state.asStateFlow()

    private var callbackRegistered = false
    private var trafficSamplerJob: Job? = null
    private var dismissedNetworkKey: String? = null
    private var lastNotifiedNetworkKey: String? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            triggerNetworkAudit()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            triggerNetworkAudit()
        }

        override fun onLost(network: Network) {
            triggerNetworkAudit()
        }
    }

    fun startMonitoring() {
        if (callbackRegistered) return
        val cm = context.getSystemService(ConnectivityManager::class.java)
        runCatching {
            cm?.registerDefaultNetworkCallback(networkCallback)
            callbackRegistered = true
        }
        _state.value = _state.value.copy(isMonitoring = true)
        startTrafficSampler()
        triggerNetworkAudit()
    }

    fun stopMonitoring() {
        if (callbackRegistered) {
            val cm = context.getSystemService(ConnectivityManager::class.java)
            runCatching { cm?.unregisterNetworkCallback(networkCallback) }
            callbackRegistered = false
        }
        trafficSamplerJob?.cancel()
        trafficSamplerJob = null
        _state.value = _state.value.copy(isMonitoring = false)
    }

    fun refreshNow() {
        triggerNetworkAudit()
    }

    fun dismissCurrentWarning() {
        val key = _state.value.activeWarning?.networkKey
        if (key != null) {
            dismissedNetworkKey = key
        }
        _state.value = _state.value.copy(activeWarning = null)
    }

    private fun startTrafficSampler() {
        trafficSamplerJob?.cancel()
        trafficSamplerJob = scope.launch {
            var prevRx = safeTrafficBytes { TrafficStats.getTotalRxBytes() }
            var prevTx = safeTrafficBytes { TrafficStats.getTotalTxBytes() }
            var prevTime = System.currentTimeMillis()
            val startRx = prevRx
            val startTx = prevTx

            while (isActive) {
                delay(1500L)
                val now = System.currentTimeMillis()
                val curRx = safeTrafficBytes { TrafficStats.getTotalRxBytes() }
                val curTx = safeTrafficBytes { TrafficStats.getTotalTxBytes() }
                val elapsedMs = (now - prevTime).coerceAtLeast(250L)

                val rxDelta = (curRx - prevRx).coerceAtLeast(0L)
                val txDelta = (curTx - prevTx).coerceAtLeast(0L)
                val dlBps = (rxDelta * 1000L) / elapsedMs
                val ulBps = (txDelta * 1000L) / elapsedMs

                val sample = NetworkTrafficSample(
                    timestampMs = now,
                    downloadBytesPerSec = dlBps,
                    uploadBytesPerSec = ulBps
                )
                val current = _state.value
                val updatedHistory = (current.samples + sample).takeLast(24)

                _state.value = current.copy(
                    downloadBytesPerSec = dlBps,
                    uploadBytesPerSec = ulBps,
                    sessionRxBytes = (curRx - startRx).coerceAtLeast(0L),
                    sessionTxBytes = (curTx - startTx).coerceAtLeast(0L),
                    peakDownloadBytesPerSec = maxOf(current.peakDownloadBytesPerSec, dlBps),
                    samples = updatedHistory
                )

                prevRx = curRx
                prevTx = curTx
                prevTime = now
            }
        }
    }

    private fun triggerNetworkAudit() {
        scope.launch {
            val report = wifiAnalyzer.analyzeCurrentNetwork()
            val vpnActive = SentinelVpnService.runtimeState.value.isActive ||
                report.transportType.contains("VPN", ignoreCase = true)
            val evaluated = evaluateNetworkSafety(report, vpnActive)

            val visibleWarning = if (evaluated != null && evaluated.networkKey == dismissedNetworkKey) {
                null
            } else {
                evaluated
            }

            _state.value = _state.value.copy(
                latestReport = report,
                activeWarning = visibleWarning
            )

            if (evaluated != null && evaluated.networkKey != lastNotifiedNetworkKey) {
                lastNotifiedNetworkKey = evaluated.networkKey
                val settings = runCatching { settingsRepository.settingsFlow.first() }.getOrNull()
                runCatching {
                    dao.insertSecurityAlert(
                        SecurityAlertEntity(
                            title = evaluated.title,
                            message = evaluated.message,
                            severity = if (evaluated.severity == NetworkWarningSeverity.HIGH_RISK) "CRITICAL" else "WARNING",
                            module = "Network Traffic Monitor"
                        )
                    )
                }
                if (settings?.notificationsEnabled == true) {
                    SecurityNotificationManager.postNetworkWarningNotification(
                        context = context,
                        title = evaluated.title,
                        message = evaluated.message
                    )
                }
            }
        }
    }

    private inline fun safeTrafficBytes(provider: () -> Long): Long {
        val raw = runCatching { provider() }.getOrDefault(TrafficStats.UNSUPPORTED.toLong())
        return if (raw == TrafficStats.UNSUPPORTED.toLong() || raw < 0L) 0L else raw
    }

    companion object {
        private val PUBLIC_SSID_KEYWORDS = listOf(
            "free", "public", "guest", "airport", "hotel", "cafe",
            "coffee", "starbucks", "mall", "station", "metro", "lounge", "hotspot"
        )

        /**
         * Pure deterministic evaluator that inspects a WifiSecurityReport + VPN state
         * and produces an actionable safety warning if connected to an insecure or public Wi-Fi.
         */
        fun evaluateNetworkSafety(
            report: WifiSecurityReport,
            vpnActive: Boolean
        ): NetworkSafetyAlert? {
            if (!report.isConnected) return null
            val isWifi = report.transportType.contains("Wi-Fi", ignoreCase = true)
            if (!isWifi) return null

            val isOpenOrWep = report.securityProtocol.startsWith("OPEN", ignoreCase = true) ||
                report.securityProtocol.startsWith("WEP", ignoreCase = true)
            val isPublicName = PUBLIC_SSID_KEYWORDS.any { kw ->
                report.ssid.contains(kw, ignoreCase = true)
            }
            val reasons = mutableListOf<String>()

            if (isOpenOrWep) {
                reasons.add("Unencrypted or weak Wi-Fi security (${report.securityProtocol})")
            }
            if (report.hasCaptivePortal) {
                reasons.add("Public captive portal sign-in network detected")
            }
            if (isPublicName) {
                reasons.add("Public hotspot network name (${report.ssid})")
            }
            if (!report.httpsTlsVerified) {
                reasons.add("HTTPS TLS check failed (${report.httpsDetails})")
            }
            if (report.riskLevel == WifiRiskLevel.HIGH_RISK && reasons.isEmpty()) {
                reasons.addAll(report.warnings.take(2))
            }

            if (reasons.isEmpty()) return null
            // If user already enabled VPN and the only concern was a public hotspot name, soften/clear
            if (vpnActive && !isOpenOrWep && report.httpsTlsVerified && report.riskLevel != WifiRiskLevel.HIGH_RISK) {
                return null
            }

            val highRisk = isOpenOrWep || !report.httpsTlsVerified || report.riskLevel == WifiRiskLevel.HIGH_RISK
            val severity = if (highRisk) NetworkWarningSeverity.HIGH_RISK else NetworkWarningSeverity.CAUTION
            val title = if (isOpenOrWep) {
                "Insecure Wi-Fi Detected: ${report.ssid}"
            } else {
                "Public Wi-Fi Warning: ${report.ssid}"
            }
            val message = if (vpnActive) {
                "Connected to an unsafe Wi-Fi (${report.securityProtocol}). Keep VPN active or disconnect for maximum safety."
            } else {
                "Your traffic on '${report.ssid}' may be exposed. Enable Protiron VPN protection or disconnect from this Wi-Fi."
            }

            return NetworkSafetyAlert(
                networkKey = "${report.ssid}|${report.securityProtocol}|${report.hasCaptivePortal}|${report.httpsTlsVerified}",
                ssid = report.ssid,
                severity = severity,
                title = title,
                message = message,
                reasons = reasons
            )
        }

        fun formatTransferRate(bytesPerSec: Long): String {
            return when {
                bytesPerSec >= 1024L * 1024L -> "${"%.1f".format(bytesPerSec / (1024.0 * 1024.0))} MB/s"
                bytesPerSec >= 1024L -> "${"%.1f".format(bytesPerSec / 1024.0)} KB/s"
                else -> "$bytesPerSec B/s"
            }
        }

        fun formatTotalBytes(bytes: Long): String {
            return when {
                bytes >= 1024L * 1024L * 1024L -> "${"%.2f".format(bytes / (1024.0 * 1024.0 * 1024.0))} GB"
                bytes >= 1024L * 1024L -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
                bytes >= 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
                else -> "$bytes B"
            }
        }
    }
}
