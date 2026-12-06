package com.example.ui.screens

import android.app.Activity
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.VpnServerLocation
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.GoldenCircuitBackdrop
import com.example.ui.components.SectionHeader
import com.example.ui.components.SentinelTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.viewmodel.SentinelViewModel

@Composable
fun VpnConfigurationScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit,
    onOpenAdvancedFirewall: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val vpn by viewModel.vpnState.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var showVpnConsentDialog by remember { mutableStateOf(false) }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            viewModel.onVpnConsentGrantedAndStart()
        } else {
            viewModel.showMessage("VPN consent declined. Secure tunnel remains off.")
        }
    }

    fun requestStartTunnel() {
        val intent = VpnService.prepare(context)
        if (intent != null) {
            vpnPermissionLauncher.launch(intent)
        } else {
            viewModel.onVpnConsentGrantedAndStart()
        }
    }

    val selectedServer = settings.vpnServerLocation
    val statusColor = if (vpn.isActive) colors.protectedGreen else colors.accentGold
    val statusBg = if (vpn.isActive) colors.protectedContainer else MaterialTheme.colorScheme.primaryContainer

    GoldenCircuitBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                SentinelTopBar(
                    title = "Secure VPN Tunnel",
                    subtitle = "Select server location & toggle encrypted tunnel",
                    onBack = onBack
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Secure Tunnel Hero Card + Primary Toggle
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vpn_tunnel_status_card"),
                        borderColor = statusColor.copy(alpha = 0.7f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(statusBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (vpn.isActive) Icons.Default.VpnLock else Icons.Default.VpnKey,
                                    contentDescription = if (vpn.isActive) "VPN Connected" else "VPN Disconnected",
                                    tint = statusColor,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            StatusPill(
                                text = if (vpn.isActive) "TUNNEL CONNECTED" else "TUNNEL DISCONNECTED",
                                color = statusColor,
                                containerColor = statusBg
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${selectedServer.city}, ${selectedServer.country}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.brandTitle
                            )
                            Text(
                                text = "${selectedServer.protocolLabel} • Safe DNS ${selectedServer.primaryDns}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Encrypted Tunnel Protection",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (vpn.isActive) vpn.modeDescription else "Tap to establish Android VpnService secure tunnel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = vpn.isActive,
                                    onCheckedChange = { enable ->
                                        if (enable) showVpnConsentDialog = true else viewModel.stopFirewallVpn()
                                    },
                                    modifier = Modifier.testTag("vpn_tunnel_switch")
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            GoldGradientButton(
                                text = if (vpn.isActive) "DISCONNECT SECURE TUNNEL" else "CONNECT SECURE TUNNEL",
                                onClick = {
                                    if (vpn.isActive) viewModel.stopFirewallVpn() else showVpnConsentDialog = true
                                },
                                icon = if (vpn.isActive) Icons.Default.Lock else Icons.Default.Shield,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vpn_tunnel_toggle_btn")
                            )
                        }
                    }
                }

                // 2. Server Location Selector
                item {
                    SectionHeader(
                        title = "Select Server Location",
                        actionLabel = "${VpnServerLocation.entries.size} regions"
                    )
                }

                items(VpnServerLocation.entries, key = { it.name }) { server ->
                    val isSelected = selectedServer == server
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vpn_server_${server.name.lowercase()}"),
                        borderColor = if (isSelected) colors.accentGold else colors.cardBorder,
                        onClick = { viewModel.setVpnServerLocation(server) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = server.countryCode,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) colors.accentGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${server.country} — ${server.city}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${server.nodeLabel} • DNS ${server.primaryDns}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = { viewModel.setVpnServerLocation(server) },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.accentGold),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                // 3. Advanced Firewall Rules & Architecture Transparency Card
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = colors.accentGold, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Android VpnService Architecture", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Uses Android's built-in VpnService tunnel with malware-filtering Safe DNS and per-app firewall filtering without root access. Only one active VPN profile can run on Android at a time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenAdvancedFirewall,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("vpn_open_firewall_rules_btn")
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Manage Per-App Firewall Rules & Logs")
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }

        if (showVpnConsentDialog) {
            AlertDialog(
                onDismissRequest = { showVpnConsentDialog = false },
                title = { Text("Enable Protiron Secure Tunnel?") },
                text = {
                    Text(
                        "Protiron will establish an Android VpnService tunnel configured for ${selectedServer.city}, ${selectedServer.country} " +
                            "(${selectedServer.protocolLabel}) with Safe DNS (${selectedServer.primaryDns}).\n\n" +
                            "• Protects DNS queries and enforces your per-app firewall rules.\n" +
                            "• Never decrypts your private HTTPS sessions."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showVpnConsentDialog = false
                            requestStartTunnel()
                        },
                        modifier = Modifier.testTag("vpn_consent_confirm_btn")
                    ) {
                        Text("Connect Tunnel")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showVpnConsentDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
