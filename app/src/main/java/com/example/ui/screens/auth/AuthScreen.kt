package com.example.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoralError
import com.example.ui.theme.SkyBlue
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val AUTH_TAG = "Auth"

fun authStateFlow(auth: FirebaseAuth): Flow<FirebaseUser?> = callbackFlow {
    trySend(auth.currentUser)
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun AuthScreen(
    auth: FirebaseAuth,
    onAuthSuccess: (FirebaseUser) -> Unit = {}
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val webClientId = remember(context) {
        runCatching { context.getString(R.string.default_web_client_id).trim() }.getOrDefault("")
    }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    var isSigningIn by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var attemptedSilent by remember { mutableStateOf(false) }

    suspend fun exchangeGoogleCredentialWithFirebase(credential: Credential): FirebaseUser {
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw IllegalStateException("Unexpected credential type returned by Google Sign-In.")
        }
        val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
        val idToken = googleCred.idToken
        if (idToken.isBlank()) {
            throw IllegalStateException("Google Sign-In returned an empty ID token.")
        }
        val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
        val authResult = auth.signInWithCredential(firebaseCred).await()
        val signedInUser = authResult.user ?: auth.currentUser
        if (signedInUser == null || signedInUser.uid.isBlank()) {
            throw IllegalStateException("Firebase Authentication completed without an active user session.")
        }
        Log.i(AUTH_TAG, "Firebase Google Sign-In authenticated uid=${signedInUser.uid}")
        return signedInUser
    }

    LaunchedEffect(Unit) {
        if (!attemptedSilent && auth.currentUser == null && activity != null &&
            GoogleAuthErrorMapper.isWebClientIdValid(webClientId)
        ) {
            attemptedSilent = true
            try {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(true)
                    .setServerClientId(webClientId)
                    .setAutoSelectEnabled(true)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val result = credentialManager.getCredential(activity, request)
                val user = exchangeGoogleCredentialWithFirebase(result.credential)
                onAuthSuccess(user)
            } catch (e: CancellationException) {
                throw e
            } catch (_: NoCredentialException) {
                // No previously authorized credential; wait for explicit button press.
            } catch (_: GetCredentialCancellationException) {
                // User dismissed silent prompt cleanly.
            } catch (e: Exception) {
                Log.d(AUTH_TAG, "Silent Google auto sign-in skipped: ${e.javaClass.simpleName}")
            }
        }
    }

    fun launchInteractiveGoogleSignIn() {
        if (isSigningIn) return
        val hostActivity = activity ?: run {
            errorMessage = "Unable to open Google Sign-In in this window. Please restart the app."
            return
        }
        if (!GoogleAuthErrorMapper.isWebClientIdValid(webClientId)) {
            Log.e(AUTH_TAG, "Invalid or missing R.string.default_web_client_id configuration.")
            errorMessage = "Google Sign-In configuration error: default_web_client_id is missing or invalid in google-services.json."
            return
        }

        errorMessage = null
        statusText = "Waiting for Google account selection..."
        isSigningIn = true

        scope.launch {
            try {
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                val result = credentialManager.getCredential(hostActivity, request)
                statusText = "Verifying Google account with Firebase..."
                val user = exchangeGoogleCredentialWithFirebase(result.credential)
                statusText = null
                onAuthSuccess(user)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val mapped = GoogleAuthErrorMapper.mapException(e, isSilentAttempt = false)
                statusText = null
                errorMessage = mapped.userMessage
            } finally {
                isSigningIn = false
                statusText = null
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(MaterialTheme.shapes.large)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_onboarding_hero),
                        contentDescription = "FedPrep AI study banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.School,
                        contentDescription = null,
                        tint = SkyBlue,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "FedPrep AI",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                StatusPill(
                    text = "FBISE 2026–2027 Syllabus & Cloud Sync",
                    containerColor = SkyBlue,
                    contentColor = SkyBlue
                )

                Text(
                    text = "Sign in with Google to verify the official FBISE 2026–2027 curriculum, save your academic profile once, and recover your research, quizzes, and results across restarts or reinstalls.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = SkyBlue)
                            Text(
                                text = "One-time registration & automatic account recovery",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, tint = SkyBlue)
                            Text(
                                text = "Preserves Class 9–12 history even when you upgrade classes",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Card(
                        modifier = Modifier.testTag("auth_error_banner"),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = CoralError.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CoralError)
                            Text(errorMessage.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = CoralError)
                        }
                    }
                }

                Button(
                    onClick = { launchInteractiveGoogleSignIn() },
                    enabled = !isSigningIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("google_signin_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = statusText ?: "Signing in...",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Continue with Google", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
