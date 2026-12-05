package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.security.apps.InstalledAppSecurityInfo
import com.example.security.audit.AuditStatus
import com.example.security.web.VerdictLevel
import com.example.ui.components.AnimatedSecurityShieldGauge
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SecurityPosture
import com.example.ui.components.SentinelTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBytes
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.SentinelViewModel
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@Composable
fun PrivacyAdvisorScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val summaries by viewModel.privacySummaries.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current
    var expandedCategory by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Privacy Advisor",
                subtitle = "14 sensitive permission categories audited",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.refreshInstalledApps() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh permissions")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = colors.cyanAccent.copy(alpha = 0.45f)) {
                    Text("Clipboard & Privacy Hygiene", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "SentinelGuard never reads or collects your clipboard contents. Android 13+ automatically clears clipboard history after 1 hour; avoid copying raw banking passwords or crypto seed phrases.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        }) { Text("Accessibility") }
                        OutlinedButton(onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
                        }) { Text("Device Admins") }
                    }
                }
            }

            items(summaries, key = { it.category.name }) { summary ->
                val isExpanded = expandedCategory == summary.category.name
                val riskColor = when {
                    summary.category.riskWeight >= 20 && summary.apps.isNotEmpty() -> colors.threatRed
                    summary.category.riskWeight >= 14 && summary.apps.isNotEmpty() -> colors.warningAmber
                    else -> colors.cyanAccent
                }
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { expandedCategory = if (isExpanded) null else summary.category.name }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(summary.category.label, style = MaterialTheme.typography.titleMedium)
                            Text(summary.category.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill("${summary.apps.size} app(s)", riskColor, riskColor.copy(alpha = 0.16f))
                    }

                    if (isExpanded) {
                        Spacer(modifier = Modifier.height(10.dp))
                        if (summary.apps.isEmpty()) {
                            Text("No visible installed apps request this permission.", style = MaterialTheme.typography.bodySmall, color = colors.protectedGreen)
                        } else {
                            summary.apps.forEach { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.appName, style = MaterialTheme.typography.titleSmall)
                                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    TextButton(onClick = {
                                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}"))
                                        runCatching { context.startActivity(intent) }
                                    }) {
                                        Text("Settings")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.package_visibility_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun AppManagerScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val apps by viewModel.installedApps.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var query by remember { mutableStateOf("") }
    var filterRisk by remember { mutableStateOf("ALL") }
    var selectedApp by remember { mutableStateOf<InstalledAppSecurityInfo?>(null) }

    val filtered = remember(apps, query, filterRisk) {
        apps.filter { app ->
            val matchesQuery = query.isBlank() ||
                app.appName.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val matchesRisk = filterRisk == "ALL" || app.riskLevel == filterRisk
            matchesQuery && matchesRisk
        }
    }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Application Manager",
                subtitle = "${apps.size} visible installed apps",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.refreshInstalledApps() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh apps")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search apps by name or package") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("app_manager_search")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL", "HIGH", "MEDIUM", "LOW").forEach { lvl ->
                        FilterChip(
                            selected = filterRisk == lvl,
                            onClick = { filterRisk = lvl },
                            label = { Text(lvl) }
                        )
                    }
                }
            }

            items(filtered, key = { it.packageName }) { app ->
                val rColor = when (app.riskLevel) {
                    "HIGH" -> colors.threatRed
                    "MEDIUM" -> colors.warningAmber
                    else -> colors.protectedGreen
                }
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { selectedApp = app }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.appName, style = MaterialTheme.typography.titleMedium)
                            Text("${app.packageName} • v${app.versionName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${app.installerSource} • ${app.privacyCategories.size} sensitive permission(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill("${app.riskLevel} (${app.riskScore})", rColor, rColor.copy(alpha = 0.16f))
                    }
                }
            }
        }

        selectedApp?.let { app ->
            AlertDialog(
                onDismissRequest = { selectedApp = null },
                title = { Text(app.appName) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Package: ${app.packageName}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                        Text("Version: ${app.versionName} • Installed: ${formatTimestamp(app.installedAt)}", style = MaterialTheme.typography.bodySmall)
                        Text("Source: ${app.installerSource}", style = MaterialTheme.typography.bodySmall)
                        Text("Cert SHA-256: ${app.certSha256.take(28)}…", style = MaterialTheme.typography.labelSmall)
                        Text("Sensitive Access: ${app.privacyCategories.joinToString { it.label }.ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Advice: ${app.recommendations.firstOrNull().orEmpty()}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                },
                confirmButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}"))
                            runCatching { context.startActivity(intent) }
                        }) { Text("App Settings") }
                        if (!app.isSystemApp && app.packageName != context.packageName) {
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))
                                    runCatching { context.startActivity(intent) }
                                    selectedApp = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.threatRed)
                            ) { Text("Uninstall") }
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { selectedApp = null }) { Text("Close") }
                }
            )
        }
    }
}

