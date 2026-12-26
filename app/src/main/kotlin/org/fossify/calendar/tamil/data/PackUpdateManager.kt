package org.fossify.calendar.tamil.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.reflect.TypeToken
import org.fossify.calendar.extensions.config
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Optional, offline-first HTTPS pack updater.
 * Core calendar, Panchangam, festivals, and Viratham never require network access.
 */
object PackUpdateManager {
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val HTTP_OK_MIN = 200
    private const val HTTP_OK_MAX = 299
    private const val SUPPORTED_SCHEMA_VERSION = 1
    private const val DEFAULT_BASE_URL =
        "https://raw.githubusercontent.com/prakash246v-vishwa/Yaazh/main/app/src/main/assets/tamil"

    sealed class UpdateOutcome {
        data class Updated(val version: String) : UpdateOutcome()
        data object AlreadyUpToDate : UpdateOutcome()
        data class SkippedOrFailed(val reason: String) : UpdateOutcome()
    }

    fun checkAndApplyOptionalUpdate(
        context: Context,
        baseUrl: String = DEFAULT_BASE_URL,
        forceManual: Boolean = false,
    ): UpdateOutcome {
        if (!forceManual && !context.config.onlineUpdatesEnabled) {
            return UpdateOutcome.SkippedOrFailed("Optional online updates are disabled")
        }

        return try {
            performUpdateCheck(context, baseUrl)
        } catch (e: IOException) {
            UpdateOutcome.SkippedOrFailed(e.message ?: "Network unavailable")
        } catch (e: JsonParseException) {
            UpdateOutcome.SkippedOrFailed(e.message ?: "Invalid pack data")
        }
    }

    private fun performUpdateCheck(context: Context, baseUrl: String): UpdateOutcome {
        val gson = Gson()
        val manifestJson = httpGet("$baseUrl/manifest.json")
        val remoteManifest = manifestJson?.let { gson.fromJson(it, PackManifest::class.java) }
        if (remoteManifest != null) {
            context.config.lastPackCheckTs = System.currentTimeMillis()
        }

        return when {
            manifestJson == null -> UpdateOutcome.SkippedOrFailed("Unable to reach update manifest")
            remoteManifest == null -> UpdateOutcome.SkippedOrFailed("Invalid manifest format")
            remoteManifest.schemaVersion != SUPPORTED_SCHEMA_VERSION ->
                UpdateOutcome.SkippedOrFailed("Incompatible pack schema version")
            remoteManifest.version == context.config.installedPackVersion -> UpdateOutcome.AlreadyUpToDate
            else -> downloadAndApplyPacks(context, baseUrl, remoteManifest, gson)
        }
    }

    private fun downloadAndApplyPacks(
        context: Context,
        baseUrl: String,
        remoteManifest: PackManifest,
        gson: Gson,
    ): UpdateOutcome {
        val festivalsJson = httpGet("$baseUrl/festivals_core.json")
        val muhurthamJson = httpGet("$baseUrl/muhurtham.json")
        if (festivalsJson == null || muhurthamJson == null) {
            return UpdateOutcome.SkippedOrFailed("Failed downloading pack files")
        }

        if (sha256Hex(festivalsJson) != remoteManifest.festivalsSha256 ||
            sha256Hex(muhurthamJson) != remoteManifest.muhurthamSha256
        ) {
            return UpdateOutcome.SkippedOrFailed("Checksum verification failed")
        }

        val festType = object : TypeToken<List<FestivalEntity>>() {}.type
        val muhType = object : TypeToken<List<MuhurthamEntity>>() {}.type
        val festivals = gson.fromJson<List<FestivalEntity>>(festivalsJson, festType) ?: emptyList()
        val muhurthams = gson.fromJson<List<MuhurthamEntity>>(muhurthamJson, muhType) ?: emptyList()

        TamilPackRepository(context).applyVerifiedOnlinePack(
            version = remoteManifest.version,
            sha256 = remoteManifest.festivalsSha256,
            festivals = festivals,
            muhurthams = muhurthams
        )
        return UpdateOutcome.Updated(remoteManifest.version)
    }

    private fun httpGet(urlString: String): String? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            requestMethod = "GET"
        }
        return try {
            if (conn.responseCode in HTTP_OK_MIN..HTTP_OK_MAX) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun sha256Hex(content: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(content.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
