package com.chjulian.journal.feature.security

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.chjulian.journal.resources.R as StringsR
import javax.inject.Inject

/**
 * Safely checks biometric capability and launches BiometricPrompt without crashing on
 * devices lacking biometric hardware or a FragmentActivity host.
 */
class BiometricAuthHelper @Inject constructor() {

    fun isBiometricAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(ALLOWED_AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        context: Context,
        onSuccess: () -> Unit,
        onUsePin: () -> Unit = {},
        onError: (String) -> Unit = {},
        onUnavailable: () -> Unit = {},
    ): Boolean {
        if (!isBiometricAvailable(context)) {
            onUnavailable()
            return false
        }

        val activity = context.findFragmentActivity()
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return false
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
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED,
                    -> onUsePin()

                    BiometricPrompt.ERROR_HW_NOT_PRESENT,
                    BiometricPrompt.ERROR_HW_UNAVAILABLE,
                    BiometricPrompt.ERROR_NO_BIOMETRICS,
                    -> onUnavailable()

                    else -> onError(errString.toString())
                }
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(context.getString(StringsR.string.security_biometric_title))
            .setSubtitle(context.getString(StringsR.string.security_biometric_subtitle))
            .setNegativeButtonText(context.getString(StringsR.string.security_biometric_use_pin))
            .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            .build()

        return try {
            BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
            true
        } catch (_: IllegalStateException) {
            onUnavailable()
            false
        } catch (_: IllegalArgumentException) {
            onUnavailable()
            false
        }
    }

    private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
        is FragmentActivity -> this
        is ContextWrapper -> baseContext.findFragmentActivity()
        else -> null
    }

    companion object {
        private const val ALLOWED_AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_STRONG
    }
}
