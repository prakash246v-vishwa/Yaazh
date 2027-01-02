@file:Suppress("MagicNumber")

package org.fossify.calendar.activities

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.MyWidgetUpcomingProvider
import org.fossify.calendar.tamil.ui.YaazhLabels
import org.fossify.commons.extensions.toast

/**
 * Per-widget configuration for the Upcoming Reminders widget.
 * Stores count / categories / background per widget id in dedicated prefs;
 * falls back to the app-global customization values when unset.
 */
class WidgetUpcomingConfigureActivity : SimpleActivity() {
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var selCount = 3
    private var selCategories = ""
    private var selBgMode = 0
    private lateinit var countValue: TextView
    private lateinit var categoriesValue: TextView
    private lateinit var bgValue: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        useDynamicTheme = false
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        widgetId = intent.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val prefs = widgetPrefs()
        selCount = prefs.getInt(KEY_COUNT + widgetId, config.widgetUpcomingCount)
        selCategories = prefs.getString(KEY_CATEGORIES + widgetId, config.widgetUpcomingCategories) ?: ""
        selBgMode = prefs.getInt(KEY_BG + widgetId, 0)

        val density = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                (20 * density).toInt(), (20 * density).toInt(),
                (20 * density).toInt(), (20 * density).toInt()
            )
            setBackgroundColor(getColor(R.color.yaazh_warm_cream))
        }
        root.addView(TextView(this).apply {
            text = YaazhLabels.pickCompact(
                this@WidgetUpcomingConfigureActivity,
                "வரவிருக்கும் நினைவூட்டல்கள்",
                "Upcoming Reminders Widget"
            )
            textSize = 18f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(getColor(R.color.yaazh_text_primary))
            setPadding(0, 0, 0, (12 * density).toInt())
        })
        countValue = addCycleRow(root, "நிகழ்வுகள் எண்ணிக்கை", "Number of Events") {
            selCount = selCount % 10 + 1
            countValue.text = selCount.toString()
        }
        categoriesValue = addCycleRow(root, "பிரிவுகள்", "Categories") {
            selCategories = when (selCategories) {
                "" -> "birthday,wedding_anniversary,anniversary"
                "birthday,wedding_anniversary,anniversary" -> "medical,appointment,meeting,work,travel,education"
                else -> ""
            }
            categoriesValue.text = categoryLabel()
        }
        bgValue = addCycleRow(root, "பின்னணி", "Glass Theme") {
            selBgMode = (selBgMode + 1) % 5
            bgValue.text = bgLabel()
        }
        countValue.text = selCount.toString()
        categoriesValue.text = categoryLabel()
        bgValue.text = bgLabel()

        root.addView(TextView(this).apply {
            text = YaazhLabels.pickCompact(this@WidgetUpcomingConfigureActivity, "சேமி", "Save")
            textSize = 16f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(getColor(R.color.yaazh_emerald_dark))
            background = androidx.core.content.ContextCompat.getDrawable(
                this@WidgetUpcomingConfigureActivity, R.drawable.bg_yaazh_gold_pill
            )
            setPadding(0, (12 * density).toInt(), 0, (12 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (20 * density).toInt() }
            minimumHeight = (48 * density).toInt()
            isFocusable = true
            setOnClickListener { saveConfig() }
        })

        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)
        setupEdgeToEdge(padTopSystem = listOf(scroll), padBottomSystem = listOf(scroll))
    }

    private fun addCycleRow(parent: LinearLayout, ta: String, en: String, onTap: () -> Unit): TextView {
        val density = resources.displayMetrics.density
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, (10 * density).toInt(), 0, (10 * density).toInt())
            minimumHeight = (48 * density).toInt()
            isFocusable = true
            setOnClickListener { onTap() }
        }
        row.addView(TextView(this).apply {
            text = YaazhLabels.pickCompact(this@WidgetUpcomingConfigureActivity, ta, en)
            textSize = 14f
            setTextColor(getColor(R.color.yaazh_text_primary))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val valueView = TextView(this).apply {
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(getColor(R.color.yaazh_text_gold))
        }
        row.addView(valueView)
        parent.addView(row)
        return valueView
    }

    private fun categoryLabel(): String = when (selCategories) {
        "birthday,wedding_anniversary,anniversary" ->
            YaazhLabels.pickCompact(this, "பிறந்தநாள் & ஆண்டுவிழா", "Birthdays & Anniversaries")
        "medical,appointment,meeting,work,travel,education" ->
            YaazhLabels.pickCompact(this, "சந்திப்பு & வேலை", "Appointments & Work")
        else -> YaazhLabels.pickCompact(this, "அனைத்தும்", "All")
    }

    private fun bgLabel(): String = when (selBgMode) {
        1 -> YaazhLabels.pickCompact(this, "பனிக்கண்ணாடி", "Frosted Glass")
        2 -> YaazhLabels.pickCompact(this, "மரகதக் கண்ணாடி", "Emerald Glass")
        3 -> YaazhLabels.pickCompact(this, "புகைக் கண்ணாடி", "Smoked Glass")
        4 -> YaazhLabels.pickCompact(this, "கிரீம் அட்டை", "Warm Cream")
        else -> YaazhLabels.pickCompact(this, "இயல்பு (Glass)", "App Default (Glass)")
    }

    private fun widgetPrefs() = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

    private fun saveConfig() {
        widgetPrefs().edit()
            .putInt(KEY_COUNT + widgetId, selCount)
            .putString(KEY_CATEGORIES + widgetId, selCategories)
            .putInt(KEY_BG + widgetId, selBgMode)
            .apply()

        val manager = AppWidgetManager.getInstance(this)
        val ids = intArrayOf(widgetId)
        Intent(this, MyWidgetUpcomingProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            sendBroadcast(this)
        }
        val component = ComponentName(this, MyWidgetUpcomingProvider::class.java)
        manager.getAppWidgetIds(component)

        Intent().apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            setResult(Activity.RESULT_OK, this)
        }
        toast(R.string.yaazh_customization_saved)
        finish()
    }

    companion object {
        const val PREFS_NAME = "yaazh_widget_upcoming"
        const val KEY_COUNT = "count_"
        const val KEY_CATEGORIES = "categories_"
        const val KEY_BG = "bg_"
    }
}
