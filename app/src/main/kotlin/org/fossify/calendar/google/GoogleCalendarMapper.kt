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
import org.joda.time.DateTime
import org.joda.time.DateTimeZone
import org.joda.time.LocalDate
import org.joda.time.format.ISODateTimeFormat

/**
 * Pure Kotlin bidirectional mapper between Fossify [Event] and Google Calendar API v3 [GoogleEventDto].
 */
object GoogleCalendarMapper {
    private const val MILLIS_PER_SEC = 1000L
    private const val INDEX_FIRST = 0
    private const val INDEX_SECOND = 1
    private const val INDEX_THIRD = 2
    private const val STATUS_ATTENDING = 1
    private const val STATUS_DECLINED = 2
    private const val STATUS_TENTATIVE = 3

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
        val startTS = parseDateTimeSeconds(start) ?: return null
        val parsedEnd = dto.end?.let { parseDateTimeSeconds(it) } ?: startTS
        val endTS = if (isAllDay && parsedEnd > startTS) parsedEnd else maxOf(startTS, parsedEnd)

        val parser = Parser()
        val rruleLine = dto.recurrence
            ?.firstOrNull { it.startsWith(RRULE, ignoreCase = true) }
            ?.removePrefix(RRULE)
            ?.removePrefix("rrule:")
            ?: ""
        val repeatInfo = if (rruleLine.isNotEmpty()) {
            parser.parseRepeatInterval(rruleLine, startTS)
        } else {
            org.fossify.calendar.models.EventRepetition(0, 0, 0L)
        }

        val exdates = extractExdates(dto.recurrence.orEmpty(), isAllDay)
        val overrides = dto.reminders?.overrides.orEmpty()
        val r1 = overrides.getOrNull(INDEX_FIRST)
        val r2 = overrides.getOrNull(INDEX_SECOND)
        val r3 = overrides.getOrNull(INDEX_THIRD)

