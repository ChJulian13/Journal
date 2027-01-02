package com.chjulian.journal.feature.settings.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.resources.R as StringsR

internal enum class SensitiveAuthMethod {
    APP_BIOMETRIC_WITH_PIN_FALLBACK,
    APP_PIN_ONLY,
    DEVICE_CREDENTIAL_OR_BIOMETRIC,
    TYPED_CONFIRMATION,
}

internal object SensitiveActionAuthHelper {
    private const val DEVICE_AUTH_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

    fun resolveAuthMethod(
        context: Context,
        securityConfig: SecurityConfig,
    ): SensitiveAuthMethod {
        val manager = BiometricManager.from(context)
        if (securityConfig.appLockEnabled) {
            val strongBiometricAvailable =
                manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                    BiometricManager.BIOMETRIC_SUCCESS
            return if (securityConfig.biometricEnabled && strongBiometricAvailable) {
                SensitiveAuthMethod.APP_BIOMETRIC_WITH_PIN_FALLBACK
            } else {
                SensitiveAuthMethod.APP_PIN_ONLY
            }
        }

        val deviceAuthAvailable =
            manager.canAuthenticate(DEVICE_AUTH_AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
        return if (deviceAuthAvailable) {
            SensitiveAuthMethod.DEVICE_CREDENTIAL_OR_BIOMETRIC
        } else {
            SensitiveAuthMethod.TYPED_CONFIRMATION
        }
    }

    fun authenticateWithAppBiometric(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFallbackToPin: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val activity = context.findFragmentActivity()
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onFallbackToPin()
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                when (errorCode) {
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                    BiometricPrompt.ERROR_HW_NOT_PRESENT,
                    BiometricPrompt.ERROR_HW_UNAVAILABLE,
                    BiometricPrompt.ERROR_NO_BIOMETRICS,
                    -> onFallbackToPin()

                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED,
                    -> Unit

                    else -> onError(errString.toString())
                }
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(activity.getString(StringsR.string.backup_auth_use_pin))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        try {
            BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
        } catch (_: IllegalStateException) {
            onFallbackToPin()
        } catch (_: IllegalArgumentException) {
            onFallbackToPin()
        }
    }

    fun authenticateWithDeviceCredential(
        context: Context,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFallbackToTyped: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val activity = context.findFragmentActivity()
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onFallbackToTyped()
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED,
                    -> Unit

                    BiometricPrompt.ERROR_HW_NOT_PRESENT,
                    BiometricPrompt.ERROR_HW_UNAVAILABLE,
                    BiometricPrompt.ERROR_NO_BIOMETRICS,
                    BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL,
                    -> onFallbackToTyped()

                    else -> onError(errString.toString())
                }
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(DEVICE_AUTH_AUTHENTICATORS)
            .build()

        try {
            BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
        } catch (_: IllegalStateException) {
            onFallbackToTyped()
        } catch (_: IllegalArgumentException) {
            onFallbackToTyped()
        }
    }

    private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
        is FragmentActivity -> this
        is ContextWrapper -> baseContext.findFragmentActivity()
        else -> null
    }
}
