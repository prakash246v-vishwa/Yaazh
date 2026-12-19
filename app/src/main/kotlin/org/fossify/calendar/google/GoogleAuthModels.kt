package org.fossify.calendar.google

import android.content.IntentSender
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GoogleIdentityProfile(
    val email: String,
    val displayName: String,
    val photoUrl: String,
)

sealed class GoogleAuthOutcome {
    data class Authorized(
        val accessToken: String,
        val profile: GoogleIdentityProfile?,
    ) : GoogleAuthOutcome()

    data class NeedsUserConsent(
        val intentSender: IntentSender,
        val pendingProfile: GoogleIdentityProfile?,
    ) : GoogleAuthOutcome()

    data class Failed(
        val message: String,
        val playServicesUnavailable: Boolean = false,
        val configurationRequired: Boolean = false,
    ) : GoogleAuthOutcome()
}

internal suspend fun <T> Task<T>.awaitGmsResult(): T {
    return suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { error ->
            if (cont.isActive) cont.resumeWithException(error)
        }
    }
}
