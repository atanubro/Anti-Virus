package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.PhoneLocked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.VaultItemEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatBytes
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.SentinelViewModel

@Composable
fun SecurityToolsScreen(
    viewModel: SentinelViewModel,
    onOpenReports: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDbUpdates: () -> Unit,
    onOpenInternetSecurity: () -> Unit,
    onOpenPrivacyAdvisor: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val generatedPassword by viewModel.generatedPassword.collectAsStateWithLifecycle()
    val pwdStrength by viewModel.passwordStrength.collectAsStateWithLifecycle()
    val breachResult by viewModel.breachResult.collectAsStateWithLifecycle()
    val isCheckingBreach by viewModel.isCheckingBreach.collectAsStateWithLifecycle()
    val checksumResult by viewModel.checksumResult.collectAsStateWithLifecycle()
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current
    val clipboard = LocalClipboardManager.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var pwdLength by remember { mutableFloatStateOf(18f) }
    var useUpper by remember { mutableStateOf(true) }
    var useLower by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var useSymbols by remember { mutableStateOf(true) }
    var testPasswordInput by remember { mutableStateOf("") }
    var expectedHashInput by remember { mutableStateOf("") }
    var showBiometricPromptForVault by remember { mutableStateOf(false) }
    var pendingExportItem by remember { mutableStateOf<VaultItemEntity?>(null) }

    val hashFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.checkFileIntegrity(uri, expectedHashInput)
    }
    val vaultAddPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.addFileToVault(uri, isRansomwareBackup = false)
    }
    val vaultExportPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val item = pendingExportItem
        if (uri != null && item != null) {
            viewModel.exportVaultFile(item, uri)
            pendingExportItem = null
        }
    }

    if (showBiometricPromptForVault) {
        BiometricLockGate(
            title = "Unlock Secure File Vault",
            subtitle = "Authenticate with biometrics or device credentials to access AES-256-GCM encrypted files.",
            onAuthenticated = {
                viewModel.setVaultUnlocked(true)
                showBiometricPromptForVault = false
            }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("tools_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Security Tools", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Passwords, Breach k-Anonymity, SHA-256 Integrity, Keystore Vault & Reports", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Passwords") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("File Hash") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Vault") })
                Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Suite") })
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Strong Password Generator
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Key, contentDescription = null, tint = colors.cyanAccent)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("CSPRNG Strong Password Generator", style = MaterialTheme.typography.titleMedium)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    borderColor = colors.cyanAccent.copy(alpha = 0.5f)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = generatedPassword,
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                            modifier = Modifier.weight(1f).testTag("generated_password_text")
                                        )
                                        IconButton(onClick = {
                                            clipboard.setText(AnnotatedString(generatedPassword))
                                            viewModel.showMessage("Generated password copied to clipboard.")
                                        }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy password")
                                        }
                                        IconButton(
                                            onClick = { viewModel.regeneratePassword(pwdLength.toInt(), useUpper, useLower, useDigits, useSymbols) },
                                            modifier = Modifier.testTag("regenerate_password_btn")
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = "Regenerate password")
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Length: ${pwdLength.toInt()} characters", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = pwdLength,
                                    onValueChange = {
                                        pwdLength = it
                                        viewModel.regeneratePassword(it.toInt(), useUpper, useLower, useDigits, useSymbols)
                                    },
                                    valueRange = 8f..40f
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    CheckOption("A-Z", useUpper) { useUpper = it }
                                    CheckOption("a-z", useLower) { useLower = it }
                                    CheckOption("0-9", useDigits) { useDigits = it }
                                    CheckOption("!@#", useSymbols) { useSymbols = it }
                                }
                            }
                        }

                        // Offline Strength & k-Anonymity Breach Checker
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Password, contentDescription = null, tint = colors.cyanAccent)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Offline Strength & Breach Checker", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    "Strength runs 100% offline. Optional breach check uses k-Anonymity (sends ONLY first 5 characters of SHA-1 hash — never transmits your password).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = testPasswordInput,
                                    onValueChange = {
                                        testPasswordInput = it
                                        viewModel.evaluatePasswordStrength(it)
                                    },
                                    label = { Text("Enter password to audit locally") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("password_checker_input")
                                )

                                pwdStrength?.let { report ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val sColor = when {
                                        report.score >= 75 -> colors.protectedGreen
                                        report.score >= 45 -> colors.warningAmber
                                        else -> colors.threatRed
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${report.label} (${report.score}/100)", style = MaterialTheme.typography.titleSmall, color = sColor)
                                        Text("${"%.1f".format(report.entropyBits)} bits entropy", style = MaterialTheme.typography.labelSmall)
                                    }
                                    LinearProgressIndicator(
                                        progress = { report.score / 100f },
                                        color = sColor,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                                    )
                                    report.feedback.forEach { fb ->
                                        Text("• $fb", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { viewModel.checkPasswordBreach(testPasswordInput) },
                                    enabled = testPasswordInput.isNotEmpty() && !isCheckingBreach,
                                    modifier = Modifier.fillMaxWidth().testTag("check_breach_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(if (isCheckingBreach) "Checking k-Anonymity…" else "Check Breach Exposure (k-Anonymity)")
                                }

                                breachResult?.let { br ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    val bColor = if (br.isCompromised) colors.threatRed else if (br.checkedOnline) colors.protectedGreen else colors.warningAmber
                                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = bColor) {
                                        Text(br.message, style = MaterialTheme.typography.bodySmall, color = bColor)
                                        if (br.sha1PrefixSent.isNotBlank()) {
                                            Text("SHA-1 Prefix queried: ${br.sha1PrefixSent}***** (password stayed on device)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("File Integrity & SHA-256 Checksum Generator", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Verify downloaded APKs or documents against publisher SHA-256 checksums using Android Storage Access Framework.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = expectedHashInput,
                                    onValueChange = { expectedHashInput = it },
                                    label = { Text("Optional expected SHA-256 hash to verify") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("expected_sha256_input")
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { hashFilePicker.launch(arrayOf("*/*")) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_file_hash_btn"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Select File to Compute SHA-256")
                                }

                                checksumResult?.let { res ->
                                    Spacer(modifier = Modifier.height(12.dp))
                                    val matchColor = when (res.matchesExpected) {
                                        true -> colors.protectedGreen
                                        false -> colors.threatRed
                                        null -> colors.cyanAccent
                                    }
                                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = matchColor) {
                                        Text("${res.fileName} (${formatBytes(res.sizeBytes)})", style = MaterialTheme.typography.titleSmall)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("SHA-256:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(res.sha256, style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily))
                                        res.matchesExpected?.let { ok ->
                                            Spacer(modifier = Modifier.height(6.dp))
                                            StatusPill(
                                                text = if (ok) "INTEGRITY VERIFIED — EXACT MATCH" else "MISMATCH — FILE ALTERED",
                                                color = matchColor,
                                                containerColor = matchColor.copy(alpha = 0.16f)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedButton(onClick = {
                                            clipboard.setText(AnnotatedString(res.sha256))
                                            viewModel.showMessage("SHA-256 copied to clipboard.")
                                        }) {
                                            Text("Copy SHA-256")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!vaultUnlocked) {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = colors.cyanAccent) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = colors.cyanAccent, modifier = Modifier.size(44.dp))
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text("Encrypted Secure File Vault", style = MaterialTheme.typography.titleLarge)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "Files stored in SentinelGuard Vault are encrypted at rest with hardware-backed Android Keystore AES-256-GCM keys and gated behind Biometric authentication.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        Button(
                                            onClick = { showBiometricPromptForVault = true },
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("unlock_vault_btn"),
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Icon(Icons.Default.Fingerprint, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Unlock Vault (${vaultItems.size} file(s))")
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { vaultAddPicker.launch(arrayOf("*/*")) },
                                        modifier = Modifier.weight(1f).testTag("vault_add_file_btn"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Encrypt File")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.setVaultUnlocked(false) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("Lock") }
                                }
                            }
                            if (vaultItems.isEmpty()) {
                                item {
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text("Vault is empty. Add sensitive PDFs, recovery keys, or ID copies to encrypt them locally with AES-256-GCM.", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            } else {
                                items(vaultItems, key = { it.id }) { item ->
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Verified, contentDescription = null, tint = colors.protectedGreen)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(item.originalName, style = MaterialTheme.typography.titleSmall)
                                                Text("${formatBytes(item.fileSizeBytes)} • AES-256-GCM • ${formatTimestamp(item.addedAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = {
                                                pendingExportItem = item
                                                vaultExportPicker.launch(item.originalName)
                                            }) {
                                                Icon(Icons.Default.Download, contentDescription = "Decrypt and export")
                                            }
                                            IconButton(onClick = { viewModel.deleteVaultFile(item) }) {
                                                Icon(Icons.Default.DeleteForever, contentDescription = "Delete encrypted file", tint = colors.threatRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item { SectionHeader("Security Utilities & Reports") }
                        item {
                            ToolActionCard("Security Reports (PDF & CSV)", "Export scan history, threat findings & device audit", Icons.Default.Assessment, "tool_reports_btn", onOpenReports)
                        }
                        item {
                            ToolActionCard("Security Activity History", "Full timeline of scans, real-time events & alerts", Icons.Default.History, "tool_history_btn", onOpenHistory)
                        }
                        item {
                            ToolActionCard("Malware Database Updates", "Inspect signature versions, SHA-256 digest & update", Icons.Default.CloudDone, "tool_db_btn", onOpenDbUpdates)
                        }
                        item {
                            ToolActionCard("Safe URL Checker", "Verify suspicious links against phishing & C2 databases", Icons.Default.Security, "tool_url_btn", onOpenInternetSecurity)
                        }
                        item {
                            ToolActionCard("Application Permission Manager", "Audit sensitive permissions & open OS controls", Icons.Default.CheckCircle, "tool_perm_btn", onOpenPrivacyAdvisor)
                        }

                        item { SectionHeader("Device Theft & Emergency Security Checklist") }
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.PhoneLocked, contentDescription = null, tint = colors.warningAmber)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Anti-Theft & Emergency Preparedness", style = MaterialTheme.typography.titleSmall)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                listOf(
                                    "Enable Google Find My Device & Theft Detection Lock in Android Security Settings.",
                                    "Set a SIM Card PIN lock so thieves cannot move your SIM to another phone to receive bank OTPs.",
                                    "Hide sensitive notification previews (especially OTPs) on your lock screen.",
                                    "Record your device IMEI (*#06#) securely offline for carrier blacklisting if lost.",
                                    "If stolen: remotely lock/erase via Find My Device, freeze SIM with carrier, and revoke active banking/Google sessions."
                                ).forEach { step ->
                                    Text("• $step", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 3.dp))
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
private fun CheckOption(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ToolActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = title, tint = LocalSentinelColors.current.cyanAccent, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
