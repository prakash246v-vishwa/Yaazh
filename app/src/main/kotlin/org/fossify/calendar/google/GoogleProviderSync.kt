package org.fossify.calendar.google

import android.accounts.Account
import android.content.ContentResolver
import android.content.Context
import android.os.Bundle
import android.provider.CalendarContract
import org.fossify.calendar.extensions.calDAVHelper
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.models.CalendarEntity
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.data.GoogleAccountEntity
import org.fossify.calendar.tamil.data.GoogleCalendarEntity
import org.fossify.calendar.tamil.data.YaazhDatabase

data class ProviderCalendarInfo(
    val providerId: Int,
    val displayName: String,
    val accountName: String,
    val accountType: String,
    val color: Int,
    val canWrite: Boolean,
)

data class ProviderAccount(
    val email: String,
    val calendarIds: List<Int>,
)

/**
 * Real fallback for devices where Google OAuth client registration (package +
 * SHA-1 + Web Client ID) is unavailable: the Android system already keeps a
 * signed-in Google account's calendars synced into the Calendar Provider via
 * Google's own sync adapter. YAAZH links those existing provider calendars
 * through the standard Fossify CalDAV-mirror import, requests an expedited
 * sync, and never asks for passwords.
 */
@Suppress("TooManyFunctions")
object GoogleProviderSync {
    const val MODE_PROVIDER = "provider"
    const val MODE_OAUTH = "oauth"
    private const val COMPOSITE_PREFIX = "provider|"
    private const val MILLIS_PER_SEC = 1000L
    private const val COLOR_MASK = 0xFFFFFF
    private const val WRITE_ACCESS_LEVEL = 500
    private const val COL_ID = 0
    private const val COL_DISPLAY_NAME = 1
    private const val COL_ACCOUNT_NAME = 2
    private const val COL_ACCOUNT_TYPE = 3
    private const val COL_COLOR = 4
    private const val COL_ACCESS_LEVEL = 5

    fun groupAccounts(infos: List<ProviderCalendarInfo>): List<ProviderAccount> {
        return infos
            .filter { it.accountType == GoogleSyncConstants.GOOGLE_ACCOUNT_TYPE }
            .filter { it.accountName.contains("@") }
            .groupBy { it.accountName.trim() }
            .entries
            .sortedBy { it.key.lowercase() }
            .map { (email, calendars) ->
                ProviderAccount(email = email, calendarIds = calendars.map { it.providerId }.distinct())
            }
    }

    fun isProviderComposite(compositeId: String): Boolean = compositeId.startsWith(COMPOSITE_PREFIX)

    fun providerIdFromComposite(compositeId: String): Int? {
        return compositeId.substringAfterLast("|").toIntOrNull()
    }

    fun listProviderAccounts(context: Context): List<ProviderAccount> {
        val direct = queryProviderCalendars(context)
        if (direct.isNotEmpty()) return groupAccounts(direct)
        val calendars = context.calDAVHelper.getCalDAVCalendars("", false, includeOAuthGoogle = true)
        val infos = calendars.map { cal ->
            ProviderCalendarInfo(
                providerId = cal.id,
                displayName = cal.displayName,
                accountName = cal.accountName,
                accountType = cal.accountType,
                color = cal.color,
                canWrite = cal.canWrite()
            )
        }
        return groupAccounts(infos)
    }

    private fun cursorToProviderInfo(cursor: android.database.Cursor): ProviderCalendarInfo? {
        val accountName = cursor.getString(COL_ACCOUNT_NAME) ?: return null
        if (!accountName.contains("@")) return null
        return ProviderCalendarInfo(
            providerId = cursor.getInt(COL_ID),
            displayName = cursor.getString(COL_DISPLAY_NAME) ?: accountName,
            accountName = accountName,
            accountType = cursor.getString(COL_ACCOUNT_TYPE) ?: GoogleSyncConstants.GOOGLE_ACCOUNT_TYPE,
            color = cursor.getInt(COL_COLOR),
            canWrite = cursor.getInt(COL_ACCESS_LEVEL) >= WRITE_ACCESS_LEVEL
        )
    }

