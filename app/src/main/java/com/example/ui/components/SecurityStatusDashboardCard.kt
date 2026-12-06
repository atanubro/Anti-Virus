package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.security.scanner.ScanProgressState
import com.example.ui.theme.GoldGlowLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily

/**
 * Main Dashboard Hero & Feature Grid for Protiron (প্রতিরন) styled in Obsidian Black & Luxury Gold:
 * - Central Security Status hero with the glowing golden Protiron "P"+Padlock Shield crest
 * - Smoothly morphs into the animated GoldenRadarCircularScanner when the user taps Scan / QUICK SCAN
 * - 2x2 dark-charcoal gold-bordered feature grid for Virus Scan, App Lock, Safe Browsing & Wi-Fi Security
 */
@Composable
fun SecurityStatusDashboardSection(
    securityScore: Int,
    posture: SecurityPosture,
    statusTitle: String,
    statusSubtitle: String,
    activeThreatsCount: Int,
    isAppLockEnabled: Boolean,
    lockedAppsCount: Int,
    isSafeBrowsingEnabled: Boolean,
    wifiStatusLabel: String,
    lastScanSummary: String,
    scanProgress: ScanProgressState,
    onQuickScanClick: () -> Unit,
    onStopScanClick: () -> Unit,
    onOpenLiveScanDetailClick: () -> Unit,
    onReviewThreatsClick: () -> Unit,
    onScanTileClick: () -> Unit,
    onAppLockTileClick: () -> Unit,
    onSafeBrowsingTileClick: () -> Unit,
    onWifiTileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSentinelColors.current
    val statusColor = when (posture) {
        SecurityPosture.PROTECTED -> colors.accentGold
        SecurityPosture.ATTENTION -> colors.warningAmber
        SecurityPosture.THREAT -> colors.threatRed
    }
    val statusContainer = when (posture) {
        SecurityPosture.PROTECTED -> MaterialTheme.colorScheme.primaryContainer
        SecurityPosture.ATTENTION -> colors.warningContainer
        SecurityPosture.THREAT -> colors.threatContainer
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Central Security Status Card — displays either the glowing Golden Shield or live Circular Radar Scanner
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("security_status_card"),
            borderColor = if (scanProgress.isScanning) colors.accentGold else statusColor.copy(alpha = 0.65f),
            backgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        ) {
            AnimatedContent(
                targetState = scanProgress.isScanning,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "dashboard_hero_scan_switch"
            ) { scanning ->
                if (scanning) {
                    // Live Animated Circular Radar Scanner right inside the Dashboard Hero
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = scanProgress.mode.displayName.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentGold,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                text = "${scanProgress.itemsScanned}/${scanProgress.totalEstimatedItems.coerceAtLeast(scanProgress.itemsScanned)}",
                                color = colors.accentGold,
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        GoldenRadarCircularScanner(
                            progressFraction = scanProgress.progressFraction,
                            isScanning = !scanProgress.isPaused,
                            posture = when {
                                scanProgress.confirmedThreats > 0 -> SecurityPosture.THREAT
                                scanProgress.suspiciousCount > 0 -> SecurityPosture.ATTENTION
                                else -> SecurityPosture.PROTECTED
                            },
                            size = 204.dp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Current target",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentGold,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = scanProgress.currentTarget.ifBlank { scanProgress.statusMessage },
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onStopScanClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dashboard_stop_scan_btn"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, colors.accentGold.copy(alpha = 0.7f))
                            ) {
                                Icon(Icons.Default.StopCircle, contentDescription = null, tint = colors.accentGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Stop Scan", color = colors.accentGoldText, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = onOpenLiveScanDetailClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dashboard_expand_scan_btn"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text("Full View", color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                } else {
                    // Resting Protiron Golden Shield & Status Hero
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "SECURITY STATUS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            StatusPill(
                                text = when (posture) {
                                    SecurityPosture.PROTECTED -> "PROTECTED"
                                    SecurityPosture.ATTENTION -> "ATTENTION"
                                    SecurityPosture.THREAT -> "AT RISK"
                                },
                                color = statusColor,
                                containerColor = statusContainer
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        ProtironGoldShieldCrest(
                            posture = posture,
                            size = 174.dp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    append(statusTitle)
                                    append(" - ")
                                    withStyle(SpanStyle(color = statusColor, fontWeight = FontWeight.ExtraBold)) {
                                        append("$securityScore% Safe")
                                    }
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            if (posture == SecurityPosture.PROTECTED) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Protected",
                                    tint = colors.accentGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = statusSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        GoldGradientButton(
                            text = "QUICK SCAN",
                            icon = Icons.Default.Radar,
                            onClick = onQuickScanClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("smart_scan_button")
                        )

                        if (activeThreatsCount > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onReviewThreatsClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("review_active_threats_btn"),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, colors.threatRed.copy(alpha = 0.7f))
                            ) {
                                Icon(Icons.Default.GppBad, contentDescription = null, tint = colors.threatRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Review $activeThreatsCount Unresolved Finding(s)",
                                    color = colors.threatRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Core 2x2 Feature Grid styled like Protiron's uploaded mockups (Scan, App Lock, Safe Browsing, Wi-Fi Security)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_feature_grid"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardGoldFeatureTile(
                    title = "Virus Scan",
                    subtitle = if (scanProgress.isScanning) "${(scanProgress.progressFraction * 100).toInt()}% scanning" else lastScanSummary,
                    icon = Icons.Default.Radar,
                    accentColor = colors.accentGold,
                    badgeText = if (scanProgress.isScanning) "RUNNING" else "SCAN",
                    badgeBg = MaterialTheme.colorScheme.primaryContainer,
                    testTag = "grid_item_scan",
                    onClick = onScanTileClick,
                    modifier = Modifier.weight(1f)
                )
                DashboardGoldFeatureTile(
                    title = "App Lock",
                    subtitle = when {
                        isAppLockEnabled && lockedAppsCount > 0 -> "$lockedAppsCount app(s) locked"
                        isAppLockEnabled -> "PIN / Biometric On"
                        else -> "Tap to Protect"
                    },
                    icon = if (isAppLockEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
                    accentColor = colors.accentGold,
                    badgeText = if (isAppLockEnabled) "LOCKED" else "SETUP",
                    badgeBg = MaterialTheme.colorScheme.primaryContainer,
                    testTag = "grid_item_app_lock",
                    onClick = onAppLockTileClick,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardGoldFeatureTile(
                    title = "Safe Browsing",
                    subtitle = if (isSafeBrowsingEnabled) "Phishing & URL Guard" else "Guard Paused",
                    icon = Icons.Default.Language,
                    accentColor = if (isSafeBrowsingEnabled) colors.accentGold else colors.warningAmber,
                    badgeText = if (isSafeBrowsingEnabled) "ACTIVE" else "OFF",
                    badgeBg = if (isSafeBrowsingEnabled) MaterialTheme.colorScheme.primaryContainer else colors.warningContainer,
                    testTag = "grid_item_safe_browsing",
                    onClick = onSafeBrowsingTileClick,
                    modifier = Modifier.weight(1f)
                )
                DashboardGoldFeatureTile(
                    title = "Wi-Fi Security",
                    subtitle = wifiStatusLabel,
                    icon = Icons.Default.Wifi,
                    accentColor = colors.accentGold,
                    badgeText = "INSPECT",
                    badgeBg = MaterialTheme.colorScheme.primaryContainer,
                    testTag = "grid_item_wifi_security",
                    onClick = onWifiTileClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DashboardGoldFeatureTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    badgeText: String,
    badgeBg: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.48f)), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 16.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(accentColor.copy(alpha = 0.24f), accentColor.copy(alpha = 0.06f))
                    )
                )
                .border(BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(26.dp)
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        StatusPill(
            text = badgeText,
            color = accentColor,
            containerColor = badgeBg
        )
    }
}
