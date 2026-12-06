package com.example.security.scanner

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import com.example.data.local.AllowlistItemEntity
import com.example.data.local.ScanRecordEntity
import com.example.data.local.SecurityAlertEntity
import com.example.data.local.SecurityDao
import com.example.data.local.SecurityLogEntity
import com.example.data.local.ThreatFindingEntity
import com.example.data.local.ThreatSignatureEntity
import com.example.data.preferences.ScanSensitivity
import com.example.security.crypto.KeystoreCryptoManager
import com.example.security.threatintel.ThreatIntelligenceManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import kotlin.math.ln

enum class ScanMode(val displayName: String, val subtitle: String) {
    QUICK("Quick Scan", "Scans installed user apps, active permissions & app sandbox"),
    FULL("Full Device Scan", "Deep inspection of all visible apps, certificates & sandbox files"),
    DEEP("Deep Static APK Scan", "Includes APK archive inspection, YARA patterns & entropy checks"),
    INSTALLED_APPS("Installed Apps Scan", "Static security & heuristic audit of installed applications"),
    APK_FILE("APK File Scan", "Inspect a selected .apk file safely for signatures & manifest risks"),
    CUSTOM_FILE("Custom File Scan", "Scan a user-selected file via Storage Access Framework"),
    CUSTOM_FOLDER("Custom Folder / Downloads", "Scan files inside a user-selected folder (e.g., Downloads)")
}

data class ScanProgressState(
    val isScanning: Boolean = false,
    val isPaused: Boolean = false,
    val mode: ScanMode = ScanMode.QUICK,
    val progressFraction: Float = 0f,
    val currentTarget: String = "",
    val itemsScanned: Int = 0,
    val totalEstimatedItems: Int = 0,
    val confirmedThreats: Int = 0,
    val suspiciousCount: Int = 0,
    val potentialRiskCount: Int = 0,
    val elapsedMs: Long = 0L,
    val liveFindings: List<ThreatFindingEntity> = emptyList(),
    val lastCompletedScanId: Long? = null,
    val statusMessage: String = "Ready to scan"
)

/**
 * Multi-layer antivirus scanning engine performing genuine SHA-256 signature lookups,
 * YARA-compatible pattern matching, static APK & permission heuristic analysis,
 * certificate verification, Shannon entropy inspection, and ZIP-bomb protection.
 */
