package com.turtlenook.app.domain

/**
 * Broad kinds of calming activity. Parents decide which ones suit their child;
 * the app never assumes one method works for every autistic child.
 */
enum class ActivityCategory(val label: String) {
    BREATHING("Breathing"),
    VISUAL("Watch & look"),
    PRESSURE("Deep pressure & squeeze"),
    MOVEMENT("Movement"),
    QUIET("Quiet & less noise"),
    COMFORT("Comfort & familiar things"),
    FIDGET("Hands & fidgets"),
    MUSIC("Music & sounds");

    companion object {
        fun fromKey(key: String?): ActivityCategory = entries.firstOrNull { it.name == key } ?: COMFORT
    }
}

/** Some built-in activities have an interactive screen; the rest are simple picture cards. */
enum class InteractiveKind { NONE, BREATHING_BUBBLE, GLITTER_JAR, TRACE_EIGHT, SOFT_SOUND, VIDEO }
