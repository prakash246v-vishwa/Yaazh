package org.fossify.calendar.google

import android.content.Context
import org.fossify.calendar.models.CalDAVCalendar
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.data.GoogleEventLinkEntity
import org.fossify.calendar.tamil.data.YaazhDatabase

/**
 * Lightweight bridge called by [org.fossify.calendar.helpers.EventsHelper] and
 * [org.fossify.calendar.helpers.CalDAVHelper] so Google OAuth calendars stay isolated
 * from Calendar Provider / CalDAV and never duplicate events.
 */
object GoogleSyncHook {
    fun isGoogleOAuthCalendar(context: Context, localCalendarId: Long): Boolean {
        val db = YaazhDatabase.getInstance(context)
        return db.googleCalendarDao().getByLocalCalendarId(localCalendarId) != null
    }

    fun getConnectedGoogleEmails(context: Context): Set<String> {
        return YaazhDatabase.getInstance(context)
            .googleAccountDao()
            .getConnectedOAuthEmails()
            .map { it.lowercase() }
            .toSet()
    }

    fun filterCalDAVCalendars(
        context: Context,
        calendars: ArrayList<CalDAVCalendar>,
        includeOAuthGoogle: Boolean,
    ): ArrayList<CalDAVCalendar> {
        if (includeOAuthGoogle) return calendars
        val suppressed = getConnectedGoogleEmails(context)
        if (suppressed.isEmpty()) return calendars
        val out = ArrayList<CalDAVCalendar>(calendars.size)
        calendars.filterNot {
            it.accountType == GoogleSyncConstants.GOOGLE_ACCOUNT_TYPE &&
                suppressed.contains(it.accountName.lowercase())
        }.forEach { out.add(it) }
        return out
    }

    fun onLocalEventSaved(context: Context, event: Event) {
        val localEventId = event.id ?: return
        val db = YaazhDatabase.getInstance(context)
        val gCal = db.googleCalendarDao().getByLocalCalendarId(event.calendarId) ?: return
        val existingLink = db.googleEventLinkDao().getByLocalEventId(localEventId)
        val parentLink = if (event.parentId != 0L) {
            db.googleEventLinkDao().getByLocalEventId(event.parentId)
        } else {
            null
        }
        val link = GoogleEventLinkEntity(
            localEventId = localEventId,
            accountEmail = gCal.accountEmail,
            googleCalendarId = gCal.googleCalendarId,
            googleEventId = existingLink?.googleEventId.orEmpty(),
            etag = existingLink?.etag.orEmpty(),
            iCalUid = existingLink?.iCalUid.orEmpty(),
            recurringEventId = parentLink?.googleEventId ?: existingLink?.recurringEventId.orEmpty(),
            syncStatus = GoogleSyncConstants.SYNC_STATUS_DIRTY_UPSERT,
            lastRemoteUpdated = existingLink?.lastRemoteUpdated ?: 0L,
            lastSyncedAt = existingLink?.lastSyncedAt ?: 0L
        )
        db.googleEventLinkDao().upsert(link)
        GoogleSyncWorker.enqueueImmediate(context)
    }

    fun onLocalEventsDeleting(context: Context, eventIds: List<Long>): Boolean {
        if (eventIds.isEmpty()) return false
        val db = YaazhDatabase.getInstance(context)
        var anyGoogleMarked = false
        for (id in eventIds) {
            val existing = db.googleEventLinkDao().getByLocalEventId(id) ?: continue
            if (existing.googleEventId.isNotBlank()) {
                db.googleEventLinkDao().upsert(
                    existing.copy(syncStatus = GoogleSyncConstants.SYNC_STATUS_DIRTY_DELETE)
                )
                anyGoogleMarked = true
            } else {
                db.googleEventLinkDao().deleteByLocalEventId(id)
            }
        }
        if (anyGoogleMarked) {
            GoogleSyncWorker.enqueueImmediate(context)
        }
        return anyGoogleMarked
    }
}
