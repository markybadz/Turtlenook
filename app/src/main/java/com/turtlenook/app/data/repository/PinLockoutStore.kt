package com.turtlenook.app.data.repository

import android.content.Context
import com.turtlenook.app.domain.PinLockout

/** Keeps PIN lockout state across screens and app restarts, so pressing Back can't reset it. */
class PinLockoutStore(context: Context) {
    private val prefs = context.getSharedPreferences("turtlenook_pin_lockout", Context.MODE_PRIVATE)

    fun load(): PinLockout.State = PinLockout.State(
        failures = prefs.getInt(KEY_FAILURES, 0),
        lockedUntil = prefs.getLong(KEY_LOCKED_UNTIL, 0L),
        locks = prefs.getInt(KEY_LOCKS, 0),
    )

    fun save(state: PinLockout.State) {
        prefs.edit()
            .putInt(KEY_FAILURES, state.failures)
            .putLong(KEY_LOCKED_UNTIL, state.lockedUntil)
            .putInt(KEY_LOCKS, state.locks)
            .apply()
    }

    fun clear() = prefs.edit().clear().apply()

    private companion object {
        const val KEY_FAILURES = "failures"
        const val KEY_LOCKED_UNTIL = "locked_until"
        const val KEY_LOCKS = "locks"
    }
}
