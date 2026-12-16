package com.turtlenook.app.domain

/**
 * Slows down guessing of the parent PIN (for example by a curious child).
 * After [maxAttempts] wrong tries, entry is locked. Each new lock doubles the wait
 * (30 s, 1 min, 2 min ... up to [maxLockMillis]) until the right PIN is entered.
 * State is saved by the caller (see [State]) so leaving the screen does not reset it.
 * Pure logic for testing.
 */
class PinLockout(
    private val maxAttempts: Int = 5,
    private val lockMillis: Long = 30_000L,
    private val maxLockMillis: Long = 15 * 60_000L,
    initial: State = State(),
) {
    data class State(val failures: Int = 0, val lockedUntil: Long = 0L, val locks: Int = 0)

    private var failures = initial.failures
    private var lockedUntil = initial.lockedUntil
    private var locks = initial.locks

    val state: State get() = State(failures, lockedUntil, locks)

    fun isLocked(now: Long): Boolean = now < lockedUntil

    fun secondsLeft(now: Long): Long = if (isLocked(now)) ((lockedUntil - now) + 999) / 1000 else 0

    /** Returns true if this failure triggered a lock. */
    fun recordFailure(now: Long): Boolean {
        failures++
        if (failures >= maxAttempts) {
            failures = 0
            val wait = (lockMillis shl locks.coerceAtMost(20)).coerceAtMost(maxLockMillis)
            locks++
            lockedUntil = now + wait
            return true
        }
        return false
    }

    fun attemptsLeft(): Int = maxAttempts - failures

    fun reset() {
        failures = 0
        lockedUntil = 0L
        locks = 0
    }
}
