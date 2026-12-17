package com.turtlenook.app.ui.share

import com.turtlenook.app.data.db.CalmingActivityEntity
import com.turtlenook.app.data.db.ChildProfileEntity
import com.turtlenook.app.data.db.SensoryPreferenceEntity
import com.turtlenook.app.domain.SensitivityLevel

/** One section of the printable calm plan. */
data class PlanSection(val heading: String, val lines: List<String>)

/**
 * Builds the "teacher share" calm plan: a one-page summary a parent can give to school,
 * a therapist or a carer. Only includes the nickname and what helps; no age, history or notes
 * unless the parent chooses to add a note.
 */
object CalmPlanContent {
    fun build(
        child: ChildProfileEntity,
        sensory: SensoryPreferenceEntity,
        helps: List<CalmingActivityEntity>,
        noteForTeacher: String,
        includeParentNotes: Boolean,
    ): List<PlanSection> {
        val name = child.nickname
        val sections = mutableListOf<PlanSection>()

        val sensitive = buildList {
            if (SensitivityLevel.fromKey(sensory.soundSensitivity) == SensitivityLevel.HIGH) add("Loud or sudden sounds (e.g. bells, hand dryers, crowded rooms)")
            if (SensitivityLevel.fromKey(sensory.lightSensitivity) == SensitivityLevel.HIGH) add("Bright or flickering lights")
            if (SensitivityLevel.fromKey(sensory.touchSensitivity) == SensitivityLevel.HIGH) add("Unexpected touch. Please ask or warn before touching.")
        }
        val seeks = buildList {
            if (SensitivityLevel.fromKey(sensory.soundSensitivity) == SensitivityLevel.LOW) add("May enjoy or seek out sounds and music")
            if (SensitivityLevel.fromKey(sensory.touchSensitivity) == SensitivityLevel.LOW) add("May like firm pressure, squeezing or heavy work")
        }
        if (sensitive.isNotEmpty()) sections += PlanSection("$name may find these hard", sensitive)
        if (seeks.isNotEmpty()) sections += PlanSection("$name may seek", seeks)

        sections += PlanSection(
            "What helps $name feel calm",
            if (helps.isEmpty()) listOf("(No activities chosen yet)") else helps.map { "${it.title}: ${it.childText}" },
        )
        if (child.comfortObject.isNotBlank()) {
            sections += PlanSection("Comfort object", listOf("${child.comfortObject}. Please let $name keep it close when upset."))
        }
        if (!sensory.breathingEnabled) {
            sections += PlanSection("Please avoid", listOf("Asking $name to do breathing exercises when upset. It tends not to help."))
        }
        sections += PlanSection(
            "If $name is very upset",
            listOf(
                "Use very few words, in a quiet, calm voice.",
                "Lower noise and light, and reduce the number of people nearby.",
                "Offer a quiet space or one of the things above. Let $name choose.",
                "Don't insist on eye contact, talking, breathing or touch.",
                "Please avoid raising your voice, arguing, bargaining, long instructions or holding $name. These can make it bigger.",
                "$name may shut down instead: go quiet, stop answering or hide. Treat this the same way, with space and patience.",
                "Give time to recover with no new demands. Reconnect gently afterwards. Please never punish a meltdown.",
                "Please tell the parent what happened just before, so together you can spot patterns.",
                "If anyone is in danger, follow your school's safety procedures and contact the parent.",
            ),
        )
        val notes = buildList {
            if (noteForTeacher.isNotBlank()) add(noteForTeacher.trim())
            if (includeParentNotes && sensory.parentNotes.isNotBlank()) add(sensory.parentNotes.trim())
        }
        if (notes.isNotEmpty()) sections += PlanSection("A note from home", notes)
        return sections
    }

    const val FOOTER =
        "Shared by the parent/guardian. General support information only, not medical advice."
}
