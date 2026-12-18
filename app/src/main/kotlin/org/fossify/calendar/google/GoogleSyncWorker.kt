package org.fossify.calendar.google

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.fossify.calendar.tamil.data.YaazhDatabase
import java.util.concurrent.TimeUnit

class GoogleSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val db = YaazhDatabase.getInstance(applicationContext)
        val accounts = db.googleAccountDao().getConnected()
        if (accounts.isEmpty()) return@withContext Result.success()

        var anyFailure = false
        for (account in accounts) {
            val token = GoogleAuthManager.getCachedAccessToken(account.email)
                ?: GoogleAuthManager.requestSilentAccessToken(applicationContext)
            if (token.isNullOrBlank()) {
                db.googleAccountDao().upsert(
                    account.copy(
                        consentGranted = false,
                        lastError = "Authorization token expired — open Google Calendar Sync to reconnect."
                    )
                )
                anyFailure = true
                continue
            }
            val result = GoogleSyncManager.syncAccountWithToken(applicationContext, account.email, token)
            if (!result.success) {
                anyFailure = true
            }
        }
        if (anyFailure) Result.retry() else Result.success()
    }

    companion object {
        private const val PERIODIC_HOURS = 6L

        fun enqueueImmediate(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val work = OneTimeWorkRequestBuilder<GoogleSyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                GoogleSyncConstants.WORK_NAME_GOOGLE_SYNC,
                ExistingWorkPolicy.REPLACE,
                work
            )
        }

        fun ensurePeriodicScheduled(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val periodic = PeriodicWorkRequestBuilder<GoogleSyncWorker>(PERIODIC_HOURS, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                GoogleSyncConstants.WORK_NAME_GOOGLE_PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic
            )
        }
    }
}
