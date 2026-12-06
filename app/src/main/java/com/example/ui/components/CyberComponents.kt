package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldGlowLight
import com.example.ui.theme.GoldInkDark
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GoldWarm
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class SecurityPosture { PROTECTED, ATTENTION, THREAT }

/**
 * Obsidian Black backdrop overlaid with subtle golden PCB circuit traces and radial aura,
 * matching Protiron's signature Black & Gold visual identity.
 */
@Composable
fun GoldenCircuitBackdrop(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit
) {
    val sentinelColors = LocalSentinelColors.current
    val bgColor = MaterialTheme.colorScheme.background
    val traceColor = sentinelColors.circuitLine

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
        contentAlignment = contentAlignment
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft golden top radial aura adapted for dark or light mode
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        sentinelColors.accentGold.copy(alpha = if (sentinelColors.isDark) 0.14f else 0.10f),
                        GoldWarm.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.18f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.5f, h * 0.18f)
            )

            val stroke = 1.2.dp.toPx()
            val nodeR = 3.dp.toPx()

            // Top-left golden circuit lines
            val leftTraces = listOf(
                listOf(Offset(w * 0.08f, 0f), Offset(w * 0.08f, h * 0.12f), Offset(w * 0.16f, h * 0.17f)),
                listOf(Offset(w * 0.15f, 0f), Offset(w * 0.15f, h * 0.08f), Offset(w * 0.23f, h * 0.13f)),
                listOf(Offset(0f, h * 0.24f), Offset(w * 0.12f, h * 0.24f), Offset(w * 0.18f, h * 0.29f)),
                listOf(Offset(0f, h * 0.34f), Offset(w * 0.09f, h * 0.34f), Offset(w * 0.15f, h * 0.39f))
            )
            // Top-right golden circuit lines
            val rightTraces = listOf(
                listOf(Offset(w * 0.92f, 0f), Offset(w * 0.92f, h * 0.12f), Offset(w * 0.84f, h * 0.17f)),
                listOf(Offset(w * 0.85f, 0f), Offset(w * 0.85f, h * 0.08f), Offset(w * 0.77f, h * 0.13f)),
                listOf(Offset(w, h * 0.24f), Offset(w * 0.88f, h * 0.24f), Offset(w * 0.82f, h * 0.29f)),
                listOf(Offset(w, h * 0.34f), Offset(w * 0.91f, h * 0.34f), Offset(w * 0.85f, h * 0.39f))
            )

            (leftTraces + rightTraces).forEach { pts ->
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path = path, color = traceColor, style = Stroke(width = stroke))
                val end = pts.last()
                drawCircle(color = traceColor.copy(alpha = 0.55f), radius = nodeR, center = end)
                drawCircle(color = bgColor, radius = nodeR * 0.45f, center = end)
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = LocalSentinelColors.current.cardBorder,
    backgroundColor: Color = LocalSentinelColors.current.glassSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val baseMod = modifier
        .clip(shape)
        .background(backgroundColor)
        .border(BorderStroke(1.dp, borderColor.copy(alpha = 0.75f)), shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(
        modifier = baseMod.padding(16.dp),
        content = content
    )
}

/**
 * Shimmering metallic gold primary CTA button matching Protiron's QUICK SCAN / SCAN NOW / DONE buttons.
 */
