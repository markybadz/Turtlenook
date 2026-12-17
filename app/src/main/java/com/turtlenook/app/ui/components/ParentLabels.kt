package com.turtlenook.app.ui.components

import androidx.annotation.StringRes
import com.turtlenook.app.R
import com.turtlenook.app.domain.ActivityCategory
import com.turtlenook.app.domain.BreathingPace
import com.turtlenook.app.domain.CalmPalette
import com.turtlenook.app.domain.FeelingSize
import com.turtlenook.app.domain.SensitivityLevel

/* Display text for domain enums lives in strings_parent.xml; the enums keep their plain
 * English `label` only for JVM unit tests and stored keys. */

@StringRes
fun SensitivityLevel.labelRes(): Int = when (this) {
    SensitivityLevel.LOW -> R.string.sensitivity_low
    SensitivityLevel.MEDIUM -> R.string.sensitivity_medium
    SensitivityLevel.HIGH -> R.string.sensitivity_high
}

@StringRes
fun CalmPalette.labelRes(): Int = when (this) {
    CalmPalette.SOFT_SKY -> R.string.palette_soft_sky
    CalmPalette.GENTLE_GREEN -> R.string.palette_gentle_green
    CalmPalette.WARM_SAND -> R.string.palette_warm_sand
    CalmPalette.LOW_LIGHT -> R.string.palette_low_light
}

@StringRes
fun BreathingPace.labelRes(): Int = when (this) {
    BreathingPace.SLOW -> R.string.pace_slow
    BreathingPace.MEDIUM -> R.string.pace_medium
    BreathingPace.QUICK -> R.string.pace_quick
}

@StringRes
fun ActivityCategory.labelRes(): Int = when (this) {
    ActivityCategory.BREATHING -> R.string.category_breathing
    ActivityCategory.VISUAL -> R.string.category_visual
    ActivityCategory.PRESSURE -> R.string.category_pressure
    ActivityCategory.MOVEMENT -> R.string.category_movement
    ActivityCategory.QUIET -> R.string.category_quiet
    ActivityCategory.COMFORT -> R.string.category_comfort
    ActivityCategory.FIDGET -> R.string.category_fidget
    ActivityCategory.MUSIC -> R.string.category_music
}

@StringRes
fun FeelingSize.labelRes(): Int = when (this) {
    FeelingSize.LITTLE -> R.string.feeling_size_little
    FeelingSize.MEDIUM -> R.string.feeling_size_medium
    FeelingSize.BIG -> R.string.feeling_size_big
}
