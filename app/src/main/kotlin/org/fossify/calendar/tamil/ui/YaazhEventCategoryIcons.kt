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
        "birthday" to R.drawable.ic_yaazh2_birthday,
        "wedding_anniversary" to R.drawable.ic_yaazh2_wedding_anniversary,
        "anniversary" to R.drawable.ic_yaazh2_anniversary,
        "wedding" to R.drawable.ic_yaazh2_wedding,
        "engagement" to R.drawable.ic_yaazh2_engagement,
        "memorial" to R.drawable.ic_yaazh2_memorial,
        "housewarming" to R.drawable.ic_yaazh2_housewarming,
        "medical" to R.drawable.ic_yaazh2_medical,
        "temple_visit" to R.drawable.ic_yaazh2_temple_visit,
        "family" to R.drawable.ic_yaazh2_family,
        "personal" to R.drawable.ic_yaazh2_personal,
        "meeting" to R.drawable.ic_yaazh2_meeting,
        "appointment" to R.drawable.ic_yaazh2_appointment,
        "travel" to R.drawable.ic_yaazh2_travel,
        "education" to R.drawable.ic_yaazh2_education,
        "work" to R.drawable.ic_yaazh2_work,
        "other" to R.drawable.ic_yaazh2_other,
        "custom" to R.drawable.ic_yaazh2_custom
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

    fun allCategoryTypes(): List<Pair<String, Int>> = TYPE_ICONS.entries.map { it.key to it.value }

    fun allAvailableIcons(): List<Int> = TYPE_ICONS.values.toList() + listOf(
        R.drawable.art_yaazh_bell,
        R.drawable.art_yaazh_sun,
        R.drawable.art_yaazh_peacock,
        R.drawable.art_yaazh_crest
    )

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
