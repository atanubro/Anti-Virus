package com.example.security.web

import android.net.Uri
import com.example.data.local.FirewallLogEntity
import com.example.data.local.SecurityDao
import com.example.data.local.SecurityLogEntity
import com.example.security.logs.ThreatOriginAndLogAggregator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

enum class VerdictLevel { SAFE, CAUTION, SUSPICIOUS, DANGEROUS }

data class UrlAnalysisResult(
    val originalInput: String,
    val normalizedUrl: String,
    val host: String,
    val verdict: VerdictLevel,
    val riskScore: Int, // 0..100
    val category: String,
    val reasons: List<String>,
    val recommendation: String,
    val dnsVerifiedOnline: Boolean = false
)

data class ScamAnalysisResult(
    val inputText: String,
    val detectedLanguage: String,
    val verdict: VerdictLevel,
    val riskScore: Int,
    val matchedIndicators: List<String>,
    val extractedUrls: List<UrlAnalysisResult>,
    val recommendation: String
)

data class QrAnalysisResult(
    val rawPayload: String,
    val payloadType: String, // URL, UPI_PAYMENT, WIFI_CONFIG, SMS_TRIGGER, TEL, DANGEROUS_SCHEME, TEXT
    val verdict: VerdictLevel,
    val summary: String,
    val reasons: List<String>,
    val urlAnalysis: UrlAnalysisResult? = null
)

/**
 * Genuine multi-heuristic Internet Security, Phishing, QR Code, and Multilingual
 * (English, Hindi, Bengali) Anti-Scam analyzer.
 */
class WebAndScamAnalyzer(private val dao: SecurityDao) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    companion object {
        private val SUSPICIOUS_TLDS = setOf(
            "xyz", "top", "click", "shop", "ru", "tk", "ml", "ga", "cf", "gq", "cc", "pw", "work", "zip", "mov", "buzz"
        )
        private val URL_SHORTENERS = setOf(
            "bit.ly", "tinyurl.com", "t.co", "rb.gy", "is.gd", "cutt.ly", "ow.ly", "shorturl.at", "tiny.cc"
        )
        private val TARGETED_BRANDS = listOf(
            "paypal", "sbi", "hdfc", "icici", "axisbank", "paytm", "phonepe", "gpay",
            "bkash", "nagad", "rocket", "google", "apple", "microsoft", "amazon", "whatsapp", "netflix", "facebook"
        )
        private val OFFICIAL_BRAND_DOMAINS = setOf(
            "paypal.com", "onlinesbi.sbi", "sbi.co.in", "hdfcbank.com", "icicibank.com",
            "axisbank.com", "paytm.com", "phonepe.com", "pay.google.com", "bkash.com",
            "nagad.com.bd", "google.com", "apple.com", "microsoft.com", "amazon.com", "amazon.in",
            "whatsapp.com", "netflix.com", "facebook.com"
        )
        private val URL_REGEX = Regex("""(https?://[^\s<>"]+|www\.[^\s<>"]+)""", RegexOption.IGNORE_CASE)
        private val IPV4_REGEX = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

        // Multilingual Scam Indicator Rules (English, Hindi, Bengali)
        private val ENGLISH_SCAM_PATTERNS = listOf(
            Regex("""\b(kyc|pan|aadhaar|account)\b.{0,30}\b(expire|suspend|block|deactivat|update immediately)\b""", RegexOption.IGNORE_CASE) to "Account suspension / KYC urgency lure (English)",
            Regex("""\b(share|send|enter|verify)\b.{0,20}\b(otp|pin|cvv|mpin|password)\b""", RegexOption.IGNORE_CASE) to "Credential / OTP / PIN harvesting attempt",
            Regex("""\b(won|winner|lottery|jackpot|cashback|reward|prize)\b.{0,30}\b(claim|click|transfer|fee)\b""", RegexOption.IGNORE_CASE) to "Fake prize / lottery / cashback lure",
            Regex("""\b(digital arrest|customs|parcel seized|warrant|police case|income tax notice)\b""", RegexOption.IGNORE_CASE) to "Impersonation / intimidation social engineering",
            Regex("""\b(electricity|power|gas)\b.{0,25}\b(disconnect|cut off|tonight)\b""", RegexOption.IGNORE_CASE) to "Utility disconnection panic scam",
            Regex("""\b(click here to receive|enter upi pin to receive|collect request)\b""", RegexOption.IGNORE_CASE) to "Fraudulent UPI / payment collect-request trick"
        )

