package com.example.security.auth

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricAvailability(val isUsable: Boolean, val statusLabel: String) {
    AVAILABLE(true, "Biometric / Device Lock Ready"),
    NONE_ENROLLED(false, "No Biometrics or Lock Screen Enrolled"),
    NO_HARDWARE(false, "No Biometric Hardware"),
    HARDWARE_UNAVAILABLE(false, "Biometric Sensor Temporarily Unavailable"),
    SECURITY_UPDATE_REQUIRED(false, "Security Update Required"),
    UNSUPPORTED(false, "Biometric Auth Unsupported")
}

data class BiometricAuthRequest(
    val title: String,
    val subtitle: String,
    val description: String? = null,
    val allowDeviceCredential: Boolean = true,
    val negativeButtonText: String = "Cancel"
)

sealed interface BiometricAuthResult {
    data object Succeeded : BiometricAuthResult
    data class FailedAttempt(val message: String = "Biometric not recognized. Try again.") : BiometricAuthResult
    data class CancelledOrError(val errorCode: Int, val message: String) : BiometricAuthResult
    data class Unavailable(val availability: BiometricAvailability) : BiometricAuthResult
}

/**
 * Dedicated biometric authentication service built on androidx.biometric (BiometricManager & BiometricPrompt)
 * to secure Protiron (প্রতিরন) app launch, App Lock controls, Secure File Vault, and sensitive security settings.
 */
class BiometricAuthService(private val context: Context) {

    private fun resolveAuthenticators(allowDeviceCredential: Boolean): Int {
        return if (allowDeviceCredential) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            } else {
                // On API 28-29, BIOMETRIC_STRONG cannot be combined with DEVICE_CREDENTIAL
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            }
        } else {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
        }
    }

    fun checkAvailability(allowDeviceCredential: Boolean = true): BiometricAvailability {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(resolveAuthenticators(allowDeviceCredential))) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricAvailability.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricAvailability.HARDWARE_UNAVAILABLE
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricAvailability.SECURITY_UPDATE_REQUIRED
            else -> BiometricAvailability.UNSUPPORTED
        }
    }

    /**
     * Triggers an Android system BiometricPrompt (fingerprint, face, or device PIN/pattern/password).
     * Must be invoked from a FragmentActivity context.
     */
    fun authenticate(
        activity: FragmentActivity,
        request: BiometricAuthRequest,
        onResult: (BiometricAuthResult) -> Unit
    ) {
        val availability = checkAvailability(request.allowDeviceCredential)
        if (!availability.isUsable) {
            onResult(BiometricAuthResult.Unavailable(availability))
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onResult(BiometricAuthResult.Succeeded)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                onResult(BiometricAuthResult.CancelledOrError(errorCode, errString.toString()))
            }

            override fun onAuthenticationFailed() {
                onResult(BiometricAuthResult.FailedAttempt())
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val authenticators = resolveAuthenticators(request.allowDeviceCredential)
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(request.title)
            .setSubtitle(request.subtitle)
            .setAllowedAuthenticators(authenticators)

        if (!request.description.isNullOrBlank()) {
            builder.setDescription(request.description)
        }
        if (!request.allowDeviceCredential) {
            builder.setNegativeButtonText(request.negativeButtonText)
        }

        prompt.authenticate(builder.build())
    }

    /**
     * Guards access to sensitive security settings or privileged actions.
     * - If biometric/device lock is available, prompts the user and runs [onAuthorized] only upon success.
     * - If the device has no lock screen or biometric hardware enrolled, calls [onUnavailableFallback]
     *   so the app remains usable while clearly informing the user.
     */
    fun verifySensitiveAction(
        activity: FragmentActivity?,
        actionTitle: String,
        actionSubtitle: String,
        onAuthorized: () -> Unit,
        onDenied: (String) -> Unit = {},
        onUnavailableFallback: () -> Unit = onAuthorized
    ) {
        if (activity == null) {
            onUnavailableFallback()
            return
        }
        authenticate(
            activity = activity,
            request = BiometricAuthRequest(
                title = actionTitle,
                subtitle = actionSubtitle,
                allowDeviceCredential = true
            )
        ) { result ->
            when (result) {
                is BiometricAuthResult.Succeeded -> onAuthorized()
                is BiometricAuthResult.Unavailable -> onUnavailableFallback()
                is BiometricAuthResult.CancelledOrError -> onDenied(result.message)
                is BiometricAuthResult.FailedAttempt -> onDenied(result.message)
            }
        }
    }
}
