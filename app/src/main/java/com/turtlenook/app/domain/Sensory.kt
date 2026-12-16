package com.turtlenook.app.domain

/** How strongly a child reacts to a type of input. Used only to tailor the UI and suggestions. */
enum class SensitivityLevel(val label: String) {
    LOW("Seeks it / not bothered"),
    MEDIUM("Sometimes sensitive"),
    HIGH("Very sensitive");

    companion object {
        fun fromKey(key: String?): SensitivityLevel = entries.firstOrNull { it.name == key } ?: MEDIUM
    }
}

/** Colour palettes for Child Mode. All are low-saturation; none use bright red. */
enum class CalmPalette(val label: String) {
    SOFT_SKY("Soft sky"),
    GENTLE_GREEN("Gentle green"),
    WARM_SAND("Warm sand"),
    LOW_LIGHT("Low light (dim)");

    companion object {
        fun fromKey(key: String?): CalmPalette = entries.firstOrNull { it.name == key } ?: SOFT_SKY
    }
}

/** Breathing pace in seconds per half-cycle (breathe in, then breathe out). */
enum class BreathingPace(val label: String, val seconds: Int) {
    SLOW("Slow (5 s)", 5),
    MEDIUM("Medium (4 s)", 4),
    QUICK("Quicker (3 s)", 3);

    companion object {
        fun fromKey(key: String?): BreathingPace = entries.firstOrNull { it.name == key } ?: MEDIUM
    }
}
