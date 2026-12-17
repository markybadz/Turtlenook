package com.turtlenook.app

import com.turtlenook.app.ui.parent.SafetyGuide
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Keeps the parent meltdown guide within the app's rules: nothing forced, nothing punitive. */
class SafetyGuideTest {
    private val allText = SafetyGuide.flatMap { it.points + it.title }.joinToString(" ").lowercase()

    @Test fun emergencyAdviceComesFirst() {
        assertTrue(SafetyGuide.first().title.contains("danger"))
    }

    @Test fun coversShutdownAndRecovery() {
        assertTrue(SafetyGuide.any { it.title.contains("shutdown", ignoreCase = true) })
        assertTrue(SafetyGuide.any { it.title.contains("Recovery") })
    }

    @Test fun neverSuggestsPunitiveOrBehaviouralTactics() {
        listOf("time-out", "time out", "ignore", "ignoring", "reward", "sticker", "take away", "consequence")
            .forEach { assertFalse("guide mentions '$it'", allText.contains(it)) }
    }

    @Test fun neverRecommendsMedication() {
        listOf("melatonin", "medication", "medicine").forEach { assertFalse(allText.contains(it)) }
    }

    @Test fun quickRemindersComeRightAfterEmergencyAdvice() {
        val quick = SafetyGuide[1]
        assertTrue(quick.title.startsWith("Quick reminders"))
        assertTrue("reminders should stay short enough to glance at", quick.points.all { it.length <= 80 })
    }
}
