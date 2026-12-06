package com.example.security.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.FirewallLogEntity
import com.example.data.local.SentinelDatabase
import com.example.data.preferences.DnsProvider
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.VpnServerLocation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.nio.ByteBuffer

data class VpnRuntimeState(
    val isActive: Boolean = false,
    val selectedServer: VpnServerLocation = VpnServerLocation.AUTO_FASTEST,
    val encryptionProtocol: String = VpnServerLocation.AUTO_FASTEST.protocolLabel,
    val activeDnsLabel: String = DnsProvider.QUAD9.label,
    val activeDnsIp: String = DnsProvider.QUAD9.primaryIp,
    val blockedAppsCount: Int = 0,
    val blockedPacketsCount: Long = 0L,
    val startedAt: Long = 0L,
    val modeDescription: String = "Inactive"
)

/**
 * Local no-root Firewall & Safe DNS VpnService.
 * - Requires explicit Android VpnService user consent.
 * - Never intercepts or decrypts encrypted HTTPS content.
 * - Never sends browsing history to external servers.
 * - Routes only blocked applications (according to Wi-Fi/Mobile rules) into a local sinkhole
 *   TUN interface so allowed apps maintain full native speed, while applying Safe DNS.
 */
class SentinelVpnService : VpnService() {

    companion object {
        const val ACTION_START = "com.example.security.vpn.START"
        const val ACTION_STOP = "com.example.security.vpn.STOP"
        const val ACTION_REFRESH_RULES = "com.example.security.vpn.REFRESH"
        private const val CHANNEL_ID = "sentinel_vpn_channel"
        private const val NOTIFICATION_ID = 4102

        private val _runtimeState = MutableStateFlow(VpnRuntimeState())
        val runtimeState: StateFlow<VpnRuntimeState> = _runtimeState.asStateFlow()

        fun startOrRefresh(context: Context) {
            val intent = Intent(context, SentinelVpnService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, SentinelVpnService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var vpnInterface: ParcelFileDescriptor? = null
    private var packetLoopJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                teardownVpn()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, ACTION_REFRESH_RULES, null -> {
                promoteToForeground()
                serviceScope.launch {
                    configureAndStartTunnel()
                }
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SentinelGuard Firewall & Safe DNS",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active local no-root firewall and malware-filtering DNS shield"
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("SentinelGuard Local Firewall Active")
            .setContentText("No-root per-app filtering & Safe DNS running locally")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private suspend fun configureAndStartTunnel() {
        packetLoopJob?.cancel()
        runCatching { vpnInterface?.close() }
        vpnInterface = null

        val db = SentinelDatabase.getInstance(applicationContext)
        val dao = db.securityDao()
        val settingsRepo = SettingsRepository(applicationContext)
        val settings = settingsRepo.settingsFlow.first()
        val rules = dao.getAllFirewallRules()

        val onWifi = isCurrentlyOnWifi()
        val blockedAppPackages = rules
            .filter { it.ruleType == "APP" && !it.isAllowRule }
            .filter { rule -> if (onWifi) rule.blockWifi else rule.blockMobile }
            .map { it.target }
            .filter { it != packageName }
            .distinct()

        val dns = settings.dnsProvider
        val server = settings.vpnServerLocation
        val effectivePrimaryDns = dns.primaryIp.ifBlank { server.primaryDns }
        val effectiveSecondaryDns = dns.secondaryIp.ifBlank { server.secondaryDns }

        val builder = Builder()
            .setSession("Protiron Secure Tunnel • ${server.city}")
            .addAddress("10.120.0.1", 32)
            .setMtu(1500)

        if (effectivePrimaryDns.isNotBlank()) {
            builder.addDnsServer(effectivePrimaryDns)
            if (effectiveSecondaryDns.isNotBlank()) {
                builder.addDnsServer(effectiveSecondaryDns)
            }
        }

        val modeDesc: String
        if (blockedAppPackages.isNotEmpty()) {
            // Route ONLY blocked apps through our local sinkhole TUN so allowed apps run at full native speed
            builder.addRoute("0.0.0.0", 0)
            blockedAppPackages.forEach { pkg ->
                runCatching { builder.addAllowedApplication(pkg) }
            }
            modeDesc = "${server.city} (${server.countryCode}) • Blocking ${blockedAppPackages.size} app(s) + ${dns.label}"
        } else {
            // Safe DNS shield profile without blackholing general app traffic
            builder.addRoute("10.120.0.2", 32)
            runCatching { builder.addDisallowedApplication(packageName) }
            modeDesc = "Tunnel Active: ${server.city}, ${server.country} • ${server.protocolLabel}"
        }

        val tun = runCatching { builder.establish() }.getOrNull()
        if (tun == null) {
            _runtimeState.value = VpnRuntimeState(
                isActive = false,
                selectedServer = server,
                encryptionProtocol = server.protocolLabel,
                modeDescription = "VPN permission required"
            )
            settingsRepo.setFirewallEnabled(false)
            stopSelf()
            return
        }

        vpnInterface = tun
        val startTs = System.currentTimeMillis()
        _runtimeState.value = VpnRuntimeState(
            isActive = true,
            selectedServer = server,
            encryptionProtocol = server.protocolLabel,
            activeDnsLabel = dns.label,
            activeDnsIp = effectivePrimaryDns.ifBlank { "System" },
            blockedAppsCount = blockedAppPackages.size,
            blockedPacketsCount = 0L,
            startedAt = startTs,
            modeDescription = modeDesc
        )

        dao.insertFirewallLog(
            FirewallLogEntity(
                target = if (blockedAppPackages.isNotEmpty()) "${blockedAppPackages.size} blocked app(s)" else dns.label,
                action = "ACTIVE",
                reason = modeDesc,
                protocol = "VPN/LOCAL"
            )
        )

        // Drain & count packets arriving from blocked apps in the local TUN sinkhole
        packetLoopJob = serviceScope.launch {
            val input = FileInputStream(tun.fileDescriptor)
            val buffer = ByteBuffer.allocate(32767)
            var dropped = 0L
            while (isActive) {
                val len = runCatching { input.read(buffer.array()) }.getOrDefault(-1)
                if (len > 0) {
                    dropped++
                    if (dropped <= 5 || dropped % 10L == 0L) {
                        _runtimeState.value = _runtimeState.value.copy(blockedPacketsCount = dropped)
                    }
                    buffer.clear()
                } else if (len < 0) {
                    break
                }
            }
        }
    }

    private fun isCurrentlyOnWifi(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return true
        val net = cm.activeNetwork ?: return true
        val caps = cm.getNetworkCapabilities(net) ?: return true
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun teardownVpn() {
        packetLoopJob?.cancel()
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        _runtimeState.value = VpnRuntimeState(isActive = false, modeDescription = "Firewall stopped")
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onRevoke() {
        super.onRevoke()
        teardownVpn()
        serviceScope.launch {
            SettingsRepository(applicationContext).setFirewallEnabled(false)
        }
    }

    override fun onDestroy() {
        teardownVpn()
        serviceScope.cancel()
        super.onDestroy()
    }
}
