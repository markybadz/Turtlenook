package com.turtlenook.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Bedtime progress rules, kept free of Android so they can be unit tested.
 *
 * Progress is the set of step ids the child has ticked off tonight. A "night" runs from noon to
 * noon, so a routine that ends after midnight still counts as the same night, and tomorrow
 * evening always starts fresh.
 */
object BedtimeProgress {
    /** Hour of the day (local time) when a new night begins. */
    const val NEW_NIGHT_HOUR = 12

    /** The night a moment belongs to, as the date that night started on. */
    fun nightOf(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(nowMillis).atZone(zone).minusHours(NEW_NIGHT_HOUR.toLong()).toLocalDate()

    /**
     * Index of the step to do now: the number of steps, in order, that are already done.
     * Equal to [stepIds].size when the whole routine is finished.
     */
    fun currentIndex(stepIds: List<Long>, doneIds: Set<Long>): Int {
        val i = stepIds.indexOfFirst { it !in doneIds }
        return if (i < 0) stepIds.size else i
    }

    /** Done ids after ticking the current step. Ids of steps no longer in the routine are dropped. */
    fun markCurrentDone(stepIds: List<Long>, doneIds: Set<Long>): Set<Long> {
        val i = currentIndex(stepIds, doneIds)
        val kept = doneIds.filterTo(mutableSetOf()) { it in stepIds }
        if (i < stepIds.size) kept += stepIds[i]
        return kept
    }

    /** Done ids after "Back a step": the last finished step becomes the current one again. */
    fun backOne(stepIds: List<Long>, doneIds: Set<Long>): Set<Long> {
        val i = currentIndex(stepIds, doneIds)
        val kept = doneIds.filterTo(mutableSetOf()) { it in stepIds }
        if (i > 0) kept -= stepIds[i - 1]
        return kept
    }
}
