package org.fossify.calendar.buddy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuddyStudioUnitTest {
    @Test
    fun catalogHasAllBuddiesCharmsAndHabitReminders() {
        assertEquals(3, BuddyCatalog.builtInBuddies.size)
        val buddyIds = BuddyCatalog.builtInBuddies.map { it.id }.toSet()
        assertTrue("murugar" in buddyIds)
        assertTrue("aqua_girl" in buddyIds)
        assertTrue("kavin" in buddyIds)
        assertTrue(BuddyCatalog.builtInBuddies.all { it.outfits.size >= 3 })
        assertTrue(BuddyCatalog.builtInBuddies.all { b -> b.outfits.all { it.isGrid3x2 && it.spriteSheetRes != 0 } })
        assertEquals(8, BuddyCatalog.dressColorOptions.size)

        assertEquals(12, BuddyCatalog.zodiacCharms.size)
        assertEquals(27, BuddyCatalog.builtInCharms.size)
        val builtIds = BuddyCatalog.builtInCharms.map { it.id }.toSet()
        assertTrue("clock_analog" in builtIds)
        assertTrue("clock_digital" in builtIds)
        assertTrue("tamil_date_coin" in builtIds)
        assertTrue("focus_timer" in builtIds)
        assertEquals("rasi_0", BuddyCatalog.zodiacCharms.first().id)
        assertEquals("rasi_11", BuddyCatalog.zodiacCharms.last().id)
        val aqua = BuddyCatalog.builtInBuddies.first { it.id == "aqua_girl" }
        val kavin = BuddyCatalog.builtInBuddies.first { it.id == "kavin" }
        assertTrue(aqua.outfits.any { it.spriteSheetRes != 0 })
        assertTrue(kavin.outfits.any { it.spriteSheetRes != 0 })

        assertEquals(7, BuddyCatalog.defaultHabits.size)
        val remIds = BuddyCatalog.defaultHabits.map { it.id }.toSet()
        assertTrue("habit_water" in remIds)
        assertTrue("habit_wakeup" in remIds)
        assertTrue("habit_study" in remIds)
        assertTrue("habit_exercise" in remIds)
        assertTrue("habit_break" in remIds)
        assertTrue("habit_eye_rest" in remIds)
        assertTrue("habit_sleep" in remIds)
    }

    @Test
    fun enumLookupsFallbackSafelyOnUnknownIds() {
        assertEquals(HangMode.SEPARATE_STRINGS, HangMode.fromId(99))
        assertEquals(HangMode.CRADLE, HangMode.fromId(HangMode.CRADLE.id))
        assertEquals(ChainStyle.GOLD_CHAIN, ChainStyle.fromId("unknown"))
        assertEquals(ChainStyle.RUDRAKSHA_MALA, ChainStyle.fromId("rudraksha"))
        assertEquals(CharmSound.BELL, CharmSound.fromId("unknown"))
        assertEquals(CharmSound.WATER, CharmSound.fromId("water"))
        assertEquals(CharmFrameStyle.GOLD_MEDALLION, CharmFrameStyle.fromId("unknown"))
        assertEquals(CharmFrameStyle.LOTUS_FRAME, CharmFrameStyle.fromId("lotus"))
        assertEquals(BuddyMotionStyle.PEACOCK_FLY, BuddyMotionStyle.fromId("peacock_fly"))
        assertEquals(BuddyMotionStyle.WALK_HOP, BuddyMotionStyle.fromId("unknown"))
        assertEquals(BuddyAuraStyle.GOLDEN_STARS, BuddyAuraStyle.fromId("unknown"))
        assertEquals(BuddyAuraStyle.WATER_BUBBLES, BuddyAuraStyle.fromId("bubbles"))
        assertEquals(BuddyEntrySide.LEFT, BuddyEntrySide.fromId(99))
        assertEquals(BuddyEntrySide.ALTERNATE, BuddyEntrySide.fromId(2))
        assertEquals(CharmFunctionKind.CLOCK_ANALOG, CharmFunctionKind.fromId("clock_analog"))
        assertEquals(CharmFunctionKind.NONE, CharmFunctionKind.fromId("invalid"))
        assertEquals(BuddyGenderRig.GIRL, BuddyGenderRig.fromId("girl"))
        assertEquals(BuddyGenderRig.BOY, BuddyGenderRig.fromId("unknown"))
        assertEquals(BuddyCustomSkinKind.AUTO_RIG_APOSE, BuddyCustomSkinKind.fromId("apose_rig"))
        assertEquals(BuddyCustomSkinKind.VIDEO_FRAMES_24FPS, BuddyCustomSkinKind.fromId("video_frames"))
        assertEquals(
            BuddySkeletalClothEngine.PropKind.WATER,
            BuddySkeletalClothEngine.detectPropKind("habit_water", "Drink Water", "Drink some water")
        )
        assertEquals(
            BuddySkeletalClothEngine.PropKind.BIRTHDAY,
            BuddySkeletalClothEngine.detectPropKind("ev_1", "Murali பிறந்தநாள்", "")
        )
    }
}
