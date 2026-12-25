package com.sachinmandawi.netcordon

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import java.lang.ref.WeakReference

object BiometricLockManager {

    private const val TAG = "BiometricLockManager"
    private const val DOUBLE_TAP_DEBOUNCE_MS = 700L
    private const val STALE_PROMPT_RESET_MS = 30_000L

    @Volatile
    private var isPromptActive = false
    @Volatile
    private var lastAttemptElapsedMs = 0L
    @Volatile
    private var activeActivityRef: WeakReference<FragmentActivity>? = null
    private var destroyObserver: LifecycleEventObserver? = null

    private fun clearActiveState(activity: FragmentActivity?) {
        isPromptActive = false
        val current = activeActivityRef?.get()
        if (activity == null || current == null || current === activity) {
            val obs = destroyObserver
            if (obs != null && current != null) {
                runCatching { current.lifecycle.removeObserver(obs) }
            }
            destroyObserver = null
            activeActivityRef = null
        }
    }

    /**
     * Checks if biometric hardware is present and enrolled or device credential (PIN/pattern) exists.
     */
    fun canAuthenticate(context: Context): Boolean {
        return try {
            val biometricManager = BiometricManager.from(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
                biometricManager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
            } else {
                val isBiometricSuccess = @Suppress("DEPRECATION") biometricManager.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
                val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
                val isDeviceSecure = km?.isDeviceSecure == true
                isBiometricSuccess || isDeviceSecure
            }
        } catch (e: Exception) {
            Log.w(TAG, "canAuthenticate check failed: ${e.message}")
            false
        }
    }

    /**
     * Triggers BiometricPrompt supporting Biometrics (Fingerprint/Face) and Device PIN/Pattern.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String = "NetCordon Security Shield",
        subtitle: String = "Authenticate to unlock firewall controls",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            if (activity.isFinishing || activity.isDestroyed) return
            if (!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return

            val now = SystemClock.elapsedRealtime()
            val sameActivity = activeActivityRef?.get() === activity
            val elapsed = now - lastAttemptElapsedMs
            if (sameActivity && (elapsed < DOUBLE_TAP_DEBOUNCE_MS || (isPromptActive && elapsed < STALE_PROMPT_RESET_MS))) {
                return
            }

            clearActiveState(null)
            isPromptActive = true
            lastAttemptElapsedMs = now
            activeActivityRef = WeakReference(activity)
            val obs = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_DESTROY) {
                    clearActiveState(activity)
                }
            }
            destroyObserver = obs
            activity.lifecycle.addObserver(obs)

            val executor = ContextCompat.getMainExecutor(activity)
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    clearActiveState(activity)
                    try {
                        onSuccess()
                    } catch (e: Exception) {
                        Log.e(TAG, "onSuccess callback error", e)
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    clearActiveState(activity)
                    try {
                        onError(errString.toString())
                    } catch (e: Exception) {
                        Log.e(TAG, "onError callback error", e)
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    // Fingerprint not recognized; system keeps prompt open
                }
            }

            val promptInfoBuilder = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                promptInfoBuilder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                @Suppress("DEPRECATION")
                promptInfoBuilder.setDeviceCredentialAllowed(true)
            }

            val promptInfo = promptInfoBuilder.build()
            val biometricPrompt = BiometricPrompt(activity, executor, callback)
            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            clearActiveState(activity)
            Log.e(TAG, "Failed to initiate biometric prompt", e)
            onError(e.localizedMessage ?: "Biometric prompt error")
        }
    }
}
