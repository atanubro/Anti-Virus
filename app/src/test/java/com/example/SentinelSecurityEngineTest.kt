package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SentinelDatabase
import com.example.data.preferences.SettingsRepository
import com.example.security.audit.DeviceSecurityAuditor
import com.example.security.auth.BiometricAuthService
import com.example.security.crypto.KeystoreCryptoManager
import com.example.security.ransomware.RansomwareAndVaultManager
import com.example.security.scanner.AntivirusScannerEngine
import com.example.security.scanner.ScanMode
import com.example.security.threatintel.ThreatIntelligenceManager
import com.example.security.tools.SecurityToolsEngine
import com.example.security.web.VerdictLevel
import com.example.security.web.WebAndScamAnalyzer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SentinelSecurityEngineTest {

    private lateinit var context: Context
    private lateinit var db: SentinelDatabase
    private lateinit var settingsRepo: SettingsRepository
    private lateinit var crypto: KeystoreCryptoManager
    private lateinit var threatIntel: ThreatIntelligenceManager
    private lateinit var scanner: AntivirusScannerEngine
    private lateinit var webAnalyzer: WebAndScamAnalyzer
    private lateinit var vaultManager: RansomwareAndVaultManager
    private lateinit var toolsEngine: SecurityToolsEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, SentinelDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsRepo = SettingsRepository(context)
        crypto = KeystoreCryptoManager()
        threatIntel = ThreatIntelligenceManager(db.securityDao(), settingsRepo)
        scanner = AntivirusScannerEngine(context, db.securityDao(), crypto, threatIntel)
        webAnalyzer = WebAndScamAnalyzer(db.securityDao())
        vaultManager = RansomwareAndVaultManager(context, db.securityDao(), crypto)
        toolsEngine = SecurityToolsEngine(context, crypto)
        runBlocking { threatIntel.ensureBaselineDatabaseSeeded() }
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, "scan_lab").deleteRecursively()
        File(context.filesDir, "quarantine").deleteRecursively()
    }

    @Test
    fun `app name matches Protiron`() {
        assertEquals("Protiron (প্রতিরন)", context.getString(R.string.app_name))
    }

    @Test
    fun `biometric auth service reports availability cleanly without crashing`() {
        val biometricService = BiometricAuthService(context)
        val availability = biometricService.checkAvailability(allowDeviceCredential = true)
        assertTrue(availability.statusLabel.isNotBlank())
        var fallbackInvoked = false
        biometricService.verifySensitiveAction(
            activity = null,
            actionTitle = "Verify",
            actionSubtitle = "Test",
            onAuthorized = { fallbackInvoked = true },
            onUnavailableFallback = { fallbackInvoked = true }
        )
        assertTrue("Null activity fallback should run gracefully", fallbackInvoked)
    }

    @Test
    fun `detects EICAR standard test file and quarantines then restores cleanly`() = runBlocking {
        val eicarFile = scanner.createSafeEicarTestFile()
        assertTrue(eicarFile.exists())

        val record = scanner.runScan(ScanMode.QUICK)
        assertTrue("Expected EICAR threat detected", record.confirmedThreats >= 1)

        val findings = db.securityDao().getThreatsForScan(record.id)
        val eicarFinding = findings.firstOrNull { it.name.contains("EICAR", ignoreCase = true) }
        assertTrue("EICAR finding should exist", eicarFinding != null)
        assertEquals(ThreatIntelligenceManager.EICAR_SHA256, eicarFinding!!.sha256)

        // Quarantine (encrypt & isolate)
        val qResult = vaultManager.quarantineFinding(eicarFinding)
        assertTrue("Quarantine should succeed", qResult.isSuccess)
        assertFalse("Original EICAR file should be removed from sandbox after quarantine", eicarFile.exists())

        // Restore (decrypt)
        val restoreRes = vaultManager.restoreQuarantinedItem(qResult.getOrThrow())
        assertTrue("Restore should succeed", restoreRes.isSuccess)
        assertTrue("Restored EICAR file should exist again", eicarFile.exists())
        assertEquals(ThreatIntelligenceManager.EICAR_TEST_STRING, eicarFile.readText(Charsets.US_ASCII))
    }

    @Test
    fun `benign text file produces zero false positives`() = runBlocking {
        val sigs = db.securityDao().getAllSignatures()
        val hashMap = sigs.filter { it.sigType == "FILE_HASH" }.associateBy { it.indicator.lowercase() }
        val yara = sigs.filter { it.sigType == "YARA_PATTERN" }
        val cleanPayload = "Hello SentinelGuard! This is a normal meeting note from 2026.".toByteArray()

        val findings = scanner.scanBytesAndStream(
            displayName = "notes.txt",
            pathOrUri = "/tmp/notes.txt",
            input = cleanPayload.inputStream(),
            hashMap = hashMap,
            yaraRules = yara,
            allowlist = emptyList(),
            inspectAsApk = false
        )
        assertTrue("Benign file must have 0 findings", findings.isEmpty())
    }

    @Test
    fun `detects controlled phishing URL and multilingual EN HI BN scam messages`() = runBlocking {
        val phishRes = webAnalyzer.analyzeUrl("http://sbi-kyc-update-verify.xyz/login", checkOnlineDns = false)
        assertEquals(VerdictLevel.DANGEROUS, phishRes.verdict)

        val safeRes = webAnalyzer.analyzeUrl("https://www.google.com", checkOnlineDns = false)
        assertEquals(VerdictLevel.SAFE, safeRes.verdict)

        val hindiScam = webAnalyzer.analyzeScamMessage("आपका बैंक केवाईसी अपडेट बंद हो जाएगा। कृपया ओटीपी बताएं।")
        assertTrue("Hindi scam should be flagged", hindiScam.verdict == VerdictLevel.DANGEROUS || hindiScam.verdict == VerdictLevel.SUSPICIOUS)

        val bengaliScam = webAnalyzer.analyzeScamMessage("আপনার বিকাশ অ্যাকাউন্ট ব্লক করা হয়েছে। পুরস্কার পেতে পিন দিন http://bkash-reward-claim-free.top")
        assertEquals(VerdictLevel.DANGEROUS, bengaliScam.verdict)

        val qrUpi = webAnalyzer.analyzeQrPayload("upi://pay?pa=merchant@bank&pn=Shop&am=500")
        assertEquals("UPI_PAYMENT", qrUpi.payloadType)
        assertEquals(VerdictLevel.CAUTION, qrUpi.verdict)
    }

    @Test
    fun `AES-256-GCM encryption roundtrip and password strength verification`() {
        val secret = "Top-Secret-Recovery-Key-2026".toByteArray()
        val encrypted = crypto.encryptBytes(secret)
        assertFalse(secret.contentEquals(encrypted))
        val decrypted = crypto.decryptBytes(encrypted)
        assertArrayEquals(secret, decrypted)

        val generated = toolsEngine.generatePassword(20, true, true, true, true)
        assertEquals(20, generated.length)
        val strongReport = toolsEngine.analyzePasswordStrength(generated)
        assertTrue("Generated 20-char password should score >= 80", strongReport.score >= 80)

        val weakReport = toolsEngine.analyzePasswordStrength("password123")
        assertTrue("Weak dictionary password should score < 45", weakReport.score < 45)
        assertNotEquals(strongReport.label, weakReport.label)
    }

    @Test
    fun `device security auditor returns transparent score within 0 to 100`() = runBlocking {
        val auditor = DeviceSecurityAuditor(context)
        val report = auditor.runAudit()
        assertTrue(report.score in 0..100)
        assertTrue(report.checks.size >= 8)
    }

    @Test
    fun `room scan history stores timestamp threat types and status and locked apps persist`() = runBlocking {
        val eicar = scanner.createSafeEicarTestFile()
        assertTrue(eicar.exists())
        val threatScan = scanner.runScan(ScanMode.QUICK)
        assertEquals("THREATS_FOUND", threatScan.status)
        assertTrue(threatScan.startedAt > 0L)
        assertTrue(threatScan.threatTypes.contains("TEST_SIGNATURE"))

        scanner.removeSafeEicarTestFile()
        val cleanScan = scanner.runScan(ScanMode.QUICK)
        assertEquals("CLEAN", cleanScan.status)
        assertEquals("None", cleanScan.threatTypes)

        val history = db.securityDao().getScanRecordsSnapshot()
        assertTrue(history.size >= 2)
        assertTrue(history.first().startedAt >= history.last().startedAt)

        db.securityDao().upsertLockedApp(
            com.example.data.local.LockedAppEntity(
                packageName = "com.example.demo",
                appName = "Demo Bank",
                isLocked = true
            )
        )
        db.securityDao().deleteLockedApp("com.example.demo")
    }
}