        private val HINDI_SCAM_PATTERNS = listOf(
            Regex("""(केवाईसी|KYC).{0,25}(अपडेट|बंद|ब्लॉक|निलंबित)""") to "Hindi KYC / account block phishing lure (केवाईसी)",
            Regex("""(ओटीपी|OTP|पिन|PIN).{0,20}(बताएं|भेजें|साझा|दर्ज)""") to "Hindi OTP / PIN theft request",
            Regex("""(लॉटरी|इनाम|कैशबैक|जीत).{0,25}(लिंक|क्लिक|दावा)""") to "Hindi fake lottery / reward scam (इनाम/लॉटरी)",
            Regex("""(खाता|बैंक|बिजली).{0,25}(बंद हो जाएगा|कट जाएगी|ब्लॉक)""") to "Hindi urgent account/utility suspension threat"
        )

        private val BENGALI_SCAM_PATTERNS = listOf(
            Regex("""(কেওয়াইসি|KYC|অ্যাকাউন্ট|বিকাশ|নগদ).{0,30}(বন্ধ|ব্লক|আপডেট|স্থগিত)""") to "Bengali KYC / bKash / Nagad suspension lure (বিকাশ/নগদ)",
            Regex("""(ওটিপি|OTP|পিন|PIN).{0,20}(দিন|পাঠান|শেয়ার|যাচাই)""") to "Bengali OTP / PIN credential theft attempt",
            Regex("""(লটারি|পুরস্কার|বোনাস|জিতেছেন).{0,25}(ক্লিক|লিঙ্ক|দাবি)""") to "Bengali fake bonus / lottery lure (পুরস্কার/বোনাস)",
            Regex("""(ব্যাংক|বিদ্যুৎ|পার্সেল).{0,25}(বিচ্ছিন্ন|ব্লক|জব্দ)""") to "Bengali urgent threat / impersonation scam"
        )
    }

    suspend fun analyzeUrl(rawInput: String, checkOnlineDns: Boolean = false): UrlAnalysisResult = withContext(Dispatchers.IO) {
        val trimmed = rawInput.trim()
        val reasons = mutableListOf<String>()
        var score = 0
        var category = "Clean Website"

        if (trimmed.isEmpty()) {
            return@withContext UrlAnalysisResult(
                originalInput = rawInput,
                normalizedUrl = "",
                host = "",
                verdict = VerdictLevel.CAUTION,
                riskScore = 0,
                category = "Empty Input",
                reasons = listOf("Enter a URL or domain to inspect."),
                recommendation = "Paste a full website address or domain."
            )
        }

        // Dangerous URI schemes (XSS / intent injection)
        val lower = trimmed.lowercase()
        if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("intent:") || lower.startsWith("file:")) {
            return@withContext UrlAnalysisResult(
                originalInput = rawInput,
                normalizedUrl = trimmed,
                host = "invalid-scheme",
                verdict = VerdictLevel.DANGEROUS,
                riskScore = 95,
                category = "Dangerous URI Scheme",
                reasons = listOf("Uses unsafe executable or local URI scheme (${lower.substringBefore(":")}:)."),
                recommendation = "Do NOT open this link."
            )
        }

        val normalized = if (lower.startsWith("http://") || lower.startsWith("https://")) trimmed else "https://$trimmed"
        val parsed = runCatching { Uri.parse(normalized) }.getOrNull()
        val host = parsed?.host?.lowercase().orEmpty()
        val scheme = parsed?.scheme?.lowercase().orEmpty()
        val pathAndQuery = (parsed?.encodedPath.orEmpty() + "?" + parsed?.encodedQuery.orEmpty()).lowercase()

        // 1. Check user allowlist
        val allowlist = dao.getAllAllowlist()
        if (allowlist.any { it.type == "DOMAIN" && (host == it.value.lowercase() || host.endsWith(".${it.value.lowercase()}")) }) {
            return@withContext UrlAnalysisResult(
                originalInput = rawInput,
                normalizedUrl = normalized,
                host = host,
                verdict = VerdictLevel.SAFE,
                riskScore = 0,
                category = "Trusted Allowlist",
                reasons = listOf("Domain is in your SentinelGuard trusted allowlist."),
                recommendation = "Allowed by your custom trust list."
            )
        }

        // 2. Check local threat intelligence DB (Malicious domains, Phishing URLs, Malicious IPs)
        val sigs = dao.getAllSignatures()
        val matchedSig = sigs.firstOrNull { sig ->
            when (sig.sigType) {
                "MALICIOUS_DOMAIN" -> host == sig.indicator.lowercase() || host.endsWith(".${sig.indicator.lowercase()}")
                "PHISHING_URL" -> normalized.lowercase().contains(sig.indicator.lowercase())
                "MALICIOUS_IP" -> host == sig.indicator
                else -> false
            }
        }
        if (matchedSig != null) {
            score = 98
            category = matchedSig.category
            reasons.add("Threat database match (${matchedSig.threatName}): ${matchedSig.description}")
        }

        // 3. Check custom Firewall blocklist rules
        val blockedRule = dao.findFirewallRule("DOMAIN", host) ?: dao.findFirewallRule("IP", host)
        if (blockedRule != null && !blockedRule.isAllowRule) {
            score = maxOf(score, 85)
            category = "Blocked by Firewall Policy"
            reasons.add("Matched your custom SentinelGuard firewall blocklist.")
        }

        // 4. Heuristic checks
        if (host.isBlank() || !host.contains(".")) {
            score += 40
            reasons.add("Malformed or incomplete domain hostname.")
        }
        if (IPV4_REGEX.matches(host)) {
            score += 45
            category = if (category == "Clean Website") "Suspicious Direct IP" else category
            reasons.add("Uses raw IP address instead of a verified domain name (common in malware/C2 & phishing).")
        }
        if (host.contains("xn--")) {
            score += 40
            category = "IDN Homograph Risk"
            reasons.add("Contains punycode ('xn--') which can spoof legitimate brand characters.")
        }
        if (normalized.contains("@") && normalized.indexOf("@") < normalized.indexOf(host).coerceAtLeast(normalized.length)) {
            score += 50
            category = "Phishing Credential Mask"
            reasons.add("Contains '@' authority trick used to disguise the real destination host.")
        }
        val tld = host.substringAfterLast('.', "")
        if (tld in SUSPICIOUS_TLDS) {
            score += 20
            reasons.add("Uses high-abuse top-level domain (.$tld).")
        }
        val subdomainCount = host.split('.').size - 2
        if (subdomainCount >= 3) {
            score += 20
            reasons.add("Excessive subdomain depth ($subdomainCount levels) often used in phishing URLs.")
        }
        if (host in URL_SHORTENERS) {
            score += 25
            reasons.add("Shortened link hides final destination — verify before entering credentials.")
        }
        if (scheme == "http") {
            score += 20
            reasons.add("Unencrypted HTTP connection (vulnerable to MitM eavesdropping).")
        }
        if (pathAndQuery.contains(".apk")) {
            score += 35
            category = if (category == "Clean Website") "Direct APK Download" else category
            reasons.add("Direct Android APK download link — scan any downloaded APK before installing.")
        }
        if (pathAndQuery.contains("redirect=") || pathAndQuery.contains("url=http") || pathAndQuery.contains("next=http")) {
            score += 20
            reasons.add("Contains open-redirect query parameters.")
        }

        // 5. Brand impersonation heuristic (fake banking / payment websites)
        val isOfficialBrand = OFFICIAL_BRAND_DOMAINS.any { host == it || host.endsWith(".$it") }
        if (!isOfficialBrand) {
            val spoofedBrand = TARGETED_BRANDS.firstOrNull { brand ->
                host.contains(brand) && (
                    host.contains("verify") || host.contains("kyc") || host.contains("login") ||
                        host.contains("secure") || host.contains("update") || host.contains("reward") ||
                        host.contains("claim") || host.contains("alert") || host.contains("support") ||
                        tld in SUSPICIOUS_TLDS
                    )
            }
            if (spoofedBrand != null) {
                score = maxOf(score + 55, 80)
                category = "Fake Banking / Brand Phishing"
                reasons.add("Impersonates '$spoofedBrand' on an unofficial domain ($host).")
            }
        }

        // 6. Optional Quad9 DoH DNS check (returns NXDOMAIN for blocked malware/phishing)
        var dnsVerified = false
        if (checkOnlineDns && host.isNotBlank() && !IPV4_REGEX.matches(host)) {
            runCatching {
                val req = Request.Builder()
                    .url("https://dns.quad9.net:5053/dns-query?name=${Uri.encode(host)}&type=A")
                    .header("Accept", "application/dns-json")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        dnsVerified = true
                        val body = resp.body?.string().orEmpty()
                        if (body.contains("\"Status\":3") && body.contains("\"AD\":false")) {
                            score = maxOf(score + 30, 65)
                            reasons.add("Quad9 threat-filtering DNS returned NXDOMAIN (unresolved or malware-blocked).")
                        }
                    }
                }
            }
        }

        val finalScore = score.coerceIn(0, 100)
        val verdict = when {
            finalScore >= 70 -> VerdictLevel.DANGEROUS
            finalScore >= 40 -> VerdictLevel.SUSPICIOUS
            finalScore >= 15 -> VerdictLevel.CAUTION
            else -> VerdictLevel.SAFE
        }

        if (reasons.isEmpty()) {
            reasons.add("No known phishing, malware, or spoofing indicators found in local threat DB.")
        }

        val recommendation = when (verdict) {
            VerdictLevel.DANGEROUS -> "Do NOT visit this link or enter any personal/banking information."
            VerdictLevel.SUSPICIOUS -> "Avoid entering passwords, OTPs, or payment details on this site."
            VerdictLevel.CAUTION -> "Proceed carefully and confirm the domain matches the official service."
            VerdictLevel.SAFE -> "Link appears clean based on current rules. Always verify HTTPS padlock."
        }

        if (verdict == VerdictLevel.DANGEROUS || verdict == VerdictLevel.SUSPICIOUS) {
            val hostOrTarget = host.ifBlank { trimmed.take(64) }
            val originHub = ThreatOriginAndLogAggregator.inferOriginHub(hostOrTarget, category, reasons.first())
            dao.insertFirewallLog(
                FirewallLogEntity(
                    target = hostOrTarget,
                    action = if (verdict == VerdictLevel.DANGEROUS) "BLOCKED" else "FLAGGED",
                    reason = reasons.first(),
                    protocol = "WEB/URL"
                )
            )
            dao.insertSecurityLog(
                SecurityLogEntity(
                    eventType = "BLOCKED_WEBSITE",
                    title = "Blocked Malicious Website: $hostOrTarget",
                    target = normalized.ifBlank { trimmed },
                    details = "$category (Risk $finalScore/100) — ${reasons.first()}",
                    severity = if (verdict == VerdictLevel.DANGEROUS) "CRITICAL" else "WARNING",
                    originCountryCode = originHub.code,
                    originRegionName = originHub.regionName
                )
            )
        }

        UrlAnalysisResult(
            originalInput = rawInput,
            normalizedUrl = normalized,
            host = host,
            verdict = verdict,
            riskScore = finalScore,
            category = category,
            reasons = reasons,
            recommendation = recommendation,
            dnsVerifiedOnline = dnsVerified
        )
    }

    suspend fun analyzeScamMessage(text: String): ScamAnalysisResult = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        val detectedLang = detectScriptLanguage(trimmed)
        val matched = mutableListOf<String>()
        var score = 0

        (ENGLISH_SCAM_PATTERNS + HINDI_SCAM_PATTERNS + BENGALI_SCAM_PATTERNS).forEach { (regex, desc) ->
            if (regex.containsMatchIn(trimmed)) {
                matched.add(desc)
                score += 35
            }
        }

        val urls = URL_REGEX.findAll(trimmed).map { it.value }.distinct().toList()
        val urlResults = urls.map { analyzeUrl(it, checkOnlineDns = false) }
        urlResults.forEach { res ->
            if (res.verdict == VerdictLevel.DANGEROUS) {
                score += 50
                matched.add("Contains dangerous link: ${res.host} (${res.category})")
            } else if (res.verdict == VerdictLevel.SUSPICIOUS) {
                score += 30
                matched.add("Contains suspicious link: ${res.host}")
            }
        }

        if (trimmed.contains("upi://pay", ignoreCase = true)) {
            score += 25
            matched.add("Contains direct UPI payment request URI — remember you NEVER enter your UPI PIN to receive money.")
        }

        val finalScore = score.coerceIn(0, 100)
        val verdict = when {
            finalScore >= 65 -> VerdictLevel.DANGEROUS
            finalScore >= 35 -> VerdictLevel.SUSPICIOUS
            finalScore >= 15 -> VerdictLevel.CAUTION
            else -> VerdictLevel.SAFE
        }
        val rec = when (verdict) {
            VerdictLevel.DANGEROUS -> "High likelihood of a scam/smishing attempt. Do NOT click links, call numbers, or share OTP/PIN."
            VerdictLevel.SUSPICIOUS -> "Suspicious social-engineering signals detected. Verify directly using your bank's official app."
            VerdictLevel.CAUTION -> "Contains elements that warrant caution. Never share sensitive credentials."
            VerdictLevel.SAFE -> "No obvious scam patterns matched, though always remain cautious with unsolicited messages."
        }
        ScamAnalysisResult(
            inputText = trimmed,
            detectedLanguage = detectedLang,
            verdict = verdict,
            riskScore = finalScore,
            matchedIndicators = if (matched.isEmpty()) listOf("No known scam phrases or malicious links matched.") else matched,
            extractedUrls = urlResults,
            recommendation = rec
        )
    }

    suspend fun analyzeQrPayload(raw: String): QrAnalysisResult = withContext(Dispatchers.IO) {
        val payload = raw.trim()
        val lower = payload.lowercase()
        when {
            lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("www.") -> {
                val urlRes = analyzeUrl(payload, checkOnlineDns = false)
                QrAnalysisResult(
                    rawPayload = payload,
                    payloadType = "URL",
                    verdict = urlRes.verdict,
                    summary = "${urlRes.category} (${urlRes.host})",
                    reasons = urlRes.reasons,
                    urlAnalysis = urlRes
                )
            }
            lower.startsWith("upi://pay") -> {
                val uri = runCatching { Uri.parse(payload) }.getOrNull()
                val payee = uri?.getQueryParameter("pn") ?: uri?.getQueryParameter("pa") ?: "Unknown"
                val amount = uri?.getQueryParameter("am")
                val reasons = mutableListOf(
                    "Initiates a UPI payment to '$payee'.",
                    if (amount != null) "Pre-filled payment amount: ₹$amount" else "Open amount payment request.",
                    "Reminder: Scanning a QR code sends money; you never scan a QR to receive funds."
                )
                QrAnalysisResult(
                    rawPayload = payload,
                    payloadType = "UPI_PAYMENT",
                    verdict = VerdictLevel.CAUTION,
                    summary = "UPI Payment Request ($payee)",
                    reasons = reasons
                )
            }
            lower.startsWith("wifi:") -> {
                val isOpen = lower.contains("t:nopass") || !lower.contains("p:")
                val isWep = lower.contains("t:wep")
                val verdict = if (isOpen || isWep) VerdictLevel.SUSPICIOUS else VerdictLevel.CAUTION
                val reasons = buildList {
                    add("Configures a Wi-Fi network connection.")
                    if (isOpen) add("Network has NO encryption (Open Wi-Fi — traffic can be eavesdropped).")
                    if (isWep) add("Uses obsolete WEP encryption which is trivially broken.")
                    if (!isOpen && !isWep) add("Verify you trust this Wi-Fi operator before joining.")
                }
                QrAnalysisResult(
                    rawPayload = payload,
                    payloadType = "WIFI_CONFIG",
                    verdict = verdict,
                    summary = if (isOpen || isWep) "Unsafe Wi-Fi QR Configuration" else "Wi-Fi Network QR",
                    reasons = reasons
                )
            }
            lower.startsWith("javascript:") || lower.startsWith("intent:") || lower.startsWith("data:") -> {
                QrAnalysisResult(
                    rawPayload = payload,
                    payloadType = "DANGEROUS_SCHEME",
                    verdict = VerdictLevel.DANGEROUS,
                    summary = "Malicious Executable/Intent QR Payload",
                    reasons = listOf("Contains potentially exploitable URI scheme designed to trigger unintended app actions.")
                )
            }
            lower.startsWith("smsto:") || lower.startsWith("sms:") -> {
                QrAnalysisResult(
                    rawPayload = payload,
                    payloadType = "SMS_TRIGGER",
                    verdict = VerdictLevel.SUSPICIOUS,
                    summary = "Auto-SMS QR Trigger",
                    reasons = listOf("Attempts to pre-fill an SMS message (can be abused for premium SMS or SIM-binding fraud).")
                )
            }
            else -> {
                val scamCheck = analyzeScamMessage(payload)
                QrAnalysisResult(
                    rawPayload = payload,
                    payloadType = "TEXT",
                    verdict = scamCheck.verdict,
                    summary = if (scamCheck.verdict == VerdictLevel.SAFE) "Plain Text QR Payload" else "Suspicious Text Payload",
                    reasons = scamCheck.matchedIndicators
                )
            }
        }
    }

    private fun detectScriptLanguage(text: String): String {
        val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
        val hasBengali = text.any { it in '\u0980'..'\u09FF' }
        return when {
            hasBengali && hasDevanagari -> "Multilingual (Bengali / Hindi)"
            hasBengali -> "Bengali (বাংলা)"
            hasDevanagari -> "Hindi (हिन्दी)"
            else -> "English"
        }
    }
}
