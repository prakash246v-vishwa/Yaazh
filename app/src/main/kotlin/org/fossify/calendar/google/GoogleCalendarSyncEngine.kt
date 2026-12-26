package org.fossify.calendar.google

import android.content.Context
import android.graphics.Color
import org.fossify.calendar.extensions.calendarsDB
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsDB
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.scheduleNextEventReminder
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.OTHER_EVENT
import org.fossify.calendar.models.CalendarEntity
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.GoogleCalendarEntity
import org.fossify.calendar.tamil.data.GoogleEventLinkEntity
import org.fossify.calendar.tamil.data.YaazhDatabase
import org.joda.time.DateTime
import org.joda.time.format.ISODateTimeFormat

private object GoogleCalendarLocalStore {
    fun ensureLocalCalendarId(
        context: Context,
        existingLocalId: Long?,
        title: String,
        email: String,
        colorHex: String?,
    ): Long {
        val color = parseHexColor(colorHex)
        val labeledTitle = if (title.contains(email, ignoreCase = true)) title else "$title ($email)"
        val current = existingLocalId?.takeIf { it > 0L }?.let { context.calendarsDB.getCalendarWithId(it) }
        if (current != null) {
            return context.eventsHelper.insertOrUpdateCalendarSync(
                current.copy(title = labeledTitle, color = color, caldavEmail = email, caldavCalendarId = 0)
            )
        }
        val existingMatch = context.eventsHelper.getCalendarsSync().firstOrNull {
            it.caldavCalendarId == 0 &&
                it.caldavEmail.equals(email, ignoreCase = true) &&
                (it.caldavDisplayName.equals(title, ignoreCase = true) ||
                    it.title.equals(labeledTitle, ignoreCase = true))
        }
        if (existingMatch?.id != null) return existingMatch.id!!
        return context.eventsHelper.insertOrUpdateCalendarSync(
            CalendarEntity(
                id = null,
                title = labeledTitle,
                color = color,
                caldavCalendarId = 0,
                caldavDisplayName = title,
                caldavEmail = email,
                type = OTHER_EVENT
            )
        )
    }

    fun extractOrigDayCode(orig: GoogleEventDateTime?): String? {
        orig ?: return null
        return orig.date?.replace("-", "") ?: orig.dateTime?.let { iso ->
            Formatter.getDayCodeFromTS(GoogleCalendarMapper.parseIsoTimestampSeconds(iso))
        }
    }

    private fun parseHexColor(colorHex: String?): Int {
        if (colorHex.isNullOrBlank()) return Color.parseColor("#0F5132")
        return runCatching { Color.parseColor(colorHex) }.getOrDefault(Color.parseColor("#0F5132"))
    }
}

internal object GoogleCalendarSyncEngine {
    private const val INITIAL_LOOKBACK_YEARS = 1
    private const val INITIAL_LOOKAHEAD_YEARS = 2
    private const val MILLIS_PER_SEC = 1000L

    fun reconcileCalendars(
        context: Context,
        email: String,
        remoteCalendars: List<GoogleCalendarListItem>,
        yaazhDb: YaazhDatabase,
    ) {
        for (remote in remoteCalendars) {
            val compositeId = "$email::${remote.id}"
            val existing = yaazhDb.googleCalendarDao().getByCompositeId(compositeId)
            val summary = remote.effectiveSummary()
            val localCalendarId = GoogleCalendarLocalStore.ensureLocalCalendarId(
                context = context,
                existingLocalId = existing?.localCalendarId,
                title = summary,
                email = email,
                colorHex = remote.backgroundColor
            )
            val updated = GoogleCalendarEntity(
                compositeId = compositeId,
                accountEmail = email,
                googleCalendarId = remote.id,
                summary = summary,
                colorHex = remote.backgroundColor ?: "#0F5132",
                accessRole = remote.accessRole ?: "reader",
                isPrimary = remote.primary == true,
                isEnabled = existing?.isEnabled ?: (remote.selected != false),
                syncToken = existing?.syncToken.orEmpty(),
                lastSyncedAt = existing?.lastSyncedAt ?: 0L,
                localCalendarId = localCalendarId
            )
            yaazhDb.googleCalendarDao().upsert(updated)
            if (updated.isEnabled) context.config.addDisplayCalendar(localCalendarId.toString())
        }
    }

