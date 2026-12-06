package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ScanRecordEntity
import com.example.security.wifi.NetworkTrafficSample
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class MonthlyScanTrendPoint(
    val year: Int,
    val monthIndex: Int, // 0..11
    val monthLabel: String,
    val safeFilesCount: Int,
    val threatsCount: Int,
    val scanCount: Int
)

enum class TrendChartStyle(val label: String) {
    AREA_LINE("Trend Area"),
    GROUPED_BAR("Bar Compare")
}

/**
 * Pure deterministic monthly aggregator grouping real Room ScanRecordEntity rows into
 * a rolling N-month time series of Scanned Threats vs. Safe Files.
 */
object ScanStatisticsAggregator {

    fun buildMonthlyTrend(
        scans: List<ScanRecordEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        monthsCount: Int = 6
    ): List<MonthlyScanTrendPoint> {
        val count = monthsCount.coerceIn(3, 12)
        val monthFormat = SimpleDateFormat("MMM", Locale.US)

        val buckets = (count - 1 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MONTH, -offset)
            }
            Triple(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                monthFormat.format(cal.time)
            )
        }

        val scanCal = Calendar.getInstance()
        return buckets.map { (year, monthIdx, label) ->
            var safeSum = 0
            var threatSum = 0
            var scanCount = 0

            scans.forEach { scan ->
                scanCal.timeInMillis = scan.startedAt
                if (scanCal.get(Calendar.YEAR) == year && scanCal.get(Calendar.MONTH) == monthIdx) {
                    val threats = (scan.confirmedThreats + scan.suspiciousCount).coerceAtLeast(0)
                    val safe = (scan.itemsScanned - threats).coerceAtLeast(0)
                    threatSum += threats
                    safeSum += safe
                    scanCount += 1
                }
            }

            MonthlyScanTrendPoint(
                year = year,
                monthIndex = monthIdx,
                monthLabel = label,
                safeFilesCount = safeSum,
                threatsCount = threatSum,
                scanCount = scanCount
            )
        }
    }
}

/**
 * Interactive native Jetpack Compose visualization rendering a 6-month trend of
 * Scanned Threats vs. Safe Files with Area/Line & Grouped Bar modes, smooth curves,
 * gradient area fills, and interactive tap-to-inspect month tooltips.
 */
