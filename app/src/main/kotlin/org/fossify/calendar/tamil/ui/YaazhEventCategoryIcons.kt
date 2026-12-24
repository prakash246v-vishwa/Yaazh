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
        "birthday" to R.drawable.ic_yaazh_birthday_cake,
        "wedding_anniversary" to R.drawable.ic_yaazh_wedding_rings,
        "anniversary" to R.drawable.ic_yaazh_anniversary_gift,
        "wedding" to R.drawable.ic_yaazh_wedding_couple,
        "engagement" to R.drawable.ic_yaazh_engagement_ring,
        "memorial" to R.drawable.ic_heritage_lamp,
        "housewarming" to R.drawable.ic_yaazh_house,
        "medical" to R.drawable.ic_yaazh_medical,
        "temple_visit" to R.drawable.ic_yaazh_temple,
        "family" to R.drawable.ic_yaazh_family,
        "personal" to R.drawable.ic_yaazh_personal,
        "meeting" to R.drawable.ic_yaazh_meeting,
        "appointment" to R.drawable.ic_yaazh_appointment,
        "travel" to R.drawable.ic_yaazh_travel,
        "education" to R.drawable.ic_yaazh_education,
        "work" to R.drawable.ic_yaazh_work,
        "other" to R.drawable.ic_yaazh_other_event,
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
