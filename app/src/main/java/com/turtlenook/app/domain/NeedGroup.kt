package com.turtlenook.app.domain

/**
 * Groups on the "I need..." board, so body needs and people needs look different at a glance.
 * Each group has its own heading (picture + words) and tile colour, never colour alone.
 */
enum class NeedGroup(val emoji: String) {
    /** Body and basic needs: toilet, drink, food, a break, tired, hurts, too loud. */
    BODY("🫶"),

    /** Needs that involve a grown-up: help, a hug, stop. */
    PEOPLE("🧑‍🤝‍🧑"),

    /** Quick answers: yes and no. */
    ANSWER("💬");

    companion object {
        fun fromKey(key: String?): NeedGroup = entries.firstOrNull { it.name == key } ?: BODY
    }
}
