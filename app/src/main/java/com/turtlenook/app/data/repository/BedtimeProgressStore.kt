package com.turtlenook.app.data.repository

import android.content.Context
import com.turtlenook.app.domain.BedtimeProgress
import java.time.LocalDate

/**
 * Remembers which bedtime steps are done tonight, so leaving the screen, rotating the phone or a
 * short trip to another app doesn't lose the child's place. Yesterday's ticks are never shown:
 * anything saved for an earlier night reads as empty. Stays on the device only.
 */
class BedtimeProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("turtlenook_bedtime_progress", Context.MODE_PRIVATE)

    fun load(childId: Long, nowMillis: Long = System.currentTimeMillis()): Set<Long> {
        val tonight = BedtimeProgress.nightOf(nowMillis).toString()
        if (prefs.getString(nightKey(childId), null) != tonight) return emptySet()
        return prefs.getString(doneKey(childId), "").orEmpty()
            .split(',')
            .mapNotNullTo(mutableSetOf()) { it.toLongOrNull() }
    }

    fun save(childId: Long, doneIds: Set<Long>, nowMillis: Long = System.currentTimeMillis()) {
        val tonight: LocalDate = BedtimeProgress.nightOf(nowMillis)
        prefs.edit()
            .putString(nightKey(childId), tonight.toString())
            .putString(doneKey(childId), doneIds.joinToString(","))
            .apply()
    }

    /** "Start again": tonight's routine from the first step. */
    fun reset(childId: Long) = save(childId, emptySet())

    fun clear() = prefs.edit().clear().apply()

    private fun nightKey(childId: Long) = "night_$childId"
    private fun doneKey(childId: Long) = "done_$childId"
}