@Composable
fun AntiScamScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit,
    onOpenQrScanner: () -> Unit
) {
    val scamResult by viewModel.scamResult.collectAsStateWithLifecycle()
    val sharedText by viewModel.incomingSharedText.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var inputText by remember(sharedText) { mutableStateOf(sharedText.orEmpty()) }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Anti-Scam Protection",
                subtitle = "English, Hindi (हिन्दी) & Bengali (বাংলা) analyzer",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Suspicious SMS, Email & Payment Link Analyzer", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Paste any suspicious message or share directly from your SMS/Messaging app to SentinelGuard without granting SMS inbox permissions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text("Paste SMS, email text, or payment link") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("antiscam_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.analyzeScamText(inputText) },
                            modifier = Modifier.weight(1f).testTag("antiscam_analyze_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Analyze Text")
                        }
                        OutlinedButton(onClick = onOpenQrScanner, shape = RoundedCornerShape(12.dp)) {
                            Text("Scan QR")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Test Multilingual Scam Samples:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                inputText = "URGENT: Your SBI KYC will expire tonight! Click http://sbi-kyc-update-verify.xyz and enter OTP immediately."
                                viewModel.analyzeScamText(inputText)
                            },
                            label = { Text("English") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                inputText = "आपका बैंक केवाईसी अपडेट बंद हो जाएगा। कृपया अपना ओटीपी बताएं या लिंक पर क्लिक करें: http://paytm-cashback-kyc-alert.click"
                                viewModel.analyzeScamText(inputText)
                            },
                            label = { Text("हिन्दी") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                inputText = "আপনার বিকাশ অ্যাকাউন্ট ব্লক করা হয়েছে। পুরস্কার পেতে পিন দিন: http://bkash-reward-claim-free.top"
                                viewModel.analyzeScamText(inputText)
                            },
                            label = { Text("বাংলা") }
                        )
                    }
                }
            }

            scamResult?.let { res ->
                val vColor = when (res.verdict) {
                    VerdictLevel.SAFE -> colors.protectedGreen
                    VerdictLevel.CAUTION -> colors.warningAmber
                    VerdictLevel.SUSPICIOUS -> colors.warningAmber
                    VerdictLevel.DANGEROUS -> colors.threatRed
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = vColor) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Language: ${res.detectedLanguage}", style = MaterialTheme.typography.titleSmall)
                            StatusPill("${res.verdict.name} (${res.riskScore}/100)", vColor, vColor.copy(alpha = 0.16f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        res.matchedIndicators.forEach { ind ->
                            Text("• $ind", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(res.recommendation, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = vColor)
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Banking & Payment Fraud Defense Tips", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    listOf(
                        "Banks, UPI apps, bKash, and Nagad NEVER ask for your OTP, CVV, or PIN via SMS, call, or web form.",
                        "Scanning a QR code or entering your UPI PIN ALWAYS sends money—never receives a refund or prize.",
                        "Government or police agencies never conduct 'digital arrests' over video calls or demand urgent transfers.",
                        "Always verify bank notices by opening the official banking app directly—not via SMS links."
                    ).forEach { tip ->
                        Text("• $tip", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
fun QrSecurityScannerScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val qrResult by viewModel.qrResult.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var hasCameraPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var manualPayload by remember { mutableStateOf("") }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) { viewModel.clearQrResult() }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "QR Security Scanner",
                subtitle = "Inspect URLs, UPI & Wi-Fi QR codes safely",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                if (hasCameraPermission) {
                    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
                    DisposableEffect(Unit) {
                        onDispose { cameraExecutor.shutdown() }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@addListener
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val scanner = BarcodeScanning.getClient()
                                    val analysis = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                        val mediaImage = imageProxy.image
                                        if (mediaImage != null) {
                                            val inputImg = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                            scanner.process(inputImg)
                                                .addOnSuccessListener { barcodes ->
                                                    val raw = barcodes.firstOrNull()?.rawValue
                                                    if (!raw.isNullOrBlank()) {
                                                        viewModel.analyzeQrPayload(raw)
                                                    }
                                                }
                                                .addOnCompleteListener { imageProxy.close() }
                                        } else {
                                            imageProxy.close()
                                        }
                                    }
                                    runCatching {
                                        cameraProvider.unbindAll()
                                        cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = colors.cyanAccent)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Camera Permission Optional", style = MaterialTheme.typography.titleSmall)
                                Text("Grant Camera access for live QR scanning, or paste a decoded QR payload below.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.testTag("qr_request_camera_btn")
                        ) { Text("Enable Live Camera QR Scanner") }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Manual QR Payload Inspector", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = manualPayload,
                        onValueChange = { manualPayload = it },
                        label = { Text("Paste QR URL, upi://pay, or WIFI: string") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("qr_manual_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.analyzeQrPayload(manualPayload) },
                        modifier = Modifier.fillMaxWidth().testTag("qr_analyze_manual_btn")
                    ) { Text("Analyze QR Payload") }
                }
            }

            qrResult?.let { res ->
                val vColor = when (res.verdict) {
                    VerdictLevel.SAFE -> colors.protectedGreen
                    VerdictLevel.CAUTION -> colors.warningAmber
                    VerdictLevel.SUSPICIOUS -> colors.warningAmber
                    VerdictLevel.DANGEROUS -> colors.threatRed
                }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = vColor) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(res.summary, style = MaterialTheme.typography.titleSmall, color = vColor, modifier = Modifier.weight(1f))
                            StatusPill("${res.payloadType} • ${res.verdict.name}", vColor, vColor.copy(alpha = 0.16f))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(res.rawPayload, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(6.dp))
                        res.reasons.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }

                        if (res.payloadType == "URL" && res.verdict == VerdictLevel.SAFE) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(onClick = {
                                val normalized = res.urlAnalysis?.normalizedUrl ?: res.rawPayload
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized))) }
                            }) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Safe Link in Browser")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceAuditScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val audit by viewModel.deviceAudit.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Device Security Audit",
                subtitle = "Transparent 0–100 configuration scoring",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.runDeviceAudit() }, modifier = Modifier.testTag("audit_refresh_btn")) {
                        Icon(Icons.Default.Refresh, contentDescription = "Re-run Audit")
                    }
                }
            )
        }
    ) { padding ->
        val report = audit
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (report != null) {
                item {
                    val posture = when {
                        report.score >= 85 -> SecurityPosture.PROTECTED
                        report.score >= 60 -> SecurityPosture.ATTENTION
                        else -> SecurityPosture.THREAT
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            AnimatedSecurityShieldGauge(score = report.score, posture = posture, size = 164.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("${report.deviceModel} • ${report.androidVersion}", style = MaterialTheme.typography.titleSmall)
                            Text("Security Patch: ${report.securityPatch} • ${report.earnedPoints}/${report.maxPossiblePoints} pts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                items(report.checks, key = { it.id }) { chk ->
                    val (icon, tint) = when (chk.status) {
                        AuditStatus.PASS -> Icons.Default.CheckCircle to colors.protectedGreen
                        AuditStatus.WARNING -> Icons.Default.Warning to colors.warningAmber
                        AuditStatus.CRITICAL -> Icons.Default.Error to colors.threatRed
                        AuditStatus.UNAVAILABLE -> Icons.Default.Info to colors.cyanAccent
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(icon, contentDescription = chk.status.name, tint = tint, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(chk.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Text("${chk.earnedPoints}/${chk.weightPoints} pts", style = MaterialTheme.typography.labelSmall, color = tint)
                                }
                                Text(chk.currentValue, style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = tint)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(chk.recommendation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (chk.settingsAction != null && chk.status != AuditStatus.PASS) {
                                    TextButton(
                                        onClick = { runCatching { context.startActivity(Intent(chk.settingsAction)) } },
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Open Android Settings")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RansomwareShieldScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val audit by viewModel.ransomwareAudit.collectAsStateWithLifecycle()
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    val backupPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.addFileToVault(uri, isRansomwareBackup = true)
    }

    val backups = vaultItems.filter { it.isRansomwareBackup }

    Scaffold(
        topBar = {
            SentinelTopBar(
                title = "Ransomware Protection",
                subtitle = "Extension watch, permission audit & encrypted backups",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val elevated = audit?.isElevatedRisk == true
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (elevated) colors.threatRed else colors.protectedGreen
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (elevated) Icons.Default.Warning else Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (elevated) colors.threatRed else colors.protectedGreen,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (elevated) "Ransomware Indicators Observed" else "Ransomware Shield Active",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = audit?.statusText ?: "Checking monitored files & Device Admin permissions…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Transparency Notice: Under Android's security sandbox, non-root apps cannot intercept or recover every arbitrary file on internal storage. Back up critical documents below into Keystore AES-256-GCM isolated storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Button(
                    onClick = { backupPicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ransomware_add_backup_btn"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Encrypt & Back Up Important File (AES-256-GCM)")
                }
            }

            item { SectionHeader("Encrypted Ransomware Backups (${backups.size})") }
            if (backups.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No important files backed up yet. Selected files are encrypted with Android Keystore AES-256-GCM inside SentinelGuard's isolated private storage.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                items(backups, key = { it.id }) { item ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = colors.protectedGreen)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.originalName, style = MaterialTheme.typography.titleSmall)
                                Text("${formatBytes(item.fileSizeBytes)} • ${formatTimestamp(item.addedAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.deleteVaultFile(item) }) {
                                Icon(Icons.Default.DeleteForever, contentDescription = "Delete backup", tint = colors.threatRed)
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Emergency Ransomware Response Checklist", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    listOf(
                        "1. Disconnect Wi-Fi & Mobile Data immediately to halt remote command-and-control communication.",
                        "2. Do NOT pay a ransom—payment never guarantees decryption keys.",
                        "3. Boot into Android Safe Mode (hold Power > long-press Power Off) to disable malicious overlay/locker apps.",
                        "4. Revoke suspicious Device Administrator & Accessibility privileges in Android Settings, then uninstall the malicious app.",
                        "5. Restore important files from your encrypted backups or offline copies."
                    ).forEach { step ->
                        Text(step, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 3.dp))
                    }
                }
            }
        }
    }
}
