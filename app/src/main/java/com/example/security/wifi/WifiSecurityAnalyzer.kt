package com.example.security.wifi

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

enum class WifiRiskLevel { SECURE, CAUTION, HIGH_RISK, DISCONNECTED }

data class WifiSecurityReport(
    val isConnected: Boolean,
    val transportType: String,
    val ssid: String,
    val securityProtocol: String,
    val ipAddress: String,
    val gateway: String,
    val dnsServers: List<String>,
    val linkSpeedMbps: Int,
    val hasCaptivePortal: Boolean,
    val isValidatedInternet: Boolean,
    val isMetered: Boolean,
    val httpsTlsVerified: Boolean,
    val httpsDetails: String,
    val riskLevel: WifiRiskLevel,
    val score: Int,
    val warnings: List<String>,
    val recommendations: List<String>
)

/**
 * Genuine Wi-Fi & active network security scanner using Android ConnectivityManager,
 * LinkProperties, WifiManager, and live TLS HTTPS connectivity validation.
 * Performs passive read-only inspection of the connected network without intrusive scanning.
 */
class WifiSecurityAnalyzer(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun analyzeCurrentNetwork(): WifiSecurityReport = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }

        if (activeNetwork == null || caps == null) {
            return@withContext WifiSecurityReport(
                isConnected = false,
                transportType = "Offline",
                ssid = "Not connected",
                securityProtocol = "N/A",
                ipAddress = "—",
                gateway = "—",
                dnsServers = emptyList(),
                linkSpeedMbps = 0,
                hasCaptivePortal = false,
                isValidatedInternet = false,
                isMetered = false,
                httpsTlsVerified = false,
                httpsDetails = "Device is offline; offline antivirus & audit tools remain active.",
                riskLevel = WifiRiskLevel.DISCONNECTED,
                score = 100,
                warnings = listOf("No active network connection."),
                recommendations = listOf("Connect to a trusted WPA2/WPA3 Wi-Fi or mobile network to check online security.")
            )
        }

        val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val isCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        val isVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        val transport = buildList {
            if (isWifi) add("Wi-Fi")
            if (isCellular) add("Mobile Data")
            if (isVpn) add("VPN")
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) add("Ethernet")
        }.joinToString(" + ").ifBlank { "Network" }

        val hasLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        var ssid = if (isWifi) {
            if (hasLocation) "Connected Wi-Fi" else "Hidden (Location permission optional)"
        } else {
            transport
        }
        var securityProtocol = if (isWifi) "Unknown / Restricted by OS" else "Carrier Encrypted"
        var linkSpeed = 0

        if (isWifi) {
            val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && caps.transportInfo is WifiInfo) {
                caps.transportInfo as? WifiInfo
            } else {
                @Suppress("DEPRECATION")
                context.applicationContext.getSystemService(WifiManager::class.java)?.connectionInfo
            }
            if (wifiInfo != null) {
                val rawSsid = wifiInfo.ssid?.trim('"')
                if (!rawSsid.isNullOrBlank() && rawSsid != "<unknown ssid>") {
                    ssid = rawSsid
                }
                linkSpeed = wifiInfo.linkSpeed.coerceAtLeast(0)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    securityProtocol = when (wifiInfo.currentSecurityType) {
                        WifiInfo.SECURITY_TYPE_OPEN -> "OPEN (Unencrypted)"
                        WifiInfo.SECURITY_TYPE_WEP -> "WEP (Obsolete / Broken)"
                        WifiInfo.SECURITY_TYPE_PSK -> "WPA/WPA2-PSK"
                        WifiInfo.SECURITY_TYPE_SAE -> "WPA3-SAE (Strong)"
                        WifiInfo.SECURITY_TYPE_EAP -> "WPA2-Enterprise (EAP)"
                        WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE,
                        WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE_192_BIT -> "WPA3-Enterprise (Strong)"
                        WifiInfo.SECURITY_TYPE_OWE -> "Enhanced Open (OWE)"
                        else -> "WPA2/WPA3 (Standard)"
                    }
                }
            }
        }

        val dnsServers = linkProps?.dnsServers?.mapNotNull { it.hostAddress } ?: emptyList()
        val ipAddr = linkProps?.linkAddresses?.firstOrNull { addr ->
            addr.address?.hostAddress?.contains(':') == false
        }?.address?.hostAddress ?: linkProps?.linkAddresses?.firstOrNull()?.address?.hostAddress ?: "—"
        val gateway = linkProps?.routes?.firstOrNull { it.isDefaultRoute }?.gateway?.hostAddress ?: "—"

        val captivePortal = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

        // Perform live HTTPS TLS validation (no MITM check)
        val (httpsOk, httpsMsg) = verifyHttpsConnectivity()

        val warnings = mutableListOf<String>()
        val recs = mutableListOf<String>()
        var score = 100

        if (securityProtocol.startsWith("OPEN")) {
            score -= 45
            warnings.add("Open Wi-Fi detected: Traffic is unencrypted over the air and vulnerable to eavesdropping.")
            recs.add("Avoid banking or entering passwords on Open Wi-Fi; switch to mobile data or an encrypted VPN.")
        } else if (securityProtocol.startsWith("WEP")) {
            score -= 45
            warnings.add("Obsolete WEP encryption detected: Can be cracked in minutes.")
            recs.add("Disconnect or upgrade router security to WPA2-AES or WPA3.")
        }

        if (captivePortal) {
            score -= 20
            warnings.add("Captive portal network detected (typical of public hotels, airports, or cafes).")
            recs.add("Verify portal login URLs and avoid sensitive logins while on public captive portals.")
        }

        if (!httpsOk) {
            score -= 25
            warnings.add("HTTPS TLS connectivity validation failed ($httpsMsg). Potential captive block, offline gateway, or MitM interference.")
            recs.add("Check network sign-in or disconnect if certificate errors occur.")
        }

        if (dnsServers.isEmpty()) {
            score -= 10
            warnings.add("No DNS servers exposed in active LinkProperties.")
        } else {
            val trustedPublicDns = setOf("9.9.9.9", "149.112.112.112", "1.1.1.1", "1.1.1.2", "8.8.8.8", "8.8.4.4", "94.140.14.14")
            val hasUntrustedExternalDns = dnsServers.any { ip ->
                !ip.startsWith("192.168.") && !ip.startsWith("10.") && !ip.startsWith("172.") &&
                    !ip.contains(":") && ip !in trustedPublicDns
            }
            if (hasUntrustedExternalDns && isWifi) {
                score -= 10
                warnings.add("External non-standard DNS server detected (${dnsServers.joinToString()}). Verify against DNS hijacking.")
                recs.add("Enable SentinelGuard Safe DNS (Quad9 or Cloudflare Security) in Internet Security.")
            }
        }

        if (!validated) {
            score -= 10
            warnings.add("Android reports internet access is not yet validated on this network.")
        }

        if (recs.isEmpty()) {
            recs.add("Network passed encryption, DNS, and HTTPS TLS validation checks.")
            if (!isVpn) {
                recs.add("Optional: Enable SentinelGuard Safe DNS for domain-level phishing & malware filtering.")
            }
        }

        val clampedScore = score.coerceIn(0, 100)
        val riskLevel = when {
            clampedScore < 55 -> WifiRiskLevel.HIGH_RISK
            clampedScore < 85 -> WifiRiskLevel.CAUTION
            else -> WifiRiskLevel.SECURE
        }

        WifiSecurityReport(
            isConnected = true,
            transportType = transport,
            ssid = ssid,
            securityProtocol = securityProtocol,
            ipAddress = ipAddr,
            gateway = gateway,
            dnsServers = dnsServers,
            linkSpeedMbps = linkSpeed,
            hasCaptivePortal = captivePortal,
            isValidatedInternet = validated,
            isMetered = metered,
            httpsTlsVerified = httpsOk,
            httpsDetails = httpsMsg,
            riskLevel = riskLevel,
            score = clampedScore,
            warnings = warnings,
            recommendations = recs
        )
    }

    private fun verifyHttpsConnectivity(): Pair<Boolean, String> {
        return runCatching {
            val req = Request.Builder()
                .url("https://connectivitycheck.gstatic.com/generate_204")
                .head()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val tlsVer = resp.handshake?.tlsVersion?.javaName ?: "TLS"
                if (resp.code in 200..399) {
                    true to "Verified ($tlsVer, HTTP ${resp.code})"
                } else {
                    false to "Unexpected HTTP status ${resp.code}"
                }
            }
        }.getOrElse { ex ->
            false to (ex.javaClass.simpleName + ": " + (ex.message?.take(60) ?: "Unreachable"))
        }
    }
}
