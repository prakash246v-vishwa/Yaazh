package org.fossify.calendar.tamil

import com.google.common.truth.Truth.assertThat
import org.fossify.calendar.helpers.TAMIL_LANG_BILINGUAL
import org.fossify.calendar.helpers.TAMIL_LANG_ENGLISH_ONLY
import org.fossify.calendar.helpers.TAMIL_LANG_TAMIL_ONLY
import org.fossify.calendar.tamil.engine.TamilFormatter
import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.calendar.tamil.models.TimeWindow
import org.junit.Test

class TamilFormatterAndModelTest {
    @Test
    fun `bilingual text formats according to display mode`() {
        val text = BilingualText("தை", "Thai")
        assertThat(text.format(TAMIL_LANG_BILINGUAL)).isEqualTo("தை (Thai)")
        assertThat(text.format(TAMIL_LANG_TAMIL_ONLY)).isEqualTo("தை")
        assertThat(text.format(TAMIL_LANG_ENGLISH_ONLY)).isEqualTo("Thai")
    }

    @Test
    fun `time window formats cleanly in 12h and 24h modes`() {
        val window = TimeWindow(startMinutes = 450, endMinutes = 540) // 07:30 - 09:00
        assertThat(TamilFormatter.formatWindow(window, use24Hour = true)).isEqualTo("07:30 - 09:00")
        assertThat(TamilFormatter.formatWindow(window, use24Hour = false)).isEqualTo("07:30 AM - 09:00 AM")

        val afternoon = TimeWindow(startMinutes = 900, endMinutes = 990) // 15:00 - 16:30
        assertThat(TamilFormatter.formatWindow(afternoon, use24Hour = true)).isEqualTo("15:00 - 16:30")
        assertThat(TamilFormatter.formatWindow(afternoon, use24Hour = false)).isEqualTo("03:00 PM - 04:30 PM")
    }
}