@Composable
fun GoldGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    pillShape: Boolean = true
) {
    val shape = if (pillShape) RoundedCornerShape(50) else RoundedCornerShape(16.dp)
    val gradient = if (enabled) {
        Brush.horizontalGradient(
            colors = listOf(GoldWarm, GoldGlowLight, GoldPrimary, GoldWarm)
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF4A4028), Color(0xFF5A4E32))
        )
    }

    Box(
        modifier = modifier
            .height(54.dp)
            .minimumInteractiveComponentSize()
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = shape,
                ambientColor = GoldPrimary.copy(alpha = 0.55f),
                spotColor = GoldPrimary.copy(alpha = 0.55f)
            )
            .clip(shape)
            .background(gradient)
            .border(BorderStroke(1.dp, GoldGlowLight.copy(alpha = 0.8f)), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GoldInkDark,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp
                ),
                color = GoldInkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SentinelTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("nav_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

/**
 * Protiron's signature glowing golden Shield + "P" Monogram + Padlock emblem rendered on Canvas.
 */
@Composable
fun ProtironGoldShieldCrest(
    posture: SecurityPosture,
    size: Dp = 176.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalSentinelColors.current
    val glowAccent = when (posture) {
        SecurityPosture.PROTECTED -> GoldPrimary
        SecurityPosture.ATTENTION -> colors.warningAmber
        SecurityPosture.THREAT -> colors.threatRed
    }

    val infiniteTransition = rememberInfiniteTransition(label = "gold_shield_aura")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gold_pulse"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            // Ambient radial golden aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowAccent.copy(alpha = 0.34f),
                        GoldWarm.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = (w * 0.50f) * pulse
                ),
                radius = (w * 0.50f) * pulse,
                center = Offset(cx, cy)
            )

            // Outer shield geometry
            fun shieldPath(scale: Float): Path {
                val sw = w * 0.34f * scale
                val sh = h * 0.40f * scale
                return Path().apply {
                    moveTo(cx, cy - sh)
                    lineTo(cx + sw, cy - sh * 0.68f)
                    lineTo(cx + sw * 0.92f, cy + sh * 0.14f)
                    quadraticTo(cx + sw * 0.65f, cy + sh * 0.72f, cx, cy + sh)
                    quadraticTo(cx - sw * 0.65f, cy + sh * 0.72f, cx - sw * 0.92f, cy + sh * 0.14f)
                    lineTo(cx - sw, cy - sh * 0.68f)
                    close()
                }
            }

            val outerShield = shieldPath(1.0f)
            val innerShield = shieldPath(0.84f)

            // Dark metallic obsidian-gold fill
            drawPath(
                path = outerShield,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF2B210B), Color(0xFF130F06), Color(0xFF211808))
                )
            )
            // Glowing outer metallic gold bezel
            drawPath(
                path = outerShield,
                brush = Brush.linearGradient(
                    colors = listOf(GoldGlowLight, GoldPrimary, GoldDeep, GoldGlowLight),
                    start = Offset(cx - w * 0.3f, cy - h * 0.4f),
                    end = Offset(cx + w * 0.3f, cy + h * 0.4f)
                ),
                style = Stroke(width = 4.dp.toPx(), join = StrokeJoin.Round)
            )
            // Inner golden trim line
            drawPath(
                path = innerShield,
                color = GoldPrimary.copy(alpha = 0.55f),
                style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
            )

            // Stylized glowing "P" inside the shield (offset slightly left to pair with padlock)
            val px = cx - w * 0.09f
            val pyTop = cy - h * 0.17f
            val pHeight = h * 0.32f
            val pStroke = 5.5.dp.toPx()

            val pPath = Path().apply {
                moveTo(px - w * 0.06f, pyTop + pHeight)
                lineTo(px - w * 0.06f, pyTop)
                lineTo(px + w * 0.07f, pyTop)
                cubicTo(
                    px + w * 0.18f, pyTop,
                    px + w * 0.18f, pyTop + pHeight * 0.54f,
                    px + w * 0.07f, pyTop + pHeight * 0.54f
                )
                lineTo(px - w * 0.06f, pyTop + pHeight * 0.54f)
            }
            // Soft outer glow behind P
            drawPath(
                path = pPath,
                color = GoldPrimary.copy(alpha = 0.35f),
                style = Stroke(width = pStroke * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = pPath,
                brush = Brush.verticalGradient(listOf(GoldGlowLight, GoldPrimary)),
                style = Stroke(width = pStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Overlapping golden Padlock at lower-right of the shield
            val lockCx = cx + w * 0.17f
            val lockBodyW = w * 0.24f
            val lockBodyH = h * 0.20f
            val lockTop = cy + h * 0.06f

            // Padlock shackle arc
            val shackleR = lockBodyW * 0.30f
            drawArc(
                brush = Brush.verticalGradient(listOf(GoldGlowLight, GoldPrimary)),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(lockCx - shackleR, lockTop - shackleR * 1.45f),
                size = Size(shackleR * 2f, shackleR * 2.1f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
            )
            // Padlock legs
            drawLine(
                color = GoldPrimary,
                start = Offset(lockCx - shackleR, lockTop - shackleR * 0.4f),
                end = Offset(lockCx - shackleR, lockTop + 2.dp.toPx()),
                strokeWidth = 3.2.dp.toPx()
            )
            drawLine(
                color = GoldPrimary,
                start = Offset(lockCx + shackleR, lockTop - shackleR * 0.4f),
                end = Offset(lockCx + shackleR, lockTop + 2.dp.toPx()),
                strokeWidth = 3.2.dp.toPx()
            )
            // Padlock body
            drawRoundRect(
                color = Color(0xFF1A1406),
                topLeft = Offset(lockCx - lockBodyW / 2f, lockTop),
                size = Size(lockBodyW, lockBodyH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawRoundRect(
                brush = Brush.linearGradient(listOf(GoldGlowLight, GoldPrimary, GoldDeep)),
                topLeft = Offset(lockCx - lockBodyW / 2f, lockTop),
                size = Size(lockBodyW, lockBodyH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 2.6.dp.toPx())
            )
            // Keyhole inside padlock
            val keyY = lockTop + lockBodyH * 0.42f
            drawCircle(color = GoldGlowLight, radius = 3.2.dp.toPx(), center = Offset(lockCx, keyY))
            drawLine(
                color = GoldGlowLight,
                start = Offset(lockCx, keyY),
                end = Offset(lockCx, keyY + lockBodyH * 0.28f),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Glowing Golden Concentric Radar Circular Progress Indicator with smooth rotating scan sweep.
 * Combines a real Material 3 CircularProgressIndicator with custom Compose Canvas radar rings,
 * crosshairs, sweeping cone, and centered live percentage.
 */
@Composable
fun GoldenRadarCircularScanner(
    progressFraction: Float,
    isScanning: Boolean,
    posture: SecurityPosture = SecurityPosture.PROTECTED,
    size: Dp = 216.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalSentinelColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "radar_progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "gold_radar_sweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 1800 else 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_angle"
    )
    val blipAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radar_blip"
    )

    val ringPrimary = when (posture) {
        SecurityPosture.THREAT -> colors.threatRed
        SecurityPosture.ATTENTION -> colors.warningAmber
        SecurityPosture.PROTECTED -> colors.accentGold
    }
    val discFill = colors.radarDiscFill
    val centerTextColor = colors.radarCenterText

    Box(
        modifier = modifier
            .size(size)
            .testTag("golden_radar_circular_progress"),
        contentAlignment = Alignment.Center
    ) {
        // Custom concentric golden radar canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerR = (this.size.minDimension / 2f) - 10.dp.toPx()

            // Outer ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringPrimary.copy(alpha = if (colors.isDark) 0.28f else 0.18f),
                        GoldWarm.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = outerR * 1.15f
                ),
                radius = outerR * 1.15f,
                center = Offset(cx, cy)
            )

            // Adaptive radar disc interior
            drawCircle(
                color = discFill,
                radius = outerR,
                center = Offset(cx, cy)
            )

            // Concentric golden radar rings
            listOf(0.28f, 0.50f, 0.72f, 0.92f).forEach { factor ->
                drawCircle(
                    color = ringPrimary.copy(alpha = if (factor > 0.85f) 0.65f else 0.30f),
                    radius = outerR * factor,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (factor > 0.85f) 2.dp.toPx() else 1.2.dp.toPx())
                )
            }

            // Crosshair lines (horizontal & vertical)
            drawLine(
                color = ringPrimary.copy(alpha = 0.25f),
                start = Offset(cx - outerR * 0.92f, cy),
                end = Offset(cx + outerR * 0.92f, cy),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = ringPrimary.copy(alpha = 0.25f),
                start = Offset(cx, cy - outerR * 0.92f),
                end = Offset(cx, cy + outerR * 0.92f),
                strokeWidth = 1.dp.toPx()
            )

            // Rotating sweeping golden radar beam
            rotate(degrees = sweepAngle, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.72f to Color.Transparent,
                        0.92f to ringPrimary.copy(alpha = if (isScanning) 0.42f else 0.16f),
                        1.0f to GoldGlowLight.copy(alpha = if (isScanning) 0.78f else 0.28f),
                        center = Offset(cx, cy)
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true,
                    topLeft = Offset(cx - outerR * 0.92f, cy - outerR * 0.92f),
                    size = Size(outerR * 1.84f, outerR * 1.84f)
                )
                // Leading bright radar beam arm
                drawLine(
                    color = GoldGlowLight.copy(alpha = if (isScanning) 0.9f else 0.35f),
                    start = Offset(cx, cy),
                    end = Offset(cx + outerR * 0.92f, cy),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Active scan blips pulsing along radar rings when scanning
            if (isScanning) {
                val blips = listOf(
                    40.0 to 0.62f,
                    155.0 to 0.76f,
                    245.0 to 0.48f,
                    310.0 to 0.68f
                )
                blips.forEach { (deg, distFactor) ->
                    val rad = Math.toRadians(deg)
                    val bx = cx + (outerR * distFactor * cos(rad)).toFloat()
                    val by = cy + (outerR * distFactor * sin(rad)).toFloat()
                    drawCircle(
                        color = ringPrimary.copy(alpha = blipAlpha * 0.35f),
                        radius = 7.dp.toPx(),
                        center = Offset(bx, by)
                    )
                    drawCircle(
                        color = GoldGlowLight.copy(alpha = blipAlpha),
                        radius = 3.dp.toPx(),
                        center = Offset(bx, by)
                    )
                }
            }
        }

        // Material 3 CircularProgressIndicator on the outer perimeter showing real progress
        CircularProgressIndicator(
            progress = { animatedProgress.coerceAtLeast(0.03f) },
            modifier = Modifier.size(size - 12.dp),
            color = ringPrimary,
            trackColor = ringPrimary.copy(alpha = 0.18f),
            strokeWidth = 6.dp,
            strokeCap = StrokeCap.Round
        )

        // Centered percentage readout
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(animatedProgress * 100).toInt()}%",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp
                ),
                color = centerTextColor
            )
            Text(
                text = if (isScanning) "SCANNING" else "COMPLETE",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = ringPrimary
            )
        }
    }
}

