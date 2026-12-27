package org.fossify.calendar.activities

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.fossify.calendar.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetUpcomingConfigureActivityTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun rowsAndSaveMeet48dpTargetsAndSaveUsesReadableInk() {
        val intent = Intent(context, WidgetUpcomingConfigureActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 987654)
        }
        ActivityScenario.launch(WidgetUpcomingConfigureActivity::class.java, intent).use { scenario ->
            scenario.onActivity { activity ->
                val scroll = findView(activity.window.decorView, ScrollView::class.java)
                assertNotNull(scroll)
                val root = scroll.getChildAt(0) as? LinearLayout
                assertNotNull(root)
                assertEquals(5, root.childCount)
                val minPx = (48 * activity.resources.displayMetrics.density).toInt()
                for (i in 1..3) {
                    val row = root.getChildAt(i) as? LinearLayout
                    assertNotNull(row)
                    assertTrue("Cycle row must have a 48dp minimum height", row!!.minimumHeight >= minPx)
                }
                val save = root.getChildAt(4) as? TextView
                assertNotNull(save)
                assertTrue("Save must have a 48dp minimum height", save!!.minimumHeight >= minPx)
                assertEquals(activity.getColor(R.color.yaazh_emerald_dark), save.currentTextColor)
            }
        }
    }

    private fun findView(root: View, cls: Class<*>): View? {
        if (cls.isInstance(root)) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                val child = findView(root.getChildAt(i), cls)
                if (child != null) return child
            }
        }
        return null
    }
}
