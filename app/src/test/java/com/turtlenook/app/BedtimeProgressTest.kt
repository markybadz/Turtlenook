package com.turtlenook.app

import com.turtlenook.app.data.repository.NeedRepository
import com.turtlenook.app.domain.BedtimeProgress
import com.turtlenook.app.domain.NeedGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class BedtimeProgressTest {
    private val zone = ZoneId.of("Asia/Manila")
    private fun at(day: Int, hour: Int) = ZonedDateTime.of(2026, 12, day, hour, 0, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun routineAfterMidnightIsStillTheSameNight() {
        assertEquals(BedtimeProgress.nightOf(at(17, 20), zone), BedtimeProgress.nightOf(at(18, 1), zone))
    }

    @Test
    fun nextEveningIsANewNight() {
        assertNotEquals(BedtimeProgress.nightOf(at(17, 20), zone), BedtimeProgress.nightOf(at(18, 19), zone))
    }

    @Test
    fun currentStepFollowsDoneSteps() {
        val steps = listOf(10L, 11L, 12L)
        assertEquals(0, BedtimeProgress.currentIndex(steps, emptySet()))
        val one = BedtimeProgress.markCurrentDone(steps, emptySet())
        assertEquals(setOf(10L), one)
        assertEquals(1, BedtimeProgress.currentIndex(steps, one))
        val all = BedtimeProgress.markCurrentDone(steps, BedtimeProgress.markCurrentDone(steps, one))
        assertEquals(3, BedtimeProgress.currentIndex(steps, all))
        assertEquals(2, BedtimeProgress.currentIndex(steps, BedtimeProgress.backOne(steps, all)))
    }

    @Test
    fun removedStepsAreForgotten() {
        // Step 99 was deleted by a grown-up; it no longer counts and is dropped on the next change.
        val steps = listOf(10L, 11L)
        assertEquals(setOf(10L), BedtimeProgress.markCurrentDone(steps, setOf(99L)))
        assertEquals(0, BedtimeProgress.currentIndex(steps, setOf(99L)))
    }

    @Test
    fun starterNeedsAreGroupedBodyPeopleAnswers() {
        val byLabel = NeedRepository.DEFAULTS.associate { it.label to it.group }
        assertEquals(NeedGroup.BODY, byLabel["Toilet"])
        assertEquals(NeedGroup.BODY, byLabel["Break"])
        assertEquals(NeedGroup.PEOPLE, byLabel["Help"])
        assertEquals(NeedGroup.PEOPLE, byLabel["Hug"])
        assertEquals(NeedGroup.ANSWER, byLabel["Yes"])
        assertEquals(NeedGroup.BODY, NeedGroup.fromKey("unknown"))
    }
}