/**
 * Glowing Golden Padlock emblem matching Protiron's PIN/Fingerprint App Lock screen.
 */
@Composable
fun GoldGlowingPadlockEmblem(
    size: Dp = 112.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldPrimary.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(cx, cy)
            )

            val bodyW = w * 0.56f
            val bodyH = h * 0.44f
            val bodyTop = cy - h * 0.02f
            val shackleR = bodyW * 0.32f

            // Shackle
            drawArc(
                brush = Brush.verticalGradient(listOf(GoldGlowLight, GoldPrimary)),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - shackleR, bodyTop - shackleR * 1.65f),
                size = Size(shackleR * 2f, shackleR * 2.2f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawLine(
                color = GoldPrimary,
                start = Offset(cx - shackleR, bodyTop - shackleR * 0.55f),
                end = Offset(cx - shackleR, bodyTop + 2.dp.toPx()),
                strokeWidth = 6.dp.toPx()
            )
            drawLine(
                color = GoldPrimary,
                start = Offset(cx + shackleR, bodyTop - shackleR * 0.55f),
                end = Offset(cx + shackleR, bodyTop + 2.dp.toPx()),
                strokeWidth = 6.dp.toPx()
            )

            // Body
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF2B210B), Color(0xFF141007))),
                topLeft = Offset(cx - bodyW / 2f, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
            )
            drawRoundRect(
                brush = Brush.linearGradient(listOf(GoldGlowLight, GoldPrimary, GoldDeep)),
                topLeft = Offset(cx - bodyW / 2f, bodyTop),
                size = Size(bodyW, bodyH),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 3.5.dp.toPx())
            )

            // Keyhole
            val ky = bodyTop + bodyH * 0.40f
            drawCircle(color = GoldGlowLight, radius = 5.5.dp.toPx(), center = Offset(cx, ky))
            drawLine(
                color = GoldGlowLight,
                start = Offset(cx, ky),
                end = Offset(cx, ky + bodyH * 0.30f),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Animated Shield & Radial Security Score Gauge rendered on Compose Canvas (Gold/Status palette).
 */
@Composable
fun AnimatedSecurityShieldGauge(
    score: Int,
    posture: SecurityPosture,
    isScanning: Boolean = false,
    progressFraction: Float? = null,
    size: Dp = 188.dp,
    modifier: Modifier = Modifier
) {
    if (progressFraction != null) {
        GoldenRadarCircularScanner(
            progressFraction = progressFraction,
            isScanning = isScanning,
            posture = posture,
            size = size,
            modifier = modifier
        )
        return
    }

    val sentinelColors = LocalSentinelColors.current
    val primaryColor = when (posture) {
        SecurityPosture.PROTECTED -> GoldPrimary
        SecurityPosture.ATTENTION -> sentinelColors.warningAmber
        SecurityPosture.THREAT -> sentinelColors.threatRed
    }
    val secondaryColor = GoldGlowLight

    val infiniteTransition = rememberInfiniteTransition(label = "shield_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerR = (this.size.minDimension / 2f) - 10.dp.toPx()

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = outerR * pulse
                ),
                radius = outerR * pulse,
                center = Offset(cx, cy)
            )

            val trackStroke = 8.dp.toPx()
            val arcTopLeft = Offset(cx - outerR, cy - outerR)
            val arcSize = Size(outerR * 2f, outerR * 2f)
            drawArc(
                color = primaryColor.copy(alpha = 0.18f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = trackStroke, cap = StrokeCap.Round)
            )

            val ratio = (score / 100f).coerceIn(0.02f, 1f)
            drawArc(
                brush = Brush.sweepGradient(listOf(secondaryColor, primaryColor, GoldWarm)),
                startAngle = 135f,
                sweepAngle = 270f * ratio,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = trackStroke, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = when (posture) {
                    SecurityPosture.PROTECTED -> Icons.Default.VerifiedUser
                    SecurityPosture.ATTENTION -> Icons.Default.GppMaybe
                    SecurityPosture.THREAT -> Icons.Default.GppBad
                },
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$score",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 34.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "/ 100 SCORE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun ModuleStatusTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    statusText: String,
    statusColor: Color,
    statusContainer: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(statusContainer)
                    .border(BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = statusColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(text = statusText, color = statusColor, containerColor = statusContainer)
        }
    }
}

fun formatTimestamp(ts: Long): String {
    if (ts <= 0L) return "Never"
    return SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(ts))
}

fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${"%.1f".format(bytes / 1024.0)} KB"
        else -> "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
    }
}
