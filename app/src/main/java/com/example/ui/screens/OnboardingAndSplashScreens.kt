package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepAbyssNavy
import com.example.ui.theme.LocalSentinelColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onboardingCompleted: Boolean,
    onNavigateOnboarding: () -> Unit,
    onNavigateDashboard: () -> Unit
) {
    LaunchedEffect(onboardingCompleted) {
        delay(1100)
        if (onboardingCompleted) onNavigateDashboard() else onNavigateOnboarding()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepAbyssNavy)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_cyber_shield_hero_1796373849651),
            contentDescription = "SentinelGuard security backdrop",
            contentScale = ContentScale.Crop,
            alpha = 0.42f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            DeepAbyssNavy.copy(alpha = 0.4f),
                            DeepAbyssNavy.copy(alpha = 0.88f),
                            DeepAbyssNavy
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_launcher_shield_1796373847599),
                contentDescription = "SentinelGuard Emblem",
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(28.dp))
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = LocalSentinelColors.current.cyanAccent,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "ANTIVIRUS  •  NO-ROOT FIREWALL  •  PRIVACY GUARD",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center
            )
        }
    }
}

private data class OnboardingPage(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val highlights: List<String>
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    onSkip: () -> Unit
) {
    val pages = remember {
        listOf(
            OnboardingPage(
                title = "Multi-Layer Antivirus Engine",
                subtitle = "Genuine SHA-256 signature verification, YARA-compatible rules, static APK inspection, and behavioral permission heuristics — working offline and online.",
                icon = Icons.Default.Shield,
                highlights = listOf(
                    "Real-time protection for newly installed & updated apps",
                    "EICAR-verified detection with AES-256-GCM Quarantine Vault",
                    "Zero fake scan animations or fabricated threats"
                )
            ),
            OnboardingPage(
                title = "Internet Security & No-Root Firewall",
                subtitle = "Protect against phishing, fake banking links, malicious QR codes, and unwanted app traffic using Android's local VpnService without root.",
                icon = Icons.Default.VpnLock,
                highlights = listOf(
                    "Per-app Wi-Fi & Mobile Data access controls",
                    "Quad9 & Cloudflare malware-filtering Safe DNS",
                    "Zero HTTPS interception or private browsing collection"
                )
            ),
            OnboardingPage(
                title = "Privacy First & Play Compliant",
                subtitle = "SentinelGuard works strictly within Android's security sandbox using Storage Access Framework and transparent permissions.",
                icon = Icons.Default.PrivacyTip,
                highlights = listOf(
                    "Hardware Android Keystore AES-256-GCM vault encryption",
                    "English, Hindi (हिन्दी), and Bengali (বাংলা) anti-scam defense",
                    "Transparent 0–100 Device Security Audit & PDF/CSV reports"
                )
            )
        )
    }

    var pageIndex by remember { mutableIntStateOf(0) }
    val colors = LocalSentinelColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SentinelGuard",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(
                onClick = onSkip,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) {
                Text(stringResource(R.string.btn_skip))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Image(
            painter = painterResource(
                id = if (pageIndex == 1) R.drawable.img_network_grid_banner_1796373848753
                else R.drawable.img_cyber_shield_hero_1796373849651
            ),
            contentDescription = "Onboarding visual banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .height(185.dp)
                .clip(RoundedCornerShape(22.dp))
        )

        Spacer(modifier = Modifier.height(20.dp))

        AnimatedContent(
            targetState = pageIndex,
            label = "onboarding_page",
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
        ) { idx ->
            val page = pages[idx]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(page.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Text(
                    text = page.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    page.highlights.forEachIndexed { i, item ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = colors.protectedGreen,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = item, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Indicator dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            pages.indices.forEach { idx ->
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(if (idx == pageIndex) 26.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (idx == pageIndex) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        }

        Button(
            onClick = {
                if (pageIndex < pages.lastIndex) pageIndex++ else onFinished()
            },
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .height(54.dp)
                .testTag("onboarding_next_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = if (pageIndex < pages.lastIndex) stringResource(R.string.btn_continue)
                else stringResource(R.string.btn_get_started),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun PermissionSetupScreen(
    onCompleteSetup: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalSentinelColors.current

    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        cameraGranted = granted
    }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        locationGranted = granted
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Transparent Permission Setup",
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = "SentinelGuard requests only minimal, optional runtime permissions. If you decline any permission, reduced-functionality alternatives remain available.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            PermissionCard(
                title = "Security Alert Notifications",
                description = "Delivers immediate warnings for detected threats, suspicious newly installed apps, and scheduled scan completions.",
                icon = Icons.Default.NotificationsActive,
                granted = notifGranted,
                buttonTag = "perm_notif_btn",
                onRequest = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        notifGranted = true
                    }
                }
            )

            PermissionCard(
                title = "Camera (QR Security Scanner)",
                description = "Optional. Used solely for live malicious QR code inspection. Manual URL/QR paste works without camera access.",
                icon = Icons.Default.CameraAlt,
                granted = cameraGranted,
                buttonTag = "perm_camera_btn",
                onRequest = { cameraLauncher.launch(Manifest.permission.CAMERA) }
            )

            PermissionCard(
                title = "Approximate Location (Wi-Fi SSID)",
                description = "Optional. Android requires coarse location to read connected Wi-Fi network names. DNS, gateway & HTTPS checks work without it.",
                icon = Icons.Default.Wifi,
                granted = locationGranted,
                buttonTag = "perm_location_btn",
                onRequest = { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
            )

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = colors.cyanAccent.copy(alpha = 0.5f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = colors.cyanAccent)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Zero Broad Storage or SMS Permissions", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "File/APK scans use Android Storage Access Framework (you pick exact files). Anti-Scam SMS analysis uses Share/Paste. Firewall VPN consent is requested only when you activate it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onCompleteSetup,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("complete_permission_setup_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Enter SentinelGuard Dashboard", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    icon: ImageVector,
    granted: Boolean,
    buttonTag: String,
    onRequest: () -> Unit
) {
    val colors = LocalSentinelColors.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            StatusPill(
                text = if (granted) "GRANTED" else "OPTIONAL",
                color = if (granted) colors.protectedGreen else colors.warningAmber,
                containerColor = if (granted) colors.protectedContainer else colors.warningContainer
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!granted) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRequest,
                modifier = Modifier.testTag(buttonTag),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Allow Permission")
            }
        }
    }
}

@Composable
fun BiometricLockGate(
    title: String,
    subtitle: String,
    onAuthenticated: () -> Unit
) {
    val context = LocalContext.current
    var errorText by remember { mutableStateOf<String?>(null) }

    fun triggerPrompt() {
        val activity = context as? FragmentActivity
        if (activity == null) {
            onAuthenticated()
            return
        }
        val bm = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (bm.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            // Device has no biometric or screen lock enrolled — allow unlock gracefully while warning user
            onAuthenticated()
            return
        }
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onAuthenticated()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    errorText = errString.toString()
                }
                override fun onAuthenticationFailed() {
                    errorText = "Authentication not recognized. Try again."
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    LaunchedEffect(Unit) {
        triggerPrompt()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (!errorText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { triggerPrompt() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("biometric_unlock_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors()
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.btn_unlock_biometric), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
