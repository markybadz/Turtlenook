package com.turtlenook.app.ui.share

import com.turtlenook.app.data.db.CalmEventEntity
import com.turtlenook.app.data.db.CalmingActivityEntity
import com.turtlenook.app.data.db.ChildProfileEntity
import com.turtlenook.app.data.db.EmotionEntryEntity
import com.turtlenook.app.data.db.SensoryPreferenceEntity
import com.turtlenook.app.domain.ActivityOutcome
import com.turtlenook.app.domain.BreathingPace
import com.turtlenook.app.domain.CalmEventKind
import com.turtlenook.app.domain.Emotion
import com.turtlenook.app.domain.FeelingSize
import com.turtlenook.app.domain.SelectedBy
import com.turtlenook.app.domain.SensitivityLevel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Builds the therapist report: what the parent recorded in the app over a chosen period.
 * Plain counts and lists only. No scores, no trends judged as good or bad, no diagnosis.
 * Pure Kotlin so it can be unit-tested on the JVM.
 */
object TherapistReportContent {
    const val FOOTER =
        "Parent-recorded observations from the Turtlenook app. This is not a clinical assessment, " +
            "a diagnosis or medical advice."

    private const val RECENT_MAX = 15

    fun build(
        child: ChildProfileEntity,
        sensory: SensoryPreferenceEntity,
        emotions: List<EmotionEntryEntity>,
        events: List<CalmEventEntity>,
        plan: List<CalmingActivityEntity>,
        from: LocalDate,
        to: LocalDate,
        parentNote: String,
        includeSensoryNotes: Boolean,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault(),
    ): List<PlanSection> {
        val name = child.nickname
        val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
        val entryFmt = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a", locale)
        fun day(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
        val days = java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1
        val sections = mutableListOf<PlanSection>()

        sections += PlanSection(
            "About this report",
            buildList {
                add("Period: ${from.format(dateFmt)} to ${to.format(dateFmt)} ($days days)")
                add("Child: $name" + (child.age?.let { ", age $it" } ?: ""))
                add("Recorded by the parent/guardian and the child in the Turtlenook app on one phone.")
                add("Counts only show what was recorded in the app. Days with no entries may simply mean the app wasn't used.")
            },
        )

        sections += PlanSection(
            "Sensory profile (as set by the parent)",
            buildList {
                add("Sound: ${SensitivityLevel.fromKey(sensory.soundSensitivity).label}")
                add("Light: ${SensitivityLevel.fromKey(sensory.lightSensitivity).label}")
                add("Touch: ${SensitivityLevel.fromKey(sensory.touchSensitivity).label}")
                add(
                    if (sensory.breathingEnabled) "Breathing activities offered (pace: ${BreathingPace.fromKey(sensory.breathingPace).label.lowercase(locale)})"
                    else "Breathing activities turned off by the parent"
                )
                if (sensory.reduceMotion) add("Prefers still pictures (reduce motion on)")
                if (sensory.quietModeDefault) add("Calm Mode opens in its dimmest, quietest form")
                if (child.comfortObject.isNotBlank()) add("Comfort object: ${child.comfortObject}")
                if (child.comfortSnack.isNotBlank()) add("Comfort snack or drink: ${child.comfortSnack}")
            },
        )

        // Feelings check-ins
        val feelings = mutableListOf<String>()
        if (emotions.isEmpty()) {
            feelings += "No feelings check-ins were recorded in this period."
        } else {
            val onDays = emotions.map { day(it.createdAt) }.toSet().size
            feelings += "${emotions.size} check-in${plural(emotions.size)} on $onDays of $days days."
            emotions.groupingBy { it.emotion }.eachCount().entries
                .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .forEach { (key, n) -> feelings += "${Emotion.fromKey(key)?.label ?: key}: $n" }
            val byChild = emotions.count { it.selectedBy == SelectedBy.CHILD.name }
            val byParent = emotions.size - byChild
            feelings += "Picked by $name: $byChild. Picked with a parent's help: $byParent."
            val sized = emotions.mapNotNull { FeelingSize.fromKey(it.feelingSize) }
            if (sized.isNotEmpty()) {
                feelings += "How big the feeling was (when recorded): " +
                    FeelingSize.entries.joinToString(", ") { s -> "${s.label.lowercase(locale)} ${sized.count { it == s }}" }
            }
            val parts = emotions.groupingBy { partOfDay(Instant.ofEpochMilli(it.createdAt).atZone(zone).hour) }.eachCount()
            feelings += "Time of day: " + PARTS.joinToString(", ") { p -> "${p.lowercase(locale)} ${parts[p] ?: 0}" }
        }
        sections += PlanSection("Feelings check-ins", feelings)

        if (emotions.isNotEmpty()) {
            sections += PlanSection(
                "Most recent check-ins",
                emotions.sortedByDescending { it.createdAt }.take(RECENT_MAX).map { e ->
                    val whenText = Instant.ofEpochMilli(e.createdAt).atZone(zone).format(entryFmt)
                    val label = Emotion.fromKey(e.emotion)?.label ?: e.emotion
                    val size = FeelingSize.fromKey(e.feelingSize)?.let { " (${it.label.lowercase(locale)})" } ?: ""
                    val who = if (e.selectedBy == SelectedBy.PARENT.name) ", with a parent" else ""
                    val note = if (e.note.isNotBlank()) ". Note: ${e.note.trim()}" else ""
                    "$whenText: $label$size$who$note"
                },
            )
        }

        // Calm Mode use
        val opens = events.filter { it.kind == CalmEventKind.CALM_OPENED.name }
        val uses = events.filter { it.kind == CalmEventKind.ACTIVITY.name }
        val calm = mutableListOf<String>()
        if (opens.isEmpty() && uses.isEmpty()) {
            calm += "Calm Mode was not used in this period (or use was not recorded)."
        } else {
            val onDays = events.map { day(it.createdAt) }.toSet().size
            calm += "Calm Mode opened ${opens.size} time${plural(opens.size)}; activities used ${uses.size} time${plural(uses.size)}, on $onDays day${plural(onDays)}."
        }
        sections += PlanSection("Calm Mode use", calm)

        if (uses.isNotEmpty()) {
            sections += PlanSection(
                "Activities used and how they ended",
                listOf("\"I'm done\" means $name chose to finish; \"Something else\" means $name moved on to another choice. Neither is a score.") +
                    uses.groupBy { it.activityTitle.ifBlank { "Activity" } }.entries
                        .sortedWith(compareByDescending<Map.Entry<String, List<CalmEventEntity>>> { it.value.size }.thenBy { it.key })
                        .map { (title, list) ->
                            val done = list.count { it.outcome == ActivityOutcome.DONE.name }
                            val other = list.count { it.outcome == ActivityOutcome.SOMETHING_ELSE.name }
                            val typical = median(list.map { it.durationMs }.filter { it > 0 })
                            val time = typical?.let { ", usually about ${minutesText(it)}" } ?: ""
                            "$title: used ${list.size} time${plural(list.size)} (\"I'm done\" $done, \"Something else\" $other)$time"
                        },
            )
        }

        sections += PlanSection(
            "$name's current calm plan",
            if (plan.isEmpty()) listOf("(No activities switched on)") else plan.map { it.title },
        )

        val notes = buildList {
            if (parentNote.isNotBlank()) add(parentNote.trim())
            if (includeSensoryNotes && sensory.parentNotes.isNotBlank()) add(sensory.parentNotes.trim())
        }
        sections += PlanSection(
            "Notes from the parent",
            notes.ifEmpty { listOf("(No notes added)") },
        )
        return sections
    }

    private val PARTS = listOf("Morning", "Afternoon", "Evening", "Night")

    internal fun partOfDay(hour: Int): String = when (hour) {
        in 5..11 -> "Morning"
        in 12..16 -> "Afternoon"
        in 17..20 -> "Evening"
        else -> "Night"
    }

    internal fun median(values: List<Long>): Long? {
        if (values.isEmpty()) return null
        val s = values.sorted()
        return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
    }

    internal fun minutesText(ms: Long): String {
        val mins = (ms / 60_000.0).roundToLong()
        return when {
            ms < 60_000 -> "under a minute"
            mins == 1L -> "1 minute"
            else -> "$mins minutes"
        }
    }

    private fun plural(n: Int) = if (n == 1) "" else "s"
}
