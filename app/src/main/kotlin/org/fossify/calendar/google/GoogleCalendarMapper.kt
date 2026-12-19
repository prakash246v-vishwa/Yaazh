package org.fossify.calendar.google

import android.provider.CalendarContract
import org.fossify.calendar.extensions.toLocalAllDayEvent
import org.fossify.calendar.extensions.toUtcAllDayEvent
import org.fossify.calendar.helpers.EXDATE
import org.fossify.calendar.helpers.FLAG_ALL_DAY
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.Parser
import org.fossify.calendar.helpers.REMINDER_EMAIL
import org.fossify.calendar.helpers.REMINDER_NOTIFICATION
import org.fossify.calendar.helpers.REMINDER_OFF
import org.fossify.calendar.helpers.RRULE
import org.fossify.calendar.models.Attendee
import org.fossify.calendar.models.Event
import org.fossify.calendar.models.EventRepetition
import org.joda.time.DateTime
import org.joda.time.DateTimeZone
import org.joda.time.LocalDate
import org.joda.time.format.ISODateTimeFormat

internal object GoogleMapperHelpers {
    private const val MILLIS_PER_SEC = 1000L
    private const val DAY_CODE_LEN = 8
    private const val YEAR_END_IDX = 4
    private const val MONTH_END_IDX = 6
    private const val STATUS_ATTENDING = 1
    private const val STATUS_DECLINED = 2
    private const val STATUS_TENTATIVE = 3

    fun parseDateTimeSeconds(dt: GoogleEventDateTime): Long? {
        val dateOnly = dt.date?.takeIf { it.isNotBlank() }
        if (dateOnly != null) {
            return runCatching {
                LocalDate.parse(dateOnly).toDateTimeAtStartOfDay(DateTimeZone.UTC).millis / MILLIS_PER_SEC
            }.getOrNull()
        }
        val iso = dt.dateTime?.takeIf { it.isNotBlank() } ?: return null
        return parseIsoTimestampSeconds(iso).takeIf { it > 0L }
    }

    fun parseIsoTimestampSeconds(isoString: String?): Long {
        if (isoString.isNullOrBlank()) return 0L
        return runCatching {
            ISODateTimeFormat.dateTimeParser().parseDateTime(isoString).millis / MILLIS_PER_SEC
        }.getOrDefault(0L)
    }

    fun parseRecurrence(recurrenceLines: List<String>, startTS: Long): EventRepetition {
        val rruleLine = recurrenceLines
            .firstOrNull { it.startsWith(RRULE, ignoreCase = true) }
            ?.removePrefix(RRULE)
            ?.removePrefix("rrule:")
            .orEmpty()
        return if (rruleLine.isNotEmpty()) {
            Parser().parseRepeatInterval(rruleLine, startTS)
        } else {
            EventRepetition(0, 0, 0L)
        }
    }

    fun extractExdates(recurrenceLines: List<String>): List<String> {
        return recurrenceLines
            .filter { it.startsWith(EXDATE, ignoreCase = true) }
            .map { it.substringAfter(':', "") }
            .filter { it.isNotBlank() }
            .flatMap { it.split(',') }
            .map { it.trim().replace("-", "") }
            .filter { it.length >= DAY_CODE_LEN }
            .map { it.substring(0, DAY_CODE_LEN) }
            .distinct()
    }

    fun buildRecurrenceLines(event: Event, tzId: String, isAllDay: Boolean): List<String> {
        if (event.repeatInterval <= 0 || event.parentId != 0L) return emptyList()
        val lines = ArrayList<String>()
        val rrule = Parser().getRepeatCode(event)
        if (rrule.isNotBlank()) {
            lines.add("$RRULE$rrule")
        }
        if (event.repetitionExceptions.isNotEmpty()) {
            lines.add(formatExdateLine(event, tzId, isAllDay))
        }
        return lines
    }

    private fun formatExdateLine(event: Event, tzId: String, isAllDay: Boolean): String {
        if (isAllDay) {
            return "EXDATE;VALUE=DATE:${event.repetitionExceptions.joinToString(",")}"
        }
        val startTime = DateTime(event.startTS * MILLIS_PER_SEC, safeZone(tzId))
        val timePart = "%02d%02d%02d".format(
            startTime.hourOfDay,
            startTime.minuteOfHour,
            startTime.secondOfMinute
        )
        val formatted = event.repetitionExceptions.joinToString(",") { "${it}T$timePart" }
        return "EXDATE;TZID=$tzId:$formatted"
    }

