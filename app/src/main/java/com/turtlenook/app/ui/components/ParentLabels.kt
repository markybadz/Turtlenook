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

@StringRes
fun com.turtlenook.app.domain.EpisodeTrigger.labelRes(): Int = when (this) {
    com.turtlenook.app.domain.EpisodeTrigger.NOISE -> R.string.ep_trigger_noise
    com.turtlenook.app.domain.EpisodeTrigger.CROWD -> R.string.ep_trigger_crowd
    com.turtlenook.app.domain.EpisodeTrigger.CHANGE -> R.string.ep_trigger_change
    com.turtlenook.app.domain.EpisodeTrigger.TRANSITION -> R.string.ep_trigger_transition
    com.turtlenook.app.domain.EpisodeTrigger.WAITING -> R.string.ep_trigger_waiting
    com.turtlenook.app.domain.EpisodeTrigger.HUNGRY -> R.string.ep_trigger_hungry
    com.turtlenook.app.domain.EpisodeTrigger.TIRED -> R.string.ep_trigger_tired
    com.turtlenook.app.domain.EpisodeTrigger.SCREEN_END -> R.string.ep_trigger_screen_end
    com.turtlenook.app.domain.EpisodeTrigger.NOT_HEARD -> R.string.ep_trigger_not_heard
    com.turtlenook.app.domain.EpisodeTrigger.PAIN -> R.string.ep_trigger_pain
    com.turtlenook.app.domain.EpisodeTrigger.OTHER -> R.string.ep_other
}

@StringRes
fun com.turtlenook.app.domain.EpisodeHelp.labelRes(): Int = when (this) {
    com.turtlenook.app.domain.EpisodeHelp.QUIET_SPACE -> R.string.ep_help_quiet
    com.turtlenook.app.domain.EpisodeHelp.FEWER_WORDS -> R.string.ep_help_fewer_words
    com.turtlenook.app.domain.EpisodeHelp.CALM_MODE -> R.string.ep_help_calm_mode
    com.turtlenook.app.domain.EpisodeHelp.MUSIC_OR_SOUNDS -> R.string.ep_help_music
    com.turtlenook.app.domain.EpisodeHelp.CHILD_ASKED_HUG -> R.string.ep_help_hug
    com.turtlenook.app.domain.EpisodeHelp.SNACK_OR_WATER -> R.string.ep_help_snack
    com.turtlenook.app.domain.EpisodeHelp.TIME -> R.string.ep_help_time
    com.turtlenook.app.domain.EpisodeHelp.FAVOURITE_THING -> R.string.ep_help_favourite
    com.turtlenook.app.domain.EpisodeHelp.OTHER -> R.string.ep_other
}
