package org.fossify.calendar.google

import com.google.gson.annotations.SerializedName

data class GoogleCalendarListResponse(
    @SerializedName("items") val items: List<GoogleCalendarListItem>? = emptyList(),
    @SerializedName("nextPageToken") val nextPageToken: String? = null,
)

data class GoogleCalendarListItem(
    @SerializedName("id") val id: String = "",
    @SerializedName("summary") val summary: String? = null,
    @SerializedName("summaryOverride") val summaryOverride: String? = null,
    @SerializedName("backgroundColor") val backgroundColor: String? = null,
    @SerializedName("accessRole") val accessRole: String? = null,
    @SerializedName("primary") val primary: Boolean? = false,
    @SerializedName("selected") val selected: Boolean? = true,
) {
    fun effectiveSummary(): String = summaryOverride?.takeIf { it.isNotBlank() }
        ?: summary?.takeIf { it.isNotBlank() }
        ?: id
}

data class GoogleEventsListResponse(
    @SerializedName("items") val items: List<GoogleEventDto>? = emptyList(),
    @SerializedName("nextPageToken") val nextPageToken: String? = null,
    @SerializedName("nextSyncToken") val nextSyncToken: String? = null,
)

data class GoogleEventDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("etag") val etag: String? = null,
    @SerializedName("iCalUID") val iCalUID: String? = null,
    @SerializedName("summary") val summary: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("start") val start: GoogleEventDateTime? = null,
    @SerializedName("end") val end: GoogleEventDateTime? = null,
    @SerializedName("recurrence") val recurrence: List<String>? = null,
    @SerializedName("recurringEventId") val recurringEventId: String? = null,
    @SerializedName("originalStartTime") val originalStartTime: GoogleEventDateTime? = null,
    @SerializedName("reminders") val reminders: GoogleRemindersDto? = null,
    @SerializedName("attendees") val attendees: List<GoogleAttendeeDto>? = null,
    @SerializedName("visibility") val visibility: String? = null,
    @SerializedName("transparency") val transparency: String? = null,
    @SerializedName("updated") val updated: String? = null,
)

data class GoogleEventDateTime(
    @SerializedName("date") val date: String? = null,
    @SerializedName("dateTime") val dateTime: String? = null,
    @SerializedName("timeZone") val timeZone: String? = null,
)

data class GoogleRemindersDto(
    @SerializedName("useDefault") val useDefault: Boolean = false,
    @SerializedName("overrides") val overrides: List<GoogleReminderOverrideDto>? = null,
)

data class GoogleReminderOverrideDto(
    @SerializedName("method") val method: String = "popup",
    @SerializedName("minutes") val minutes: Int = 10,
)

data class GoogleAttendeeDto(
    @SerializedName("email") val email: String? = null,
    @SerializedName("displayName") val displayName: String? = null,
    @SerializedName("responseStatus") val responseStatus: String? = null,
)
