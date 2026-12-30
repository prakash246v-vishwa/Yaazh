package org.fossify.calendar.buddy

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.fossify.calendar.R
import org.fossify.calendar.activities.MainActivity
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsDB
import org.fossify.calendar.helpers.YEAR
import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.ui.YaazhCrashLogger
import org.fossify.calendar.tamil.ui.YaazhEventCustomAlerts
import org.fossify.calendar.tamil.ui.YaazhEventIconPrefs
import org.joda.time.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class ReminderAndBuddyVerificationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val insertedIds = mutableListOf<Long>()

    @After
    fun cleanUp() {
        if (insertedIds.isNotEmpty()) {
            runCatching { context.eventsDB.deleteEvents(insertedIds) }
            insertedIds.clear()
        }
    }

    private fun insertEvent(event: Event): Long {
        val id = context.eventsDB.insertOrUpdate(event)
        insertedIds.add(id)
        return id
    }

    private fun epochSec(date: LocalDate, hour: Int = 10): Long {
        return date.toDateTimeAtStartOfDay().withHourOfDay(hour).millis / 1000
    }

    private fun saveWindowBitmap(rootView: View, name: String) {
        val dir = File(context.filesDir, "buddy_shots").apply { mkdirs() }
        val w = rootView.width.coerceAtLeast(1)
        val h = rootView.height.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        rootView.draw(Canvas(bmp))
        FileOutputStream(File(dir, name)).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bmp.recycle()
    }

    @Test
    fun remindersTabHandlesRealEventsAcrossAllFilterTabsWithoutCrashing() {
        context.config.onboardingCompleted = true
        val today = LocalDate.now()
        insertEvent(
            Event(
                id = null,
                startTS = epochSec(today.plusDays(2)),
                endTS = epochSec(today.plusDays(2)) + 3600,
                title = "Murali Birthday",
                yaazhEventType = "birthday",
                personName = "Murali",
                repeatInterval = YEAR,
                flags = 1,
                reminder1Minutes = 15
            )
        )
        insertEvent(
            Event(
                id = null,
                startTS = epochSec(today.plusDays(5), 16),
                endTS = epochSec(today.plusDays(5), 17),
                title = "Temple Lamp Lighting",
                yaazhEventType = "family_occasion",
                reminder1Minutes = 30
            )
        )
        insertEvent(
            Event(
                id = null,
                startTS = epochSec(today.minusDays(2), 9),
                endTS = epochSec(today.minusDays(2), 10),
                title = "Completed Errand",
                yaazhEventType = "personal_reminder"
            )
        )

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.openRemindersTab()
            }
            Thread.sleep(1500)
            val tabIds = listOf(
                R.id.reminders_tab_upcoming,
                R.id.reminders_tab_completed,
                R.id.reminders_tab_snoozed,
                R.id.reminders_tab_viratham,
                R.id.reminders_tab_personal
            )
            tabIds.forEach { id ->
                scenario.onActivity { activity ->
                    assertFalse(activity.isFinishing)
                    activity.findViewById<View>(id)?.performClick()
                }
                Thread.sleep(700)
            }
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
                val recycler = activity.findViewById<View>(R.id.reminders_recycler)
                assertNotNull(recycler)
                saveWindowBitmap(activity.window.decorView, "reminders_with_real_events.png")
            }
        }
    }

    @Test
    fun staleEventIconPrefsAndMultiFrameBuddiesWorkSafely() {
        val prefs = context.getSharedPreferences("yaazh_event_categories", Context.MODE_PRIVATE)
        prefs.edit().putInt("icon_title_StaleCrashTest", 0x7fff9999).commit()
        assertEquals(0, YaazhEventIconPrefs.iconForTitle(context, "StaleCrashTest"))

        prefs.edit().putInt("icon_title_WrongTypeTest", R.string.app_name).commit()
        assertEquals(0, YaazhEventIconPrefs.iconForTitle(context, "WrongTypeTest"))

        YaazhEventIconPrefs.saveIconForTitle(context, "ValidIconTest", R.drawable.art_yaazh_bell)
        assertEquals(R.drawable.art_yaazh_bell, YaazhEventIconPrefs.iconForTitle(context, "ValidIconTest"))

        val aqua = BuddyCatalog.builtInBuddies.first { it.id == "aqua_girl" }
        val aquaFrames = BuddyArtworkEngine.loadBuddyStageFrames(context, aqua, 240)
        assertNotNull(aquaFrames.walk1)
        assertNotNull(aquaFrames.walk2)
        assertNotNull(aquaFrames.stand)
        assertNotNull(aquaFrames.happy)

        BuddyStorage.setBuddyOutfitId(context, "aqua_girl", "a_pattu")
        val aquaSaree = BuddyArtworkEngine.loadBuddyStageFrames(context, aqua, 240)
        assertNotNull(aquaSaree.walk1)
        assertNotNull(aquaSaree.walk2)
        assertNotNull(aquaSaree.stand)
        assertNotNull(aquaSaree.offerProp)
        assertNotNull(aquaSaree.happy)
        assertEquals(4, aquaSaree.walkFrames.size)

        val murugar = BuddyCatalog.builtInBuddies.first { it.id == "murugar" }
        val murugarFrames = BuddyArtworkEngine.loadBuddyStageFrames(context, murugar, 240)
        assertNotNull(murugarFrames.offerProp)
        assertEquals(4, murugarFrames.walkFrames.size)

        YaazhEventCustomAlerts.saveAlerts(
            context,
            8888L,
            "imp_8888",
            listOf(-86400L, -3600L, 0L, 28800L)
        )
        val loadedAlerts = YaazhEventCustomAlerts.getAlertOffsetsSec(
            context,
            Event(id = 8888L, importId = "imp_8888")
        )
        assertEquals(4, loadedAlerts.size)
        YaazhEventCustomAlerts.deleteAlerts(context, 8888L, "imp_8888")

        val kavin = BuddyCatalog.builtInBuddies.first { it.id == "kavin" }
        val kavinFrames = BuddyArtworkEngine.loadBuddyStageFrames(context, kavin, 240)
        assertNotNull(kavinFrames.walk1)
        assertNotNull(kavinFrames.walk2)
        assertNotNull(kavinFrames.stand)
        assertNotNull(kavinFrames.happy)

        BuddyStorage.setBuddySpeedPercent(context, 42)
        assertEquals(42, BuddyStorage.buddySpeedPercent(context))
        BuddyStorage.setBuddySpeedPercent(context, 5)
        assertEquals(30, BuddyStorage.buddySpeedPercent(context))
        val tmpRem = BuddyReminderItem(
            id = "test_del_rem",
            titleTa = "Test",
            titleEn = "Test",
            messageTa = "Hi",
            messageEn = "Hi",
            hour = 9,
            minute = 0
        )
        BuddyStorage.saveReminders(context, BuddyStorage.allReminders(context) + tmpRem)
        assertTrue(BuddyStorage.allReminders(context).any { it.id == "test_del_rem" })
        BuddyStorage.deleteReminder(context, "test_del_rem")
        assertFalse(BuddyStorage.allReminders(context).any { it.id == "test_del_rem" })
    }

    @Test
    fun pocketBuddyStudioRendersAllFourTabsAndPersistsCustomItems() {
        val customCharm = CharmItem(
            id = "test_custom_charm",
            nameTa = "என் யாழ்",
            nameEn = "My Yaazh",
            theme = CharmTheme.CUSTOM,
            sound = CharmSound.BELL,
            quoteTa = "நம்பிக்கை",
            quoteEn = "Faith & Focus",
            accentColor = 0xFFD4A23E.toInt(),
            isCustom = true
        )
        BuddyStorage.saveCustomCharm(context, customCharm)
        assertTrue(BuddyStorage.allCharms(context).any { it.id == "test_custom_charm" })

        val customBuddy = BuddyProfile(
            id = "test_custom_buddy",
            nameTa = "என் பட்டி",
            nameEn = "My Buddy",
            taglineTa = "தனிப்பயன்",
            taglineEn = "Custom",
            motionStyle = BuddyMotionStyle.WALK_HOP,
            auraStyle = BuddyAuraStyle.GOLDEN_STARS,
            isSpriteSheet2x2 = true,
            mirrorWalk2 = true,
            accentColor = 0xFF0A4D3C.toInt(),
            defaultGreetTa = "வணக்கம்",
            defaultGreetEn = "Hello",
            isCustom = true
        )
        BuddyStorage.saveCustomBuddy(context, customBuddy)
        BuddyStorage.setActiveBuddyId(context, "test_custom_buddy")
        assertEquals("test_custom_buddy", BuddyStorage.activeBuddy(context).id)
        BuddyStorage.setActiveBuddyId(context, "murugar")
        BuddyStorage.deleteCustomCharm(context, "test_custom_charm")
        BuddyStorage.deleteCustomBuddy(context, "test_custom_buddy")

        assertTrue(BuddyCatalog.builtInCharms.any { it.functionKind == CharmFunctionKind.CLOCK_ANALOG })
        assertTrue(BuddyCatalog.builtInCharms.any { it.functionKind == CharmFunctionKind.CLOCK_DIGITAL })
        assertTrue(BuddyCatalog.builtInCharms.any { it.functionKind == CharmFunctionKind.TAMIL_DATE })
        assertTrue(BuddyCatalog.builtInCharms.any { it.functionKind == CharmFunctionKind.FOCUS_TIMER })
        BuddyStorage.setBuddyEntrySide(context, BuddyEntrySide.RIGHT)
        assertEquals(BuddyEntrySide.RIGHT, BuddyStorage.buddyEntrySide(context))
        BuddyStorage.setBuddyOutfitId(context, "aqua_girl", "a_pattu")
        assertEquals("a_pattu", BuddyStorage.buddyOutfitId(context, "aqua_girl"))
        BuddyStorage.setBuddyDressColor(context, "aqua_girl", 0xFFD4A23E.toInt())
        assertEquals(0xFFD4A23E.toInt(), BuddyStorage.buddyDressColor(context, "aqua_girl"))
        BuddyStorage.setEventBuddyAnnounce(context, 9999L, true)
        assertTrue(BuddyStorage.isEventBuddyAnnounce(context, 9999L))
        YaazhCrashLogger.record(context, "TestDiag", IllegalStateException("diag-check"))
        assertTrue(YaazhCrashLogger.readLogs(context).contains("diag-check"))
        YaazhCrashLogger.clearLogs(context)

        ActivityScenario.launch(PocketBuddyActivity::class.java).use { scenario ->
            val shots = mapOf(
                0 to "buddy_studio_charms.png",
                1 to "buddy_studio_buddy.png",
                2 to "buddy_studio_unwind.png",
                3 to "buddy_studio_settings.png"
            )
            shots.forEach { (tab, filename) ->
                scenario.onActivity { activity ->
                    assertFalse(activity.isFinishing)
                    activity.openTab(tab)
                }
                Thread.sleep(500)
                scenario.onActivity { activity ->
                    saveWindowBitmap(activity.window.decorView, filename)
                }
            }
        }
    }
}
