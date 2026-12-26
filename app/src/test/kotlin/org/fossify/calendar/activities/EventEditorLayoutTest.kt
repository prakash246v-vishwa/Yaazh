package org.fossify.calendar.activities

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EventEditorLayoutTest {
    @Test
    fun eventEditorContainsSectionLabels() {
        val candidates = listOf(
            File("app/src/main/res/layout/activity_event.xml"),
            File("src/main/res/layout/activity_event.xml"),
            File("../app/src/main/res/layout/activity_event.xml")
        )
        val layoutFile = candidates.firstOrNull { it.exists() } ?: error("activity_event.xml not found")
        val layout = layoutFile.readText()
        listOf(
            "event_schedule_section_label",
            "event_details_section_label",
            "event_reminders_section_label",
            "event_repetition_section_label",
            "event_more_options_section_label",
            "event_calendar_section_label",
            "event_start_label",
            "event_end_label",
            "event_save_cta"
        ).forEach { id ->
            assertTrue("Missing $id", layout.contains("@+id/$id"))
        }
    }
}
