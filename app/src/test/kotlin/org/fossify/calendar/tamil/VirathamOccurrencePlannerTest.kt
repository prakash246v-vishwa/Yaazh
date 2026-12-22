package org.fossify.calendar.tamil

import org.fossify.calendar.google.GoogleProviderSync
import org.fossify.calendar.google.ProviderCalendarInfo
import org.fossify.calendar.tamil.data.VirathamOccurrenceEntity
import org.fossify.calendar.tamil.data.VirathamReminderEntity
import org.fossify.calendar.tamil.reminders.NotificationTones
import org.fossify.calendar.tamil.reminders.VirathamOccurrencePlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.joda.time.LocalDate

class VirathamOccurrencePlannerTest {
    private val first = LocalDate(2026, 12, 24)
    private val second = LocalDate(2026, 12, 25)
    private val third = LocalDate(2027, 1, 8)

    private fun config(enabled: Boolean = true) = VirathamReminderEntity(
        typeKey = "pradosham",
        enabled = enabled,
        hour = 17,
        minute = 30,
        eveReminder = true,
        toneId = NotificationTones.TONE_DEFAULT,
        notes = "Nandi temple"
    )

    private fun override(date: LocalDate, enabled: Boolean, tone: String = "", notes: String = "") =
        VirathamOccurrenceEntity("pradosham", VirathamOccurrencePlanner.dateCode(date), enabled, tone, notes)

    private fun overridesOf(vararg items: VirathamOccurrenceEntity) =
        items.associateBy { VirathamOccurrencePlanner.overrideKey(it.typeKey, it.dateCode) }

    @Test
    fun `master All off with one occurrence opted in enables only that date`() {
        val overrides = overridesOf(override(second, enabled = true))
        val candidates = listOf(first, second, third)
        assertFalse(VirathamOccurrencePlanner.isEnabledForDate(config(enabled = false), overrides, first))
        assertTrue(VirathamOccurrencePlanner.isEnabledForDate(config(enabled = false), overrides, second))
        assertEquals(
            second,
            VirathamOccurrencePlanner.nextEnabledDate(config(enabled = false), overrides, candidates, first)
        )
        assertEquals(1, VirathamOccurrencePlanner.enabledCount(config(enabled = false), overrides, candidates))
    }

    @Test
    fun `master All on with one occurrence opted out skips that date`() {
        val overrides = overridesOf(override(first, enabled = false))
        val candidates = listOf(first, second, third)
        assertEquals(
            second,
            VirathamOccurrencePlanner.nextEnabledDate(config(enabled = true), overrides, candidates, first)
        )
        assertEquals(2, VirathamOccurrencePlanner.enabledCount(config(enabled = true), overrides, candidates))
    }

    @Test
    fun `occurrence tone and notes win over type defaults`() {
        val overrides = overridesOf(override(second, enabled = true, tone = "silent", notes = "Fasting at home"))
        assertEquals("silent", VirathamOccurrencePlanner.resolveToneId(config(), overrides, second))
        assertEquals("Fasting at home", VirathamOccurrencePlanner.resolveNotes(config(), overrides, second))
        val defaultTone = VirathamOccurrencePlanner.resolveToneId(config(), overrides, first)
        assertEquals(NotificationTones.TONE_DEFAULT, defaultTone)
        assertEquals("Nandi temple", VirathamOccurrencePlanner.resolveNotes(config(), overrides, first))
    }

    @Test
    fun `unknown tones normalize to default`() {
        assertEquals(NotificationTones.TONE_DEFAULT, NotificationTones.normalize("mars_sound"))
        assertEquals(NotificationTones.TONE_DEFAULT, NotificationTones.normalize(null))
        assertEquals(NotificationTones.TONE_SILENT, NotificationTones.normalize("silent"))
    }

    @Test
    fun `provider account grouping keeps only google calendar accounts`() {
        val infos = listOf(
            ProviderCalendarInfo(1, "Primary", "user@gmail.com", "com.google", 0, true),
            ProviderCalendarInfo(2, "Work", "user@gmail.com", "com.google", 0, true),
            ProviderCalendarInfo(3, "Local", "device", "com.android.calendar", 0, true),
            ProviderCalendarInfo(4, "Other", "noatsign", "com.google", 0, true)
        )
        val accounts = GoogleProviderSync.groupAccounts(infos)
        assertEquals(1, accounts.size)
        assertEquals("user@gmail.com", accounts[0].email)
        assertEquals(listOf(1, 2), accounts[0].calendarIds)
        assertTrue(GoogleProviderSync.isProviderComposite("provider|user@gmail.com|7"))
        assertEquals(7, GoogleProviderSync.providerIdFromComposite("provider|user@gmail.com|7"))
        assertNull(GoogleProviderSync.providerIdFromComposite("oauth|user@gmail.com|x"))
    }
}