    fun pullCalendarEvents(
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

        val items = response.items.orEmpty()
        items.forEach { applyRemoteEvent(context, gCal, it, yaazhDb) }
        val nowSec = System.currentTimeMillis() / MILLIS_PER_SEC
        yaazhDb.googleCalendarDao().upsert(
            gCal.copy(syncToken = response.nextSyncToken ?: gCal.syncToken, lastSyncedAt = nowSec)
        )
        return items.size
    }

    fun pushDirtyChanges(
        context: Context,
        email: String,
        accessToken: String,
        yaazhDb: YaazhDatabase,
        apiClient: GoogleCalendarApiClient,
    ): Int {
        return yaazhDb.googleEventLinkDao()
            .getPendingDirty()
            .filter { it.accountEmail == email }
            .count { pushSingleDirtyLink(context, email, accessToken, it, yaazhDb, apiClient) }
    }

    private fun pushSingleDirtyLink(
        context: Context,
        email: String,
        accessToken: String,
        link: GoogleEventLinkEntity,
        yaazhDb: YaazhDatabase,
        apiClient: GoogleCalendarApiClient,
    ): Boolean {
        if (link.syncStatus == GoogleSyncConstants.SYNC_STATUS_DIRTY_DELETE) {
            if (link.googleEventId.isNotBlank()) {
                apiClient.deleteEvent(accessToken, link.googleCalendarId, link.googleEventId)
            }
            yaazhDb.googleEventLinkDao().deleteByLocalEventId(link.localEventId)
            return true
        }
        val localEvent = context.eventsDB.getEventWithId(link.localEventId) ?: run {
            yaazhDb.googleEventLinkDao().deleteByLocalEventId(link.localEventId)
            return false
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
        context.eventsDB.insertOrUpdate(
            localEvent.copy(
                importId = GoogleSyncConstants.importId(email, link.googleCalendarId, remoteId),
                source = GoogleSyncConstants.sourceTag(link.googleCalendarId)
            )
        )
        yaazhDb.googleEventLinkDao().upsert(
            link.copy(
                googleEventId = remoteId,
                etag = savedRemote.etag.orEmpty(),
                iCalUid = savedRemote.iCalUID.orEmpty(),
                syncStatus = GoogleSyncConstants.SYNC_STATUS_SYNCED,
                lastSyncedAt = System.currentTimeMillis() / MILLIS_PER_SEC
            )
        )
        return true
    }

    private fun fullRangeList(
        apiClient: GoogleCalendarApiClient,
        accessToken: String,
        googleCalendarId: String,
    ): GoogleEventsListResponse {
        val fmt = ISODateTimeFormat.dateTime()
        val now = DateTime.now()
        return apiClient.listEvents(
            accessToken = accessToken,
            calendarId = googleCalendarId,
            timeMinIso = fmt.print(now.minusYears(INITIAL_LOOKBACK_YEARS)),
            timeMaxIso = fmt.print(now.plusYears(INITIAL_LOOKAHEAD_YEARS))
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
        val localId = existingLink?.localEventId ?: context.eventsDB.getEventWithImportId(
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
                lastSyncedAt = System.currentTimeMillis() / MILLIS_PER_SEC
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
        val origDay = GoogleCalendarLocalStore.extractOrigDayCode(dto.originalStartTime) ?: return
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
        val occDay = GoogleCalendarLocalStore.extractOrigDayCode(dto.originalStartTime) ?: return
        val parent = context.eventsDB.getEventWithId(parentLink.localEventId) ?: return
        if (!parent.repetitionExceptions.contains(occDay)) {
            parent.addRepetitionException(occDay)
            context.eventsDB.updateEventRepetitionExceptions(
                parent.repetitionExceptions.toString(),
                parent.id!!
            )
        }
    }
}