class AntivirusScannerEngine(
    private val context: Context,
    private val dao: SecurityDao,
    private val crypto: KeystoreCryptoManager,
    private val threatIntel: ThreatIntelligenceManager
) {
    companion object {
        // Strict memory, CPU & archive decompression-bomb limits (OWASP MASVS)
        private const val MAX_FILE_SCAN_BYTES = 35L * 1024 * 1024 // 35 MB
        private const val MAX_YARA_TEXT_BYTES = 2 * 1024 * 1024 // 2 MB payload sample
        private const val MAX_ZIP_ENTRIES = 1500
        private const val MAX_ZIP_UNCOMPRESSED_BYTES = 25L * 1024 * 1024 // 25 MB
        private const val MAX_ZIP_ENTRY_BYTES = 4L * 1024 * 1024
        private val RANSOMWARE_EXTENSIONS = setOf(
            "locked", "encrypted", "enc", "crypt", "crypted", "wncry", "wcry", "ryuk", "lockbit", "conti"
        )
        val TRUSTED_STORES = setOf(
            "com.android.vending",
            "com.google.android.feedback",
            "com.sec.android.app.samsungapps",
            "com.amazon.venezia"
        )
    }

    private val _progress = MutableStateFlow(ScanProgressState())
    val progress: StateFlow<ScanProgressState> = _progress.asStateFlow()

    @Volatile
    private var paused = false

    @Volatile
    private var cancelled = false

    fun pauseScan() {
        paused = true
        _progress.value = _progress.value.copy(isPaused = true, statusMessage = "Scan paused")
    }

    fun resumeScan() {
        paused = false
        _progress.value = _progress.value.copy(isPaused = false, statusMessage = "Resuming scan…")
    }

    fun cancelScan() {
        cancelled = true
        paused = false
    }

    private suspend fun awaitIfPaused() {
        while (paused && !cancelled) {
            currentCoroutineContext().ensureActive()
            delay(120)
        }
        if (cancelled) throw CancellationException("User cancelled scan")
    }

    /**
     * Creates a completely harmless standard EICAR test file inside the app's private sandbox
     * so users and QA testers can verify real signature detection, quarantine, and restore.
     */
    suspend fun createSafeEicarTestFile(): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "scan_lab").apply { mkdirs() }
        val file = File(dir, "eicar_antivirus_test.txt")
        file.writeText(ThreatIntelligenceManager.EICAR_TEST_STRING, Charsets.US_ASCII)
        file
    }

    suspend fun removeSafeEicarTestFile() = withContext(Dispatchers.IO) {
        File(context.filesDir, "scan_lab/eicar_antivirus_test.txt").delete()
    }

    suspend fun runScan(
        mode: ScanMode,
        sensitivity: ScanSensitivity = ScanSensitivity.BALANCED,
        targetUri: Uri? = null
    ): ScanRecordEntity = withContext(Dispatchers.IO) {
        threatIntel.ensureBaselineDatabaseSeeded()
        paused = false
        cancelled = false
        val startTime = System.currentTimeMillis()
        val signatures = dao.getAllSignatures()
        val allowlist = dao.getAllAllowlist()
        val findings = mutableListOf<ThreatFindingEntity>()
        var scannedCount = 0

        val hashMap = signatures.filter { it.sigType == "FILE_HASH" }.associateBy { it.indicator.lowercase() }
        val yaraRules = signatures.filter { it.sigType == "YARA_PATTERN" }
        val suspiciousCerts = signatures.filter { it.sigType == "SUSPICIOUS_CERT" }.associateBy { it.indicator.lowercase() }

        _progress.value = ScanProgressState(
            isScanning = true,
            isPaused = false,
            mode = mode,
            progressFraction = 0.02f,
            currentTarget = "Initializing threat engine (${signatures.size} rules)…",
            statusMessage = "Scanning…"
        )

        var status = "COMPLETED"
        try {
            when (mode) {
                ScanMode.CUSTOM_FILE, ScanMode.APK_FILE -> {
                    if (targetUri != null) {
                        _progress.value = _progress.value.copy(totalEstimatedItems = 1, currentTarget = targetUri.lastPathSegment ?: "Selected file")
                        awaitIfPaused()
                        val fileFindings = scanDocumentUri(
                            uri = targetUri,
                            hashMap = hashMap,
                            yaraRules = yaraRules,
                            allowlist = allowlist,
                            deepApkInspect = true
                        )
                        scannedCount = 1
                        findings.addAll(fileFindings)
                        updateProgress(mode, 1, 1, targetUri.lastPathSegment ?: "File", findings, startTime)
                    }
                }

                ScanMode.CUSTOM_FOLDER -> {
                    if (targetUri != null) {
                        val children = collectTreeDocumentUris(targetUri, maxFiles = 250)
                        val total = children.size.coerceAtLeast(1)
                        children.forEachIndexed { idx, (name, docUri) ->
                            awaitIfPaused()
                            val found = scanDocumentUri(docUri, hashMap, yaraRules, allowlist, deepApkInspect = name.endsWith(".apk", true))
                            scannedCount++
                            findings.addAll(found)
                            updateProgress(mode, idx + 1, total, name, findings, startTime)
                        }
                    }
                }

                ScanMode.QUICK, ScanMode.FULL, ScanMode.DEEP, ScanMode.INSTALLED_APPS -> {
                    val packages = collectVisiblePackages(includeSystem = (mode == ScanMode.FULL || mode == ScanMode.DEEP))
                    val sandboxFiles = if (mode != ScanMode.INSTALLED_APPS) collectAccessibleSandboxFiles() else emptyList()
                    val total = (packages.size + sandboxFiles.size).coerceAtLeast(1)

                    // 1. Scan accessible files in app sandbox (including scan_lab EICAR & downloaded exports)
                    sandboxFiles.forEach { file ->
                        awaitIfPaused()
                        val found = scanLocalFile(file, hashMap, yaraRules, allowlist, deepApkInspect = mode == ScanMode.DEEP)
                        scannedCount++
                        findings.addAll(found)
                        updateProgress(mode, scannedCount, total, file.name, findings, startTime)
                    }

                    // 2. Scan visible installed applications
                    packages.forEach { pkgInfo ->
                        awaitIfPaused()
                        val appLabel = pkgInfo.applicationInfo?.loadLabel(context.packageManager)?.toString() ?: pkgInfo.packageName
                        if (allowlist.none { it.type == "PACKAGE" && it.value == pkgInfo.packageName }) {
                            val appFindings = analyzeInstalledPackage(
                                pkgInfo = pkgInfo,
                                appLabel = appLabel,
                                sensitivity = sensitivity,
                                deepStaticApk = (mode == ScanMode.DEEP),
                                hashMap = hashMap,
                                yaraRules = yaraRules,
                                suspiciousCerts = suspiciousCerts
                            )
                            findings.addAll(appFindings)
                        }
                        scannedCount++
                        updateProgress(mode, scannedCount, total, appLabel, findings, startTime)
                        if (total <= 24) delay(45)
                    }
                }
            }
        } catch (_: CancellationException) {
            status = "CANCELLED"
        }

        val duration = (System.currentTimeMillis() - startTime).coerceAtLeast(1L)
        val confirmed = findings.count { it.classification == "CONFIRMED_THREAT" }
        val suspicious = findings.count { it.classification == "SUSPICIOUS" }
        val potential = findings.count { it.classification == "POTENTIAL_RISK" }
        val threatTypes = findings.map { it.category }.distinct().joinToString(", ").ifBlank { "None" }
        val finalStatus = when {
            status == "CANCELLED" -> "CANCELLED"
            confirmed > 0 -> "THREATS_FOUND"
            suspicious > 0 -> "SUSPICIOUS"
            else -> "CLEAN"
        }

        val summary = when {
            finalStatus == "CANCELLED" -> "Scan cancelled after $scannedCount items."
            confirmed > 0 -> "$confirmed confirmed threat(s), $suspicious suspicious, $potential potential risk(s)."
            suspicious > 0 -> "No confirmed malware; $suspicious suspicious finding(s) require review."
            potential > 0 -> "Clean of malware; $potential potential security risk(s) noted."
            else -> "All $scannedCount scanned item(s) verified clean."
        }

        val record = ScanRecordEntity(
            mode = mode.name,
            startedAt = startTime,
            durationMs = duration,
            itemsScanned = scannedCount,
            confirmedThreats = confirmed,
            suspiciousCount = suspicious,
            potentialRiskCount = potential,
            status = finalStatus,
            summary = summary,
            threatTypes = threatTypes
        )
        val scanId = dao.insertScanRecord(record)
        if (findings.isNotEmpty()) {
            dao.insertThreats(findings.map { it.copy(scanId = scanId) })
        }
        if (finalStatus != "CANCELLED") {
            dao.insertSecurityLog(
                SecurityLogEntity(
                    eventType = "SUCCESSFUL_SCAN",
                    title = "${mode.displayName} Completed (${finalStatus.replace('_', ' ')})",
                    target = "$scannedCount items checked • ${"%.1f".format(duration / 1000.0)}s",
                    details = "$summary Threat types: $threatTypes",
                    severity = when {
                        confirmed > 0 -> "CRITICAL"
                        suspicious > 0 -> "WARNING"
                        else -> "SAFE"
                    },
                    scanId = scanId,
                    timestamp = startTime
                )
            )
        }
        if (confirmed > 0 || suspicious > 0) {
            dao.insertSecurityAlert(
                SecurityAlertEntity(
                    title = if (confirmed > 0) "Threat Detected (${mode.displayName})" else "Suspicious Activity Found",
                    message = summary,
                    severity = if (confirmed > 0) "CRITICAL" else "WARNING",
                    module = "Antivirus Scanner"
                )
            )
        }

        _progress.value = ScanProgressState(
            isScanning = false,
            isPaused = false,
            mode = mode,
            progressFraction = 1f,
            currentTarget = if (status == "CANCELLED") "Cancelled" else "Scan complete",
            itemsScanned = scannedCount,
            totalEstimatedItems = scannedCount,
            confirmedThreats = confirmed,
            suspiciousCount = suspicious,
            potentialRiskCount = potential,
            elapsedMs = duration,
            liveFindings = findings,
            lastCompletedScanId = scanId,
            statusMessage = summary
        )
        record.copy(id = scanId)
    }

    /**
     * Quick single-package scan used by Real-Time Shield when an app is installed or updated.
     */
    suspend fun scanSinglePackage(packageName: String): List<ThreatFindingEntity> = withContext(Dispatchers.IO) {
        threatIntel.ensureBaselineDatabaseSeeded()
        val pm = context.packageManager
        val flags = PackageManager.GET_PERMISSIONS or signingCertFlag()
        val pkgInfo = runCatching { pm.getPackageInfo(packageName, flags) }.getOrNull() ?: return@withContext emptyList()
        val allowlist = dao.getAllAllowlist()
        if (allowlist.any { it.type == "PACKAGE" && it.value == packageName }) return@withContext emptyList()

        val signatures = dao.getAllSignatures()
        val hashMap = signatures.filter { it.sigType == "FILE_HASH" }.associateBy { it.indicator.lowercase() }
        val yaraRules = signatures.filter { it.sigType == "YARA_PATTERN" }
        val suspiciousCerts = signatures.filter { it.sigType == "SUSPICIOUS_CERT" }.associateBy { it.indicator.lowercase() }
        val label = pkgInfo.applicationInfo?.loadLabel(pm)?.toString() ?: packageName
        analyzeInstalledPackage(pkgInfo, label, ScanSensitivity.BALANCED, true, hashMap, yaraRules, suspiciousCerts)
    }

    private fun updateProgress(
        mode: ScanMode,
        done: Int,
        total: Int,
        current: String,
        findings: List<ThreatFindingEntity>,
        startTime: Long
    ) {
        _progress.value = ScanProgressState(
            isScanning = true,
            isPaused = paused,
            mode = mode,
            progressFraction = (done.toFloat() / total.coerceAtLeast(1)).coerceIn(0.02f, 0.99f),
            currentTarget = current,
            itemsScanned = done,
            totalEstimatedItems = total,
            confirmedThreats = findings.count { it.classification == "CONFIRMED_THREAT" },
            suspiciousCount = findings.count { it.classification == "SUSPICIOUS" },
            potentialRiskCount = findings.count { it.classification == "POTENTIAL_RISK" },
            elapsedMs = System.currentTimeMillis() - startTime,
            liveFindings = findings.toList(),
            statusMessage = "Inspecting $current"
        )
    }

    private fun collectVisiblePackages(includeSystem: Boolean): List<PackageInfo> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolvedPackages = pm.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .toMutableSet()
        resolvedPackages.add(context.packageName)

        val flags = PackageManager.GET_PERMISSIONS or signingCertFlag()
        return resolvedPackages.mapNotNull { pkg ->
            runCatching { pm.getPackageInfo(pkg, flags) }.getOrNull()
        }.filter { info ->
            val appInfo = info.applicationInfo ?: return@filter false
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            includeSystem || !isSystem || info.packageName == context.packageName
        }.sortedBy { it.packageName }
    }

    private fun collectAccessibleSandboxFiles(): List<File> {
        val results = mutableListOf<File>()
        val roots = listOfNotNull(
            File(context.filesDir, "scan_lab"),
            context.getExternalFilesDir(null)
        )
        roots.forEach { root ->
            if (root.exists() && root.isDirectory) {
                root.walkTopDown().maxDepth(4).forEach { f ->
                    if (f.isFile && !f.path.contains("/quarantine/") && !f.path.contains("/vault/")) {
                        results.add(f)
                    }
                }
            }
        }
        return results.take(300)
    }

    private fun collectTreeDocumentUris(treeUri: Uri, maxFiles: Int): List<Pair<String, Uri>> {
        val list = mutableListOf<Pair<String, Uri>>()
        runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext() && list.size < maxFiles) {
                    val childId = cursor.getString(0) ?: continue
                    val name = cursor.getString(1) ?: childId
                    val mime = cursor.getString(2) ?: ""
                    if (mime != DocumentsContract.Document.MIME_TYPE_DIR) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        list.add(name to docUri)
                    }
                }
            }
        }
        return list
    }

    private fun scanLocalFile(
        file: File,
        hashMap: Map<String, ThreatSignatureEntity>,
        yaraRules: List<ThreatSignatureEntity>,
        allowlist: List<AllowlistItemEntity>,
        deepApkInspect: Boolean
    ): List<ThreatFindingEntity> {
        if (!file.exists() || !file.canRead() || file.length() > MAX_FILE_SCAN_BYTES) return emptyList()
        return runCatching {
            file.inputStream().use { stream ->
                scanBytesAndStream(
                    displayName = file.name,
                    pathOrUri = file.absolutePath,
                    input = stream,
                    hashMap = hashMap,
                    yaraRules = yaraRules,
                    allowlist = allowlist,
                    inspectAsApk = deepApkInspect || file.extension.equals("apk", ignoreCase = true)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun scanDocumentUri(
        uri: Uri,
        hashMap: Map<String, ThreatSignatureEntity>,
        yaraRules: List<ThreatSignatureEntity>,
        allowlist: List<AllowlistItemEntity>,
        deepApkInspect: Boolean
    ): List<ThreatFindingEntity> {
        val name = queryDisplayName(uri) ?: uri.lastPathSegment ?: "Document"
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                scanBytesAndStream(
                    displayName = name,
                    pathOrUri = uri.toString(),
                    input = stream,
                    hashMap = hashMap,
                    yaraRules = yaraRules,
                    allowlist = allowlist,
                    inspectAsApk = deepApkInspect || name.endsWith(".apk", ignoreCase = true)
                )
            } ?: emptyList()
        }.getOrDefault(emptyList())
    }

    internal fun scanBytesAndStream(
        displayName: String,
        pathOrUri: String,
        input: InputStream,
        hashMap: Map<String, ThreatSignatureEntity>,
        yaraRules: List<ThreatSignatureEntity>,
        allowlist: List<AllowlistItemEntity>,
        inspectAsApk: Boolean
    ): List<ThreatFindingEntity> {
        val findings = mutableListOf<ThreatFindingEntity>()
        val digest = MessageDigest.getInstance("SHA-256")
        val sampleOut = ByteArrayOutputStream()
        val buf = ByteArray(16384)
        var totalBytes = 0L

        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            totalBytes += read
            if (totalBytes > MAX_FILE_SCAN_BYTES) {
                findings.add(
                    ThreatFindingEntity(
                        name = "Oversized File Skipped ($displayName)",
                        targetPath = pathOrUri,
                        category = "POTENTIAL_RISK",
                        classification = "POTENTIAL_RISK",
                        severity = "LOW",
                        detectionReason = "File exceeded ${MAX_FILE_SCAN_BYTES / (1024 * 1024)} MB memory safety cap.",
                        recommendedAction = "Inspect manually if unexpected."
                    )
                )
                return findings
            }
            digest.update(buf, 0, read)
            if (sampleOut.size() < MAX_YARA_TEXT_BYTES) {
                val remain = MAX_YARA_TEXT_BYTES - sampleOut.size()
                sampleOut.write(buf, 0, minOf(read, remain))
            }
        }

        val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
        if (allowlist.any { it.type == "FILE_HASH" && it.value.equals(sha256, ignoreCase = true) }) {
            return emptyList()
        }

        // Layer 1: Exact SHA-256 malware hash lookup
        hashMap[sha256.lowercase()]?.let { sig ->
            findings.add(
                ThreatFindingEntity(
                    name = sig.threatName,
                    targetPath = pathOrUri,
                    sha256 = sha256,
                    category = sig.category,
                    classification = "CONFIRMED_THREAT",
                    severity = sig.severity,
                    detectionReason = "Exact SHA-256 signature match: ${sig.description}",
                    recommendedAction = "Quarantine or permanently delete this file."
                )
            )
            return findings
        }

        val sampleBytes = sampleOut.toByteArray()
        val sampleText = String(sampleBytes, Charsets.ISO_8859_1)

        // Layer 2: YARA-compatible pattern matching (supports multi-token ';' AND rules)
        yaraRules.forEach { rule ->
            val tokens = rule.indicator.split(";").filter { it.isNotBlank() }
            if (tokens.isNotEmpty() && tokens.all { sampleText.contains(it, ignoreCase = false) }) {
                findings.add(
                    ThreatFindingEntity(
                        name = rule.threatName,
                        targetPath = pathOrUri,
                        sha256 = sha256,
                        category = rule.category,
                        classification = "CONFIRMED_THREAT",
                        severity = rule.severity,
                        detectionReason = "YARA-compatible rule matched: ${rule.description}",
                        recommendedAction = "Quarantine immediately and do not execute."
                    )
                )
            }
        }

        // Layer 3: Ransomware extension heuristic
        val ext = displayName.substringAfterLast('.', "").lowercase()
        if (ext in RANSOMWARE_EXTENSIONS) {
            findings.add(
                ThreatFindingEntity(
                    name = "Ransomware-Encrypted Extension Indicator ($displayName)",
                    targetPath = pathOrUri,
                    sha256 = sha256,
                    category = "RANSOMWARE",
                    classification = "SUSPICIOUS",
                    severity = "HIGH",
                    detectionReason = "File uses extension '.$ext' commonly associated with ransomware file encryption.",
                    recommendedAction = "Check recently installed apps, isolate backups, and review Ransomware Shield."
                )
            )
        }

        // Layer 4: Static APK / ZIP archive inspection with Decompression Bomb protection
        if (inspectAsApk && sampleBytes.size >= 4 && sampleBytes[0] == 0x50.toByte() && sampleBytes[1] == 0x4B.toByte()) {
            findings.addAll(inspectApkZipSafely(displayName, pathOrUri, sha256, sampleBytes, yaraRules))
        }

        return findings
    }

    private fun inspectApkZipSafely(
        displayName: String,
        pathOrUri: String,
        sha256: String,
        apkBytes: ByteArray,
        yaraRules: List<ThreatSignatureEntity>
    ): List<ThreatFindingEntity> {
        val findings = mutableListOf<ThreatFindingEntity>()
        var entryCount = 0
        var totalUncompressed = 0L
        var hasDex = false
        var hasManifest = false
        var nestedApkFound = false

        try {
            ZipInputStream(apkBytes.inputStream()).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_ZIP_ENTRIES) {
                        findings.add(
                            ThreatFindingEntity(
                                name = "Malformed Archive / Zip-Bomb Indicator ($displayName)",
                                targetPath = pathOrUri,
                                sha256 = sha256,
                                category = "EXPLOIT_RISK",
                                classification = "SUSPICIOUS",
                                severity = "HIGH",
                                detectionReason = "Archive exceeds $MAX_ZIP_ENTRIES entries (potential decompression bomb or obfuscated packer).",
                                recommendedAction = "Do not install this APK."
                            )
                        )
                        return findings
                    }
                    val entryName = entry.name
                    if (entryName.contains("..")) {
                        findings.add(
                            ThreatFindingEntity(
                                name = "Zip-Slip Path Traversal APK ($displayName)",
                                targetPath = pathOrUri,
                                sha256 = sha256,
                                category = "TROJAN",
                                classification = "CONFIRMED_THREAT",
                                severity = "CRITICAL",
                                detectionReason = "APK archive contains path traversal entry '$entryName'.",
                                recommendedAction = "Quarantine and delete immediately."
                            )
                        )
                        return findings
                    }
                    if (entryName == "AndroidManifest.xml") hasManifest = true
                    if (entryName.endsWith(".dex")) hasDex = true
                    if (entryName.endsWith(".apk", ignoreCase = true) && entryName.startsWith("assets/")) {
                        nestedApkFound = true
                    }

                    val chunk = ByteArray(8192)
                    var entryBytes = 0L
                    val inspectText = entryName.endsWith(".xml") || entryName.endsWith(".txt") || entryName.endsWith(".js")
                    val textCapture = if (inspectText) ByteArrayOutputStream() else null
                    while (true) {
                        val r = zis.read(chunk)
                        if (r <= 0) break
                        entryBytes += r
                        totalUncompressed += r
                        if (entryBytes > MAX_ZIP_ENTRY_BYTES || totalUncompressed > MAX_ZIP_UNCOMPRESSED_BYTES) {
                            findings.add(
                                ThreatFindingEntity(
                                    name = "Archive Decompression Bomb Indicator ($displayName)",
                                    targetPath = pathOrUri,
                                    sha256 = sha256,
                                    category = "EXPLOIT_RISK",
                                    classification = "SUSPICIOUS",
                                    severity = "HIGH",
                                    detectionReason = "APK entry '$entryName' exceeded safe uncompressed byte limits.",
                                    recommendedAction = "Do not install; delete untrusted package."
                                )
                            )
                            return findings
                        }
                        if (textCapture != null && textCapture.size() < 256 * 1024) {
                            textCapture.write(chunk, 0, r)
                        }
                    }
                    textCapture?.let { captured ->
                        val str = String(captured.toByteArray(), Charsets.ISO_8859_1)
                        yaraRules.forEach { rule ->
                            val tokens = rule.indicator.split(";").filter { it.isNotBlank() }
                            if (tokens.isNotEmpty() && tokens.all { str.contains(it) }) {
                                findings.add(
                                    ThreatFindingEntity(
                                        name = rule.threatName,
                                        targetPath = "$pathOrUri!$entryName",
                                        sha256 = sha256,
                                        category = rule.category,
                                        classification = "CONFIRMED_THREAT",
                                        severity = rule.severity,
                                        detectionReason = "Matched signature inside APK entry '$entryName': ${rule.description}",
                                        recommendedAction = "Quarantine or delete APK file."
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Truncated sample (e.g. >2MB APK) or corrupted ZIP — safe to ignore partial EOF
        }

        if (nestedApkFound) {
            findings.add(
                ThreatFindingEntity(
                    name = "Dropper Indicator: Hidden Embedded APK ($displayName)",
                    targetPath = pathOrUri,
                    sha256 = sha256,
                    category = "TROJAN",
                    classification = "SUSPICIOUS",
                    severity = "HIGH",
                    detectionReason = "APK contains another hidden .apk payload inside its assets/ folder (common malware dropper technique).",
                    recommendedAction = "Do not install unless verified from an official developer."
                )
            )
        }
        val entropy = calculateShannonEntropy(apkBytes.take(65536).toByteArray())
        if (hasDex && hasManifest && entropy > 7.98) {
            findings.add(
                ThreatFindingEntity(
                    name = "High-Entropy Packed APK ($displayName)",
                    targetPath = pathOrUri,
                    sha256 = sha256,
                    category = "POTENTIAL_RISK",
                    classification = "POTENTIAL_RISK",
                    severity = "LOW",
                    detectionReason = "APK payload shows very high Shannon entropy (${"%.2f".format(entropy)}/8.0), indicating heavy encryption or packing.",
                    recommendedAction = "Verify publisher authenticity before installing."
                )
            )
        }
        return findings
    }

    private fun analyzeInstalledPackage(
        pkgInfo: PackageInfo,
        appLabel: String,
        sensitivity: ScanSensitivity,
        deepStaticApk: Boolean,
        hashMap: Map<String, ThreatSignatureEntity>,
        yaraRules: List<ThreatSignatureEntity>,
        suspiciousCerts: Map<String, ThreatSignatureEntity>
    ): List<ThreatFindingEntity> {
        val findings = mutableListOf<ThreatFindingEntity>()
        val appInfo = pkgInfo.applicationInfo ?: return findings
        val pkgName = pkgInfo.packageName
        if (pkgName == context.packageName) return findings // Do not flag SentinelGuard itself

        val perms = pkgInfo.requestedPermissions?.toSet() ?: emptySet()
        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val isDebuggable = (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val certSha = extractCertSha256(pkgInfo)
        val installer = getInstallerSource(pkgName)
        val isSideloaded = !isSystem && (installer == null || installer !in TRUSTED_STORES)

        // 1. Check signing certificate against suspicious test-key DB
        if (certSha.isNotEmpty()) {
            suspiciousCerts[certSha.lowercase()]?.let { sig ->
                if (!isSystem) {
                    findings.add(
                        ThreatFindingEntity(
                            name = "$appLabel (${sig.threatName})",
                            targetPath = appInfo.sourceDir ?: pkgName,
                            packageName = pkgName,
                            sha256 = certSha,
                            category = sig.category,
                            classification = "POTENTIAL_RISK",
                            severity = sig.severity,
                            detectionReason = sig.description,
                            recommendedAction = "Verify app origin; reinstall from an official app store if untrusted."
                        )
                    )
                }
            }
        }

        // 2. High-risk Malware/Spyware/Banking-Trojan permission combinations
        val hasSms = perms.any { it.contains("READ_SMS") || it.contains("RECEIVE_SMS") || it.contains("SEND_SMS") }
        val hasOverlay = perms.contains("android.permission.SYSTEM_ALERT_WINDOW")
        val hasAccessibility = perms.contains("android.permission.BIND_ACCESSIBILITY_SERVICE")
        val hasInstallPkgs = perms.contains("android.permission.REQUEST_INSTALL_PACKAGES")
        val hasDeviceAdmin = perms.contains("android.permission.BIND_DEVICE_ADMIN")
        val hasCallLogs = perms.any { it.contains("READ_CALL_LOG") }
        val hasBgLocation = perms.contains("android.permission.ACCESS_BACKGROUND_LOCATION")
        val hasMicAndCam = perms.contains("android.permission.RECORD_AUDIO") && perms.contains("android.permission.CAMERA")

        if (!isSystem && hasOverlay && hasSms && (hasAccessibility || hasInstallPkgs)) {
            findings.add(
                ThreatFindingEntity(
                    name = "$appLabel — Banking Trojan / Overlay Risk",
                    targetPath = appInfo.sourceDir ?: pkgName,
                    packageName = pkgName,
                    sha256 = certSha,
                    category = "BANKING_MALWARE",
                    classification = "SUSPICIOUS",
                    severity = "HIGH",
                    detectionReason = "Combines SMS access, Screen Overlay (tapjacking), and Accessibility/APK Install privileges.",
                    recommendedAction = "Review app trustworthiness carefully; uninstall if not a known legitimate tool."
                )
            )
        } else if (!isSystem && hasSms && hasCallLogs && hasBgLocation && hasMicAndCam) {
            findings.add(
                ThreatFindingEntity(
                    name = "$appLabel — Stalkerware / Spyware Indicator",
                    targetPath = appInfo.sourceDir ?: pkgName,
                    packageName = pkgName,
                    sha256 = certSha,
                    category = "SPYWARE",
                    classification = "SUSPICIOUS",
                    severity = "HIGH",
                    detectionReason = "Requests invasive surveillance combination: SMS, Call Logs, Background Location, Camera, and Microphone.",
                    recommendedAction = "Audit permissions in Privacy Advisor or uninstall if unrecognized."
                )
            )
        } else if (!isSystem && hasDeviceAdmin && (hasOverlay || hasInstallPkgs)) {
            findings.add(
                ThreatFindingEntity(
                    name = "$appLabel — Ransomware / Device Lock Risk",
                    targetPath = appInfo.sourceDir ?: pkgName,
                    packageName = pkgName,
                    sha256 = certSha,
                    category = "RANSOMWARE",
                    classification = "SUSPICIOUS",
                    severity = "HIGH",
                    detectionReason = "Requests Device Administrator privileges combined with overlay or silent package install capability.",
                    recommendedAction = "Verify Device Admin status in Android Security settings."
                )
            )
        }

        // 3. Sideloaded + Debuggable or high-sensitivity risk checks
        if (!isSystem && isDebuggable) {
            findings.add(
                ThreatFindingEntity(
                    name = "$appLabel — Debuggable Release Risk",
                    targetPath = appInfo.sourceDir ?: pkgName,
                    packageName = pkgName,
                    sha256 = certSha,
                    category = "POTENTIAL_RISK",
                    classification = "POTENTIAL_RISK",
                    severity = "MEDIUM",
                    detectionReason = "Application has android:debuggable=\"true\", allowing external memory inspection or tampering.",
                    recommendedAction = "Keep only if you are actively developing or testing this app."
                )
            )
        } else if (sensitivity != ScanSensitivity.BALANCED && isSideloaded && (hasInstallPkgs || hasOverlay || hasSms)) {
            findings.add(
                ThreatFindingEntity(
                    name = "$appLabel — Sideloaded Sensitive App",
                    targetPath = appInfo.sourceDir ?: pkgName,
                    packageName = pkgName,
                    sha256 = certSha,
                    category = "PUA",
                    classification = "POTENTIAL_RISK",
                    severity = "LOW",
                    detectionReason = "Installed outside verified app stores (${installer ?: "Unknown source"}) and requests elevated permissions.",
                    recommendedAction = "Confirm you intentionally sideloaded this application."
                )
            )
        }

        // 4. Deep static APK hash & signature check on source APK file if readable
        if (deepStaticApk && !isSystem) {
            val apkFile = appInfo.sourceDir?.let { File(it) }
            if (apkFile != null && apkFile.exists() && apkFile.canRead() && apkFile.length() <= MAX_FILE_SCAN_BYTES) {
                runCatching {
                    apkFile.inputStream().use { stream ->
                        val (apkHash, _) = crypto.computeSha256(stream, MAX_FILE_SCAN_BYTES)
                        hashMap[apkHash.lowercase()]?.let { sig ->
                            findings.add(
                                ThreatFindingEntity(
                                    name = "$appLabel (${sig.threatName})",
                                    targetPath = apkFile.absolutePath,
                                    packageName = pkgName,
                                    sha256 = apkHash,
                                    category = sig.category,
                                    classification = "CONFIRMED_THREAT",
                                    severity = sig.severity,
                                    detectionReason = "Installed APK SHA-256 matched confirmed malware signature: ${sig.description}",
                                    recommendedAction = "Uninstall this application immediately."
                                )
                            )
                        }
                    }
                }
            }
        }

        return findings
    }

    fun calculateShannonEntropy(data: ByteArray): Double {
        if (data.isEmpty()) return 0.0
        val counts = IntArray(256)
        for (b in data) counts[b.toInt() and 0xFF]++
        var entropy = 0.0
        val len = data.size.toDouble()
        for (c in counts) {
            if (c > 0) {
                val p = c / len
                entropy -= p * (ln(p) / ln(2.0))
            }
        }
        return entropy
    }

    private fun extractCertSha256(pkgInfo: PackageInfo): String {
        return runCatching {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = pkgInfo.signingInfo
                if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.signatures
            }
            val firstCert = signatures?.firstOrNull()?.toByteArray() ?: return ""
            crypto.computeSha256(firstCert)
        }.getOrDefault("")
    }

    private fun getInstallerSource(packageName: String): String? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(packageName)
            }
        }.getOrNull()
    }

    private fun signingCertFlag(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

}
