package com.turtlenook.app

import com.turtlenook.app.data.repository.NeedRepository
import com.turtlenook.app.data.repository.RoutineRepository
import com.turtlenook.app.domain.Validation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeedsAndRoutineTest {
    @Test fun defaultNeedButtonsFitLimitsAndAreUnique() {
        val d = NeedRepository.DEFAULTS
        assertEquals(12, d.size)
        assertEquals(d.size, d.map { it.label }.toSet().size)
        d.forEach {
            assertTrue(it.label, it.label.length <= Validation.NEED_LABEL_MAX)
            assertTrue(it.phrase, it.phrase.length <= Validation.NEED_PHRASE_MAX)
        }
        assertTrue(d.any { it.label == "Yes" } && d.any { it.label == "No" })
    }

    @Test fun bedtimeEndsWithGoodnightAndBathIsOptional() {
        val d = RoutineRepository.DEFAULTS
        assertEquals(RoutineRepository.GOODNIGHT, d.last().first)
        assertTrue(!d.first { it.first == "Bath" }.third)
    }
}
