package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.security.logs.ThreatOriginHub
import com.example.security.logs.ThreatOriginNodeStats
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import kotlin.math.hypot

private enum class MapFilterMode(val label: String) {
    ALL("All Origins"),
    DETECTED("My Detections"),
    GLOBAL_INTEL("Global Intel")
}

// Equirectangular projection helpers (lon: -180..180, lat: +78..-58)
private fun projectLonLat(lon: Double, lat: Double, width: Float, height: Float): Offset {
    val x = (((lon + 180.0) / 360.0) * width).toFloat()
    val clampedLat = lat.coerceIn(-58.0, 78.0)
    val y = (((78.0 - clampedLat) / 136.0) * height).toFloat()
    return Offset(x, y)
}

// Simplified natural-earth continent outlines (lon, lat pairs)
private val WORLD_CONTINENTS: List<List<Pair<Double, Double>>> = listOf(
    // North America
    listOf(
        -165.0 to 66.0, -140.0 to 70.0, -110.0 to 69.0, -82.0 to 64.0, -64.0 to 56.0,
        -55.0 to 47.0, -67.0 to 44.0, -76.0 to 35.0, -81.0 to 25.0, -90.0 to 29.0,
        -97.0 to 22.0, -88.0 to 16.0, -82.0 to 9.0, -92.0 to 15.0, -106.0 to 20.0,
        -117.0 to 32.0, -125.0 to 48.0, -140.0 to 59.0, -162.0 to 57.0
    ),
    // Greenland
    listOf(-52.0 to 60.0, -40.0 to 64.0, -22.0 to 73.0, -35.0 to 77.0, -56.0 to 74.0),
    // South America
    listOf(
        -79.0 to 9.0, -68.0 to 11.0, -50.0 to 1.0, -35.0 to -6.0, -39.0 to -18.0,
        -48.0 to -27.0, -58.0 to -38.0, -68.0 to -54.0, -74.0 to -48.0, -72.0 to -30.0,
        -81.0 to -5.0
    ),
    // Europe
    listOf(
        -9.0 to 37.0, -9.0 to 43.0, -2.0 to 48.0, 6.0 to 54.0, 10.0 to 58.0,
        5.0 to 61.0, 16.0 to 69.0, 31.0 to 70.0, 42.0 to 66.0, 56.0 to 64.0,
        52.0 to 50.0, 40.0 to 45.0, 29.0 to 41.0, 22.0 to 37.0, 14.0 to 41.0,
        5.0 to 43.0, -5.0 to 36.0
    ),
    // UK & Ireland
    listOf(-6.0 to 50.0, 2.0 to 52.0, -2.0 to 58.0, -8.0 to 55.0),
    // Africa
    listOf(
        -16.0 to 15.0, -6.0 to 35.0, 11.0 to 37.0, 25.0 to 32.0, 33.0 to 31.0,
        43.0 to 12.0, 51.0 to 11.0, 41.0 to -3.0, 35.0 to -24.0, 20.0 to -35.0,
        14.0 to -22.0, 10.0 to -2.0, 3.0 to 6.0, -13.0 to 8.0
    ),
    // Madagascar
    listOf(44.0 to -25.0, 49.0 to -13.0, 50.0 to -18.0, 46.0 to -25.0),
    // Asia (Eurasia East + India + Indochina)
    listOf(
        40.0 to 45.0, 52.0 to 50.0, 60.0 to 68.0, 95.0 to 74.0, 135.0 to 71.0,
        168.0 to 66.0, 160.0 to 54.0, 141.0 to 52.0, 132.0 to 42.0, 122.0 to 38.0,
        121.0 to 25.0, 108.0 to 20.0, 109.0 to 11.0, 101.0 to 6.0, 97.0 to 16.0,
        89.0 to 22.0, 77.0 to 8.0, 68.0 to 23.0, 58.0 to 25.0, 49.0 to 30.0,
        36.0 to 36.0
    ),
    // Japan
    listOf(130.0 to 31.0, 140.0 to 36.0, 145.0 to 43.0, 141.0 to 44.0, 136.0 to 36.0),
    // Indonesia / Maritime SEA
    listOf(96.0 to 5.0, 106.0 to -6.0, 120.0 to -8.0, 117.0 to 2.0, 104.0 to 1.0),
    // Australia
    listOf(
        114.0 to -22.0, 129.0 to -14.0, 142.0 to -11.0, 153.0 to -26.0,
        148.0 to -38.0, 136.0 to -35.0, 115.0 to -34.0
    ),
    // New Zealand
    listOf(167.0 to -45.0, 174.0 to -36.0, 178.0 to -38.0, 171.0 to -46.0)
)

/**
 * Interactive native Jetpack Compose World Map visualization showing where detected threats
 * and global threat-intelligence indicators emanate globally.
 */
