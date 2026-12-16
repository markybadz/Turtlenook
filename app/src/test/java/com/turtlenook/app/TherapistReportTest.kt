package com.turtlenook.app

import com.turtlenook.app.data.db.CalmEventEntity
import com.turtlenook.app.data.db.ChildProfileEntity
import com.turtlenook.app.data.db.EmotionEntryEntity
import com.turtlenook.app.data.db.SensoryPreferenceEntity
import com.turtlenook.app.domain.ActivityOutcome
import com.turtlenook.app.domain.CalmEventKind
import com.turtlenook.app.ui.share.TherapistReportContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

class TherapistReportTest {
    private val zone = ZoneOffset.UTC
    private val day = LocalDate.of(2026, 12, 10)
    private fun at(hour: Int) = day.atTime(hour, 0).toInstant(zone).toEpochMilli()
    private val child = ChildProfileEntity(id = 1, parentId = 1, nickname = "Mia", age = 7, avatarKey = "🐢")

    private fun build(
        emotions: List<EmotionEntryEntity> = emptyList(),
        events: List<CalmEventEntity> = emptyList(),
    ) = TherapistReportContent.build(
        child, SensoryPreferenceEntity(childId = 1), emotions, events, emptyList(),
        day.minusDays(6), day, "", false, zone, Locale.UK,
    )

    private fun text(sections: List<com.turtlenook.app.ui.share.PlanSection>) =
        sections.joinToString("\n") { it.heading + "\n" + it.lines.joinToString("\n") }

    @Test fun emptyPeriodSaysSoPlainly() {
        val t = text(build())
        assertTrue(t.contains("No feelings check-ins were recorded"))
        assertTrue(t.contains("Calm Mode was not used"))
        assertTrue(t.contains("(7 days)"))
    }

    @Test fun countsFeelingsAndActivities() {
        val emotions = listOf(
            EmotionEntryEntity(childId = 1, emotion = "ANGRY", selectedBy = "CHILD", createdAt = at(8)),
            EmotionEntryEntity(childId = 1, emotion = "ANGRY", feelingSize = "BIG", selectedBy = "PARENT", createdAt = at(15)),
            EmotionEntryEntity(childId = 1, emotion = "CALM", selectedBy = "CHILD", createdAt = at(19)),
        )
        val events = listOf(
            CalmEventEntity(childId = 1, kind = CalmEventKind.CALM_OPENED.name, createdAt = at(15)),
            CalmEventEntity(childId = 1, kind = CalmEventKind.ACTIVITY.name, activityTitle = "Glitter jar", outcome = ActivityOutcome.DONE.name, durationMs = 180_000, createdAt = at(15)),
            CalmEventEntity(childId = 1, kind = CalmEventKind.ACTIVITY.name, activityTitle = "Glitter jar", outcome = ActivityOutcome.SOMETHING_ELSE.name, durationMs = 60_000, createdAt = at(16)),
        )
        val t = text(build(emotions, events))
        assertTrue(t, t.contains("3 check-ins on 1 of 7 days."))
        assertTrue(t, t.contains("Angry: 2"))
        assertTrue(t, t.contains("Picked by Mia: 2. Picked with a parent's help: 1."))
        assertTrue(t, t.contains("Calm Mode opened 1 time; activities used 2 times"))
        assertTrue(t, t.contains("Glitter jar: used 2 times (\"I'm done\" 1, \"Something else\" 1), usually about 2 minutes"))
    }

    @Test fun neverScoresOrDiagnoses() {
        val t = text(build()).lowercase() + TherapistReportContent.FOOTER.lowercase()
        listOf("score:", "improved", "worse", "diagnosed", "severity").forEach { assertFalse(it, t.contains(it)) }
        assertTrue(TherapistReportContent.FOOTER.contains("not a clinical assessment"))
    }

    @Test fun helpers() {
        assertEquals("Morning", TherapistReportContent.partOfDay(8))
        assertEquals("Night", TherapistReportContent.partOfDay(2))
        assertEquals(120_000L, TherapistReportContent.median(listOf(60_000, 180_000)))
        assertEquals("under a minute", TherapistReportContent.minutesText(30_000))
    }
}
