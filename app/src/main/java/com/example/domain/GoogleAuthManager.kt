package com.example.domain

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class GoogleAuthUserSession(
    val isAuthenticated: Boolean = false,
    val authProvider: String = "NONE", // "GOOGLE", "LOCAL", "GUEST", "NONE"
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val acceptedPrivacyAndTerms: Boolean = false,
    val signedInAtMillis: Long = 0L
)

object GoogleAuthManager {
    private const val TAG = "Auth"
    private const val PREFS_NAME = "moneyflow_google_auth_prefs_v2"
    private const val KEY_IS_AUTHENTICATED = "is_authenticated"
    private const val KEY_AUTH_PROVIDER = "auth_provider"
    private const val KEY_UID = "uid"
    private const val KEY_EMAIL = "email"
    private const val KEY_DISPLAY_NAME = "display_name"
    private const val KEY_PHOTO_URL = "photo_url"
    private const val KEY_ACCEPTED_LEGAL = "accepted_privacy_and_terms"
    private const val KEY_SIGNED_IN_AT = "signed_in_at"
    private const val KEY_CUSTOM_WEB_CLIENT_ID = "custom_web_client_id"

    private val _sessionFlow = MutableStateFlow(GoogleAuthUserSession())
    val sessionFlow: StateFlow<GoogleAuthUserSession> = _sessionFlow.asStateFlow()

    fun loadSession(context: Context): GoogleAuthUserSession {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val firebaseUser = if (isFirebaseInitialized(context)) {
            try {
                Firebase.auth.currentUser
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        val session = if (firebaseUser != null) {
            GoogleAuthUserSession(
                isAuthenticated = true,
                authProvider = "GOOGLE",
                uid = firebaseUser.uid,
                email = firebaseUser.email ?: prefs.getString(KEY_EMAIL, "") ?: "",
                displayName = firebaseUser.displayName ?: prefs.getString(KEY_DISPLAY_NAME, "MoneyFlow User") ?: "MoneyFlow User",
                photoUrl = firebaseUser.photoUrl?.toString() ?: prefs.getString(KEY_PHOTO_URL, null),
                acceptedPrivacyAndTerms = true,
                signedInAtMillis = prefs.getLong(KEY_SIGNED_IN_AT, System.currentTimeMillis())
            )
        } else {
            GoogleAuthUserSession(
                isAuthenticated = prefs.getBoolean(KEY_IS_AUTHENTICATED, false),
                authProvider = prefs.getString(KEY_AUTH_PROVIDER, "NONE") ?: "NONE",
                uid = prefs.getString(KEY_UID, "") ?: "",
                email = prefs.getString(KEY_EMAIL, "") ?: "",
                displayName = prefs.getString(KEY_DISPLAY_NAME, "") ?: "",
                photoUrl = prefs.getString(KEY_PHOTO_URL, null),
                acceptedPrivacyAndTerms = prefs.getBoolean(KEY_ACCEPTED_LEGAL, false),
                signedInAtMillis = prefs.getLong(KEY_SIGNED_IN_AT, 0L)
            )
        }
        _sessionFlow.value = session
        return session
    }

    fun isFirebaseInitialized(context: Context): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    fun getResolvedWebClientId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val custom = prefs.getString(KEY_CUSTOM_WEB_CLIENT_ID, null)?.trim()
        if (!custom.isNullOrBlank()) return custom
        return try {
            context.getString(R.string.default_web_client_id).trim()
        } catch (_: Exception) {
            ""
        }
    }

    fun saveCustomWebClientId(context: Context, clientId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_WEB_CLIENT_ID, clientId.trim())
            .apply()
    }

