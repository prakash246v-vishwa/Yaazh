package org.fossify.calendar.google

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.fossify.calendar.BuildConfig
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages official Google OAuth 2.0 authorization & Identity sign-in without collecting
 * or storing Google account passwords.
 */
object GoogleAuthManager {
    private const val TOKEN_EXPIRY_TTL_MS = 45L * 60L * 1000L

    private data class CachedToken(
        val token: String,
        val expiresAtMs: Long,
    )

    private val inMemoryTokens = ConcurrentHashMap<String, CachedToken>()

    fun isPlayServicesAvailable(context: Context): Boolean {
        val status = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        return status == ConnectionResult.SUCCESS
    }

    fun getCachedAccessToken(email: String): String? {
        val cached = inMemoryTokens[email.lowercase()] ?: return null
        return if (System.currentTimeMillis() < cached.expiresAtMs) cached.token else null
    }

    fun cacheAccessToken(email: String, token: String?) {
        if (email.isBlank()) return
        if (token.isNullOrBlank()) {
            inMemoryTokens.remove(email.lowercase())
            return
        }
        inMemoryTokens[email.lowercase()] = CachedToken(
            token = token,
            expiresAtMs = System.currentTimeMillis() + TOKEN_EXPIRY_TTL_MS
        )
    }

    suspend fun startConnectFlow(activity: Activity, accountHintEmail: String? = null): GoogleAuthOutcome {
        if (!isPlayServicesAvailable(activity)) {
            return GoogleAuthOutcome.Failed(
                message = "Google Play Services is required for Google OAuth sign-in on this device.",
                playServicesUnavailable = true
            )
        }
        val profile = if (!accountHintEmail.isNullOrBlank()) {
            GoogleIdentityProfile(email = accountHintEmail, displayName = accountHintEmail, photoUrl = "")
        } else {
            tryCredentialManagerProfile(activity)
        }
        return requestCalendarAuthorization(activity, profile)
    }

    suspend fun requestSilentAccessToken(context: Context, email: String? = null): String? {
        if (!isPlayServicesAvailable(context)) return null
        val builder = AuthorizationRequest.builder()
            .setRequestedScopes(GoogleSyncConstants.REQUIRED_SCOPES.map { Scope(it) })
        if (!email.isNullOrBlank()) {
            builder.setAccount(Account(email, GoogleSyncConstants.GOOGLE_ACCOUNT_TYPE))
        }
        return try {
            val result = Identity.getAuthorizationClient(context)
                .authorize(builder.build())
                .awaitGmsResult()
            val token = if (!result.hasResolution()) result.accessToken else null
            if (!email.isNullOrBlank() && !token.isNullOrBlank()) {
                cacheAccessToken(email, token)
            }
            token
        } catch (_: ApiException) {
            null
        }
    }

    fun extractAuthorizationFromIntent(
        context: Context,
        data: Intent?,
    ): AuthorizationResult? {
        if (data == null) return null
        return try {
            Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)
        } catch (_: ApiException) {
            null
        }
    }

    suspend fun revokeAndClear(context: Context, email: String, apiClient: GoogleCalendarApiClient) {
        val token = getCachedAccessToken(email) ?: requestSilentAccessToken(context, email)
        if (!token.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                try {
                    apiClient.revokeToken(token)
                } catch (_: IOException) {
                    // Best-effort network revocation; local credential state is always cleared below
                }
            }
        }
        inMemoryTokens.remove(email.lowercase())
        try {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (_: androidx.credentials.exceptions.ClearCredentialException) {
            // Ignored when no active credential session exists
        }
    }

    private suspend fun tryCredentialManagerProfile(activity: Activity): GoogleIdentityProfile? {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        if (webClientId.isBlank()) return null
        return try {
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
            val cred = CredentialManager.create(activity).getCredential(activity, request).credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdCred = GoogleIdTokenCredential.createFrom(cred.data)
                GoogleIdentityProfile(
                    email = googleIdCred.id,
                    displayName = googleIdCred.displayName ?: googleIdCred.id,
                    photoUrl = googleIdCred.profilePictureUri?.toString().orEmpty()
                )
            } else {
                null
            }
        } catch (_: GetCredentialException) {
            null
        }
    }

    private suspend fun requestCalendarAuthorization(
        activity: Activity,
        profile: GoogleIdentityProfile?,
    ): GoogleAuthOutcome {
        val reqBuilder = AuthorizationRequest.builder()
            .setRequestedScopes(GoogleSyncConstants.REQUIRED_SCOPES.map { Scope(it) })
        if (!profile?.email.isNullOrBlank()) {
            reqBuilder.setAccount(Account(profile!!.email, GoogleSyncConstants.GOOGLE_ACCOUNT_TYPE))
        }
        val authReq = reqBuilder.build()
        return try {
            val result = Identity.getAuthorizationClient(activity)
                .authorize(authReq)
                .awaitGmsResult()
            val pending = result.pendingIntent
            when {
                result.hasResolution() && pending != null -> GoogleAuthOutcome.NeedsUserConsent(
                    intentSender = pending.intentSender,
                    pendingProfile = profile
                )

                !result.accessToken.isNullOrBlank() -> {
                    val token = result.accessToken!!
                    val effectiveProfile = profile ?: extractProfileFromResult(result)
                    effectiveProfile?.let { cacheAccessToken(it.email, token) }
                    GoogleAuthOutcome.Authorized(token, effectiveProfile)
                }

                else -> GoogleAuthOutcome.Failed(
                    message = "Google OAuth did not return a Calendar access token. Verify OAuth client SHA-1.",
                    configurationRequired = BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()
                )
            }
        } catch (ex: ApiException) {
            GoogleAuthOutcome.Failed(
                message = ex.localizedMessage ?: "Google OAuth failed (${ex.statusCode})",
                configurationRequired = BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()
            )
        }
    }

    fun extractProfileFromResult(result: AuthorizationResult): GoogleIdentityProfile? {
        val account = result.toGoogleSignInAccount() ?: return null
        val email = account.email?.takeIf { it.isNotBlank() } ?: return null
        return GoogleIdentityProfile(
            email = email,
            displayName = account.displayName?.takeIf { it.isNotBlank() } ?: email,
            photoUrl = account.photoUrl?.toString().orEmpty()
        )
    }
}
