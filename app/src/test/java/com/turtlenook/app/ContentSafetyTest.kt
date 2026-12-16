package com.turtlenook.app

import com.turtlenook.app.data.db.SeedActivities
import com.turtlenook.app.domain.ActivityCategory
import com.turtlenook.app.domain.Emotion
import com.turtlenook.app.domain.Validation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the brief's content rules so later edits can't quietly break them. */
class ContentSafetyTest {
    @Test fun allEightFeelingsFromTheBriefExist() {
        val names = Emotion.entries.map { it.label }.toSet()
        assertEquals(
            setOf("Happy", "Sad", "Angry", "Scared", "Frustrated", "Tired", "Overwhelmed", "Calm"),
            names,
        )
    }

    @Test fun seedKeysAreUniqueAndTextFitsLimits() {
        val keys = SeedActivities.all.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        SeedActivities.all.forEach {
            assertTrue(it.title, it.title.length <= Validation.ACTIVITY_TITLE_MAX)
            assertTrue(it.title, it.childText.length <= Validation.ACTIVITY_DESC_MAX)
        }
    }

    @Test fun starterPlanMixesSeveralKindsOfActivity() {
        val defaults = SeedActivities.all.filter { it.onByDefault }.map { it.category }.toSet()
        assertTrue("Starter plan should not assume one method suits every child", defaults.size >= 4)
        assertTrue(ActivityCategory.QUIET in defaults)
    }

    @Test fun childTextNeverUsesPunitiveOrForcingWords() {
        val banned = listOf("must", "naughty", "bad", "stop crying", "calm down now", "punish", "behave")
        SeedActivities.all.forEach { a ->
            banned.forEach { w -> assertFalse("${a.key} contains '$w'", a.childText.lowercase().contains(w)) }
        }
    }

    @Test fun snackAndVideoAreOffUntilAParentTurnsThemOn() {
        listOf("comfort_snack", "favourite_video").forEach { key ->
            val seed = SeedActivities.all.single { it.key == key }
            assertFalse("$key should be off by default", seed.onByDefault)
        }
    }

    @Test fun snackIsNeverFramedAsAReward() {
        val snack = SeedActivities.all.single { it.key == "comfort_snack" }
        listOf("reward", "earn", "if you", "when you calm").forEach { w ->
            assertFalse("comfort_snack child text contains '$w'", snack.childText.lowercase().contains(w))
        }
        assertTrue(snack.parentTip.contains("not as a reward"))
    }
}
