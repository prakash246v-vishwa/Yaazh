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
    private const val KEY_ICON_NAME_PREFIX = "icon_title_name_"
    private const val KEY_CAT_ICON_PREFIX = "icon_cat_"
    private const val KEY_CAT_NAME_PREFIX = "icon_cat_name_"
    private const val KEY_CUSTOM_TYPES = "custom_event_types"
    private const val CUSTOM_TYPES_SEPARATOR = "|"

    fun saveIconForCategory(context: Context, typeId: String, iconRes: Int) {
        if (typeId.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        val entryName = resolveEntryName(context, iconRes)
        if (iconRes == 0 || entryName.isBlank()) {
            prefs.remove(KEY_CAT_ICON_PREFIX + typeId).remove(KEY_CAT_NAME_PREFIX + typeId)
        } else {
            prefs.putInt(KEY_CAT_ICON_PREFIX + typeId, iconRes)
                .putString(KEY_CAT_NAME_PREFIX + typeId, entryName)
        }
        prefs.apply()
    }

    fun iconForCategory(context: Context, typeId: String): Int {
        if (typeId.isBlank()) return 0
        return resolveSafeResId(context, KEY_CAT_NAME_PREFIX + typeId, KEY_CAT_ICON_PREFIX + typeId)
    }

    fun saveIconForTitle(context: Context, title: String, iconRes: Int) {
        if (title.isBlank() || iconRes == 0) return
        val entryName = resolveEntryName(context, iconRes)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putInt(KEY_ICON_PREFIX + title, iconRes)
        if (entryName.isNotBlank()) {
            prefs.putString(KEY_ICON_NAME_PREFIX + title, entryName)
        }
        prefs.apply()
    }

    fun iconForTitle(context: Context, title: String): Int {
        if (title.isBlank()) return 0
        return resolveSafeResId(context, KEY_ICON_NAME_PREFIX + title, KEY_ICON_PREFIX + title)
    }

    private fun resolveEntryName(context: Context, resId: Int): String {
        if (resId == 0) return ""
        return runCatching {
            if (context.resources.getResourceTypeName(resId) == "drawable") {
                context.resources.getResourceEntryName(resId)
            } else {
                ""
            }
        }.getOrDefault("")
    }

    @Suppress("DiscouragedApi")
    private fun resolveSafeResId(context: Context, nameKey: String, legacyIntKey: String): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedName = prefs.getString(nameKey, "").orEmpty()
        if (savedName.isNotBlank()) {
            val byName = context.resources.getIdentifier(savedName, "drawable", context.packageName)
            if (byName != 0) return byName
        }
        val legacyId = prefs.getInt(legacyIntKey, 0)
        if (legacyId == 0) return 0
        val valid = runCatching {
            context.resources.getResourceTypeName(legacyId) == "drawable"
        }.getOrDefault(false)
        if (valid) return legacyId
        // Purge corrupt integer R.drawable ID carried over from an older APK version.
        prefs.edit().remove(legacyIntKey).apply()
        return 0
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
