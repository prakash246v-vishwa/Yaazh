package org.fossify.calendar.tamil.ui

import android.content.Context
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

    private val TYPE_LABELS = mapOf(
        "birthday" to ("பிறந்தநாள்" to "Birthday"),
        "wedding_anniversary" to ("திருமண நாள்" to "Wedding Anniversary"),
        "anniversary" to ("ஆண்டுவிழா" to "Anniversary"),
        "wedding" to ("திருமணம்" to "Wedding"),
        "engagement" to ("நிச்சயதார்த்தம்" to "Engagement"),
        "memorial" to ("நினைவு நாள்" to "Memorial"),
        "housewarming" to ("கிரகப்பிரவேசம்" to "Housewarming"),
        "medical" to ("மருத்துவம்" to "Medical"),
        "temple_visit" to ("கோவில் தரிசனம்" to "Temple Visit"),
        "family" to ("குடும்ப நிகழ்வு" to "Family Event"),
        "personal" to ("தனிப்பட்ட நிகழ்வு" to "Personal Event"),
        "meeting" to ("கூட்டம்" to "Meeting"),
        "appointment" to ("சந்திப்பு" to "Appointment"),
        "travel" to ("பயணம்" to "Travel"),
        "education" to ("கல்வி" to "Education"),
        "work" to ("வேலை" to "Work"),
        "other" to ("பொது நிகழ்வு" to "General Event"),
        "custom" to ("தனிப்பயன்" to "Custom")
    )

    fun iconResForType(typeId: String): Int = TYPE_ICONS[typeId] ?: 0

    fun contentDescriptionForType(context: Context, typeId: String): String {
        val labels = TYPE_LABELS[typeId] ?: return YaazhLabels.pickCompact(context, "நிகழ்வு", "Event")
        return YaazhLabels.pickCompact(context, labels.first, labels.second)
    }

    /** Notification-compatible small icon (same artwork; Android falls back to app icon for large icons). */
    fun notificationIconResForType(typeId: String): Int = iconResForType(typeId)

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