    fun queryProviderCalendars(context: Context, emailFilter: String? = null): List<ProviderCalendarInfo> {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
        )
        val selection = if (emailFilter.isNullOrBlank()) {
            "${CalendarContract.Calendars.ACCOUNT_TYPE} = ?"
        } else {
            "${CalendarContract.Calendars.ACCOUNT_TYPE} = ? AND ${CalendarContract.Calendars.ACCOUNT_NAME} = ?"
        }
        val args = if (emailFilter.isNullOrBlank()) {
            arrayOf(GoogleSyncConstants.GOOGLE_ACCOUNT_TYPE)
        } else {
            arrayOf(GoogleSyncConstants.GOOGLE_ACCOUNT_TYPE, emailFilter)
        }
        return try {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI, projection, selection, args, null
            )?.use { cursor ->
                generateSequence { if (cursor.moveToNext()) cursorToProviderInfo(cursor) else null }
                    .filterNotNull()
                    .toList()
            } ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }

    private fun ensureLocalCalendars(context: Context, calendars: List<ProviderCalendarInfo>) {
        val eventsHelper = context.eventsHelper
        calendars.forEach { cal ->
            val existing = eventsHelper.getCalendarWithCalDAVCalendarId(cal.providerId)
            if (existing == null) {
                eventsHelper.insertOrUpdateCalendarSync(
                    CalendarEntity(
                        id = null,
                        title = cal.displayName,
                        color = cal.color,
                        caldavCalendarId = cal.providerId,
                        caldavDisplayName = cal.displayName,
                        caldavEmail = cal.accountName
                    )
                )
            }
        }
    }

    fun connectProviderAccount(context: Context, email: String): GoogleSyncManager.SyncSummary {
        var calendars = queryProviderCalendars(context, email)
        if (calendars.isEmpty()) {
            calendars = context.calDAVHelper.getCalDAVCalendars("", false, includeOAuthGoogle = true)
                .filter {
                    it.accountType == GoogleSyncConstants.GOOGLE_ACCOUNT_TYPE &&
                        it.accountName.equals(email, ignoreCase = true)
                }
                .map { cal ->
                    ProviderCalendarInfo(
                        providerId = cal.id,
                        displayName = cal.displayName,
                        accountName = cal.accountName,
                        accountType = cal.accountType,
                        color = cal.color,
                        canWrite = cal.canWrite()
                    )
                }
        }
        if (calendars.isEmpty()) {
            return GoogleSyncManager.SyncSummary(success = false, errorMessage = "No provider calendar for $email")
        }
        val db = YaazhDatabase.getInstance(context)
        val nowSec = System.currentTimeMillis() / MILLIS_PER_SEC
        val existing = db.googleAccountDao().getByEmail(email)
        db.googleAccountDao().upsert(
            GoogleAccountEntity(
                email = email,
                displayName = email,
                photoUrl = "",
                grantedScopes = "android_calendar_provider",
                consentGranted = true,
                isConnected = true,
                lastSyncedAt = nowSec,
                lastError = "",
                addedAt = existing?.addedAt?.takeIf { it > 0L } ?: nowSec,
                syncMode = MODE_PROVIDER
            )
        )
        calendars.forEach { cal ->
            db.googleCalendarDao().upsert(
                GoogleCalendarEntity(
                    compositeId = compositeId(email, cal.providerId),
                    accountEmail = email,
                    googleCalendarId = "provider:${cal.providerId}",
                    summary = cal.displayName,
                    colorHex = "#%06X".format(cal.color and COLOR_MASK),
                    accessRole = if (cal.canWrite) "writer" else "reader",
                    isPrimary = false,
                    isEnabled = true,
                    syncToken = "",
                    lastSyncedAt = nowSec,
                    localCalendarId = 0L
                )
            )
        }
        val syncedIds = context.config.getSyncedCalendarIdsAsList().toMutableSet()
        syncedIds.addAll(calendars.map { it.providerId })
        context.config.caldavSyncedCalendarIds = syncedIds.joinToString(",")
        context.config.caldavSync = true
        context.config.googleSyncEnabled = true
        context.config.lastGoogleSyncTs = nowSec
        ensureLocalCalendars(context, calendars)
        requestProviderSync(email)
        context.calDAVHelper.refreshCalendars(false, true) {}
        return GoogleSyncManager.SyncSummary(
            success = true,
            calendarsSynced = calendars.size,
            pulledCount = calendars.size
        )
    }

    fun syncProviderAccount(context: Context, email: String): GoogleSyncManager.SyncSummary {
        val db = YaazhDatabase.getInstance(context)
        val account = db.googleAccountDao().getByEmail(email)
            ?: return GoogleSyncManager.SyncSummary(success = false, errorMessage = "Account not connected")
        ensureLocalCalendars(context, queryProviderCalendars(context, email))
        requestProviderSync(email)
        context.calDAVHelper.refreshCalendars(false, true) {}
        val nowSec = System.currentTimeMillis() / MILLIS_PER_SEC
        db.googleAccountDao().upsert(account.copy(lastSyncedAt = nowSec, lastError = ""))
        context.config.lastGoogleSyncTs = nowSec
        val enabled = db.googleCalendarDao().getByAccount(email).count { it.isEnabled }
        return GoogleSyncManager.SyncSummary(success = true, calendarsSynced = enabled, pulledCount = enabled)
    }

    fun disconnectProviderAccount(context: Context, email: String) {
        val db = YaazhDatabase.getInstance(context)
        val calendars = db.googleCalendarDao().getByAccount(email)
        val providerIds = calendars.mapNotNull { providerIdFromComposite(it.compositeId) }.toSet()
        if (providerIds.isNotEmpty()) {
            val remaining = context.config.getSyncedCalendarIdsAsList().filterNot { it in providerIds }
            context.config.caldavSyncedCalendarIds = remaining.joinToString(",")
            if (remaining.isEmpty()) {
                context.config.caldavSync = false
            }
        }
        db.googleCalendarDao().deleteByAccount(email)
        db.googleAccountDao().deleteByEmail(email)
        context.config.googleSyncEnabled = db.googleAccountDao().getConnected().isNotEmpty()
    }

    fun setProviderCalendarEnabled(context: Context, compositeId: String, enabled: Boolean) {
        val db = YaazhDatabase.getInstance(context)
        val cal = db.googleCalendarDao().getByCompositeId(compositeId) ?: return
        db.googleCalendarDao().upsert(cal.copy(isEnabled = enabled))
        val providerId = providerIdFromComposite(compositeId) ?: return
        val syncedIds = context.config.getSyncedCalendarIdsAsList().toMutableSet()
        if (enabled) syncedIds.add(providerId) else syncedIds.remove(providerId)
        context.config.caldavSyncedCalendarIds = syncedIds.joinToString(",")
        context.config.caldavSync = syncedIds.isNotEmpty() || context.config.caldavSync
    }

    private fun compositeId(email: String, providerId: Int): String = "$COMPOSITE_PREFIX$email|$providerId"

    private fun requestProviderSync(email: String) {
        val extras = Bundle().apply {
            putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
            putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true)
        }
        runCatching {
            ContentResolver.requestSync(
                Account(email, GoogleSyncConstants.GOOGLE_ACCOUNT_TYPE),
                CalendarContract.Calendars.CONTENT_URI.authority,
                extras
            )
        }
    }
}
