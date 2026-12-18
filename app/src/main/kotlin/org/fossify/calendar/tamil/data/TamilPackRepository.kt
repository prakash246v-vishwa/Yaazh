package org.fossify.calendar.tamil.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.engine.TamilDayCache
import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.calendar.tamil.models.DayObservance
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.models.TamilDayInfo
import org.fossify.calendar.tamil.models.VirathamType
import org.joda.time.LocalDate

data class PackManifest(
    val packId: String,
    val version: String,
    val schemaVersion: Int,
    val festivalsSha256: String,
    val muhurthamSha256: String,
)

class TamilPackRepository(private val context: Context) {
    private val db = YaazhDatabase.getInstance(context)
    private val festivalDao = db.festivalDao()
    private val muhurthamDao = db.muhurthamDao()
    private val reminderDao = db.virathamReminderDao()
    private val packStateDao = db.packStateDao()
    private val gson = Gson()

    fun ensureSeeded() {
        val manifest = loadManifest()
        val currentState = packStateDao.getState(BUNDLED_PACK_ID)
        val isBundledNewer = currentState == null ||
            (currentState.source == SOURCE_BUNDLED && currentState.version != manifest.version)

        if (isBundledNewer || festivalDao.count() == 0) {
            val festType = object : TypeToken<List<FestivalEntity>>() {}.type
            val muhType = object : TypeToken<List<MuhurthamEntity>>() {}.type
            val festivals = readAssetJson<List<FestivalEntity>>("tamil/festivals_core.json", festType) ?: emptyList()
            val muhurthams = readAssetJson<List<MuhurthamEntity>>("tamil/muhurtham.json", muhType) ?: emptyList()
            db.runInTransaction {
                festivalDao.clearAll()
                festivalDao.insertAll(festivals)
                muhurthamDao.clearAll()
                muhurthamDao.insertAll(muhurthams)
                packStateDao.upsert(
                    PackStateEntity(
                        packId = BUNDLED_PACK_ID,
                        version = manifest.version,
                        sha256 = manifest.festivalsSha256,
                        source = SOURCE_BUNDLED,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            if (reminderDao.getAll().isEmpty()) {
                reminderDao.insertAll(DEFAULT_VIRATHAM_REMINDERS)
            }
            context.config.installedPackVersion = manifest.version
            TamilDayCache.invalidateAll()
        }
    }

    fun getDayInfo(date: LocalDate, city: CityLocation = CityRepository.getSelectedCity(context)): TamilDayInfo {
        ensureSeeded()
        return TamilDayCache.getOrCompute(date, city) { dayCode ->
            val festivals = festivalDao.getByDateCode(dayCode).map { it.toObservance() }
            val muhurtham = muhurthamDao.getByDateCode(dayCode)
            val note = muhurtham?.let { "${it.noteTa} (${it.noteEn})" }
            festivals to note
        }
    }

    fun getMonthDayMap(
        year: Int,
        month: Int,
        city: CityLocation = CityRepository.getSelectedCity(context),
    ): Map<String, TamilDayInfo> {
        ensureSeeded()
        val firstDay = LocalDate(year, month, 1)
        val maxDay = firstDay.dayOfMonth().maximumValue
        val map = LinkedHashMap<String, TamilDayInfo>(maxDay)
        for (d in 1..maxDay) {
            val ld = LocalDate(year, month, d)
            val info = getDayInfo(ld, city)
            map[info.dayCode] = info
        }
        return map
    }

    fun getFestivalsForYear(year: Int): List<FestivalEntity> {
        ensureSeeded()
        return festivalDao.getByYear(year)
    }

    fun getFestivalsForMonth(year: Int, month: Int): List<FestivalEntity> {
        ensureSeeded()
        val prefix = "%04d%02d%%".format(year, month)
        return festivalDao.getByMonthPrefix(prefix)
    }

    fun getMuhurthamsForYear(year: Int): List<MuhurthamEntity> {
        ensureSeeded()
        return muhurthamDao.getByYear(year)
    }

    fun applyVerifiedOnlinePack(
        version: String,
        sha256: String,
        festivals: List<FestivalEntity>,
        muhurthams: List<MuhurthamEntity>,
    ) {
        db.runInTransaction {
            festivalDao.clearAll()
            festivalDao.insertAll(festivals)
            muhurthamDao.clearAll()
            muhurthamDao.insertAll(muhurthams)
            packStateDao.upsert(
                PackStateEntity(
                    packId = BUNDLED_PACK_ID,
                    version = version,
                    sha256 = sha256,
                    source = SOURCE_ONLINE,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        context.config.installedPackVersion = version
        TamilDayCache.invalidateAll()
    }

    private fun loadManifest(): PackManifest {
        return context.assets.open("tamil/manifest.json").bufferedReader().use {
            gson.fromJson(it, PackManifest::class.java)
        }
    }

    private fun <T> readAssetJson(path: String, type: java.lang.reflect.Type): T? {
        return context.assets.open(path).bufferedReader().use { gson.fromJson(it, type) }
    }

    private fun FestivalEntity.toObservance(): DayObservance {
        val cat = when (category) {
            "GOVT_HOLIDAY" -> ObservanceCategory.GOVT_HOLIDAY
            "VIRATHAM" -> ObservanceCategory.VIRATHAM
            else -> ObservanceCategory.FESTIVAL
        }
        return DayObservance(
            id = id,
            title = BilingualText(titleTa, titleEn),
            description = BilingualText(descriptionTa, descriptionEn),
            category = cat,
            isGovtHoliday = isGovtHoliday
        )
    }

    companion object {
        const val BUNDLED_PACK_ID = "yaazh_core_pack"
        const val SOURCE_BUNDLED = "bundled"
        const val SOURCE_ONLINE = "online_updated"

        private val DEFAULT_VIRATHAM_REMINDERS = listOf(
            VirathamReminderEntity(
                VirathamType.AMAVASAI.key,
                enabled = false,
                hour = 6,
                minute = 0,
                eveReminder = true
            ),
            VirathamReminderEntity(
                VirathamType.POURNAMI.key,
                enabled = false,
                hour = 6,
                minute = 0,
                eveReminder = false
            ),
            VirathamReminderEntity(
                VirathamType.EKADASHI.key,
                enabled = false,
                hour = 6,
                minute = 0,
                eveReminder = true
            ),
            VirathamReminderEntity(
                VirathamType.PRADOSHAM.key,
                enabled = false,
                hour = 16,
                minute = 30,
                eveReminder = false
            ),
            VirathamReminderEntity(
                VirathamType.SANKATAHARA_CHATURTHI.key,
                enabled = false,
                hour = 17,
                minute = 0,
                eveReminder = false
            ),
            VirathamReminderEntity(VirathamType.SASHTI.key, enabled = false, hour = 6, minute = 0, eveReminder = false),
            VirathamReminderEntity(
                VirathamType.KRITHIGAI.key,
                enabled = false,
                hour = 6,
                minute = 0,
                eveReminder = false
            )
        )
    }
}
