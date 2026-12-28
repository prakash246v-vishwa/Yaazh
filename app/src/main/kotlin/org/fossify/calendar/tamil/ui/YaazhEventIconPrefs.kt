package org.fossify.calendar.tamil.ui

import android.content.Context

/**
 * Persists user-chosen event category icons and custom event-type names.
 * Keyed by exact event title so lists can resolve the same icon consistently.
 * No event data is stored here — titles/categories only.
 */
object YaazhEventIconPrefs {
    private const val PREFS_NAME = "yaazh_event_categories"
    private const val KEY_ICON_PREFIX = "icon_title_"
    private const val KEY_CAT_ICON_PREFIX = "icon_cat_"
    private const val KEY_CUSTOM_TYPES = "custom_event_types"
    private const val CUSTOM_TYPES_SEPARATOR = "|"

    fun saveIconForCategory(context: Context, typeId: String, iconRes: Int) {
        if (typeId.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_CAT_ICON_PREFIX + typeId, iconRes)
            .apply()
    }

    fun iconForCategory(context: Context, typeId: String): Int {
        if (typeId.isBlank()) return 0
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_CAT_ICON_PREFIX + typeId, 0)
    }

    fun saveIconForTitle(context: Context, title: String, iconRes: Int) {
        if (title.isBlank() || iconRes == 0) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_ICON_PREFIX + title, iconRes)
            .apply()
    }

    fun iconForTitle(context: Context, title: String): Int {
        if (title.isBlank()) return 0
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_ICON_PREFIX + title, 0)
    }

    fun customTypes(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_TYPES, "")
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(CUSTOM_TYPES_SEPARATOR).filter { it.isNotBlank() }
    }

    fun saveCustomType(context: Context, name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val existing = customTypes(context)
        if (existing.contains(trimmed)) return
        val updated = (existing + trimmed).joinToString(CUSTOM_TYPES_SEPARATOR)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_TYPES, updated)
            .apply()
    }
}
