package org.fossify.calendar.google

import android.content.Context
import org.fossify.calendar.extensions.calDAVHelper
import org.fossify.calendar.extensions.calendarsDB
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsDB
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.updateWidgets
import org.fossify.calendar.tamil.data.GoogleAccountEntity
import org.fossify.calendar.tamil.data.YaazhDatabase
import java.io.IOException

/**
 * Coordinates Google OAuth Account connection, duplicate suppression against Android Calendar Provider
 * mirrors, bidirectional incremental Google Calendar v3 sync, and safe disconnection.
 */
object GoogleSyncManager {
    private const val MILLIS_PER_SEC = 1000L

    data class SyncSummary(
        val success: Boolean,
        val calendarsSynced: Int = 0,
        val pulledCount: Int = 0,
        val pushedCount: Int = 0,
        val errorMessage: String = "",
        val needsReconnect: Boolean = false,
    )

    fun registerAndSyncAccount(
        context: Context,
        accessToken: String,
        profileHint: GoogleIdentityProfile?,
        apiClient: GoogleCalendarApiClient = GoogleCalendarApiClient(),
    ): SyncSummary {
        return try {
            val remoteCalendars = apiClient.listCalendars(accessToken)
            val resolvedEmail = resolveAccountEmail(profileHint, remoteCalendars)
            if (resolvedEmail.isBlank()) {
                return SyncSummary(success = false, errorMessage = "Unable to resolve Google account email")
            }

            GoogleAuthManager.cacheAccessToken(resolvedEmail, accessToken)
            val yaazhDb = YaazhDatabase.getInstance(context)
            val nowSec = System.currentTimeMillis() / MILLIS_PER_SEC
            yaazhDb.googleAccountDao().upsert(
                GoogleAccountEntity(
                    email = resolvedEmail,
                    displayName = profileHint?.displayName?.ifBlank { resolvedEmail } ?: resolvedEmail,
                    photoUrl = profileHint?.photoUrl.orEmpty(),
                    grantedScopes = GoogleSyncConstants.REQUIRED_SCOPES.joinToString(","),
                    consentGranted = true,
                    isConnected = true,
                    lastSyncedAt = nowSec,
                    lastError = "",
                    addedAt = yaazhDb.googleAccountDao().getByEmail(resolvedEmail)?.addedAt ?: nowSec,
                    syncMode = GoogleProviderSync.MODE_OAUTH
                )
            )
            suppressConflictingCalDAVMirrors(context, resolvedEmail)
            GoogleCalendarSyncEngine.reconcileCalendars(context, resolvedEmail, remoteCalendars, yaazhDb)
            context.config.googleSyncEnabled = true
            syncAccountWithToken(context, resolvedEmail, accessToken, apiClient)
        } catch (apiEx: GoogleApiException) {
            SyncSummary(success = false, errorMessage = apiEx.message, needsReconnect = apiEx.isAuthExpired)
        } catch (ioEx: IOException) {
            SyncSummary(success = false, errorMessage = ioEx.localizedMessage ?: "Network error during Google sync")
        }
    }

    suspend fun syncAccountWithAutoRefresh(
        context: Context,
        accountEmail: String,
        apiClient: GoogleCalendarApiClient = GoogleCalendarApiClient(),
    ): SyncSummary {
        val existingAccount = YaazhDatabase.getInstance(context).googleAccountDao().getByEmail(accountEmail)
        if (existingAccount?.syncMode == GoogleProviderSync.MODE_PROVIDER) {
            return GoogleProviderSync.syncProviderAccount(context, accountEmail)
        }
        val initialToken = GoogleAuthManager.getCachedAccessToken(accountEmail)
            ?: GoogleAuthManager.requestSilentAccessToken(context, accountEmail)
        val firstAttempt = if (initialToken.isNullOrBlank()) {
            markConsentRequired(context, accountEmail, "Re-consent needed")
            SyncSummary(success = false, errorMessage = "Re-consent needed", needsReconnect = true)
        } else {
            syncAccountWithToken(context, accountEmail, initialToken, apiClient)
        }
        if (!firstAttempt.needsReconnect) return firstAttempt
        GoogleAuthManager.cacheAccessToken(accountEmail, null)
        val refreshedToken = GoogleAuthManager.requestSilentAccessToken(context, accountEmail)
        return if (refreshedToken.isNullOrBlank()) {
            markConsentRequired(context, accountEmail, firstAttempt.errorMessage.ifBlank { "Re-consent needed" })
            firstAttempt
        } else {
            syncAccountWithToken(context, accountEmail, refreshedToken, apiClient)
        }
    }

    private fun markConsentRequired(context: Context, email: String, error: String) {
        val dao = YaazhDatabase.getInstance(context).googleAccountDao()
        val acc = dao.getByEmail(email) ?: return
        dao.upsert(acc.copy(consentGranted = false, lastError = error))
    }

