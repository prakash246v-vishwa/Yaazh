package org.fossify.calendar.tamil.engine

import android.util.LruCache
import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.calendar.tamil.models.DayObservance
import org.fossify.calendar.tamil.models.TamilDayInfo
import org.fossify.calendar.tamil.ui.YaazhOccasionArtworkRegistry
import org.joda.time.LocalDate

object TamilDayCache {
    private const val MAX_CACHE_ENTRIES = 420
    private val cache = LruCache<String, TamilDayInfo>(MAX_CACHE_ENTRIES)

    fun getOrCompute(
        date: LocalDate,
        city: CityLocation,
        extraObservancesProvider: (String) -> Pair<List<DayObservance>, String?> = {
            emptyList<DayObservance>() to null
        },
    ): TamilDayInfo {
        val dayCode = "%04d%02d%02d".format(date.year, date.monthOfYear, date.dayOfMonth)
        val key = "${dayCode}_${city.id}"
        cache.get(key)?.let { return it }

        val tamilDate = TamilDateCalculator.computeTamilDate(date, city)
        val panchangam = PanchangamCalculator.computePanchangam(date, city)
        val ruleObservances = VirathamRulesEngine.detectObservances(tamilDate, panchangam)
        val (dbObservances, muhurthamNote) = extraObservancesProvider(dayCode)

        val merged = (dbObservances + ruleObservances)
            .distinctBy { YaazhOccasionArtworkRegistry.canonicalKeyForDeduplication(it) }
        val info = TamilDayInfo(
            dayCode = dayCode,
            gregorianYear = date.year,
            gregorianMonth = date.monthOfYear,
            gregorianDay = date.dayOfMonth,
            tamilDate = tamilDate,
            panchangam = panchangam,
            observances = merged,
            isSubhaMuhurtham = muhurthamNote != null,
            muhurthamNote = muhurthamNote ?: ""
        )
        cache.put(key, info)
        return info
    }

    fun invalidateAll() {
        cache.evictAll()
    }
}
