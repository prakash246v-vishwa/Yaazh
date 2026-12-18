package org.fossify.calendar.tamil.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.models.CityLocation

object CityRepository {
    private const val CITIES_ASSET_PATH = "tamil/cities.json"
    private val gson = Gson()
    private val listType = object : TypeToken<List<CityLocation>>() {}.type

    @Volatile
    private var cachedCities: List<CityLocation>? = null

    val DEFAULT_CHENNAI = CityLocation(
        id = "chennai",
        nameTa = "சென்னை",
        nameEn = "Chennai",
        region = "Tamil Nadu, India",
        latitude = 13.0827,
        longitude = 80.2707,
        timeZoneId = "Asia/Kolkata"
    )

    fun getCities(context: Context): List<CityLocation> {
        cachedCities?.let { return it }
        return synchronized(this) {
            cachedCities ?: loadFromAssets(context).also { cachedCities = it }
        }
    }

    fun getSelectedCity(context: Context): CityLocation {
        val cityId = context.config.panchangamCityId
        return getCities(context).firstOrNull { it.id == cityId } ?: DEFAULT_CHENNAI
    }

    private fun loadFromAssets(context: Context): List<CityLocation> {
        return try {
            context.assets.open(CITIES_ASSET_PATH).bufferedReader().use { reader ->
                gson.fromJson<List<CityLocation>>(reader, listType) ?: listOf(DEFAULT_CHENNAI)
            }
        } catch (_: Exception) {
            listOf(DEFAULT_CHENNAI)
        }
    }
}