    fun buildReminderOverrides(event: Event): List<GoogleReminderOverrideDto> {
        val pairs = listOf(
            event.reminder1Minutes to event.reminder1Type,
            event.reminder2Minutes to event.reminder2Type,
            event.reminder3Minutes to event.reminder3Type
        )
        return pairs.filter { it.first >= 0 }.map { (minutes, type) ->
            GoogleReminderOverrideDto(
                method = if (type == REMINDER_EMAIL) "email" else "popup",
                minutes = minutes
            )
        }
    }

    fun toAttendee(dto: GoogleAttendeeDto): Attendee? {
        val email = dto.email?.takeIf { it.isNotBlank() } ?: return null
        val status = when (dto.responseStatus) {
            "accepted" -> STATUS_ATTENDING
            "declined" -> STATUS_DECLINED
            "tentative" -> STATUS_TENTATIVE
            else -> 0
        }
        return Attendee(
            contactId = 0,
            name = dto.displayName ?: email,
            email = email,
            status = status,
            photoUri = "",
            isMe = false,
            relationship = CalendarContract.Attendees.RELATIONSHIP_ATTENDEE
        )
    }

    fun safeZone(tzId: String): DateTimeZone {
        return runCatching { DateTimeZone.forID(tzId) }.getOrDefault(DateTimeZone.getDefault())
    }

    fun dayCodeToIsoDate(dayCode: String): String {
        return if (dayCode.length == DAY_CODE_LEN) {
            val y = dayCode.substring(0, YEAR_END_IDX)
            val m = dayCode.substring(YEAR_END_IDX, MONTH_END_IDX)
            val d = dayCode.substring(MONTH_END_IDX, DAY_CODE_LEN)
            "$y-$m-$d"
        } else {
            dayCode
        }
    }
}

/**
 * Pure Kotlin bidirectional mapper between Fossify [Event] and Google Calendar API v3 [GoogleEventDto].
 */
object GoogleCalendarMapper {
    private const val MILLIS_PER_SEC = 1000L
    private const val INDEX_FIRST = 0
    private const val INDEX_SECOND = 1
    private const val INDEX_THIRD = 2

    fun toLocalEvent(
        dto: GoogleEventDto,
        accountEmail: String,
        googleCalendarId: String,
        localCalendarId: Long,
        existingLocalId: Long? = null,
    ): Event? {
        val remoteId = dto.id?.takeIf { it.isNotBlank() } ?: return null
        val start = dto.start ?: return null
        val isAllDay = !start.date.isNullOrBlank()
        val startTS = GoogleMapperHelpers.parseDateTimeSeconds(start) ?: return null
        val endTS = maxOf(startTS, dto.end?.let(GoogleMapperHelpers::parseDateTimeSeconds) ?: startTS)

        val recLines = dto.recurrence.orEmpty()
        val repeatInfo = GoogleMapperHelpers.parseRecurrence(recLines, startTS)
        val overrides = dto.reminders?.overrides.orEmpty()
        val tz = start.timeZone?.takeIf { it.isNotBlank() } ?: DateTimeZone.getDefault().id

        val event = Event(
            id = existingLocalId,
            startTS = startTS,
            endTS = endTS,
            title = dto.summary?.takeIf { it.isNotBlank() } ?: "(No title)",
            location = dto.location.orEmpty(),
            description = dto.description.orEmpty(),
            reminder1Minutes = overrides.getOrNull(INDEX_FIRST)?.minutes ?: REMINDER_OFF,
            reminder2Minutes = overrides.getOrNull(INDEX_SECOND)?.minutes ?: REMINDER_OFF,
            reminder3Minutes = overrides.getOrNull(INDEX_THIRD)?.minutes ?: REMINDER_OFF,
            reminder1Type = reminderMethodToInt(overrides.getOrNull(INDEX_FIRST)?.method),
            reminder2Type = reminderMethodToInt(overrides.getOrNull(INDEX_SECOND)?.method),
            reminder3Type = reminderMethodToInt(overrides.getOrNull(INDEX_THIRD)?.method),
            repeatInterval = repeatInfo.repeatInterval,
            repeatRule = repeatInfo.repeatRule,
            repeatLimit = repeatInfo.repeatLimit,
            repetitionExceptions = GoogleMapperHelpers.extractExdates(recLines),
            attendees = dto.attendees.orEmpty().mapNotNull(GoogleMapperHelpers::toAttendee),
            importId = GoogleSyncConstants.importId(accountEmail, googleCalendarId, remoteId),
            timeZone = tz,
            flags = if (isAllDay) FLAG_ALL_DAY else 0,
            calendarId = localCalendarId,
            source = GoogleSyncConstants.sourceTag(googleCalendarId),
            availability = if (dto.transparency == "transparent") 1 else 0,
            accessLevel = visibilityToAccess(dto.visibility),
            status = statusToInt(dto.status)
        )
        if (isAllDay) {
            event.toLocalAllDayEvent()
        }
        return event
    }