    fun persistAuthenticatedSession(
        context: Context,
        authProvider: String,
        uid: String,
        email: String,
        displayName: String,
        photoUrl: String? = null
    ): GoogleAuthUserSession {
        val now = System.currentTimeMillis()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_AUTHENTICATED, true)
            .putString(KEY_AUTH_PROVIDER, authProvider)
            .putString(KEY_UID, uid)
            .putString(KEY_EMAIL, email)
            .putString(KEY_DISPLAY_NAME, displayName)
            .putString(KEY_PHOTO_URL, photoUrl)
            .putBoolean(KEY_ACCEPTED_LEGAL, true)
            .putLong(KEY_SIGNED_IN_AT, now)
            .apply()

        val updated = GoogleAuthUserSession(
            isAuthenticated = true,
            authProvider = authProvider,
            uid = uid,
            email = email,
            displayName = displayName,
            photoUrl = photoUrl,
            acceptedPrivacyAndTerms = true,
            signedInAtMillis = now
        )
        _sessionFlow.value = updated
        return updated
    }

    /**
     * 1. Silent Auto-Sign-In on Startup using GetGoogleIdOption in a single-option GetCredentialRequest.
     */
    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: (GoogleAuthUserSession) -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        val existing = loadSession(context)
        if (existing.isAuthenticated) {
            onAuthSuccess(existing)
            return
        }
        val clientId = getResolvedWebClientId(context)
        if (clientId.isBlank()) {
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
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val token = googleCred.idToken
                    var uid = "google_${googleCred.id.hashCode()}"
                    if (isFirebaseInitialized(context)) {
                        val authResult = Firebase.auth
                            .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                            .await()
                        uid = authResult.user?.uid ?: uid
                    }
                    val session = persistAuthenticatedSession(
                        context = context,
                        authProvider = "GOOGLE",
                        uid = uid,
                        email = googleCred.id,
                        displayName = googleCred.displayName ?: googleCred.id.substringBefore("@"),
                        photoUrl = googleCred.profilePictureUri?.toString()
                    )
                    onAuthSuccess(session)
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    /**
     * 2. Interactive Google Sign-In using GetSignInWithGoogleOption in a single-option GetCredentialRequest.
     */
    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: (GoogleAuthUserSession) -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: (String) -> Unit = {}
    ) {
        val clientId = getResolvedWebClientId(context)
        if (clientId.isBlank()) {
            onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
            return
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val activityContext = (context as? Activity) ?: context
                val cred = credentialManager.getCredential(activityContext, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    val token = googleCred.idToken
                    var uid = "google_${googleCred.id.hashCode()}"
                    if (isFirebaseInitialized(context)) {
                        val authResult = Firebase.auth
                            .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                            .await()
                        uid = authResult.user?.uid ?: uid
                    }
                    val session = persistAuthenticatedSession(
                        context = context,
                        authProvider = "GOOGLE",
                        uid = uid,
                        email = googleCred.id,
                        displayName = googleCred.displayName ?: googleCred.id.substringBefore("@"),
                        photoUrl = googleCred.profilePictureUri?.toString()
                    )
                    onAuthSuccess(session)
                } else {
                    onAuthError("Unexpected credential type returned by Credential Manager.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                onAuthCancelled(
                    e.localizedMessage
                        ?: "Google Sign-In sheet dismissed or OAuth SHA-1 certificate not yet registered in Firebase Console."
                )
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Google Sign-In failed")
            }
        }
    }

    /**
     * 3. Sign-Out Flow inside NonCancellable so CredentialManager and Firebase Auth state clear cleanly.
     */
    fun signOut(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    if (isFirebaseInitialized(context)) {
                        try {
                            Firebase.auth.signOut()
                        } catch (e: Exception) {
                            Log.w(TAG, "Firebase signOut error: ${e.message}")
                        }
                    }
                    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean(KEY_IS_AUTHENTICATED, false)
                        .putString(KEY_AUTH_PROVIDER, "NONE")
                        .putString(KEY_UID, "")
                        .putString(KEY_EMAIL, "")
                        .apply()
                    _sessionFlow.value = GoogleAuthUserSession(isAuthenticated = false)
                    onSignOutComplete()
                }
            }
        }
    }
}
