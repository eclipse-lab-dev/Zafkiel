package com.example.security

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Biometric / device credential authentication helper for locking the Payout Vault.
 * Supports fingerprint/face plus device PIN/pattern/password fallback.
 */
object VaultAuthHelper {
  private const val AUTHENTICATORS_API_30 =
    BiometricManager.Authenticators.BIOMETRIC_WEAK or
      BiometricManager.Authenticators.DEVICE_CREDENTIAL

  fun canAuthenticate(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      manager.canAuthenticate(AUTHENTICATORS_API_30) == BiometricManager.BIOMETRIC_SUCCESS
    } else {
      @Suppress("DEPRECATION")
      manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
        BiometricManager.BIOMETRIC_SUCCESS
    }
  }

  fun authenticate(
    activity: FragmentActivity,
    title: String = "Unlock Payout Vault",
    subtitle: String = "Verify your identity to view or edit saved payout details",
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val executor = ContextCompat.getMainExecutor(activity)
    val callback =
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          super.onAuthenticationSucceeded(result)
          onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          super.onAuthenticationError(errorCode, errString)
          if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
            errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
            errorCode != BiometricPrompt.ERROR_CANCELED
          ) {
            onError(errString.toString().ifBlank { "Authentication failed." })
          }
        }
      }

    val prompt = BiometricPrompt(activity, executor, callback)
    val promptInfoBuilder =
      BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      promptInfoBuilder.setAllowedAuthenticators(AUTHENTICATORS_API_30)
    } else {
      promptInfoBuilder.setNegativeButtonText("Cancel")
    }

    runCatching {
      prompt.authenticate(promptInfoBuilder.build())
    }.onFailure { err ->
      onError(err.message ?: "Unable to start authentication prompt.")
    }
  }
}
