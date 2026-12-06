package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.security.cleanup.CleanupCategory
import com.example.security.cleanup.SmartCleanupEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.GoldenCircuitBackdrop
import com.example.ui.components.SectionHeader
import com.example.ui.components.SentinelTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.viewmodel.SentinelViewModel

@Composable
fun SmartCleanupScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val report by viewModel.cleanupReport.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanningCleanup.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    val selectedCategories = remember {
        mutableStateMapOf(
            CleanupCategory.CACHE to true,
            CleanupCategory.TEMP_JUNK to true,
            CleanupCategory.RESIDUAL_APK to true,
            CleanupCategory.DUPLICATE_PHOTOS to true
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 40)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.scanPhotosForDuplicates(uris)
        }
    }

    val safFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.scanSafFolderForCleanup(treeUri)
        }
    }

    LaunchedEffect(Unit) {
        if (report == null) {
            viewModel.refreshSmartCleanup()
        }
    }

    val currentReport = report
    val selectedItems = remember(currentReport, selectedCategories.toMap()) {
        currentReport?.items?.filter { selectedCategories[it.category] == true }.orEmpty()
    }
    val selectedBytes = selectedItems.sumOf { it.sizeBytes }

    GoldenCircuitBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                SentinelTopBar(
                    title = "Smart Cleanup",
                    subtitle = "Junk files, app cache & duplicate photo finder",
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { viewModel.refreshSmartCleanup() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("cleanup_refresh_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Rescan storage", tint = colors.accentGold)
                        }
                    }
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
                if (isScanning) {
                    item {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.accentGold
                        )
                    }
                }

                // 1. Golden Circular Storage Gauge Hero (Protiron Junk Cleaner aesthetic)
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cleanup_hero_card"),
                        borderColor = colors.accentGold.copy(alpha = 0.65f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val gaugeSweep by animateFloatAsState(
                                targetValue = if (isScanning) 0.72f else (currentReport?.usedDevicePercent ?: 0.35f),
                                animationSpec = tween(700),
                                label = "storageGaugeSweep"
                            )
                            Box(
                                modifier = Modifier.size(184.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 14.dp.toPx()
                                    drawArc(
                                        color = colors.accentGold.copy(alpha = 0.16f),
                                        startAngle = 140f,
                                        sweepAngle = 260f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(
                                            listOf(colors.accentGold, colors.brandTitle, colors.accentGold)
                                        ),
                                        startAngle = 140f,
                                        sweepAngle = 260f * gaugeSweep,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.CleaningServices,
                                        contentDescription = null,
                                        tint = colors.accentGold,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = SmartCleanupEngine.formatBytes(selectedBytes),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colors.brandTitle
                                    )
                                    Text(
                                        text = if (selectedBytes > 0L) "Reclaimable Junk" else "Storage Clean",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (currentReport != null && currentReport.totalDeviceBytes > 0L) {
                                val usedPct = (currentReport.usedDevicePercent * 100).toInt()
                                Text(
                                    text = "Device Storage: ${SmartCleanupEngine.formatBytes(currentReport.availableDeviceBytes)} free of ${SmartCleanupEngine.formatBytes(currentReport.totalDeviceBytes)} ($usedPct% used)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if ((currentReport?.lastFreedBytes ?: 0L) > 0L) {
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusPill(
                                    text = "Freed ${SmartCleanupEngine.formatBytes(currentReport!!.lastFreedBytes)} this session",
                                    color = colors.protectedGreen,
                                    containerColor = colors.protectedContainer
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            GoldGradientButton(
                                text = if (selectedItems.isNotEmpty()) {
                                    "CLEAN NOW (${SmartCleanupEngine.formatBytes(selectedBytes)})"
                                } else {
                                    "SCAN STORAGE NOW"
                                },
                                onClick = {
                                    if (selectedItems.isNotEmpty()) {
                                        viewModel.executeSmartCleanup(selectedItems)
                                    } else {
                                        viewModel.refreshSmartCleanup()
                                    }
                                },
                                icon = Icons.Default.DeleteSweep,
                                enabled = !isScanning,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cleanup_clean_now_btn")
                            )
                        }
                    }
                }

                // 2. Category Selection Card (Cache, Temp Files, Residual APKs, Duplicate Photos)
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cleanup_categories_card")
                    ) {
                        Text(
                            text = "Cleanup Categories",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CleanupCategory.entries.forEach { cat ->
                            val count = currentReport?.countForCategory(cat) ?: 0
                            val bytes = currentReport?.bytesForCategory(cat) ?: 0L
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = selectedCategories[cat] == true,
                                    onCheckedChange = { selectedCategories[cat] = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.accentGold,
                                        checkmarkColor = colors.goldInk
                                    ),
                                    modifier = Modifier.testTag("cleanup_cat_${cat.name.lowercase()}")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(cat.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = SmartCleanupEngine.formatBytes(bytes),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (bytes > 0L) colors.accentGold else colors.protectedGreen
                                    )
                                    Text(
                                        text = "$count item(s)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Zero-Permission Duplicate Photo Picker & SAF Folder Scanner
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cleanup_photo_saf_card")
                    ) {
                        Text(
                            text = "Duplicate Photos & Folder Inspector",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Uses Android's zero-permission Photo Picker & Storage Access Framework to detect exact SHA-256 duplicate photos and residual APKs without broad storage permissions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("cleanup_pick_photos_btn")
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = colors.accentGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Check Photos", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { safFolderLauncher.launch(null) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("cleanup_pick_folder_btn")
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = colors.accentGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Scan Folder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // 4. Detected Items & Duplicate Photo Groups
                val itemsList = currentReport?.items.orEmpty()
                item {
                    SectionHeader(
                        title = "Detected Files (${itemsList.size})",
                        actionLabel = if ((currentReport?.photosCheckedCount ?: 0) > 0) {
                            "${currentReport?.photosCheckedCount} photos hashed"
                        } else null
                    )
                }

                if (itemsList.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No junk cache, temp files, or duplicate photos found in accessible storage. Use 'Check Photos' or 'Scan Folder' above to inspect additional media or downloads.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(itemsList.take(30), key = { it.id }) { item ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.duplicateOfName?.let { "Exact duplicate of $it" } ?: item.category.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusPill(
                                    text = SmartCleanupEngine.formatBytes(item.sizeBytes),
                                    color = colors.accentGold,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}
