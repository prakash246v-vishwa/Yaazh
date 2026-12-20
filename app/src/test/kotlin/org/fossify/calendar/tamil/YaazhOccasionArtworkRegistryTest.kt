package org.fossify.calendar.tamil

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.fossify.calendar.tamil.data.FestivalEntity
import org.fossify.calendar.tamil.models.BilingualText
import org.fossify.calendar.tamil.models.DayObservance
import org.fossify.calendar.tamil.models.ObservanceCategory
import org.fossify.calendar.tamil.models.VirathamType
import org.fossify.calendar.tamil.ui.OccasionScope
import org.fossify.calendar.tamil.ui.YaazhOccasionArtworkRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class YaazhOccasionArtworkRegistryTest {
    private fun resolveAssetFile(relativePath: String): File {
        val candidates = listOf(
            File("src/main/assets/$relativePath"),
            File("app/src/main/assets/$relativePath")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Asset not found in test working directory: $relativePath")
    }

    @Test
    fun `every registered occasion has unique illustration and unique tile icon`() {
        val all = YaazhOccasionArtworkRegistry.allRegisteredOccasions()
        assertTrue("Expected comprehensive occasion registry", all.size >= 80)

        val dupIllustrations = all.groupBy { it.illustrationRes }.filterValues { it.size > 1 }
        val dupTiles = all.groupBy { it.tileIconRes }.filterValues { it.size > 1 }

        assertTrue(
            "Duplicate illustration drawables found: ${dupIllustrations.values.flatten().map { it.occasionId }}",
            dupIllustrations.isEmpty()
        )
        assertTrue(
            "Duplicate tile drawables found: ${dupTiles.values.flatten().map { it.occasionId }}",
            dupTiles.isEmpty()
        )
    }

    @Test
    fun `all bundled festivals across 2026 to 2028 resolve without fallback`() {
        val json = resolveAssetFile("tamil/festivals_core.json").readText()
        val type = object : TypeToken<List<FestivalEntity>>() {}.type
        val festivals: List<FestivalEntity> = Gson().fromJson(json, type)
        assertTrue(festivals.isNotEmpty())

        val missing = ArrayList<String>()
        for (entity in festivals) {
            val cat = when (entity.category) {
                "GOVT_HOLIDAY" -> ObservanceCategory.GOVT_HOLIDAY
                "VIRATHAM" -> ObservanceCategory.VIRATHAM
                else -> ObservanceCategory.FESTIVAL
            }
            val obs = DayObservance(
                id = entity.id,
                title = BilingualText(entity.titleTa, entity.titleEn),
                description = BilingualText(entity.descriptionTa, entity.descriptionEn),
                category = cat,
                isGovtHoliday = entity.isGovtHoliday
            )
            val resolved = YaazhOccasionArtworkRegistry.resolve(obs)
            if (resolved.scope == OccasionScope.FALLBACK) {
                missing.add("${entity.id} (${entity.titleEn})")
            }
        }
        assertTrue("Unmapped festivals_core.json entries: $missing", missing.isEmpty())
    }

    @Test
    fun `all twelve Viratham types and engine solar festivals map uniquely`() {
        val virathamIds = VirathamType.entries.map { type ->
            val resolved = YaazhOccasionArtworkRegistry.resolveVirathamType(type.key)
            assertNotNull("Missing viratham mapping for ${type.key}", resolved)
            assertNotEquals(OccasionScope.FALLBACK, resolved!!.scope)
            resolved.occasionId
        }
        assertEquals(VirathamType.entries.size, virathamIds.toSet().size)

        val engineDynamicIds = listOf(
            "maha_shivaratri" to "Maha Shivaratri",
            "masa_shivaratri" to "Masa Shivaratri",
            "tamil_puthandu" to "Tamil Puthandu",
            "thai_pongal" to "Thai Pongal",
            "mattupongal_thiruvalluvar" to "Mattu Pongal",
            "aadi_perukku" to "Aadi Perukku"
        )
        for ((id, en) in engineDynamicIds) {
            val obs = DayObservance(
                id = id,
                title = BilingualText(en, en),
                description = BilingualText(en, en),
                category = ObservanceCategory.FESTIVAL
            )
            val resolved = YaazhOccasionArtworkRegistry.resolve(obs)
            assertNotEquals("Engine observance $id fell back", OccasionScope.FALLBACK, resolved.scope)
        }
    }

    @Test
    fun `all India public ICS holidays resolve to dedicated non-fallback artwork`() {
        val icsText = resolveAssetFile("holidays/IN/public.ics").readText()
        val summaries = icsText.lineSequence()
            .filter { it.startsWith("SUMMARY:") }
            .map { it.removePrefix("SUMMARY:").replace("\\,", ",").trim() }
            .toSet()
        assertTrue(summaries.size > 50)

        val missing = ArrayList<String>()
        for (summary in summaries) {
            val resolved = YaazhOccasionArtworkRegistry.resolveForEventOrNull(summary)
            if (resolved == null || resolved.scope == OccasionScope.FALLBACK) {
                missing.add(summary)
            }
        }
        assertTrue("Unmapped IN/public.ics holidays: $missing", missing.isEmpty())
    }

    @Test
    fun `compound and distinct occasions never collapse to wrong symbol`() {
        val pairs = listOf(
            "New Year's Day" to "Tamil Puthandu",
            "Thai Pongal" to "Mattu Pongal",
            "Mattu Pongal" to "Kaanum Pongal",
            "Deepavali" to "Karthigai Deepam",
            "Navaratri" to "Saraswati Pooja",
            "Saraswati Pooja" to "Ayudha Pooja",
            "Maha Shivaratri" to "Pradosham",
            "Vinayagar Chaturthi" to "Sankatahara Chaturthi",
            "Pournami" to "Amavasai",
            "Christmas" to "Easter Sunday"
        )
        for ((a, b) in pairs) {
            val resA = YaazhOccasionArtworkRegistry.resolveForEventOrNull(a)
            val resB = YaazhOccasionArtworkRegistry.resolveForEventOrNull(b)
            assertNotNull("Expected match for $a", resA)
            assertNotNull("Expected match for $b", resB)
            assertNotEquals("$a and $b must not share artwork", resA!!.illustrationRes, resB!!.illustrationRes)
            assertNotEquals("$a and $b must not share tile icon", resA.tileIconRes, resB.tileIconRes)
        }
    }

    @Test
    fun `unknown personal events and categories fall back gracefully`() {
        assertNull(YaazhOccasionArtworkRegistry.resolveForEventOrNull("Dentist Appointment"))
        assertNull(YaazhOccasionArtworkRegistry.resolveForEventOrNull("Weekly Team Sync"))

        val unknownFestival = DayObservance(
            id = "custom_unknown_fest",
            title = BilingualText("தனிப்பயன் விழா", "Custom Town Celebration"),
            description = BilingualText("", ""),
            category = ObservanceCategory.FESTIVAL
        )
        assertEquals(
            YaazhOccasionArtworkRegistry.FALLBACK_FESTIVAL_ID,
            YaazhOccasionArtworkRegistry.resolve(unknownFestival).occasionId
        )

        val unknownViratham = DayObservance(
            id = "custom_unknown_fast",
            title = BilingualText("தனிப்பயன் விரதம்", "Custom Fasting Day"),
            description = BilingualText("", ""),
            category = ObservanceCategory.VIRATHAM
        )
        assertEquals(
            YaazhOccasionArtworkRegistry.FALLBACK_VIRATHAM_ID,
            YaazhOccasionArtworkRegistry.resolve(unknownViratham).occasionId
        )

        val preferredMuh = YaazhOccasionArtworkRegistry.resolveMuhurtham(isPreferred = true)
        val waningMuh = YaazhOccasionArtworkRegistry.resolveMuhurtham(isPreferred = false)
        assertNotEquals(preferredMuh.illustrationRes, waningMuh.illustrationRes)
    }
}
