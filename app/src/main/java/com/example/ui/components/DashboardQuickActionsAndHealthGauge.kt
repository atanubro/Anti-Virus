package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsSuggest
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.security.health.HealthPillarScore
import com.example.security.health.SecurityHealthLevel
import com.example.security.health.SecurityHealthReport
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class QuickActionShortcut(
    val id: String,
    val label: String,
    val badge: String?,
    val icon: ImageVector,
    val isHighlighted: Boolean = false,
    val highlightColor: Color? = null,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Horizontal scrollable Quick Actions bar at the top of the main dashboard for rapid access to
 * commonly used security tools: Clean Junk, Start VPN, Manage Permissions, Security Logs, App Lock,
 * AI Security Advisor, and Battery Guard.
 */
@Composable
fun DashboardQuickActionsBar(
    isVpnActive: Boolean,
    highRiskPermissionsCount: Int,
    reclaimableSummary: String?,
    securityLogsCount: Int,
    onCleanJunkClick: () -> Unit,
    onStartVpnClick: () -> Unit,
    onManagePermissionsClick: () -> Unit,
    onSecurityLogsClick: () -> Unit,
    onAppLockClick: () -> Unit,
    onAiAdvisorClick: () -> Unit,
    onBatteryGuardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSentinelColors.current

    val shortcuts = listOf(
        QuickActionShortcut(
            id = "clean_junk",
            label = "Clean Junk",
            badge = reclaimableSummary,
            icon = Icons.Default.CleaningServices,
            testTag = "quick_action_clean_junk",
            onClick = onCleanJunkClick
        ),
        QuickActionShortcut(
            id = "start_vpn",
            label = if (isVpnActive) "VPN Active" else "Start VPN",
            badge = if (isVpnActive) "ON" else null,
            icon = Icons.Default.VpnLock,
            isHighlighted = isVpnActive,
            highlightColor = colors.protectedGreen,
            testTag = "quick_action_start_vpn",
            onClick = onStartVpnClick
        ),
        QuickActionShortcut(
            id = "manage_permissions",
            label = "Manage Permissions",
            badge = if (highRiskPermissionsCount > 0) "$highRiskPermissionsCount" else null,
            icon = Icons.Default.AdminPanelSettings,
            isHighlighted = highRiskPermissionsCount > 0,
            highlightColor = colors.warningAmber,
            testTag = "quick_action_manage_permissions",
            onClick = onManagePermissionsClick
        ),
        QuickActionShortcut(
            id = "security_logs",
            label = "Security Logs",
            badge = if (securityLogsCount > 0) "$securityLogsCount" else null,
            icon = Icons.Default.Public,
            testTag = "quick_action_security_logs",
            onClick = onSecurityLogsClick
        ),
        QuickActionShortcut(
            id = "app_lock",
            label = "App Lock",
            badge = null,
            icon = Icons.Default.Lock,
            testTag = "quick_action_app_lock",
            onClick = onAppLockClick
        ),
        QuickActionShortcut(
            id = "ai_advisor",
            label = "AI Advisor",
            badge = null,
            icon = Icons.Default.AutoAwesome,
            testTag = "quick_action_ai_advisor",
            onClick = onAiAdvisorClick
        ),
        QuickActionShortcut(
            id = "battery_guard",
            label = "Battery Guard",
            badge = null,
            icon = Icons.Default.BatteryChargingFull,
            testTag = "quick_action_battery_guard",
            onClick = onBatteryGuardClick
        )
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_quick_actions_bar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "QUICK ACTIONS",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = colors.accentGold
            )
            Text(
                text = "Swipe for more →",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 6.dp)
        ) {
            items(shortcuts, key = { it.id }) { action ->
                QuickActionPill(shortcut = action)
            }
        }
    }
}

