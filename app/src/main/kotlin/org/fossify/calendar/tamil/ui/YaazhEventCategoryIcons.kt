package org.fossify.calendar.tamil.ui

import org.fossify.calendar.R

/**
 * Central category -> artwork mapping for personal events.
 * Used consistently by the event form, monthly cells, Day View,
 * month personal section, Reminder Manager and widgets.
 * Returns 0 for unknown/legacy types so callers can fall back to
 * the per-title saved icon or the occasion registry.
 */
object YaazhEventCategoryIcons {

    private val TYPE_ICONS = mapOf(
        "birthday" to R.drawable.ic_occ_childrens_day,
        "wedding_anniversary" to R.drawable.ic_occ_valentines_day,
        "anniversary" to R.drawable.ic_occ_friendship_day,
        "wedding" to R.drawable.ic_heritage_kalash,
        "engagement" to R.drawable.ic_occ_raksha_bandhan,
        "memorial" to R.drawable.ic_heritage_lamp,
        "housewarming" to R.drawable.ic_heritage_lotus,
        "medical" to R.drawable.ic_event_available_vector,
        "temple_visit" to R.drawable.art_yaazh_night_temple,
        "family" to R.drawable.ic_people_outline_vector,
        "personal" to R.drawable.ic_yaazh_harp_vector,
        "meeting" to R.drawable.ic_event_available_vector,
        "appointment" to R.drawable.ic_clock_outline_vector,
        "travel" to R.drawable.ic_globe_vector,
        "education" to R.drawable.ic_occ_teachers_day,
        "work" to R.drawable.ic_work_outline_vector,
        "other" to R.drawable.ic_category_outline_vector,
        "custom" to R.drawable.ic_heritage_peacock
    )

    fun iconResForType(typeId: String): Int = TYPE_ICONS[typeId] ?: 0

    fun isStructuredType(typeId: String): Boolean = typeId in STRUCTURED_TYPES

    fun requiresPersonName(typeId: String): Boolean = typeId in PERSON_REQUIRED_TYPES

    private val STRUCTURED_TYPES = setOf(
        "birthday",
        "wedding_anniversary",
        "wedding",
        "engagement",
        "memorial",
        "housewarming",
        "medical",
        "temple_visit"
    )

    private val PERSON_REQUIRED_TYPES = setOf(
        "birthday",
        "wedding_anniversary",
        "wedding",
        "engagement",
        "memorial",
        "housewarming",
        "medical",
        "temple_visit"
    )
}
