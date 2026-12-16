package com.turtlenook.app

import com.turtlenook.app.domain.PinHasher
import com.turtlenook.app.domain.PinLockout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinSecurityTest {
    @Test fun hash_verifiesCorrectPinOnly() {
        val salt = PinHasher.newSalt()
        val hash = PinHasher.hash("2580", salt)
        assertTrue(PinHasher.verify("2580", salt, hash))
        assertFalse(PinHasher.verify("2581", salt, hash))
    }

    @Test fun hash_neverStoresPinAndUsesSalt() {
        val a = PinHasher.hash("2580", PinHasher.newSalt())
        val b = PinHasher.hash("2580", PinHasher.newSalt())
        assertNotEquals(a, b)
        assertFalse(a.contains("2580"))
        assertEquals(64, a.length) // 256-bit key, hex encoded
    }

    @Test fun lockout_locksAfterFiveFailuresThenUnlocks() {
        val lock = PinLockout(maxAttempts = 5, lockMillis = 30_000)
        val t0 = 1_000_000L
        repeat(4) { assertFalse(lock.recordFailure(t0)) }
        assertEquals(1, lock.attemptsLeft())
        assertTrue(lock.recordFailure(t0))
        assertTrue(lock.isLocked(t0 + 1))
        assertEquals(30, lock.secondsLeft(t0))
        assertFalse(lock.isLocked(t0 + 30_000))
    }

    @Test fun lockoutDoublesAndSurvivesRestore() {
        val t0 = 1_000_000L
        val lock = PinLockout(maxAttempts = 5, lockMillis = 30_000)
        repeat(5) { lock.recordFailure(t0) }
        assertEquals(30, lock.secondsLeft(t0))
        // Leaving the screen and coming back restores the same state.
        val again = PinLockout(maxAttempts = 5, lockMillis = 30_000, initial = lock.state)
        assertTrue(again.isLocked(t0 + 1))
        val t1 = t0 + 31_000
        repeat(5) { again.recordFailure(t1) }
        assertEquals(60, again.secondsLeft(t1))
        again.reset()
        assertFalse(again.isLocked(t1))
    }
}
