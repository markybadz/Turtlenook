package com.turtlenook.app.domain

/**
 * The eight feelings from the product brief. Every feeling is valid: none is "bad",
 * none is scored, and none is ever used to rank or penalise a child.
 *
 * [mood] only drives how the face is drawn and whether the app gently *offers*
 * Calm Mode afterwards. It never forces anything.
 */
enum class Emotion(val label: String, val childPrompt: String, val mood: FaceMood, val offerCalm: Boolean) {
    HAPPY("Happy", "I feel happy", FaceMood.SMILE, false),
    CALM("Calm", "I feel calm", FaceMood.SOFT_SMILE, false),
    SAD("Sad", "I feel sad", FaceMood.FROWN, true),
    ANGRY("Angry", "I feel angry", FaceMood.ANGRY, true),
    SCARED("Scared", "I feel scared", FaceMood.SCARED, true),
    FRUSTRATED("Frustrated", "I feel frustrated", FaceMood.FLAT, true),
    TIRED("Tired", "I feel tired", FaceMood.SLEEPY, true),
    OVERWHELMED("Overwhelmed", "It is too much", FaceMood.WAVY, true);

    companion object {
        fun fromKey(key: String): Emotion? = entries.firstOrNull { it.name == key }
    }
}

enum class FaceMood { SMILE, SOFT_SMILE, FROWN, ANGRY, SCARED, FLAT, SLEEPY, WAVY }

/** Optional, parent-assisted "how big is the feeling". Stored as data, never scored. */
enum class FeelingSize(val label: String) {
    LITTLE("A little"), MEDIUM("Medium"), BIG("A lot");

    companion object {
        fun fromKey(key: String?): FeelingSize? = entries.firstOrNull { it.name == key }
    }
}

/** Who picked the feeling: the child, or a parent helping. */
enum class SelectedBy { CHILD, PARENT }
