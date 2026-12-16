package com.turtlenook.app.domain

/**
 * Slows down guessing of the parent PIN (for example by a curious child).
 * After [maxAttempts] wrong tries, entry is locked for [lockMillis]. Pure logic for testing.
 */
class PinLockout(
    private val maxAttempts: Int = 5,
    private val lockMillis: Long = 30_000L,
) {
    private var failures = 0
    private var lockedUntil = 0L

    fun isLocked(now: Long): Boolean = now < lockedUntil

    fun secondsLeft(now: Long): Long = if (isLocked(now)) ((lockedUntil - now) + 999) / 1000 else 0

    /** Returns true if this failure triggered a lock. */
    fun recordFailure(now: Long): Boolean {
        failures++
        if (failures >= maxAttempts) {
            failures = 0
            lockedUntil = now + lockMillis
            return true
        }
        return false
    }

    fun attemptsLeft(): Int = maxAttempts - failures

    fun reset() {
        failures = 0
        lockedUntil = 0L
    }
}
