package com.example.core

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import java.security.MessageDigest
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private fun getDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = getDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = getDefaultWebClientId(context) ?: run {
        onAuthError("Google Sign-In configuration missing: add app/google-services.json to enable sign-in.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                if (authResult.user != null) {
                    Log.d("Auth", "Google Sign-In succeeded.")
                    onAuthSuccess()
                } else {
                    onAuthError("Sign-in did not return a user session. Please try again.")
                }
            } else {
                onAuthError("Unexpected credential type received.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            val msg = e.message.orEmpty()
            val isRealError = msg.contains("28444") ||
                msg.contains("16:") ||
                msg.contains("10:") ||
                msg.contains("developer", ignoreCase = true) ||
                msg.contains("misconfig", ignoreCase = true) ||
                msg.contains("reauth", ignoreCase = true) ||
                msg.contains("network", ignoreCase = true) ||
                msg.contains("firebase", ignoreCase = true)
            if (isRealError) {
                onAuthError(mapGoogleSignInError(msg, context))
            } else {
                onAuthCancelled()
            }
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credential available: ${e.message}", e)
            onAuthError("No Google account found on this device. Tap 'Create a Google Account' below or add one in device Settings.")
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Credential Manager error: ${e.type} - ${e.message}", e)
            onAuthError(mapGoogleSignInError(e.message ?: e.localizedMessage.orEmpty(), context))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(mapGoogleSignInError(e.localizedMessage.orEmpty(), context))
        }
    }
}

private fun mapGoogleSignInError(rawMessage: String, context: Context): String {
    val sha1 = getAppSigningSha1(context)
    val shaHint = if (!sha1.isNullOrBlank()) "\n\nThis APK's SHA-1: $sha1" else ""
    return when {
        rawMessage.contains("28444") ||
            rawMessage.contains("16:") ||
            rawMessage.contains("10:") ||
            rawMessage.contains("developer", ignoreCase = true) ||
            rawMessage.contains("misconfig", ignoreCase = true) ||
            rawMessage.contains("reauth", ignoreCase = true) ||
            rawMessage.contains("sha", ignoreCase = true) ->
            "Google Sign-In blocked by SHA-1 mismatch. Add this APK's SHA-1 fingerprint in Firebase Console → Project Settings → Your Android app.$shaHint"
        rawMessage.contains("network", ignoreCase = true) ->
            "Network error during Google Sign-In. Check your internet connection and try again."
        rawMessage.isNotBlank() -> rawMessage
        else -> "Sign-in failed. Please try again.$shaHint"
    }
}

@Suppress("DEPRECATION")
fun getAppSigningSha1(context: Context): String? {
    return try {
        val pm = context.packageManager
        val pkg = context.packageName
        val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return null
            val sig = if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners.firstOrNull()
            } else {
                signingInfo.signingCertificateHistory.firstOrNull()
            }
            sig?.toByteArray()
        } else {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
            info.signatures?.firstOrNull()?.toByteArray()
        } ?: return null

        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { byte -> "%02X".format(byte) }
    } catch (e: Exception) {
        Log.w("Auth", "Could not read APK signing SHA-1", e)
        null
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

fun openCreateGoogleAccount(context: Context): Boolean {
    val addAccountIntent = Intent(Settings.ACTION_ADD_ACCOUNT).apply {
        putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
        if (context.findActivity() == null) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    try {
        context.startActivity(addAccountIntent)
        return true
    } catch (e: ActivityNotFoundException) {
        Log.w("Auth", "ACTION_ADD_ACCOUNT unavailable, falling back to browser signup", e)
    } catch (e: SecurityException) {
        Log.w("Auth", "ACTION_ADD_ACCOUNT blocked, falling back to browser signup", e)
    }

    val webSignupIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://accounts.google.com/signup")
    ).apply {
        if (context.findActivity() == null) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    return try {
        context.startActivity(webSignupIntent)
        true
    } catch (e: Exception) {
        Log.w("Auth", "Unable to open Google account signup page", e)
        false
    }
}