@Composable
fun ThreatOriginWorldMapCard(
    originStats: List<ThreatOriginNodeStats>,
    modifier: Modifier = Modifier
) {
    val colors = LocalSentinelColors.current
    var filterMode by remember { mutableStateOf(MapFilterMode.ALL) }
    var selectedHub by remember(originStats) {
        mutableStateOf(
            originStats.firstOrNull { it.detectedCount > 0 }?.hub
                ?: originStats.firstOrNull()?.hub
                ?: ThreatOriginHub.NORTH_AMERICA
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "worldMapPulse")
    val pulseFraction by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseRadius"
    )

    val activeNodes = remember(originStats, filterMode) {
        when (filterMode) {
            MapFilterMode.ALL -> originStats
            MapFilterMode.DETECTED -> originStats.filter { it.detectedCount > 0 }
            MapFilterMode.GLOBAL_INTEL -> originStats.filter { it.globalIntelCount > 0 }
        }
    }

    val selectedStats = originStats.firstOrNull { it.hub == selectedHub }
        ?: ThreatOriginNodeStats(selectedHub, 0, 0, listOf("Phishing"), emptyList())
    val totalLocalDetected = originStats.sumOf { it.detectedCount }
    val totalGlobalIntel = originStats.sumOf { it.globalIntelCount }

    val landFill = if (colors.isDark) Color(0xFF1A2230) else Color(0xFFE7DFC8)
    val landStroke = colors.accentGold.copy(alpha = if (colors.isDark) 0.42f else 0.55f)
    val gridColor = colors.accentGold.copy(alpha = if (colors.isDark) 0.11f else 0.16f)
    val oceanStart = if (colors.isDark) Color(0xFF070B13) else Color(0xFFF6F1E3)
    val oceanEnd = if (colors.isDark) Color(0xFF0E1522) else Color(0xFFEDE4CE)

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("threat_origin_world_map_card"),
        borderColor = colors.accentGold.copy(alpha = 0.55f)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = "Global Threat Origins Map",
                    tint = colors.accentGold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Global Threat Origins Map",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.brandTitle
                    )
                    Text(
                        text = "$totalLocalDetected device detection(s) • $totalGlobalIntel threat-intel rule(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            StatusPill(
                text = "LIVE GEO",
                color = colors.accentGold,
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Filter Chips (All Origins / My Detections / Global Intel)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MapFilterMode.entries.forEach { mode ->
                FilterChip(
                    selected = filterMode == mode,
                    onClick = { filterMode = mode },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = colors.accentGold
                    ),
                    modifier = Modifier.testTag("world_map_mode_${mode.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Interactive World Map Canvas Overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(212.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(oceanStart, oceanEnd)))
                .testTag("world_map_canvas")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(originStats) {
                        detectTapGestures { tapOffset ->
                            val nearest = originStats.minByOrNull { node ->
                                val pos = projectLonLat(
                                    node.hub.longitude,
                                    node.hub.latitude,
                                    size.width.toFloat(),
                                    size.height.toFloat()
                                )
                                hypot(tapOffset.x - pos.x, tapOffset.y - pos.y)
                            }
                            if (nearest != null) {
                                selectedHub = nearest.hub
                            }
                        }
                    }
            ) {
                // 1. Graticule lat/lon grid
                drawGraticule(gridColor)

                // 2. Continent landmasses
                WORLD_CONTINENTS.forEach { polygon ->
                    if (polygon.size >= 3) {
                        val path = Path()
                        polygon.forEachIndexed { idx, (lon, lat) ->
                            val pt = projectLonLat(lon, lat, size.width, size.height)
                            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                        }
                        path.close()
                        drawPath(path = path, color = landFill)
                        drawPath(
                            path = path,
                            color = landStroke,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }

                // 3. Curved trajectory arcs from selected origin hub to other active hubs
                val selectedOffset = projectLonLat(selectedHub.longitude, selectedHub.latitude, size.width, size.height)
                val arcEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), phase = pulseFraction * -36f)
                activeNodes
                    .filter { it.hub != selectedHub && (it.detectedCount > 0 || it.globalIntelCount > 0) }
                    .take(4)
                    .forEach { targetNode ->
                        val targetPt = projectLonLat(targetNode.hub.longitude, targetNode.hub.latitude, size.width, size.height)
                        val midX = (selectedOffset.x + targetPt.x) / 2f
                        val midY = minOf(selectedOffset.y, targetPt.y) - 22.dp.toPx()
                        val arcPath = Path().apply {
                            moveTo(selectedOffset.x, selectedOffset.y)
                            quadraticTo(midX, midY.coerceAtLeast(8f), targetPt.x, targetPt.y)
                        }
                        val arcColor = if (targetNode.detectedCount > 0 || selectedStats.detectedCount > 0) {
                            colors.threatRed.copy(alpha = 0.5f)
                        } else {
                            colors.accentGold.copy(alpha = 0.35f)
                        }
                        drawPath(
                            path = arcPath,
                            color = arcColor,
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, pathEffect = arcEffect)
                        )
                    }

                // 4. Hotspot Beacons
                val maxWeight = (originStats.maxOfOrNull { it.totalWeight } ?: 1).coerceAtLeast(1)
                activeNodes.forEach { node ->
                    val center = projectLonLat(node.hub.longitude, node.hub.latitude, size.width, size.height)
                    val isSelected = node.hub == selectedHub
                    val hasLocalDetection = node.detectedCount > 0
                    val dotColor = if (hasLocalDetection) colors.threatRed else colors.accentGold
                    val baseRadius = (4.5f + (node.totalWeight.toFloat() / maxWeight) * 5.5f).dp.toPx()

                    // Pulsing radar halo
                    val rippleRadius = baseRadius + pulseFraction * 16.dp.toPx()
                    drawCircle(
                        color = dotColor.copy(alpha = (1f - pulseFraction) * if (hasLocalDetection) 0.55f else 0.35f),
                        radius = rippleRadius,
                        center = center,
                        style = Stroke(width = 1.8.dp.toPx())
                    )

                    // Soft glow fill
                    drawCircle(
                        color = dotColor.copy(alpha = 0.22f),
                        radius = baseRadius * 1.8f,
                        center = center
                    )

                    // Core marker
                    drawCircle(
                        color = dotColor,
                        radius = baseRadius,
                        center = center
                    )

                    // Selection reticle ring
                    if (isSelected) {
                        drawCircle(
                            color = Color.White,
                            radius = baseRadius + 4.dp.toPx(),
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            // Legend Overlay (Bottom-Left)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.84f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LegendDot(label = "Detected Threat", color = colors.threatRed)
                LegendDot(label = "Global Intel", color = colors.accentGold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Region Chips (accessible tap selection)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(originStats, key = { it.hub.code }) { stat ->
                val isSelected = stat.hub == selectedHub
                val countBadge = when (filterMode) {
                    MapFilterMode.DETECTED -> stat.detectedCount
                    MapFilterMode.GLOBAL_INTEL -> stat.globalIntelCount
                    MapFilterMode.ALL -> stat.detectedCount + stat.globalIntelCount
                }
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedHub = stat.hub },
                    label = {
                        Text(
                            text = "${stat.hub.code} • ${stat.hub.regionName} ($countBadge)",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (stat.detectedCount > 0) colors.threatContainer else MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = if (stat.detectedCount > 0) colors.threatRed else colors.accentGold
                    ),
                    modifier = Modifier.testTag("world_map_region_${stat.hub.code.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Selected Origin Region Detail Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(12.dp)
                .testTag("world_map_selected_region_detail")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedStats.hub.regionName} (${selectedStats.hub.countryLabel})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Coordinates: ${"%.1f".format(selectedStats.hub.latitude)}°, ${"%.1f".format(selectedStats.hub.longitude)}°",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = if (selectedStats.detectedCount > 0) {
                            "${selectedStats.detectedCount} BLOCKED"
                        } else {
                            "${selectedStats.globalIntelCount} INTEL"
                        },
                        color = if (selectedStats.detectedCount > 0) colors.threatRed else colors.accentGold,
                        containerColor = if (selectedStats.detectedCount > 0) colors.threatContainer else MaterialTheme.colorScheme.primaryContainer
                    )
                }

                Text(
                    text = "Common Threat Vectors: ${selectedStats.topCategories.joinToString(" • ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accentGold,
                    fontWeight = FontWeight.SemiBold
                )

                if (selectedStats.sampleIndicators.isNotEmpty()) {
                    Text(
                        text = "Tracked Indicators: ${selectedStats.sampleIndicators.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawGraticule(gridColor: Color) {
    val stroke = 0.8.dp.toPx()
    listOf(-30.0, 0.0, 30.0, 60.0).forEach { lat ->
        val start = projectLonLat(-180.0, lat, size.width, size.height)
        val end = projectLonLat(180.0, lat, size.width, size.height)
        drawLine(
            color = if (lat == 0.0) gridColor.copy(alpha = gridColor.alpha * 1.8f) else gridColor,
            start = start,
            end = end,
            strokeWidth = stroke
        )
    }
    listOf(-120.0, -60.0, 0.0, 60.0, 120.0).forEach { lon ->
        val start = projectLonLat(lon, 78.0, size.width, size.height)
        val end = projectLonLat(lon, -58.0, size.width, size.height)
        drawLine(
            color = gridColor,
            start = start,
            end = end,
            strokeWidth = stroke
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