    fun syncAccountWithToken(
        context: Context,
        accountEmail: String,
        accessToken: String,
        apiClient: GoogleCalendarApiClient = GoogleCalendarApiClient(),
    ): SyncSummary {
        val yaazhDb = YaazhDatabase.getInstance(context)
        val account = yaazhDb.googleAccountDao().getByEmail(accountEmail)
            ?: return SyncSummary(success = false, errorMessage = "Google account not connected")

        return try {
            val remoteList = apiClient.listCalendars(accessToken)
            GoogleCalendarSyncEngine.reconcileCalendars(context, accountEmail, remoteList, yaazhDb)

            val pushed = GoogleCalendarSyncEngine.pushDirtyChanges(
                context = context,
                email = accountEmail,
                accessToken = accessToken,
                yaazhDb = yaazhDb,
                apiClient = apiClient
            )
            val enabledCalendars = yaazhDb.googleCalendarDao().getByAccount(accountEmail).filter { it.isEnabled }
            val pulled = enabledCalendars.sumOf { gCal ->
                GoogleCalendarSyncEngine.pullCalendarEvents(context, gCal, accessToken, yaazhDb, apiClient)
            }

            val nowSec = System.currentTimeMillis() / MILLIS_PER_SEC
            yaazhDb.googleAccountDao().upsert(
                account.copy(consentGranted = true, lastSyncedAt = nowSec, lastError = "")
            )
            context.config.lastGoogleSyncTs = nowSec
            context.updateWidgets()
            SyncSummary(
                success = true,
                calendarsSynced = enabledCalendars.size,
                pulledCount = pulled,
                pushedCount = pushed
            )
        } catch (apiEx: GoogleApiException) {
            yaazhDb.googleAccountDao().upsert(
                account.copy(consentGranted = !apiEx.isAuthExpired, lastError = apiEx.message)
            )
            SyncSummary(success = false, errorMessage = apiEx.message, needsReconnect = apiEx.isAuthExpired)
        } catch (ioEx: IOException) {
            yaazhDb.googleAccountDao().upsert(account.copy(lastError = ioEx.localizedMessage ?: "IO error"))
            SyncSummary(success = false, errorMessage = ioEx.localizedMessage ?: "Network error")
        }
    }

    fun setCalendarSyncEnabled(
        context: Context,
        compositeId: String,
        enabled: Boolean,
    ) {
        if (GoogleProviderSync.isProviderComposite(compositeId)) {
            GoogleProviderSync.setProviderCalendarEnabled(context, compositeId, enabled)
            return
        }
        val yaazhDb = YaazhDatabase.getInstance(context)
        val cal = yaazhDb.googleCalendarDao().getByCompositeId(compositeId) ?: return
        yaazhDb.googleCalendarDao().upsert(cal.copy(isEnabled = enabled))
        val localIdStr = cal.localCalendarId.toString()
        val displayCals = context.config.displayCalendars.toMutableSet()
        if (enabled) displayCals.add(localIdStr) else displayCals.remove(localIdStr)
        context.config.displayCalendars = displayCals
    }

    suspend fun disconnectAccount(
        context: Context,
        email: String,
        removeSyncedLocalEvents: Boolean,
        apiClient: GoogleCalendarApiClient = GoogleCalendarApiClient(),
    ) {
        val existingAccount = YaazhDatabase.getInstance(context).googleAccountDao().getByEmail(email)
        if (existingAccount?.syncMode == GoogleProviderSync.MODE_PROVIDER) {
            GoogleProviderSync.disconnectProviderAccount(context, email)
            return
        }
        GoogleAuthManager.revokeAndClear(context, email, apiClient)
        val yaazhDb = YaazhDatabase.getInstance(context)
        if (removeSyncedLocalEvents) {
            val calendars = yaazhDb.googleCalendarDao().getByAccount(email)
            val display = context.config.displayCalendars.toMutableSet()
            for (gCal in calendars) {
                val ids = context.eventsDB.getEventAndTasksIdsByCalendar(gCal.localCalendarId).toMutableList()
                if (ids.isNotEmpty()) context.eventsHelper.deleteEvents(ids, deleteFromCalDAV = false)
                context.calendarsDB.getCalendarWithId(gCal.localCalendarId)?.let { entity ->
                    context.calendarsDB.deleteCalendars(listOf(entity))
                }
                display.remove(gCal.localCalendarId.toString())
            }
            context.config.displayCalendars = display
        }
        yaazhDb.googleEventLinkDao().deleteByAccount(email)
        yaazhDb.googleCalendarDao().deleteByAccount(email)
        yaazhDb.googleAccountDao().deleteByEmail(email)
        context.config.googleSyncEnabled = yaazhDb.googleAccountDao().getConnected().isNotEmpty()
        context.updateWidgets()
    }

    private fun resolveAccountEmail(
        profileHint: GoogleIdentityProfile?,
        calendars: List<GoogleCalendarListItem>,
    ): String {
        val hintEmail = profileHint?.email?.takeIf { it.contains("@") }
        if (!hintEmail.isNullOrBlank()) return hintEmail
        val primaryId = calendars.firstOrNull { it.primary == true }?.id
        if (!primaryId.isNullOrBlank() && primaryId.contains("@")) return primaryId
        return calendars.firstOrNull { it.id.contains("@") }?.id.orEmpty()
    }

    private fun suppressConflictingCalDAVMirrors(context: Context, email: String) {
        val providerCalendars = context.calDAVHelper.getCalDAVCalendars("", false, includeOAuthGoogle = true)
        val matchingProviderIds = providerCalendars
            .filter {
                it.accountType == GoogleSyncConstants.GOOGLE_ACCOUNT_TYPE &&
                    it.accountName.equals(email, ignoreCase = true)
            }
            .map { it.id }
            .toSet()

        if (matchingProviderIds.isNotEmpty()) {
            val existingSynced = context.config.getSyncedCalendarIdsAsList()
                .filterNot { matchingProviderIds.contains(it) }
            context.config.caldavSyncedCalendarIds = existingSynced.joinToString(",")
        }

        context.eventsHelper.getCalendarsSync()
            .filter { it.caldavCalendarId != 0 && it.caldavEmail.equals(email, ignoreCase = true) }
            .forEach { legacyCal ->
                context.eventsHelper.insertOrUpdateCalendarSync(legacyCal.copy(caldavCalendarId = 0))
            }
    }
}
