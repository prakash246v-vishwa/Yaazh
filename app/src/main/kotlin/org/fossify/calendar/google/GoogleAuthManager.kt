package org.fossify.calendar.google

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.fossify.calendar.BuildConfig
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Manages official Google OAuth 2.0 authorization & Identity sign-in without collecting
 * or storing Google account passwords.
 */
object GoogleAuthManager {
    private const val TOKEN_EXPIRY_TTL_MS = 45L * 60L * 1000L

    data class IdentityProfile(
        val email: String,
        val displayName: String,
        val photoUrl: String,
    )

    sealed class AuthFlowOutcome {
        data class Authorized(
            val accessToken: String,
            val profile: IdentityProfile?,
        ) : AuthFlowOutcome()

        data class NeedsUserConsent(
            val intentSender: IntentSender,
            val pendingProfile: IdentityProfile?,
        ) : AuthFlowOutcome()

        data class Failed(
            val message: String,
            val playServicesUnavailable: Boolean = false,
            val configurationRequired: Boolean = false,
        ) : AuthFlowOutcome()
    }

    private data class CachedToken(
        val token: String,
        val expiresAtMs: Long,
    )

    private val inMemoryTokens = ConcurrentHashMap<String, CachedToken>()

    fun isPlayServicesAvailable(context: Context): Boolean {
        val status = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        return status == ConnectionResult.SUCCESS
    }

    fun isWebClientIdConfigured(): Boolean = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    fun getCachedAccessToken(email: String): String? {
        val cached = inMemoryTokens[email.lowercase()] ?: return null
        return if (System.currentTimeMillis() < cached.expiresAtMs) cached.token else null
    }

    fun cacheAccessToken(email: String, token: String) {
        if (email.isBlank() || token.isBlank()) return
        inMemoryTokens[email.lowercase()] = CachedToken(
            token = token,
            expiresAtMs = System.currentTimeMillis() + TOKEN_EXPIRY_TTL_MS
        )
    }

    fun clearCachedToken(email: String) {
        inMemoryTokens.remove(email.lowercase())
    }

    suspend fun startConnectFlow(activity: Activity): AuthFlowOutcome {
        if (!isPlayServicesAvailable(activity)) {
            return AuthFlowOutcome.Failed(
                message = "Google Play Services is required for Google OAuth sign-in on this device.",
                playServicesUnavailable = true
            )
        }

        val profile = tryCredentialManagerProfile(activity)
        return requestCalendarAuthorization(activity, profile)
    }

    suspend fun requestSilentAccessToken(context: Context): String? {
        if (!isPlayServicesAvailable(context)) return null
        val request = buildAuthorizationRequest()
        return runCatching {
            val result = Identity.getAuthorizationClient(context).authorize(request).awaitResult()
            if (!result.hasResolution()) result.accessToken else null
        }.getOrNull()
    }

    fun extractAuthorizationFromIntent(
        context: Context,
        data: Intent?,
    ): AuthorizationResult? {
        if (data == null) return null
        return runCatching {
            Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
        }.getOrNull()
    }

    suspend fun revokeAndClear(context: Context, email: String, apiClient: GoogleCalendarApiClient) {
        val token = getCachedAccessToken(email) ?: requestSilentAccessToken(context)
        if (!token.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching { apiClient.revokeToken(token) }
            }
        }
        clearCachedToken(email)
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private suspend fun tryCredentialManagerProfile(activity: Activity): IdentityProfile? {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        if (webClientId.isBlank()) return null
        return runCatching {
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val response = CredentialManager.create(activity).getCredential(activity, request)
            val cred = response.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdCred = GoogleIdTokenCredential.createFrom(cred.data)
                IdentityProfile(
                    email = googleIdCred.id,
                    displayName = googleIdCred.displayName ?: googleIdCred.id,
                    photoUrl = googleIdCred.profilePictureUri?.toString().orEmpty()
                )
            } else {
                null
            }
        }.getOrNull()
    }

    private suspend fun requestCalendarAuthorization(
        activity: Activity,
        profile: IdentityProfile?,
    ): AuthFlowOutcome {
        return try {
            val result = Identity.getAuthorizationClient(activity)
                .authorize(buildAuthorizationRequest())
                .awaitResult()
            val pending = result.pendingIntent
            when {
                result.hasResolution() && pending != null -> AuthFlowOutcome.NeedsUserConsent(
                    intentSender = pending.intentSender,
                    pendingProfile = profile
                )

                !result.accessToken.isNullOrBlank() -> {
                    val token = result.accessToken!!
                    val effectiveProfile = profile ?: extractProfileFromResult(result)
                    effectiveProfile?.let { cacheAccessToken(it.email, token) }
                    AuthFlowOutcome.Authorized(token, effectiveProfile)
                }

                else -> AuthFlowOutcome.Failed(
                    message = "Google OAuth did not return a Calendar access token. Verify OAuth client SHA-1.",
                    configurationRequired = !isWebClientIdConfigured()
                )
            }
        } catch (ex: Exception) {
            AuthFlowOutcome.Failed(
                message = ex.localizedMessage ?: "Google OAuth failed",
                configurationRequired = !isWebClientIdConfigured()
            )
        }
    }

    fun extractProfileFromResult(result: AuthorizationResult): IdentityProfile? {
        val account = result.toGoogleSignInAccount() ?: return null
        val email = account.email?.takeIf { it.isNotBlank() } ?: return null
        return IdentityProfile(
            email = email,
            displayName = account.displayName?.takeIf { it.isNotBlank() } ?: email,
            photoUrl = account.photoUrl?.toString().orEmpty()
        )
    }

    private fun buildAuthorizationRequest(): AuthorizationRequest {
        val scopes = GoogleSyncConstants.REQUIRED_SCOPES.map { Scope(it) }
        return AuthorizationRequest.builder()
            .setRequestedScopes(scopes)
            .build()
    }

    private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitResult(): T {
        return suspendCancellableCoroutine { cont ->
            addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            addOnFailureListener { error ->
                if (cont.isActive) cont.resumeWithException(error)
            }
        }
    }
}
