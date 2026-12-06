package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGlowingPadlockEmblem
import com.example.ui.components.GoldenCircuitBackdrop
import com.example.ui.components.SectionHeader
import com.example.ui.components.SentinelTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldGlowLight
import com.example.ui.theme.GoldInkDark
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.viewmodel.SentinelViewModel

/**
 * Protiron PIN/Fingerprint App Lock screen styled in Obsidian Black & Luxury Gold.
 * Uses Android BiometricPrompt + Room persistence for locked apps.
 */
@Composable
fun AppLockScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val lockedApps by viewModel.lockedApps.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    val availability = remember { viewModel.biometricAuthService.checkAvailability() }
    val lockedSet = remember(lockedApps) { lockedApps.filter { it.isLocked }.map { it.packageName }.toSet() }

    LaunchedEffect(Unit) {
        if (installedApps.isEmpty()) {
            viewModel.refreshInstalledApps()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SentinelTopBar(
                title = "PIN/Fingerprint",
                subtitle = "Biometric & App Lock Protection",
                onBack = onBack
            )
        }
    ) { padding ->
        GoldenCircuitBackdrop(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero glowing golden padlock + 4 PIN/biometric indicator dots
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GoldGlowingPadlockEmblem(size = 112.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                        val litDots = when {
                            settings.biometricLockEnabled && lockedSet.isNotEmpty() -> 4
                            settings.biometricLockEnabled -> 2
                            lockedSet.isNotEmpty() -> 1
                            else -> 0
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            repeat(4) { idx ->
                                val active = idx < litDots
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) colors.accentGold else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .border(
                                            BorderStroke(1.dp, if (active) colors.accentGoldText else MaterialTheme.colorScheme.outline),
                                            CircleShape
                                        )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        StatusPill(
                            text = availability.statusLabel,
                            color = if (availability.isUsable) colors.accentGold else colors.warningAmber,
                            containerColor = if (availability.isUsable) MaterialTheme.colorScheme.primaryContainer else colors.warningContainer
                        )
                    }
                }

                // Master Biometric / PIN Launch Lock Card
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("applock_master_card"),
                        borderColor = colors.accentGold.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .border(BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = "Biometric Launch Lock",
                                        tint = colors.accentGold,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Protiron Launch & Vault Lock",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Require Fingerprint, Face, or Device PIN to open Protiron & sensitive controls.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = settings.biometricLockEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.toggleBiometricLock(enabled)
                                    viewModel.showMessage(if (enabled) "Biometric App Lock enabled." else "Biometric App Lock disabled.")
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = GoldInkDark,
                                    checkedTrackColor = GoldPrimary,
                                    uncheckedThumbColor = Color(0xFFB5AA94),
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.testTag("applock_master_switch")
                            )
                        }
                        if (settings.biometricLockEnabled) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { viewModel.setAppUnlocked(false) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("applock_lock_now_btn"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.65f))
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = colors.accentGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Lock Protiron Now", color = colors.accentGoldText, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Protected Apps Section Header
                item {
                    SectionHeader(
                        title = "Protected Apps (${lockedSet.size}/${installedApps.size})",
                        actionLabel = "Refresh",
                        onActionClick = { viewModel.refreshInstalledApps() }
                    )
                }

                if (installedApps.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Loading visible installed applications…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(installedApps, key = { it.packageName }) { app ->
                        val isLocked = app.packageName in lockedSet
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("applock_row_${app.packageName}"),
                            borderColor = if (isLocked) GoldPrimary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isLocked) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .border(
                                            BorderStroke(1.dp, if (isLocked) GoldPrimary else MaterialTheme.colorScheme.outline),
                                            RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val initial = app.appName.trim().firstOrNull()?.uppercaseChar()?.toString()
                                    if (initial != null) {
                                        Text(
                                            text = initial,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isLocked) colors.accentGold else MaterialTheme.colorScheme.onSurface
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Apps,
                                            contentDescription = null,
                                            tint = colors.accentGold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isLocked) "Protected by PIN / Biometric profile" else app.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isLocked) colors.accentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Icon(
                                    imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = if (isLocked) "Locked" else "Unlocked",
                                    tint = if (isLocked) colors.accentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Switch(
                                    checked = isLocked,
                                    onCheckedChange = { checked ->
                                        viewModel.toggleLockedApp(app.packageName, app.appName, checked)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = GoldInkDark,
                                        checkedTrackColor = GoldPrimary,
                                        uncheckedThumbColor = Color(0xFFB5AA94),
                                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        uncheckedBorderColor = MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.testTag("applock_switch_${app.packageName}")
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}
