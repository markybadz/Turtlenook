package com.turtlenook.app.domain

/** Pure validation rules, kept free of Android so they can be unit-tested on the JVM. */
object Validation {
    const val PIN_MIN = 4
    const val PIN_MAX = 6
    const val NICKNAME_MAX = 20
    const val PARENT_NAME_MAX = 30
    const val COMFORT_MAX = 30
    const val VIDEOS_MAX = 8
    const val VIDEO_TITLE_MAX = 60
    val VIDEO_MINUTE_CHOICES = listOf(0, 5, 10, 15, 20, 30)
    const val ACTIVITY_TITLE_MAX = 40
    const val ACTIVITY_DESC_MAX = 200
    const val NOTE_MAX = 200
    const val REPORT_NOTE_MAX = 600
    const val NEED_LABEL_MAX = 20
    const val NEED_PHRASE_MAX = 80
    const val AGE_MIN = 2
    const val AGE_MAX = 18

    fun pinError(pin: String): String? = when {
        pin.length !in PIN_MIN..PIN_MAX -> "Use $PIN_MIN to $PIN_MAX digits."
        !pin.all { it.isDigit() } -> "Use numbers only."
        pin.toSet().size == 1 -> "Avoid using the same digit for every number."
        isSequential(pin) -> "Avoid simple sequences like 1234."
        else -> null
    }

    fun pinConfirmError(pin: String, confirm: String): String? =
        if (pin != confirm) "The two PINs do not match." else null

    fun parentNameError(name: String): String? = when {
        name.isBlank() -> "Please enter a name (a first name or nickname is enough)."
        name.trim().length > PARENT_NAME_MAX -> "Keep it under $PARENT_NAME_MAX characters."
        else -> null
    }

    fun nicknameError(name: String): String? = when {
        name.isBlank() -> "Please enter a nickname."
        name.trim().length > NICKNAME_MAX -> "Keep it under $NICKNAME_MAX characters."
        else -> null
    }

    /** Age is optional. Blank is valid and means "not shared". */
    fun ageError(age: String): String? {
        if (age.isBlank()) return null
        val n = age.trim().toIntOrNull() ?: return "Use a number, or leave it blank."
        return if (n !in AGE_MIN..AGE_MAX) "Enter an age from $AGE_MIN to $AGE_MAX, or leave it blank." else null
    }

    fun comfortObjectError(text: String): String? =
        if (text.trim().length > COMFORT_MAX) "Keep it under $COMFORT_MAX characters." else null

    fun activityTitleError(title: String): String? = when {
        title.isBlank() -> "Please give the activity a short name."
        title.trim().length > ACTIVITY_TITLE_MAX -> "Keep it under $ACTIVITY_TITLE_MAX characters."
        else -> null
    }

    fun activityDescriptionError(desc: String): String? =
        if (desc.trim().length > ACTIVITY_DESC_MAX) "Keep it under $ACTIVITY_DESC_MAX characters." else null

    fun noteError(note: String): String? =
        if (note.trim().length > NOTE_MAX) "Keep it under $NOTE_MAX characters." else null

    private fun isSequential(pin: String): Boolean {
        if (pin.length < 3) return false
        val digits = pin.map { it.digitToInt() }
        val diffs = digits.zipWithNext { a, b -> b - a }.toSet()
        return diffs == setOf(1) || diffs == setOf(-1)
    }
}