@Composable
private fun QuickActionPill(shortcut: QuickActionShortcut) {
    val colors = LocalSentinelColors.current
    val accent = shortcut.highlightColor ?: colors.accentGold
    val borderColor = if (shortcut.isHighlighted) {
        accent.copy(alpha = 0.72f)
    } else {
        colors.cardBorder.copy(alpha = 0.75f)
    }
    val iconContainer = if (shortcut.isHighlighted) {
        accent.copy(alpha = 0.18f)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }

    Surface(
        onClick = shortcut.onClick,
        shape = RoundedCornerShape(16.dp),
        color = colors.glassSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(shortcut.testTag)
            .semantics { contentDescription = shortcut.label }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = shortcut.icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = shortcut.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!shortcut.badge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent.copy(alpha = 0.2f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = shortcut.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Holistic 'Security Health Score' Gauge card for the main dashboard.
 * Renders a 240-degree radial speedometer gauge with animated progress arc + interactive breakdown
 * bars for Current Threats (40%), App Permissions (30%), and System Settings (30%).
 */
@Composable
fun SecurityHealthScoreGaugeCard(
    report: SecurityHealthReport,
    onInspectThreats: () -> Unit,
    onInspectPermissions: () -> Unit,
    onInspectSystemSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSentinelColors.current
    val gaugeColor = when (report.level) {
        SecurityHealthLevel.OPTIMAL -> colors.protectedGreen
        SecurityHealthLevel.PROTECTED -> colors.accentGold
        SecurityHealthLevel.ATTENTION -> colors.warningAmber
        SecurityHealthLevel.CRITICAL -> colors.threatRed
    }
    val badgeBg = when (report.level) {
        SecurityHealthLevel.OPTIMAL -> colors.protectedContainer
        SecurityHealthLevel.PROTECTED -> MaterialTheme.colorScheme.primaryContainer
        SecurityHealthLevel.ATTENTION -> colors.warningContainer
        SecurityHealthLevel.CRITICAL -> colors.threatContainer
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (report.overallPercentage / 100f).coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "health_gauge_arc_progress"
    )
    val animatedScore by animateFloatAsState(
        targetValue = report.overallPercentage.toFloat(),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "health_gauge_number"
    )

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("security_health_score_gauge_card"),
        borderColor = gaugeColor.copy(alpha = 0.55f)
    ) {
        // Card Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Security Health Score",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Threats • Permissions • System Settings",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = report.level.label.uppercase(),
                color = gaugeColor,
                containerColor = badgeBg
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Main Gauge + Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 240-degree Radial Arc Gauge
            Box(
                modifier = Modifier
                    .size(138.dp)
                    .testTag("security_health_gauge_canvas")
                    .semantics {
                        contentDescription = "Security Health Score ${report.overallPercentage} percent, ${report.level.label}"
                    },
                contentAlignment = Alignment.Center
            ) {
                val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                val tickColor = colors.cardBorder.copy(alpha = 0.65f)
                val innerDiscColor = colors.radarDiscFill

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 12.dp.toPx()
                    val pad = strokePx / 2f + 6.dp.toPx()
                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                    val topLeft = Offset(pad, pad)
                    val startAngle = 150f
                    val sweepTotal = 240f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = arcSize.width / 2f

                    // Subtle recessed dial disc
                    drawCircle(
                        color = innerDiscColor.copy(alpha = 0.55f),
                        radius = outerRadius - strokePx * 0.85f,
                        center = center
                    )

                    // Precision scale ticks (0%, 25%, 50%, 75%, 100%)
                    for (step in 0..16) {
                        val frac = step / 16f
                        val angleDeg = startAngle + sweepTotal * frac
                        val rad = angleDeg * (PI / 180.0)
                        val isMajor = step % 4 == 0
                        val rInner = outerRadius - strokePx * (if (isMajor) 1.05f else 0.85f)
                        val rOuter = outerRadius - strokePx * 0.52f
                        drawLine(
                            color = if (frac <= animatedProgress) gaugeColor.copy(alpha = 0.75f) else tickColor,
                            start = Offset(
                                center.x + (rInner * cos(rad)).toFloat(),
                                center.y + (rInner * sin(rad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (rOuter * cos(rad)).toFloat(),
                                center.y + (rOuter * sin(rad)).toFloat()
                            ),
                            strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Background arc track
                    drawArc(
                        color = trackColor,
                        startAngle = startAngle,
                        sweepAngle = sweepTotal,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Active gradient sweep arc
                    val activeSweep = (sweepTotal * animatedProgress).coerceAtLeast(2f)
                    val arcBrush = Brush.sweepGradient(
                        0.0f to gaugeColor.copy(alpha = 0.65f),
                        0.5f to gaugeColor,
                        1.0f to colors.goldBright
                    )
                    drawArc(
                        brush = arcBrush,
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Glowing tip indicator dot
                    val tipAngleRad = (startAngle + activeSweep) * (PI / 180.0)
                    val tipOffset = Offset(
                        center.x + (outerRadius * cos(tipAngleRad)).toFloat(),
                        center.y + (outerRadius * sin(tipAngleRad)).toFloat()
                    )
                    drawCircle(
                        color = gaugeColor.copy(alpha = 0.35f),
                        radius = 8.dp.toPx(),
                        center = tipOffset
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 3.5.dp.toPx(),
                        center = tipOffset
                    )
                }

                // Center Percentage Readout
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${animatedScore.roundToInt()}%",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.ExtraBold,
                        color = gaugeColor,
                        modifier = Modifier.testTag("security_health_percentage_text")
                    )
                    Text(
                        text = "HEALTH",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Right-side Holistic Summary & Quick Pillar Overview
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = report.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                PillarMiniProgressRow(
                    pillar = report.threatsPillar,
                    icon = Icons.Default.Security,
                    onClick = onInspectThreats,
                    testTag = "health_pillar_threats"
                )
                PillarMiniProgressRow(
                    pillar = report.permissionsPillar,
                    icon = Icons.Default.AdminPanelSettings,
                    onClick = onInspectPermissions,
                    testTag = "health_pillar_permissions"
                )
                PillarMiniProgressRow(
                    pillar = report.systemSettingsPillar,
                    icon = Icons.Default.SettingsSuggest,
                    onClick = onInspectSystemSettings,
                    testTag = "health_pillar_system_settings"
                )
            }
        }
    }
}

@Composable
private fun PillarMiniProgressRow(
    pillar: HealthPillarScore,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalSentinelColors.current
    val pillarColor = when {
        pillar.percentage >= 85 -> colors.protectedGreen
        pillar.percentage >= 65 -> colors.accentGold
        pillar.percentage >= 45 -> colors.warningAmber
        else -> colors.threatRed
    }
    val animatedBar by animateFloatAsState(
        targetValue = (pillar.percentage / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550),
        label = "pillar_${pillar.title}"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(0.75.dp, colors.cardBorder.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = pillarColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = pillar.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${pillar.percentage}%",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                fontWeight = FontWeight.ExtraBold,
                color = pillarColor
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { animatedBar },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = pillarColor,
            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = pillar.detail,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