    fun toGoogleEventDto(
        event: Event,
        remoteId: String? = null,
        recurringEventId: String? = null,
        originalOccurrenceTS: Long? = null,
    ): GoogleEventDto {
        val copy = event.copy()
        val isAllDay = copy.getIsAllDay()
        if (isAllDay) {
            copy.toUtcAllDayEvent()
        }
        val tzId = copy.timeZone.takeIf { it.isNotBlank() } ?: DateTimeZone.getDefault().id
        val (startDt, endDt) = buildStartEndPair(copy, tzId, isAllDay)
        val overrides = GoogleMapperHelpers.buildReminderOverrides(copy)

        return GoogleEventDto(
            id = remoteId,
            summary = copy.title,
            description = copy.description.ifEmpty { null },
            location = copy.location.ifEmpty { null },
            start = startDt,
            end = endDt,
            recurrence = GoogleMapperHelpers.buildRecurrenceLines(copy, tzId, isAllDay).ifEmpty { null },
            recurringEventId = recurringEventId,
            originalStartTime = buildOriginalStart(originalOccurrenceTS, isAllDay, tzId),
            reminders = GoogleRemindersDto(
                useDefault = overrides.isEmpty(),
                overrides = overrides.ifEmpty { null }
            ),
            transparency = if (copy.availability == 1) "transparent" else "opaque",
            status = when (copy.status) {
                CalendarContract.Events.STATUS_CANCELED -> "cancelled"
                CalendarContract.Events.STATUS_TENTATIVE -> "tentative"
                else -> "confirmed"
            }
        )
    }

    fun parseIsoTimestampSeconds(isoString: String?): Long =
        GoogleMapperHelpers.parseIsoTimestampSeconds(isoString)

    private fun buildStartEndPair(
        copy: Event,
        tzId: String,
        isAllDay: Boolean,
    ): Pair<GoogleEventDateTime, GoogleEventDateTime> {
        if (isAllDay) {
            val startDate = LocalDate(copy.startTS * MILLIS_PER_SEC, DateTimeZone.UTC)
            val rawEndDate = LocalDate(copy.endTS * MILLIS_PER_SEC, DateTimeZone.UTC)
            val exclusiveEndDate = if (!rawEndDate.isAfter(startDate)) startDate.plusDays(1) else rawEndDate
            return GoogleEventDateTime(date = startDate.toString("yyyy-MM-dd")) to
                GoogleEventDateTime(date = exclusiveEndDate.toString("yyyy-MM-dd"))
        }
        val zone = GoogleMapperHelpers.safeZone(tzId)
        val fmt = ISODateTimeFormat.dateTimeNoMillis()
        val safeEnd = maxOf(copy.startTS, copy.endTS)
        return GoogleEventDateTime(
            dateTime = fmt.print(DateTime(copy.startTS * MILLIS_PER_SEC, zone)),
            timeZone = zone.id
        ) to GoogleEventDateTime(
            dateTime = fmt.print(DateTime(safeEnd * MILLIS_PER_SEC, zone)),
            timeZone = zone.id
        )
    }

    private fun buildOriginalStart(
        occurrenceTS: Long?,
        isAllDay: Boolean,
        tzId: String,
    ): GoogleEventDateTime? {
        val ts = occurrenceTS ?: return null
        if (isAllDay) {
            val iso = GoogleMapperHelpers.dayCodeToIsoDate(Formatter.getDayCodeFromTS(ts))
            return GoogleEventDateTime(date = iso)
        }
        val zone = GoogleMapperHelpers.safeZone(tzId)
        return GoogleEventDateTime(
            dateTime = ISODateTimeFormat.dateTimeNoMillis().print(DateTime(ts * MILLIS_PER_SEC, zone)),
            timeZone = zone.id
        )
    }

    private fun reminderMethodToInt(method: String?): Int =
        if (method == "email") REMINDER_EMAIL else REMINDER_NOTIFICATION

    private fun visibilityToAccess(visibility: String?): Int = when (visibility) {
        "private" -> CalendarContract.Events.ACCESS_PRIVATE
        "public" -> CalendarContract.Events.ACCESS_PUBLIC
        else -> CalendarContract.Events.ACCESS_DEFAULT
    }

    private fun statusToInt(status: String?): Int = when (status) {
        "cancelled" -> CalendarContract.Events.STATUS_CANCELED
        "tentative" -> CalendarContract.Events.STATUS_TENTATIVE
        else -> CalendarContract.Events.STATUS_CONFIRMED
    }
}
