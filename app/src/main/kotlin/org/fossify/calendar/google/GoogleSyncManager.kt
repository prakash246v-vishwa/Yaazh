package org.fossify.calendar.google

import android.content.Context
import android.graphics.Color
import org.fossify.calendar.extensions.calDAVHelper
import org.fossify.calendar.extensions.calendarsDB
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsDB
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.scheduleNextEventReminder
import org.fossify.calendar.extensions.updateWidgets
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.OTHER_EVENT
import org.fossify.calendar.models.CalendarEntity
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.GoogleAccountEntity
import org.fossify.calendar.tamil.data.GoogleCalendarEntity
import org.fossify.calendar.tamil.data.GoogleEventLinkEntity
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.joda.time.DateTime
import org.joda.time.format.ISODateTimeFormat

/**
 * Coordinates Google OAuth Account connection, duplicate suppression against Android Calendar Provider
 * mirrors, bidirectional incremental Google Calendar v3 sync, and safe disconnection.
 */
object GoogleSyncManager {
    private const val INITIAL_LOOKBACK_YEARS = 1
    private const val INITIAL_LOOKAHEAD_YEARS = 2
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
        profileHint: GoogleAuthManager.IdentityProfile?,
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
            val account = GoogleAccountEntity(
                email = resolvedEmail,
                displayName = profileHint?.displayName?.ifBlank { resolvedEmail } ?: resolvedEmail,
                photoUrl = profileHint?.photoUrl.orEmpty(),
                grantedScopes = GoogleSyncConstants.REQUIRED_SCOPES.joinToString(","),
                consentGranted = true,
                isConnected = true,
                lastSyncedAt = nowSec,
                lastError = "",
                addedAt = yaazhDb.googleAccountDao().getByEmail(resolvedEmail)?.addedAt ?: nowSec
            )
            yaazhDb.googleAccountDao().upsert(account)

            suppressConflictingCalDAVMirrors(context, resolvedEmail)
            reconcileCalendars(context, resolvedEmail, remoteCalendars, yaazhDb)
            context.config.googleSyncEnabled = true

