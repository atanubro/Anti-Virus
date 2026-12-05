package com.example.security.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.ScanRecordEntity
import com.example.data.local.ThreatFindingEntity
import com.example.security.audit.DeviceAuditReport
import com.example.security.crypto.KeystoreCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.log2

data class PasswordStrengthReport(
    val score: Int, // 0..100
    val label: String,
    val entropyBits: Double,
    val feedback: List<String>
)

data class BreachCheckResult(
    val checkedOnline: Boolean,
    val isCompromised: Boolean,
    val exposureCount: Int,
    val sha1PrefixSent: String,
    val message: String
)

data class FileChecksumResult(
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
    val matchesExpected: Boolean?
)

/**
 * Cryptographic & Privacy-Preserving Security Utilities:
 * - CSPRNG Password Generator (SecureRandom)
 * - Offline Password Strength Analyzer (zero network transmission)
 * - HIBP k-Anonymity Breach Checker (sends ONLY first 5 hex chars of SHA-1 hash)
 * - File Integrity & SHA-256 Checksum Verifier
 * - Native PDF & CSV Security Report Exporter
 */
class SecurityToolsEngine(
    private val context: Context,
    private val crypto: KeystoreCryptoManager
) {
    private val secureRandom = SecureRandom()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    fun generatePassword(
        length: Int = 18,
        useUpper: Boolean = true,
        useLower: Boolean = true,
        useDigits: Boolean = true,
        useSymbols: Boolean = true
    ): String {
        val safeLen = length.coerceIn(8, 64)
        val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val lower = "abcdefghijkmnopqrstuvwxyz"
        val digits = "23456789"
        val symbols = "!@#$%^&*()-_=+[]{}?"

        val pools = mutableListOf<String>()
        if (useUpper) pools.add(upper)
        if (useLower) pools.add(lower)
        if (useDigits) pools.add(digits)
        if (useSymbols) pools.add(symbols)
        if (pools.isEmpty()) pools.add(lower + digits)

        val allChars = pools.joinToString("")
        val result = CharArray(safeLen)
        // Guarantee at least one character from each enabled pool
        pools.forEachIndexed { idx, pool ->
            if (idx < safeLen) {
                result[idx] = pool[secureRandom.nextInt(pool.length)]
            }
        }
        for (i in pools.size until safeLen) {
            result[i] = allChars[secureRandom.nextInt(allChars.length)]
        }
        // Fisher-Yates shuffle using SecureRandom
        for (i in safeLen - 1 downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = result[i]
            result[i] = result[j]
            result[j] = tmp
        }
        return String(result)
    }

    fun analyzePasswordStrength(password: String): PasswordStrengthReport {
        if (password.isEmpty()) {
            return PasswordStrengthReport(0, "Empty", 0.0, listOf("Enter a password to evaluate offline."))
        }
        val hasLower = password.any { it.isLowerCase() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }

        var charsetSize = 0
        if (hasLower) charsetSize += 26
        if (hasUpper) charsetSize += 26
        if (hasDigit) charsetSize += 10
        if (hasSymbol) charsetSize += 32

        val entropy = password.length * log2(charsetSize.coerceAtLeast(1).toDouble())
        val feedback = mutableListOf<String>()
        var penalty = 0

        if (password.length < 12) {
            feedback.add("Use at least 12–16 characters for strong brute-force resistance.")
            penalty += 20
        }
        if (!hasUpper || !hasLower) feedback.add("Mix uppercase and lowercase letters.")
        if (!hasDigit) feedback.add("Include digits.")
        if (!hasSymbol) feedback.add("Include special symbols (!@#\$%).")

        val lower = password.lowercase()
        val commonWeak = listOf("password", "123456", "qwerty", "admin", "welcome", "letmein", "iloveyou", "sentinel")
        if (commonWeak.any { lower.contains(it) }) {
            feedback.add("Contains a commonly guessed dictionary word or sequence.")
            penalty += 35
        }
        if (Regex("""(.)\1{2,}""").containsMatchIn(password)) {
            feedback.add("Avoid repeated identical characters (e.g., 'aaa', '111').")
            penalty += 15
        }

        val rawScore = ((entropy / 85.0) * 100.0).toInt() - penalty
        val score = rawScore.coerceIn(5, 100)
        val label = when {
            score >= 80 -> "Very Strong"
            score >= 60 -> "Strong"
            score >= 40 -> "Moderate"
            else -> "Weak"
        }
        if (feedback.isEmpty()) {
            feedback.add("Excellent entropy and character diversity. Evaluated 100% offline.")
        }
        return PasswordStrengthReport(score, label, entropy, feedback)
    }

    /**
     * Privacy-preserving Have I Been Pwned k-Anonymity check:
     * Computes SHA-1 locally, transmits ONLY the first 5 hex characters over HTTPS,
     * and checks the remaining 35-char suffix locally. Never transmits the password.
     */
    suspend fun checkPasswordBreachKAnonymity(password: String): BreachCheckResult = withContext(Dispatchers.IO) {
        if (password.isEmpty()) {
            return@withContext BreachCheckResult(false, false, 0, "", "Enter a password to check via k-Anonymity.")
        }
        val sha1 = crypto.computeSha1(password)
        val prefix = sha1.substring(0, 5)
        val suffix = sha1.substring(5)

        return@withContext runCatching {
            val req = Request.Builder()
                .url("https://api.pwnedpasswords.com/range/$prefix")
                .header("Add-Padding", "true")
                .header("User-Agent", "SentinelGuard-Android-Security")
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@runCatching BreachCheckResult(false, false, 0, prefix, "Breach service returned HTTP ${resp.code}.")
                }
                val body = resp.body?.string().orEmpty()
                val matchLine = body.lineSequence().firstOrNull { it.startsWith(suffix, ignoreCase = true) }
                val count = matchLine?.substringAfter(':')?.trim()?.toIntOrNull() ?: 0
                if (count > 0) {
                    BreachCheckResult(
                        checkedOnline = true,
                        isCompromised = true,
                        exposureCount = count,
                        sha1PrefixSent = prefix,
                        message = "Found in $count public data breach record(s). Change this password immediately."
                    )
                } else {
                    BreachCheckResult(
                        checkedOnline = true,
                        isCompromised = false,
                        exposureCount = 0,
                        sha1PrefixSent = prefix,
                        message = "Not found in known HIBP breach corpuses (only 5-char hash prefix '$prefix' sent)."
                    )
                }
            }
        }.getOrElse {
            BreachCheckResult(
                checkedOnline = false,
                isCompromised = false,
                exposureCount = 0,
                sha1PrefixSent = prefix,
                message = "Offline or unreachable: k-Anonymity check requires internet. Your password was never transmitted."
            )
        }
    }

    suspend fun computeFileChecksum(uri: Uri, expectedSha256: String? = null): Result<FileChecksumResult> = withContext(Dispatchers.IO) {
        runCatching {
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: uri.lastPathSegment ?: "Selected File"

            val (sha, size) = context.contentResolver.openInputStream(uri)?.use { stream ->
                crypto.computeSha256(stream)
            } ?: error("Cannot read selected file.")

            val expectedClean = expectedSha256?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            FileChecksumResult(
                fileName = name,
                sizeBytes = size,
                sha256 = sha,
                matchesExpected = expectedClean?.let { it == sha.lowercase() }
            )
        }
    }

    suspend fun exportSecurityReportCsv(
        destUri: Uri,
        audit: DeviceAuditReport?,
        scans: List<ScanRecordEntity>,
        threats: List<ThreatFindingEntity>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            val sb = StringBuilder()
            sb.appendLine("SentinelGuard Security Report")
            sb.appendLine("Generated,${fmt.format(Date())}")
            sb.appendLine("Device Audit Score,${audit?.score ?: "Not audited"}/100")
            sb.appendLine()
            sb.appendLine("SCAN HISTORY")
            sb.appendLine("Timestamp,Mode,Items Scanned,Confirmed Threats,Suspicious,Potential Risk,Status,Summary")
            scans.forEach { s ->
                sb.appendLine("\"${fmt.format(Date(s.startedAt))}\",\"${s.mode}\",${s.itemsScanned},${s.confirmedThreats},${s.suspiciousCount},${s.potentialRiskCount},\"${s.status}\",\"${s.summary.replace("\"", "'")}\"")
            }
            sb.appendLine()
            sb.appendLine("DETECTED FINDINGS")
            sb.appendLine("Timestamp,Name,Classification,Severity,Category,Resolved,Reason")
            threats.forEach { t ->
                sb.appendLine("\"${fmt.format(Date(t.detectedAt))}\",\"${t.name.replace("\"", "'")}\",\"${t.classification}\",\"${t.severity}\",\"${t.category}\",${t.isResolved},\"${t.detectionReason.replace("\"", "'")}\"")
            }
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open CSV destination")
        }
    }

    suspend fun exportSecurityReportPdf(
        destUri: Uri,
        audit: DeviceAuditReport?,
        scans: List<ScanRecordEntity>,
        threats: List<ThreatFindingEntity>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val titlePaint = Paint().apply {
                color = Color.rgb(10, 25, 47)
                textSize = 20f
                isFakeBoldText = true
            }
            val headerPaint = Paint().apply {
                color = Color.rgb(37, 99, 235)
                textSize = 14f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(30, 41, 59)
                textSize = 10.5f
            }

            var y = 48f
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            canvas.drawText("SentinelGuard — Device Security Report", 36f, y, titlePaint)
            y += 22f
            canvas.drawText("Generated: ${fmt.format(Date())}   |   Device: ${audit?.deviceModel ?: android.os.Build.MODEL}", 36f, y, bodyPaint)
            y += 28f

            canvas.drawText("1. Device Security Audit", 36f, y, headerPaint)
            y += 18f
            if (audit != null) {
                canvas.drawText("Audit Score: ${audit.score}/100  |  OS: ${audit.androidVersion}  |  Patch: ${audit.securityPatch}", 36f, y, bodyPaint)
                y += 16f
                audit.checks.take(10).forEach { chk ->
                    canvas.drawText("• [${chk.status}] ${chk.title}: ${chk.currentValue}", 42f, y, bodyPaint)
                    y += 14f
                }
            } else {
                canvas.drawText("No audit snapshot recorded yet.", 42f, y, bodyPaint)
                y += 16f
            }

            y += 14f
            canvas.drawText("2. Recent Antivirus Scans (${scans.size})", 36f, y, headerPaint)
            y += 18f
            scans.take(8).forEach { s ->
                canvas.drawText("• ${fmt.format(Date(s.startedAt))} | ${s.mode} | Items: ${s.itemsScanned} | Threats: ${s.confirmedThreats}/${s.suspiciousCount}", 42f, y, bodyPaint)
                y += 14f
            }

            y += 14f
            canvas.drawText("3. Threat Findings (${threats.size})", 36f, y, headerPaint)
            y += 18f
            if (threats.isEmpty()) {
                canvas.drawText("• No active or historical threats recorded.", 42f, y, bodyPaint)
            } else {
                threats.take(12).forEach { t ->
                    if (y < 800f) {
                        val line = "• [${t.classification}/${t.severity}] ${t.name.take(55)} (${if (t.isResolved) "Resolved" else "Active"})"
                        canvas.drawText(line, 42f, y, bodyPaint)
                        y += 14f
                    }
                }
            }

            doc.finishPage(page)
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                doc.writeTo(out)
                out.flush()
            } ?: error("Unable to open PDF destination")
            doc.close()
        }
    }
}
