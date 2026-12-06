package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.security.advisor.AdvicePriority
import com.example.security.advisor.AdvisorResponse
import com.example.security.advisor.SecurityAdviceTip
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.GoldenCircuitBackdrop
import com.example.ui.components.SectionHeader
import com.example.ui.components.SentinelTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalSentinelColors
import com.example.ui.viewmodel.AdvisorUiState
import com.example.ui.viewmodel.SentinelViewModel

private val QUICK_ADVISOR_PROMPTS = listOf(
    "Analyze my latest scan",
    "How do I stop phishing links?",
    "Review my app permissions",
    "Improve Wi-Fi safety"
)

@Composable
fun SecurityAdvisorScreen(
    viewModel: SentinelViewModel,
    onBack: () -> Unit
) {
    val advisorState by viewModel.advisorUiState.collectAsStateWithLifecycle()
    val recentScans by viewModel.recentScanHistory.collectAsStateWithLifecycle()
    val activeThreats by viewModel.activeThreats.collectAsStateWithLifecycle()
    val audit by viewModel.deviceAudit.collectAsStateWithLifecycle()
    val colors = LocalSentinelColors.current

    var questionInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (advisorState is AdvisorUiState.Idle) {
            viewModel.requestSecurityAdvice(null)
        }
    }

    GoldenCircuitBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                SentinelTopBar(
                    title = "Security Advisor",
                    subtitle = if (viewModel.isLiveGeminiAdvisorEnabled) {
                        "Live Gemini AI analysis of your scan results"
                    } else {
                        "Personalized guidance from your scan results"
                    },
                    onBack = onBack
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
                // 1. Firebase Notice Banner (shown whenever AI uses placeholder repository)
                if (!viewModel.isLiveGeminiAdvisorEnabled) {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("advisor_firebase_notice_card"),
                            borderColor = colors.warningAmber
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Firebase requirement notice",
                                    tint = colors.warningAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AI Features Require Firebase",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.warningAmber
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Live Gemini analysis uses Firebase AI Logic. Because Firebase setup is currently disabled, Security Advisor displays clearly labeled sample responses based on your local scan summary.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Scan Context Snapshot + Analyze CTA
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("advisor_context_card"),
                        borderColor = colors.accentGold.copy(alpha = 0.6f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.accentGold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Recent Scan Context",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.brandTitle
                                )
                                Text(
                                    text = "${recentScans.size} recent scan(s) • ${activeThreats.size} active finding(s) • Audit ${audit?.score ?: 0}/100",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        GoldGradientButton(
                            text = "ANALYZE RECENT SCANS",
                            onClick = { viewModel.requestSecurityAdvice(null) },
                            icon = Icons.Default.AutoAwesome,
                            enabled = advisorState !is AdvisorUiState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("advisor_analyze_btn")
                        )
                    }
                }

                // 3. Ask a Specific Security Question
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Ask Security Advisor",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(QUICK_ADVISOR_PROMPTS) { prompt ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        questionInput = prompt
                                        viewModel.requestSecurityAdvice(prompt)
                                    },
                                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = questionInput,
                                onValueChange = { questionInput = it },
                                placeholder = { Text("Ask about threats, links, or permissions…") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("advisor_question_input")
                            )
                            Button(
                                onClick = {
                                    if (questionInput.isNotBlank()) {
                                        viewModel.requestSecurityAdvice(questionInput)
                                    }
                                },
                                enabled = questionInput.isNotBlank() && advisorState !is AdvisorUiState.Loading,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accentGold,
                                    contentColor = colors.goldInk
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("advisor_send_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Ask Advisor")
                            }
                        }
                    }
                }

                // 4. Advisor Output Section
                when (val state = advisorState) {
                    is AdvisorUiState.Idle, is AdvisorUiState.Loading -> {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = colors.accentGold,
                                        strokeWidth = 2.5.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Analyzing recent scan results…", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    is AdvisorUiState.Error -> {
                        item {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("advisor_error_card"),
                                borderColor = colors.threatRed
                            ) {
                                Text(
                                    text = "Unable to Generate Advice",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.threatRed,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(state.message, style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { viewModel.requestSecurityAdvice(questionInput.ifBlank { null }) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accentGold,
                                        contentColor = colors.goldInk
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("advisor_retry_btn")
                                ) {
                                    Text("Retry Gemini Analysis", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    is AdvisorUiState.Success -> {
                        val response: AdvisorResponse = state.response
                        item {
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("advisor_summary_card"),
                                borderColor = colors.accentGold.copy(alpha = 0.5f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = response.headline,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (response.isPlaceholder) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusPill(
                                            text = "SAMPLE",
                                            color = colors.warningAmber,
                                            containerColor = colors.warningContainer
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusPill(
                                            text = "GEMINI AI",
                                            color = colors.protectedGreen,
                                            containerColor = colors.protectedContainer
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = response.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        item {
                            SectionHeader(title = "Personalized Security Tips (${response.tips.size})")
                        }

                        items(response.tips, key = { it.id }) { tip ->
                            AdvisorTipCard(tip = tip, isSample = response.isPlaceholder)
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun AdvisorTipCard(
    tip: SecurityAdviceTip,
    isSample: Boolean
) {
    val colors = LocalSentinelColors.current
    val (accent, bg, icon) = when (tip.priority) {
        AdvicePriority.HIGH -> Triple(colors.threatRed, colors.threatContainer, Icons.Default.Warning)
        AdvicePriority.MEDIUM -> Triple(colors.warningAmber, colors.warningContainer, Icons.Default.Security)
        AdvicePriority.TIP -> Triple(colors.protectedGreen, colors.protectedContainer, Icons.Default.CheckCircle)
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("advisor_tip_${tip.id}"),
        borderColor = accent.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tip.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = if (isSample) "SAMPLE • ${tip.priority.label}" else tip.priority.label,
                color = accent,
                containerColor = bg
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = tip.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Action: ${tip.actionStep}",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.accentGold
        )
    }
}
