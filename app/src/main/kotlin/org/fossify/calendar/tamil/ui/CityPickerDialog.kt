package org.fossify.calendar.tamil.ui

import android.app.Activity
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.tamil.data.CityRepository
import org.fossify.calendar.tamil.engine.TamilDayCache
import org.fossify.calendar.tamil.models.CityLocation
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.models.RadioItem

object CityPickerDialog {
    fun show(activity: Activity, onSelected: (CityLocation) -> Unit) {
        val cities = CityRepository.getCities(activity)
        val selectedId = activity.config.panchangamCityId
        var checkedIndex = 0
        val items = ArrayList<RadioItem>(cities.size)
        cities.forEachIndexed { index, city ->
            if (city.id == selectedId) checkedIndex = index
            items.add(
                RadioItem(
                    id = index,
                    title = "${city.nameTa} (${city.nameEn}) — ${city.region}",
                    value = city.id
                )
            )
        }

        RadioGroupDialog(
            activity = activity,
            items = items,
            checkedItemId = checkedIndex,
            titleId = R.string.yaazh_panchangam_city
        ) { chosen ->
            val cityId = chosen as? String ?: return@RadioGroupDialog
            activity.config.panchangamCityId = cityId
            TamilDayCache.invalidateAll()
            val city = cities.firstOrNull { it.id == cityId } ?: CityRepository.DEFAULT_CHENNAI
            onSelected(city)
        }
    }
}