        val tz = start.timeZone?.takeIf { it.isNotBlank() } ?: DateTimeZone.getDefault().id
        val event = Event(
            id = existingLocalId,
            startTS = startTS,
            endTS = endTS,
            title = dto.summary?.takeIf { it.isNotBlank() } ?: "(No title)",
            location = dto.location ?: "",
            description = dto.description ?: "",
            reminder1Minutes = r1?.minutes ?: REMINDER_OFF,
            reminder2Minutes = r2?.minutes ?: REMINDER_OFF,
            reminder3Minutes = r3?.minutes ?: REMINDER_OFF,
            reminder1Type = mapReminderMethod(r1?.method),
            reminder2Type = mapReminderMethod(r2?.method),
            reminder3Type = mapReminderMethod(r3?.method),
            repeatInterval = repeatInfo.repeatInterval,
            repeatRule = repeatInfo.repeatRule,
            repeatLimit = repeatInfo.repeatLimit,
            repetitionExceptions = exdates,
            attendees = dto.attendees.orEmpty().mapNotNull { toAttendee(it) },
            importId = GoogleSyncConstants.importId(accountEmail, googleCalendarId, remoteId),
            timeZone = tz,
            flags = if (isAllDay) FLAG_ALL_DAY else 0,
            calendarId = localCalendarId,
            source = GoogleSyncConstants.sourceTag(googleCalendarId),
            availability = if (dto.transparency == "transparent") 1 else 0,
            accessLevel = mapVisibility(dto.visibility),
            status = mapEventStatus(dto.status)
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
        val startDt: GoogleEventDateTime
        val endDt: GoogleEventDateTime

        if (isAllDay) {
            val startDate = LocalDate(copy.startTS * MILLIS_PER_SEC, DateTimeZone.UTC)
            val rawEndDate = LocalDate(copy.endTS * MILLIS_PER_SEC, DateTimeZone.UTC)
            val exclusiveEndDate = if (!rawEndDate.isAfter(startDate)) startDate.plusDays(1) else rawEndDate
            startDt = GoogleEventDateTime(date = startDate.toString("yyyy-MM-dd"))
            endDt = GoogleEventDateTime(date = exclusiveEndDate.toString("yyyy-MM-dd"))
        } else {
            val zone = safeZone(tzId)
            val fmt = ISODateTimeFormat.dateTimeNoMillis()
            startDt = GoogleEventDateTime(
                dateTime = fmt.print(DateTime(copy.startTS * MILLIS_PER_SEC, zone)),
                timeZone = zone.id
            )
            val safeEnd = maxOf(copy.startTS, copy.endTS)
            endDt = GoogleEventDateTime(
                dateTime = fmt.print(DateTime(safeEnd * MILLIS_PER_SEC, zone)),
                timeZone = zone.id
            )
        }

        val recurrenceLines = buildRecurrenceLines(copy, tzId, isAllDay)
        val overrides = buildReminderOverrides(copy)
        val originalStart = originalOccurrenceTS?.let { occTs ->
            if (isAllDay) {
                GoogleEventDateTime(date = Formatter.getDayCodeFromTS(occTs).toIsoDate())
            } else {
                val zone = safeZone(tzId)
                GoogleEventDateTime(
                    dateTime = ISODateTimeFormat.dateTimeNoMillis().print(DateTime(occTs * MILLIS_PER_SEC, zone)),
                    timeZone = zone.id
                )
            }
        }

        return GoogleEventDto(
            id = remoteId,
            summary = copy.title,
            description = copy.description.ifEmpty { null },
            location = copy.location.ifEmpty { null },
            start = startDt,
            end = endDt,
            recurrence = recurrenceLines.ifEmpty { null },
            recurringEventId = recurringEventId,
            originalStartTime = originalStart,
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

    fun parseIsoTimestampSeconds(isoString: String?): Long {
        if (isoString.isNullOrBlank()) return 0L
        return runCatching {
            ISODateTimeFormat.dateTimeParser().parseDateTime(isoString).millis / MILLIS_PER_SEC
        }.getOrDefault(0L)
    }

    private fun parseDateTimeSeconds(dt: GoogleEventDateTime): Long? {
        val dateOnly = dt.date?.takeIf { it.isNotBlank() }
        if (dateOnly != null) {
            return runCatching {
                LocalDate.parse(dateOnly).toDateTimeAtStartOfDay(DateTimeZone.UTC).millis / MILLIS_PER_SEC
            }.getOrNull()
        }
        val iso = dt.dateTime?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            ISODateTimeFormat.dateTimeParser().parseDateTime(iso).millis / MILLIS_PER_SEC
        }.getOrNull()
    }

    private fun extractExdates(recurrenceLines: List<String>, isAllDay: Boolean): List<String> {
        val result = ArrayList<String>()
        for (line in recurrenceLines) {
            if (!line.startsWith(EXDATE, ignoreCase = true)) continue
            val valuePart = line.substringAfter(':', "")
            if (valuePart.isBlank()) continue
            valuePart.split(',').forEach { token ->
                val clean = token.trim().replace("-", "")
                if (clean.length >= 8) {
                    val dayCode = clean.substring(0, 8)
                    if (isAllDay || clean.length >= 8) {
                        result.add(dayCode)
                    }
                }
            }
        }
        return result.distinct()
    }

    private fun buildRecurrenceLines(event: Event, tzId: String, isAllDay: Boolean): List<String> {
        if (event.repeatInterval <= 0 || event.parentId != 0L) return emptyList()
        val lines = ArrayList<String>()
        val rrule = Parser().getRepeatCode(event)
        if (rrule.isNotBlank()) {
            lines.add("$RRULE$rrule")
        }
        if (event.repetitionExceptions.isNotEmpty()) {
            if (isAllDay) {
                lines.add("EXDATE;VALUE=DATE:${event.repetitionExceptions.joinToString(",")}")
            } else {
                val startTime = DateTime(event.startTS * MILLIS_PER_SEC, safeZone(tzId))
                val timePart = "%02d%02d%02d".format(
                    startTime.hourOfDay,
                    startTime.minuteOfHour,
                    startTime.secondOfMinute
                )
                val formatted = event.repetitionExceptions.joinToString(",") { "${it}T$timePart" }
                lines.add("EXDATE;TZID=$tzId:$formatted")
            }
        }
        return lines
    }

    private fun buildReminderOverrides(event: Event): List<GoogleReminderOverrideDto> {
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

    private fun mapReminderMethod(method: String?): Int {
        return if (method == "email") REMINDER_EMAIL else REMINDER_NOTIFICATION
    }

    private fun toAttendee(dto: GoogleAttendeeDto): Attendee? {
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

    private fun mapVisibility(visibility: String?): Int = when (visibility) {
        "private" -> CalendarContract.Events.ACCESS_PRIVATE
        "public" -> CalendarContract.Events.ACCESS_PUBLIC
        else -> CalendarContract.Events.ACCESS_DEFAULT
    }

    private fun mapEventStatus(status: String?): Int = when (status) {
        "cancelled" -> CalendarContract.Events.STATUS_CANCELED
        "tentative" -> CalendarContract.Events.STATUS_TENTATIVE
        else -> CalendarContract.Events.STATUS_CONFIRMED
    }

    private fun safeZone(tzId: String): DateTimeZone {
        return runCatching { DateTimeZone.forID(tzId) }.getOrDefault(DateTimeZone.getDefault())
    }

    private fun String.toIsoDate(): String {
        return if (length == 8) "${substring(0, 4)}-${substring(4, 6)}-${substring(6, 8)}" else this
    }
}
