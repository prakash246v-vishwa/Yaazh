package org.fossify.calendar.tamil

import org.fossify.calendar.models.Event
import org.fossify.calendar.tamil.ui.YaazhEventTitleFormatter
import org.joda.time.DateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class YaazhEventTitleFormatterTest {

    private fun event(
        type: String = "",
        title: String = "",
        person: String = "",
        secondary: String = "",
        year: Int = 0,
        ageDisplay: Int = 0,
        startYear: Int = 2027,
    ): Event {
        val ts = DateTime(startYear, 1, 5, 10, 0).millis / 1000
        return Event(
            id = 1,
            startTS = ts,
            endTS = ts + 3600,
            title = title,
            yaazhEventType = type,
            personName = person,
            secondaryPersonName = secondary,
            originalYear = year,
            ageDisplayEnabled = ageDisplay
        )
    }

    @Test
    fun `legacy event title preserved`() {
        val ev = event(title = "Doctor Appointment")
        assertEquals("Doctor Appointment", YaazhEventTitleFormatter.displayTitle(ev, isTamil = true))
        assertEquals("Doctor Appointment", YaazhEventTitleFormatter.displayTitle(ev, isTamil = false))
    }

    @Test
    fun `custom title preserved exactly`() {
        val ev = event(type = "custom", title = "என் சொந்த நிகழ்வு", person = "ShouldNotAppear")
        assertEquals("என் சொந்த நிகழ்வு", YaazhEventTitleFormatter.displayTitle(ev, isTamil = true))
    }

    @Test
    fun `birthday uses person name`() {
        val ev = event(type = "birthday", title = "Birthday", person = "அருண்")
        assertEquals("அருண் பிறந்தநாள்", YaazhEventTitleFormatter.displayTitle(ev, isTamil = true))
        assertEquals("அருண் Birthday", YaazhEventTitleFormatter.displayTitle(ev, isTamil = false))
    }

    @Test
    fun `birthday age display tamil and english`() {
        val ev = event(type = "birthday", person = "அருண்", year = 2002, ageDisplay = 1)
        assertEquals("அருணின் 25வது பிறந்தநாள்", YaazhEventTitleFormatter.displayTitle(ev, isTamil = true))
        assertEquals("அருண்'s 25th Birthday", YaazhEventTitleFormatter.displayTitle(ev, isTamil = false))
    }

    @Test
    fun `birthday age hidden when disabled`() {
        val ev = event(type = "birthday", person = "அருண்", year = 2002, ageDisplay = 0)
        assertEquals("அருண் பிறந்தநாள்", YaazhEventTitleFormatter.displayTitle(ev, isTamil = true))
    }

    @Test
    fun `wedding anniversary both names`() {
        val ev = event(
            type = "wedding_anniversary", person = "கார்த்திக்", secondary = "மீனா", year = 2017, ageDisplay = 1
        )
        assertEquals(
            "கார்த்திக் & மீனா 10வது திருமண நாள்",
            YaazhEventTitleFormatter.displayTitle(ev, isTamil = true)
        )
        assertEquals(
            "கார்த்திக் & மீனா 10th Wedding Anniversary",
            YaazhEventTitleFormatter.displayTitle(ev, isTamil = false)
        )
    }

    @Test
    fun `memorial respectful wording`() {
        val ev = event(type = "memorial", person = "ராமசாமி")
        assertEquals("ராமசாமி நினைவு நாள்", YaazhEventTitleFormatter.displayTitle(ev, isTamil = true))
        assertEquals("ராமசாமி Memorial Day", YaazhEventTitleFormatter.displayTitle(ev, isTamil = false))
    }

    @Test
    fun `structured type without person falls back to title`() {
        val ev = event(type = "birthday", title = "Mom Birthday")
        assertEquals("Mom Birthday", YaazhEventTitleFormatter.displayTitle(ev, isTamil = true))
    }

    @Test
    fun `birthday age tamil vowel-final name uses glide`() {
        val ev = event(type = "birthday", person = "முரளி", year = 2002, ageDisplay = 1)
        assertEquals("முரளியின் 25வது பிறந்தநாள்", YaazhEventTitleFormatter.displayTitle(ev, isTamil = true))
    }

    @Test
    fun `ordinal suffixes`() {
        assertEquals("1st", YaazhEventTitleFormatter.ordinal(1))
        assertEquals("2nd", YaazhEventTitleFormatter.ordinal(2))
        assertEquals("3rd", YaazhEventTitleFormatter.ordinal(3))
        assertEquals("4th", YaazhEventTitleFormatter.ordinal(4))
        assertEquals("11th", YaazhEventTitleFormatter.ordinal(11))
        assertEquals("21st", YaazhEventTitleFormatter.ordinal(21))
        assertEquals("23rd", YaazhEventTitleFormatter.ordinal(23))
    }
}
