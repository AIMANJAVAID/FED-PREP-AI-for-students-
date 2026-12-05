package com.example.ui.screens.auth

import android.util.Log
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException

enum class AuthFailureKind {
    CANCELLED,
    NO_ACCOUNT,
    CONFIGURATION,
    UNSUPPORTED,
    INTERRUPTED,
    INVALID_TOKEN,
    NETWORK,
    FIREBASE_AUTH,
    UNKNOWN
}

data class AuthFailureInfo(
    val kind: AuthFailureKind,
    val userMessage: String
)

object GoogleAuthErrorMapper {
    private const val TAG = "Auth"

    fun isWebClientIdValid(clientId: String?): Boolean {
        if (clientId.isNullOrBlank()) return false
        val trimmed = clientId.trim()
        if (trimmed.contains("placeholder", ignoreCase = true) ||
            trimmed.contains("YOUR_", ignoreCase = true)
        ) {
            return false
        }
        return trimmed.endsWith(".apps.googleusercontent.com")
    }

    fun mapErrorCodeToMessage(errorCode: String?): String = when (errorCode) {
        "ERROR_INVALID_CREDENTIAL",
        "ERROR_USER_TOKEN_EXPIRED" ->
            "Your Google sign-in token is invalid or expired. Tap Continue with Google to try again."
        "ERROR_USER_DISABLED" ->
            "This Google account has been disabled in Firebase Authentication."
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Google Sign-In is not enabled for this Firebase project."
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Network error while contacting Firebase Authentication. Check your connection and try again."
        "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
            "An account already exists with this email using a different sign-in provider."
        else ->
            "Firebase authentication could not complete${errorCode?.let { " ($it)" } ?: ""}. Please try again."
    }

    private fun logWarn(msg: String, tr: Throwable? = null) {
        runCatching {
            if (tr != null) Log.w(TAG, msg, tr) else Log.w(TAG, msg)
        }
    }

    private fun logError(msg: String, tr: Throwable? = null) {
        runCatching {
            if (tr != null) Log.e(TAG, msg, tr) else Log.e(TAG, msg)
        }
    }

    fun mapException(error: Throwable, isSilentAttempt: Boolean = false): AuthFailureInfo {
        return when (error) {
            is GetCredentialCancellationException -> {
                if (!isSilentAttempt) {
                    logWarn("Google Sign-In cancelled or dismissed: ${error.message}", error)
                }
                AuthFailureInfo(
                    kind = AuthFailureKind.CANCELLED,
                    userMessage = "Sign-in was cancelled or couldn't complete. Tap Continue with Google to retry. If the picker closed immediately after selecting an account, verify your internet connection, Google Play Services, or app OAuth SHA-1 & consent configuration."
                )
            }
            is NoCredentialException -> {
                if (!isSilentAttempt) {
                    logWarn("No Google credential available on device: ${error.message}")
                }
                AuthFailureInfo(
                    kind = AuthFailureKind.NO_ACCOUNT,
                    userMessage = "No Google account was found on this device. Add a Google account in device Settings and try again."
                )
            }
            is GetCredentialProviderConfigurationException -> {
                logError("Credential provider configuration error: ${error.message}", error)
                AuthFailureInfo(
                    kind = AuthFailureKind.CONFIGURATION,
                    userMessage = "Google Sign-In provider is not configured on this device. Ensure Google Play Services is installed and up to date."
                )
            }
            is GetCredentialUnsupportedException -> {
                logError("Credential Manager unsupported on device: ${error.message}", error)
                AuthFailureInfo(
                    kind = AuthFailureKind.UNSUPPORTED,
                    userMessage = "Google Sign-In via Credential Manager is unsupported on this device or requires updating Google Play Services."
                )
            }
            is GetCredentialInterruptedException -> {
                logWarn("Google Sign-In interrupted: ${error.message}", error)
                AuthFailureInfo(
                    kind = AuthFailureKind.INTERRUPTED,
                    userMessage = "Google Sign-In was interrupted. Tap Continue with Google to try again."
                )
            }
            is GoogleIdTokenParsingException -> {
                logError("Failed to parse Google ID token: ${error.message}", error)
                AuthFailureInfo(
                    kind = AuthFailureKind.INVALID_TOKEN,
                    userMessage = "Received an invalid Google ID token from the device. Please try signing in again."
                )
            }
            is FirebaseNetworkException -> {
                logWarn("Network error during Firebase sign-in: ${error.message}")
                AuthFailureInfo(
                    kind = AuthFailureKind.NETWORK,
                    userMessage = "Internet connection unavailable. Please connect to the internet and try again."
                )
            }
            is FirebaseAuthException -> {
                logError("FirebaseAuthException [${error.errorCode}]: ${error.message}", error)
                AuthFailureInfo(
                    kind = AuthFailureKind.FIREBASE_AUTH,
                    userMessage = mapErrorCodeToMessage(error.errorCode)
                )
            }
            is GetCredentialUnknownException -> {
                logError("Unknown Credential Manager error: ${error.message}", error)
                AuthFailureInfo(
                    kind = AuthFailureKind.UNKNOWN,
                    userMessage = error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Google Sign-In encountered an unexpected system error. Please try again."
                )
            }
            is GetCredentialException -> {
                logError("Credential Manager error [${error.type}]: ${error.message}", error)
                AuthFailureInfo(
                    kind = AuthFailureKind.UNKNOWN,
                    userMessage = error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Google Sign-In failed (${error.type}). Please try again."
                )
            }
            else -> {
                logError("Unexpected sign-in error: ${error.message}", error)
                AuthFailureInfo(
                    kind = AuthFailureKind.UNKNOWN,
                    userMessage = error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Google Sign-In failed. Please try again."
                )
            }
        }
    }
}
