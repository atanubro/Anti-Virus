package com.example.security.advisor

import android.util.Log
import com.example.security.logs.SecurityLogItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONObject

private const val TAG = "GeminiSecurityAdvisor"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Live Firebase AI Logic (Gemini) implementation of [SecurityAdvisorRepository].
 * - Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic failover to
 *   gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) on transient timeouts/429/503s.
 * - Uses structured JSON via Schema.obj(...) and streaming accumulation.
 * - Lazily initializes Firebase.ai models so App Check in MainActivity.onCreate() runs first.
 */
class FirebaseGeminiSecurityAdvisorRepository : SecurityAdvisorRepository {

    override val isLiveGeminiEnabled: Boolean = true

    private val advisorResponseSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short headline summarizing the user's current device security status"),
            "summary" to Schema.string(description = "2-3 sentence personalized security overview grounded in the scan data"),
            "tips" to Schema.array(
                description = "3 to 5 prioritized, actionable Android security tips tailored to the scan results",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short tip title"),
                        "summary" to Schema.string(description = "Why this matters based on the user's scan context"),
                        "actionStep" to Schema.string(description = "Concrete next action inside Protiron or Android settings"),
                        "priority" to Schema.enumeration(
                            values = listOf("HIGH", "MEDIUM", "TIP"),
                            description = "Priority level of the recommendation"
                        )
                    )
                )
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are Protiron Security Advisor, a concise, practical Android cybersecurity expert. " +
                "Analyze the user's real antivirus scan history, active threat findings, Wi-Fi risk, privacy permissions, " +
                "and protection settings to deliver clear, actionable, non-alarmist security recommendations. " +
                "Never invent threats that are not in the supplied context. Return valid JSON matching the schema."
        )
    }

    private val threatRemediationSchema = Schema.obj(
        properties = mapOf(
            "threatOverview" to Schema.string(description = "1-sentence concise summary of what this specific threat or security event is"),
            "riskExplanation" to Schema.string(description = "2-sentence plain-language explanation of the real risk to the user's Android device or accounts"),
            "steps" to Schema.array(
                description = "3 to 5 specific, ordered, step-by-step remediation actions tailored to this exact threat, target, and category",
                items = Schema.string(description = "Concrete remediation action the user can perform in Protiron or Android settings")
            ),
            "preventionTip" to Schema.string(description = "1-sentence practical tip to prevent this threat from recurring")
        )
    )

    private val remediationSystemPrompt = content {
        text(
            "You are Protiron Threat Remediation Specialist, a practical Android cybersecurity responder. " +
                "Given a specific security log event (detected malware/trojan, blocked phishing website, blocked app, or scan alert), " +
                "provide clear, concrete, numbered remediation steps tailored directly to the target and threat details provided. " +
                "Stay factual, avoid panic, and return strictly valid JSON matching the schema."
        )
    }

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = advisorResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun buildRemediationGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = threatRemediationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val primaryRemediationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildRemediationGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = remediationSystemPrompt
        )
    }

    private val fallbackRemediationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildRemediationGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = remediationSystemPrompt
        )
    }

    override suspend fun generatePersonalizedAdvice(
        context: AdvisorScanContext,
        userQuestion: String?
    ): AdvisorResponse {
        val prompt = buildAdvisorPrompt(context, userQuestion)
        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            error("Gemini returned an empty response. Please try again.")
        }

        return parseAdvisorJson(rawJson)
    }

    override suspend fun generateThreatRemediation(entry: SecurityLogItem): ThreatRemediationPlan {
        val prompt = buildRemediationPrompt(entry)
        val rawJson = runWithFallback(
            primary = primaryRemediationModel,
            fallback = fallbackRemediationModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            error("Gemini returned an empty remediation plan. Please retry.")
        }

        return parseRemediationJson(entry.id, rawJson)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    companion object {
        fun buildAdvisorPrompt(context: AdvisorScanContext, userQuestion: String?): String {
            val recentSummary = if (context.recentScans.isEmpty()) {
                "No scans completed yet."
            } else {
                context.recentScans.take(5).joinToString("\n") { scan ->
                    "- Mode=${scan.mode}, Status=${scan.status}, Items=${scan.itemsScanned}, " +
                        "ConfirmedThreats=${scan.confirmedThreats}, Suspicious=${scan.suspiciousCount}, " +
                        "ThreatTypes=${scan.threatTypes.ifBlank { "None" }}"
                }
            }

            val threatSummary = if (context.activeThreats.isEmpty()) {
                "None."
            } else {
                context.activeThreats.take(6).joinToString("\n") { t ->
                    "- ${t.name} [${t.classification}/${t.severity}] (${t.category}): ${t.detectionReason}"
                }
            }

            val questionLine = if (!userQuestion.isNullOrBlank()) {
                "\nUser Question: ${userQuestion.trim()}"
            } else {
                "\nTask: Analyze these recent scan results and give personalized, prioritized Android security tips."
            }

            return """
                Device Security Context:
                - Device Audit Score: ${context.deviceAuditScore}/100
                - Active Wi-Fi Posture: ${context.wifiRiskLabel}
                - High-Risk Privacy Permission Apps: ${context.highRiskPrivacyAppsCount}
                - Real-Time Shield Enabled: ${context.realTimeShieldEnabled}
                - Biometric App Lock Enabled: ${context.biometricLockEnabled}

                Recent Scans:
                $recentSummary

                Unresolved Active Threats:
                $threatSummary
                $questionLine
            """.trimIndent()
        }

        fun parseAdvisorJson(rawJson: String): AdvisorResponse {
            val root = JSONObject(rawJson)
            val headline = root.optString("headline", "Personalized Security Briefing")
                .ifBlank { "Personalized Security Briefing" }
            val summary = root.optString("summary", "Here are personalized recommendations based on your recent scans.")
            val tipsArray = root.optJSONArray("tips")
            val parsedTips = mutableListOf<SecurityAdviceTip>()
            if (tipsArray != null) {
                for (i in 0 until tipsArray.length()) {
                    val obj = tipsArray.optJSONObject(i) ?: continue
                    val priorityStr = obj.optString("priority", "TIP").uppercase()
                    val priority = when (priorityStr) {
                        "HIGH" -> AdvicePriority.HIGH
                        "MEDIUM" -> AdvicePriority.MEDIUM
                        else -> AdvicePriority.TIP
                    }
                    parsedTips.add(
                        SecurityAdviceTip(
                            id = "gemini_tip_$i",
                            title = obj.optString("title", "Security Tip").ifBlank { "Security Tip" },
                            summary = obj.optString("summary", ""),
                            actionStep = obj.optString("actionStep", "Review in Protiron."),
                            priority = priority
                        )
                    )
                }
            }
            return AdvisorResponse(
                headline = headline,
                summary = summary,
                tips = parsedTips,
                isPlaceholder = false,
                notice = "Powered by live Gemini analysis via Firebase AI Logic."
            )
        }

        fun buildRemediationPrompt(entry: SecurityLogItem): String {
            val originLine = entry.originHub?.let { "${it.regionName} (${it.countryLabel})" } ?: "Local / Unknown"
            val categoryLine = entry.category.ifBlank { entry.type.label }
            val localHint = entry.localRecommendation.ifBlank { "None recorded" }
            return """
                Security Log Event Requiring Remediation Guidance:
                - Event Type: ${entry.type.label}
                - Title: ${entry.title}
                - Severity: ${entry.severity}
                - Category: $categoryLine
                - Target (URL / Package / File): ${entry.target}
                - Detection Details: ${entry.details}
                - Threat Origin Region: $originLine
                - Scanner Initial Recommendation: $localHint

                Provide specific, ordered remediation steps for an Android user using Protiron Antivirus to neutralize this threat safely and verify their device and accounts are secure.
            """.trimIndent()
        }

        @Serializable
        private data class ThreatRemediationPayload(
            val threatOverview: String = "",
            val riskExplanation: String = "",
            val steps: List<String> = emptyList(),
            val preventionTip: String = ""
        )

        private val remediationJson = Json { ignoreUnknownKeys = true; isLenient = true }

        fun parseRemediationJson(logId: String, rawJson: String): ThreatRemediationPlan {
            val payload = remediationJson.decodeFromString<ThreatRemediationPayload>(rawJson)
            val overview = payload.threatOverview.trim().ifBlank { "Threat Remediation Guide" }
            val riskExplanation = payload.riskExplanation.trim()
                .ifBlank { "Follow the steps below to resolve this security event safely." }
            val steps = payload.steps.map { it.trim() }.filter { it.isNotBlank() }
            val preventionTip = payload.preventionTip.trim()
                .ifBlank { "Keep Protiron Real-Time Shield and scheduled scans enabled." }
            return ThreatRemediationPlan(
                logId = logId,
                threatOverview = overview,
                riskExplanation = riskExplanation,
                steps = steps.ifEmpty { listOf("Inspect the flagged item in Protiron and run a follow-up Quick Scan.") },
                preventionTip = preventionTip,
                isLiveGemini = true
            )
        }
    }
}