            syncAccountWithToken(context, resolvedEmail, accessToken, apiClient)
        } catch (apiEx: GoogleApiException) {
            SyncSummary(
                success = false,
                errorMessage = apiEx.message,
                needsReconnect = apiEx.isAuthExpired
            )
        } catch (ex: Exception) {
            SyncSummary(success = false, errorMessage = ex.localizedMessage ?: "Google sync error")
        }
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
            reconcileCalendars(context, accountEmail, remoteList, yaazhDb)

            val pushed = pushDirtyChanges(context, accountEmail, accessToken, yaazhDb, apiClient)
            var pulled = 0
            val enabledCalendars = yaazhDb.googleCalendarDao()
                .getByAccount(accountEmail)
                .filter { it.isEnabled }

            for (gCal in enabledCalendars) {
                pulled += pullCalendarEvents(context, gCal, accessToken, yaazhDb, apiClient)
            }

            val nowSec = System.currentTimeMillis() / MILLIS_PER_SEC
            yaazhDb.googleAccountDao().upsert(
                account.copy(
                    consentGranted = true,
                    lastSyncedAt = nowSec,
                    lastError = ""
                )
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
                account.copy(
                    consentGranted = !apiEx.isAuthExpired,
                    lastError = apiEx.message
                )
            )
            SyncSummary(
                success = false,
                errorMessage = apiEx.message,
                needsReconnect = apiEx.isAuthExpired
            )
        }
    }

    fun setCalendarSyncEnabled(
        context: Context,
        compositeId: String,
        enabled: Boolean,
    ) {
        val yaazhDb = YaazhDatabase.getInstance(context)
        val cal = yaazhDb.googleCalendarDao().getByCompositeId(compositeId) ?: return
        yaazhDb.googleCalendarDao().upsert(cal.copy(isEnabled = enabled))
        val localIdStr = cal.localCalendarId.toString()
        val displayCals = context.config.displayCalendars.toMutableSet()
        if (enabled) {
            displayCals.add(localIdStr)
        } else {
            displayCals.remove(localIdStr)
        }
        context.config.displayCalendars = displayCals
    }

    suspend fun disconnectAccount(
        context: Context,
        email: String,
        removeSyncedLocalEvents: Boolean,
        apiClient: GoogleCalendarApiClient = GoogleCalendarApiClient(),
    ) {
        GoogleAuthManager.revokeAndClear(context, email, apiClient)
        val yaazhDb = YaazhDatabase.getInstance(context)
        val calendars = yaazhDb.googleCalendarDao().getByAccount(email)
        if (removeSyncedLocalEvents) {
            for (gCal in calendars) {
                val ids = context.eventsDB.getEventAndTasksIdsByCalendar(gCal.localCalendarId).toMutableList()
                if (ids.isNotEmpty()) {
                    context.eventsHelper.deleteEvents(ids, deleteFromCalDAV = false)
                }
                context.calendarsDB.getCalendarWithId(gCal.localCalendarId)?.let { entity ->
                    context.calendarsDB.deleteCalendar(entity)
                }
                val display = context.config.displayCalendars.toMutableSet()
                display.remove(gCal.localCalendarId.toString())
                context.config.displayCalendars = display
            }
        }
        yaazhDb.googleEventLinkDao().deleteByAccount(email)
        yaazhDb.googleCalendarDao().deleteByAccount(email)
        yaazhDb.googleAccountDao().deleteByEmail(email)
        context.config.googleSyncEnabled = yaazhDb.googleAccountDao().getConnected().isNotEmpty()
        context.updateWidgets()
    }

    private fun resolveAccountEmail(
        profileHint: GoogleAuthManager.IdentityProfile?,
        calendars: List<GoogleCalendarListItem>,
    ): String {
        val hintEmail = profileHint?.email?.takeIf { it.contains("@") }
        if (!hintEmail.isNullOrBlank()) return hintEmail
        val primaryId = calendars.firstOrNull { it.primary == true }?.id
        if (!primaryId.isNullOrBlank() && primaryId.contains("@")) return primaryId
        return calendars.firstOrNull { it.id.contains("@") }?.id.orEmpty()
    }

    /**
     * Prevents duplicate events when the same Google account is also registered in Android Calendar Provider.
     * Unlinks legacy CalDAV-mirrored calendar rows into local OAuth-owned CalendarEntity rows without data loss.
     */
    private fun suppressConflictingCalDAVMirrors(context: Context, email: String) {
        val providerCalendars = context.calDAVHelper.getCalDAVCalendarsRaw("", false)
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

        val localCalendars = context.eventsHelper.getCalendarsSync()
        localCalendars.filter {
            it.caldavCalendarId != 0 && it.caldavEmail.equals(email, ignoreCase = true)
        }.forEach { legacyCal ->
            val adopted = legacyCal.copy(caldavCalendarId = 0)
            context.eventsHelper.insertOrUpdateCalendarSync(adopted)
        }
    }

    private fun reconcileCalendars(
        context: Context,
        email: String,
        remoteCalendars: List<GoogleCalendarListItem>,
        yaazhDb: YaazhDatabase,
    ) {
        for (remote in remoteCalendars) {
            val compositeId = "$email::${remote.id}"
            val existing = yaazhDb.googleCalendarDao().getByCompositeId(compositeId)
            val colorInt = parseHexColor(remote.backgroundColor)
            val summary = remote.effectiveSummary()

            val localCalendarId = if (existing != null && existing.localCalendarId > 0L) {
                ensureLocalCalendarEntity(context, existing.localCalendarId, summary, email, colorInt)
            } else {
                findOrCreateLocalCalendarForGoogle(context, summary, email, colorInt)
            }

            val updated = GoogleCalendarEntity(
                compositeId = compositeId,
                accountEmail = email,
                googleCalendarId = remote.id,
                summary = summary,
                colorHex = remote.backgroundColor ?: "#0F5132",
                accessRole = remote.accessRole ?: "reader",
                isPrimary = remote.primary == true,
                isEnabled = existing?.isEnabled ?: (remote.selected != false),
                syncToken = existing?.syncToken ?: "",
                lastSyncedAt = existing?.lastSyncedAt ?: 0L,
                localCalendarId = localCalendarId
            )
            yaazhDb.googleCalendarDao().upsert(updated)
            if (updated.isEnabled) {
                context.config.addDisplayCalendar(localCalendarId.toString())
            }
        }
    }

    private fun ensureLocalCalendarEntity(
        context: Context,
        localId: Long,
        title: String,
        email: String,
        color: Int,
    ): Long {
        val current = context.calendarsDB.getCalendarWithId(localId)
        return if (current != null) {
            context.eventsHelper.insertOrUpdateCalendarSync(
                current.copy(title = title, color = color, caldavEmail = email, caldavCalendarId = 0)
            )
        } else {
            findOrCreateLocalCalendarForGoogle(context, title, email, color)
        }
    }

    private fun findOrCreateLocalCalendarForGoogle(
        context: Context,
        title: String,
        email: String,
        color: Int,
    ): Long {
        val existingMatch = context.eventsHelper.getCalendarsSync().firstOrNull {
            it.caldavCalendarId == 0 &&
                it.caldavEmail.equals(email, ignoreCase = true) &&
                it.title.equals(title, ignoreCase = true)
        }
        if (existingMatch?.id != null) {
            return existingMatch.id!!
        }
        val created = CalendarEntity(
            id = null,
            title = "$title ($email)",
            color = color,
            caldavCalendarId = 0,
            caldavDisplayName = title,
            caldavEmail = email,
            type = OTHER_EVENT
        )
        return context.eventsHelper.insertOrUpdateCalendarSync(created)
    }

    private fun pullCalendarEvents(
        context: Context,
        gCal: GoogleCalendarEntity,
        accessToken: String,
        yaazhDb: YaazhDatabase,
        apiClient: GoogleCalendarApiClient,
    ): Int {
        val response = try {
            if (gCal.syncToken.isNotBlank()) {
                apiClient.listEvents(accessToken, gCal.googleCalendarId, syncToken = gCal.syncToken)
            } else {
                fullRangeList(apiClient, accessToken, gCal.googleCalendarId)
            }
        } catch (ex: GoogleApiException) {
            if (ex.isSyncTokenInvalid) {
                fullRangeList(apiClient, accessToken, gCal.googleCalendarId)
            } else {
                throw ex
            }
        }

        var count = 0
        for (dto in response.items.orEmpty()) {
            applyRemoteEvent(context, gCal, dto, yaazhDb)
            count++
        }

        val nowSec = System.currentTimeMillis() / MILLIS_PER_SEC
        yaazhDb.googleCalendarDao().upsert(
            gCal.copy(
                syncToken = response.nextSyncToken ?: gCal.syncToken,
                lastSyncedAt = nowSec
            )
        )
        return count
    }

    private fun fullRangeList(
        apiClient: GoogleCalendarApiClient,
        accessToken: String,
        googleCalendarId: String,
    ): GoogleEventsListResponse {
        val fmt = ISODateTimeFormat.dateTime()
        val now = DateTime.now()
        val minIso = fmt.print(now.minusYears(INITIAL_LOOKBACK_YEARS))
        val maxIso = fmt.print(now.plusYears(INITIAL_LOOKAHEAD_YEARS))
        return apiClient.listEvents(
            accessToken = accessToken,
            calendarId = googleCalendarId,
            timeMinIso = minIso,
            timeMaxIso = maxIso
        )
    }

    private fun applyRemoteEvent(
        context: Context,
        gCal: GoogleCalendarEntity,
        dto: GoogleEventDto,
        yaazhDb: YaazhDatabase,
    ) {
        val remoteId = dto.id?.takeIf { it.isNotBlank() } ?: return
        val existingLink = yaazhDb.googleEventLinkDao().getByRemoteId(
            gCal.accountEmail,
            gCal.googleCalendarId,
            remoteId
        )

        if (dto.status == "cancelled") {
            handleRemoteCancelled(context, gCal, dto, existingLink, yaazhDb)
            return
        }

        val localId = existingLink?.localEventId
            ?: context.eventsDB.getEventWithImportId(
                GoogleSyncConstants.importId(gCal.accountEmail, gCal.googleCalendarId, remoteId)
            )?.id
        val mapped = GoogleCalendarMapper.toLocalEvent(
            dto = dto,
            accountEmail = gCal.accountEmail,
            googleCalendarId = gCal.googleCalendarId,
            localCalendarId = gCal.localCalendarId,
            existingLocalId = localId
        ) ?: return

        linkRecurringParentIfNeeded(context, gCal, dto, mapped, yaazhDb)
        val savedId = context.eventsDB.insertOrUpdate(mapped)
        mapped.id = savedId
        context.scheduleNextEventReminder(mapped, false)

        val nowSec = System.currentTimeMillis() / MILLIS_PER_SEC
        yaazhDb.googleEventLinkDao().upsert(
            GoogleEventLinkEntity(
                localEventId = savedId,
                accountEmail = gCal.accountEmail,
                googleCalendarId = gCal.googleCalendarId,
                googleEventId = remoteId,
                etag = dto.etag.orEmpty(),
                iCalUid = dto.iCalUID.orEmpty(),
                recurringEventId = dto.recurringEventId.orEmpty(),
                syncStatus = GoogleSyncConstants.SYNC_STATUS_SYNCED,
                lastRemoteUpdated = GoogleCalendarMapper.parseIsoTimestampSeconds(dto.updated),
                lastSyncedAt = nowSec
            )
        )
    }

    private fun linkRecurringParentIfNeeded(
        context: Context,
        gCal: GoogleCalendarEntity,
        dto: GoogleEventDto,
        mapped: Event,
        yaazhDb: YaazhDatabase,
    ) {
        val parentRemoteId = dto.recurringEventId?.takeIf { it.isNotBlank() } ?: return
        val parentLink = yaazhDb.googleEventLinkDao().getByRemoteId(
            gCal.accountEmail,
            gCal.googleCalendarId,
            parentRemoteId
        ) ?: return
        mapped.parentId = parentLink.localEventId
        val origDay = dto.originalStartTime?.let {
            val dateStr = it.date?.replace("-", "")
            dateStr ?: it.dateTime?.let { iso ->
                Formatter.getDayCodeFromTS(GoogleCalendarMapper.parseIsoTimestampSeconds(iso))
            }
        } ?: return
        val parentEvent = context.eventsDB.getEventWithId(parentLink.localEventId) ?: return
        if (!parentEvent.repetitionExceptions.contains(origDay)) {
            parentEvent.addRepetitionException(origDay)
            context.eventsDB.updateEventRepetitionExceptions(
                parentEvent.repetitionExceptions.toString(),
                parentEvent.id!!
            )
        }
    }

    private fun handleRemoteCancelled(
        context: Context,
        gCal: GoogleCalendarEntity,
        dto: GoogleEventDto,
        existingLink: GoogleEventLinkEntity?,
        yaazhDb: YaazhDatabase,
    ) {
        if (existingLink != null) {
            context.eventsDB.deleteEvents(listOf(existingLink.localEventId))
            yaazhDb.googleEventLinkDao().deleteByLocalEventId(existingLink.localEventId)
        }
        val parentRemoteId = dto.recurringEventId?.takeIf { it.isNotBlank() } ?: return
        val parentLink = yaazhDb.googleEventLinkDao().getByRemoteId(
            gCal.accountEmail,
            gCal.googleCalendarId,
            parentRemoteId
        ) ?: return
        val occDay = dto.originalStartTime?.let { orig ->
            orig.date?.replace("-", "") ?: orig.dateTime?.let { iso ->
                Formatter.getDayCodeFromTS(GoogleCalendarMapper.parseIsoTimestampSeconds(iso))
            }
        } ?: return
        val parent = context.eventsDB.getEventWithId(parentLink.localEventId) ?: return
        if (!parent.repetitionExceptions.contains(occDay)) {
            parent.addRepetitionException(occDay)
            context.eventsDB.updateEventRepetitionExceptions(
                parent.repetitionExceptions.toString(),
                parent.id!!
            )
        }
    }

    private fun pushDirtyChanges(
        context: Context,
        email: String,
        accessToken: String,
        yaazhDb: YaazhDatabase,
        apiClient: GoogleCalendarApiClient,
    ): Int {
        var pushed = 0
        val dirtyLinks = yaazhDb.googleEventLinkDao()
            .getPendingDirty()
            .filter { it.accountEmail == email }

        for (link in dirtyLinks) {
            if (link.syncStatus == GoogleSyncConstants.SYNC_STATUS_DIRTY_DELETE) {
                if (link.googleEventId.isNotBlank()) {
                    apiClient.deleteEvent(accessToken, link.googleCalendarId, link.googleEventId)
                }
                yaazhDb.googleEventLinkDao().deleteByLocalEventId(link.localEventId)
                pushed++
                continue
            }

            val localEvent = context.eventsDB.getEventWithId(link.localEventId)
            if (localEvent == null) {
                yaazhDb.googleEventLinkDao().deleteByLocalEventId(link.localEventId)
                continue
            }

            val dto = GoogleCalendarMapper.toGoogleEventDto(
                event = localEvent,
                remoteId = link.googleEventId.ifBlank { null },
                recurringEventId = link.recurringEventId.ifBlank { null }
            )
            val savedRemote = if (link.googleEventId.isBlank()) {
                apiClient.insertEvent(accessToken, link.googleCalendarId, dto)
            } else {
                apiClient.patchEvent(accessToken, link.googleCalendarId, link.googleEventId, dto)
            }
            val remoteId = savedRemote.id.orEmpty()
            val updatedEvent = localEvent.copy(
                importId = GoogleSyncConstants.importId(email, link.googleCalendarId, remoteId),
                source = GoogleSyncConstants.sourceTag(link.googleCalendarId)
            )
            context.eventsDB.insertOrUpdate(updatedEvent)
            val nowSec = System.currentTimeMillis() / MILLIS_PER_SEC
            yaazhDb.googleEventLinkDao().upsert(
                link.copy(
                    googleEventId = remoteId,
                    etag = savedRemote.etag.orEmpty(),
                    iCalUid = savedRemote.iCalUID.orEmpty(),
                    syncStatus = GoogleSyncConstants.SYNC_STATUS_SYNCED,
                    lastSyncedAt = nowSec
                )
            )
            pushed++
        }
        return pushed
    }

    private fun parseHexColor(colorHex: String?): Int {
        if (colorHex.isNullOrBlank()) return Color.parseColor("#0F5132")
        return runCatching { Color.parseColor(colorHex) }.getOrDefault(Color.parseColor("#0F5132"))
    }
}
