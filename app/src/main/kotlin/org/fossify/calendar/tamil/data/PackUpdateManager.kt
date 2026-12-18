package org.fossify.calendar.tamil.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.fossify.calendar.extensions.config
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
            val gson = Gson()
            val manifestJson = httpGet("$baseUrl/manifest.json")
                ?: return UpdateOutcome.SkippedOrFailed("Unable to reach update manifest")
            val remoteManifest = gson.fromJson(manifestJson, PackManifest::class.java)
                ?: return UpdateOutcome.SkippedOrFailed("Invalid manifest format")

            context.config.lastPackCheckTs = System.currentTimeMillis()
            if (remoteManifest.schemaVersion != 1) {
                return UpdateOutcome.SkippedOrFailed("Incompatible pack schema version")
            }
            if (remoteManifest.version == context.config.installedPackVersion) {
                return UpdateOutcome.AlreadyUpToDate
            }

            val festivalsJson = httpGet("$baseUrl/festivals_core.json")
                ?: return UpdateOutcome.SkippedOrFailed("Failed downloading festivals pack")
            val muhurthamJson = httpGet("$baseUrl/muhurtham.json")
                ?: return UpdateOutcome.SkippedOrFailed("Failed downloading muhurtham pack")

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
            UpdateOutcome.Updated(remoteManifest.version)
        } catch (e: Exception) {
            UpdateOutcome.SkippedOrFailed(e.message ?: "Network unavailable")
        }
    }

    private fun httpGet(urlString: String): String? {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            requestMethod = "GET"
        }
        return try {
            if (conn.responseCode in 200..299) {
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
