package org.fossify.calendar.google

import com.google.gson.Gson
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class GoogleApiException(
    val statusCode: Int,
    override val message: String,
    val isAuthExpired: Boolean = statusCode == HTTP_UNAUTHORIZED,
    val isSyncTokenInvalid: Boolean = statusCode == HTTP_GONE,
) : IOException(message) {
    companion object {
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_FORBIDDEN = 403
        const val HTTP_NOT_FOUND = 404
        const val HTTP_GONE = 410
    }
}

interface GoogleHttpTransport {
    fun execute(request: Request): Pair<Int, String>
}

class OkHttpGoogleTransport(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build(),
) : GoogleHttpTransport {
    override fun execute(request: Request): Pair<Int, String> {
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            return response.code to body
        }
    }

    companion object {
        private const val TIMEOUT_SECONDS = 25L
    }
}

class GoogleCalendarApiClient(
    private val baseUrl: String = GoogleSyncConstants.CALENDAR_API_BASE_URL,
    private val revokeUrl: String = GoogleSyncConstants.OAUTH_REVOKE_URL,
    private val transport: GoogleHttpTransport = OkHttpGoogleTransport(),
    private val gson: Gson = Gson(),
) {
    fun listCalendars(accessToken: String): List<GoogleCalendarListItem> {
        val all = ArrayList<GoogleCalendarListItem>()
        var pageToken: String? = null
        do {
            val urlBuilder = "$baseUrl/users/me/calendarList".toHttpUrl().newBuilder()
                .addQueryParameter("minAccessRole", "reader")
            if (!pageToken.isNullOrBlank()) {
                urlBuilder.addQueryParameter("pageToken", pageToken)
            }
            val request = authorizedRequest(urlBuilder.build().toString(), accessToken).get().build()
            val body = executeOrThrow(request)
            val parsed = gson.fromJson(body, GoogleCalendarListResponse::class.java)
            all.addAll(parsed.items.orEmpty())
            pageToken = parsed.nextPageToken
        } while (!pageToken.isNullOrBlank())
        return all
    }

    fun listEvents(
        accessToken: String,
        calendarId: String,
        syncToken: String? = null,
        timeMinIso: String? = null,
        timeMaxIso: String? = null,
    ): GoogleEventsListResponse {
        val encodedCalId = encodePathSegment(calendarId)
        val allItems = ArrayList<GoogleEventDto>()
        var pageToken: String? = null
        var finalSyncToken: String? = null
        do {
            val urlBuilder = "$baseUrl/calendars/$encodedCalId/events".toHttpUrl().newBuilder()
                .addQueryParameter("maxResults", "250")
                .addQueryParameter("showDeleted", "true")
            if (!syncToken.isNullOrBlank()) {
                urlBuilder.addQueryParameter("syncToken", syncToken)
            } else {
                urlBuilder.addQueryParameter("singleEvents", "false")
                if (!timeMinIso.isNullOrBlank()) urlBuilder.addQueryParameter("timeMin", timeMinIso)
                if (!timeMaxIso.isNullOrBlank()) urlBuilder.addQueryParameter("timeMax", timeMaxIso)
            }
            if (!pageToken.isNullOrBlank()) {
                urlBuilder.addQueryParameter("pageToken", pageToken)
            }
            val request = authorizedRequest(urlBuilder.build().toString(), accessToken).get().build()
            val body = executeOrThrow(request)
            val page = gson.fromJson(body, GoogleEventsListResponse::class.java)
            allItems.addAll(page.items.orEmpty())
            pageToken = page.nextPageToken
            if (!page.nextSyncToken.isNullOrBlank()) {
                finalSyncToken = page.nextSyncToken
            }
        } while (!pageToken.isNullOrBlank())
        return GoogleEventsListResponse(items = allItems, nextSyncToken = finalSyncToken)
    }

    fun insertEvent(
        accessToken: String,
        calendarId: String,
        eventDto: GoogleEventDto,
    ): GoogleEventDto {
        val encodedCalId = encodePathSegment(calendarId)
        val url = "$baseUrl/calendars/$encodedCalId/events"
        val json = gson.toJson(eventDto)
        val request = authorizedRequest(url, accessToken)
            .post(json.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        val body = executeOrThrow(request)
        return gson.fromJson(body, GoogleEventDto::class.java)
    }

    fun patchEvent(
        accessToken: String,
        calendarId: String,
        eventId: String,
        eventDto: GoogleEventDto,
    ): GoogleEventDto {
        val encodedCalId = encodePathSegment(calendarId)
        val encodedEventId = encodePathSegment(eventId)
        val url = "$baseUrl/calendars/$encodedCalId/events/$encodedEventId"
        val json = gson.toJson(eventDto)
        val request = authorizedRequest(url, accessToken)
            .patch(json.toRequestBody(JSON_MEDIA_TYPE))
            .build()
        val body = executeOrThrow(request)
        return gson.fromJson(body, GoogleEventDto::class.java)
    }

    fun deleteEvent(
        accessToken: String,
        calendarId: String,
        eventId: String,
    ) {
        val encodedCalId = encodePathSegment(calendarId)
        val encodedEventId = encodePathSegment(eventId)
        val url = "$baseUrl/calendars/$encodedCalId/events/$encodedEventId"
        val request = authorizedRequest(url, accessToken).delete().build()
        val (code, body) = transport.execute(request)
        val acceptable = code in HTTP_OK_MIN..HTTP_OK_MAX ||
            code == GoogleApiException.HTTP_NOT_FOUND ||
            code == GoogleApiException.HTTP_GONE
        if (!acceptable) {
            throw GoogleApiException(code, "Google delete failed ($code): $body")
        }
    }

    fun revokeToken(accessToken: String): Boolean {
        val form = FormBody.Builder().add("token", accessToken).build()
        val request = Request.Builder().url(revokeUrl).post(form).build()
        val (code, _) = transport.execute(request)
        return code in HTTP_OK_MIN..HTTP_OK_MAX
    }

    private fun authorizedRequest(url: String, accessToken: String): Request.Builder {
        return Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
    }

    private fun executeOrThrow(request: Request): String {
        val (code, body) = transport.execute(request)
        if (code in HTTP_OK_MIN..HTTP_OK_MAX) {
            return body
        }
        throw GoogleApiException(
            statusCode = code,
            message = "Google Calendar API HTTP $code: ${body.take(MAX_ERROR_SNIPPET)}"
        )
    }

    private fun encodePathSegment(value: String): String {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
    }

    companion object {
        private const val HTTP_OK_MIN = 200
        private const val HTTP_OK_MAX = 299
        private const val MAX_ERROR_SNIPPET = 280
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