@Composable
fun MonthlySecurityTrendChart(
    points: List<MonthlyScanTrendPoint>,
    modifier: Modifier = Modifier
) {
    val colors = LocalSentinelColors.current
    val safeColor = colors.protectedGreen
    val threatColor = colors.threatRed
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    var chartStyle by remember { mutableStateOf(TrendChartStyle.AREA_LINE) }
    var selectedIdx by remember(points) {
        val lastActive = points.indexOfLast { it.scanCount > 0 }.takeIf { it >= 0 } ?: (points.size - 1).coerceAtLeast(0)
        mutableIntStateOf(lastActive)
    }

    val safeAnim by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 550),
        label = "chart_reveal"
    )

    val maxSafe = max(1, points.maxOfOrNull { it.safeFilesCount } ?: 0)
    val maxThreats = max(1, points.maxOfOrNull { it.threatsCount } ?: 0)
    val maxVal = max(maxSafe, maxThreats)
    val hasAnyScanData = points.any { it.scanCount > 0 }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_trend_chart_card"),
        borderColor = colors.accentGold.copy(alpha = 0.55f)
    ) {
        // Header + Chart Style Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Monthly Scan Trend",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.brandTitle
                )
                Text(
                    text = "Scanned Threats vs. Safe Files (Last ${points.size} Months)",
                    style = MaterialTheme.typography.bodySmall,
                    color = labelColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Legend
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendItem(label = "Safe Files", color = safeColor)
                ChartLegendItem(label = "Threats", color = threatColor)
            }

            // Style Switcher
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TrendChartStyle.entries.forEach { style ->
                    FilterChip(
                        selected = chartStyle == style,
                        onClick = { chartStyle = style },
                        label = { Text(style.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("chart_style_${style.name.lowercase()}")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Tooltip Banner for Selected Month
        val selected = points.getOrNull(selectedIdx)
        if (selected != null) {
            val totalChecked = selected.safeFilesCount + selected.threatsCount
            val cleanRate = if (totalChecked > 0) ((selected.safeFilesCount * 100.0) / totalChecked).roundToInt() else 100
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("monthly_trend_selected_tooltip")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${selected.monthLabel} ${selected.year}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.accentGold
                        )
                        Text(
                            text = "${selected.scanCount} scan(s) • $cleanRate% clean",
                            style = MaterialTheme.typography.labelSmall,
                            color = labelColor
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${selected.safeFilesCount}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = safeColor
                            )
                            Text("Safe", style = MaterialTheme.typography.labelSmall, color = labelColor)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${selected.threatsCount}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = threatColor
                            )
                            Text("Threats", style = MaterialTheme.typography.labelSmall, color = labelColor)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Native Canvas Chart Area
        if (points.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .testTag("monthly_trend_canvas")
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val step = size.width.toFloat() / points.size.coerceAtLeast(1)
                            val tapped = (offset.x / step).toInt().coerceIn(0, points.lastIndex)
                            selectedIdx = tapped
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftPad = 8.dp.toPx()
                    val rightPad = 8.dp.toPx()
                    val topPad = 14.dp.toPx()
                    val bottomPad = 12.dp.toPx()

                    val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    // Horizontal dashed gridlines (4 levels)
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    for (i in 0..3) {
                        val y = topPad + (chartH * i / 3f)
                        drawLine(
                            color = gridColor.copy(alpha = 0.55f),
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + chartW, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (i < 3) dashEffect else null
                        )
                    }

                    val n = points.size
                    val slotW = chartW / n.coerceAtLeast(1)

                    fun xForIndex(i: Int): Float = leftPad + slotW * i + slotW * 0.5f
                    fun yForValue(v: Int): Float {
                        val ratio = (v.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) * safeAnim
                        return topPad + chartH - (ratio * chartH)
                    }

                    // Active month highlight column
                    val selX = xForIndex(selectedIdx.coerceIn(0, n - 1))
                    drawRect(
                        color = colors.accentGold.copy(alpha = 0.10f),
                        topLeft = Offset(selX - slotW * 0.42f, topPad),
                        size = Size(slotW * 0.84f, chartH)
                    )

                    if (chartStyle == TrendChartStyle.AREA_LINE) {
                        // Safe files smooth area & line
                        val safeOffsets = points.mapIndexed { idx, p -> Offset(xForIndex(idx), yForValue(p.safeFilesCount)) }
                        val threatOffsets = points.mapIndexed { idx, p -> Offset(xForIndex(idx), yForValue(p.threatsCount)) }

                        drawSmoothSeries(
                            offsets = safeOffsets,
                            baselineY = topPad + chartH,
                            lineColor = safeColor,
                            fillAlphaTop = 0.30f,
                            strokeWidthPx = 2.8.dp.toPx(),
                            selectedIndex = selectedIdx
                        )
                        drawSmoothSeries(
                            offsets = threatOffsets,
                            baselineY = topPad + chartH,
                            lineColor = threatColor,
                            fillAlphaTop = 0.28f,
                            strokeWidthPx = 2.8.dp.toPx(),
                            selectedIndex = selectedIdx
                        )
                    } else {
                        // Grouped Bar Comparison
                        val barW = (slotW * 0.28f).coerceIn(8.dp.toPx(), 20.dp.toPx())
                        val gap = 3.dp.toPx()
                        points.forEachIndexed { idx, p ->
                            val cx = xForIndex(idx)
                            val safeTop = yForValue(p.safeFilesCount)
                            val safeHeight = (topPad + chartH - safeTop).coerceAtLeast(if (p.safeFilesCount > 0) 4.dp.toPx() else 2.dp.toPx())
                            drawRoundRect(
                                color = safeColor,
                                topLeft = Offset(cx - barW - gap * 0.5f, topPad + chartH - safeHeight),
                                size = Size(barW, safeHeight),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )

                            val threatTop = yForValue(p.threatsCount)
                            val threatHeight = (topPad + chartH - threatTop).coerceAtLeast(if (p.threatsCount > 0) 4.dp.toPx() else 2.dp.toPx())
                            drawRoundRect(
                                color = threatColor,
                                topLeft = Offset(cx + gap * 0.5f, topPad + chartH - threatHeight),
                                size = Size(barW, threatHeight),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                        }
                    }
                }
            }

            // X-axis Month Labels (clickable for precise selection)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                points.forEachIndexed { idx, point ->
                    val isSelected = idx == selectedIdx
                    Text(
                        text = point.monthLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                        color = if (isSelected) colors.accentGold else labelColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { selectedIdx = idx }
                            .padding(vertical = 4.dp)
                            .testTag("chart_month_${point.monthLabel.lowercase()}")
                    )
                }
            }
        }

        if (!hasAnyScanData) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Run a Quick Scan or Full Device Scan to populate live monthly Safe Files vs. Threats trends.",
                style = MaterialTheme.typography.bodySmall,
                color = labelColor
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSmoothSeries(
    offsets: List<Offset>,
    baselineY: Float,
    lineColor: Color,
    fillAlphaTop: Float,
    strokeWidthPx: Float,
    selectedIndex: Int
) {
    if (offsets.isEmpty()) return

    val linePath = Path().apply {
        moveTo(offsets.first().x, offsets.first().y)
        for (i in 1 until offsets.size) {
            val prev = offsets[i - 1]
            val cur = offsets[i]
            val midX = (prev.x + cur.x) * 0.5f
            cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
        }
    }

    val areaPath = Path().apply {
        addPath(linePath)
        lineTo(offsets.last().x, baselineY)
        lineTo(offsets.first().x, baselineY)
        close()
    }

    drawPath(
        path = areaPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                lineColor.copy(alpha = fillAlphaTop),
                lineColor.copy(alpha = 0.02f)
            ),
            startY = 0f,
            endY = baselineY
        )
    )

    drawPath(
        path = linePath,
        color = lineColor,
        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    offsets.forEachIndexed { idx, pt ->
        val radius = if (idx == selectedIndex) 5.5.dp.toPx() else 3.2.dp.toPx()
        drawCircle(color = lineColor, radius = radius, center = pt)
        if (idx == selectedIndex) {
            drawCircle(color = Color.White, radius = 2.4.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun ChartLegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Compact dual-line live network traffic sparkline (Download vs. Upload throughput)
 * powered by real Android TrafficStats samples.
 */
@Composable
fun LiveTrafficSparkline(
    samples: List<NetworkTrafficSample>,
    modifier: Modifier = Modifier
) {
    val colors = LocalSentinelColors.current
    val dlColor = colors.protectedGreen
    val ulColor = colors.accentGold
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .testTag("live_traffic_sparkline")
    ) {
        val w = size.width
        val h = size.height
        val padY = 8.dp.toPx()
        val usableH = (h - padY * 2f).coerceAtLeast(1f)

        // Subtle baseline & midpoint grid
        drawLine(
            color = gridColor.copy(alpha = 0.45f),
            start = Offset(0f, h - padY),
            end = Offset(w, h - padY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = gridColor.copy(alpha = 0.30f),
            start = Offset(0f, padY + usableH * 0.5f),
            end = Offset(w, padY + usableH * 0.5f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        )

        if (samples.size < 2) return@Canvas

        val peak = max(
            1024L,
            samples.maxOf { max(it.downloadBytesPerSec, it.uploadBytesPerSec) }
        )
        val stepX = w / (samples.size - 1).coerceAtLeast(1)

        val dlPts = samples.mapIndexed { i, s ->
            val ratio = (s.downloadBytesPerSec.toFloat() / peak.toFloat()).coerceIn(0f, 1f)
            Offset(i * stepX, padY + usableH - ratio * usableH)
        }
        val ulPts = samples.mapIndexed { i, s ->
            val ratio = (s.uploadBytesPerSec.toFloat() / peak.toFloat()).coerceIn(0f, 1f)
            Offset(i * stepX, padY + usableH - ratio * usableH)
        }

        drawSmoothSeries(
            offsets = dlPts,
            baselineY = h - padY,
            lineColor = dlColor,
            fillAlphaTop = 0.24f,
            strokeWidthPx = 2.2.dp.toPx(),
            selectedIndex = dlPts.lastIndex
        )
        drawSmoothSeries(
            offsets = ulPts,
            baselineY = h - padY,
            lineColor = ulColor,
            fillAlphaTop = 0.16f,
            strokeWidthPx = 2.0.dp.toPx(),
            selectedIndex = ulPts.lastIndex
        )
    }
}
