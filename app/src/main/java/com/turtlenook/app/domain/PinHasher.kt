package com.turtlenook.app.domain

import java.security.SecureRandom
import java.security.spec.KeySpec
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hashes the parent PIN with PBKDF2 and a random salt. The PIN itself is never stored.
 * Uses only JDK classes, so it works on Android and in plain JVM unit tests.
 */
object PinHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"

    fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.toHex()
    }

    fun hash(pin: String, saltHex: String): String {
        val spec: KeySpec = PBEKeySpec(pin.toCharArray(), saltHex.hexToBytes(), ITERATIONS, KEY_LENGTH_BITS)
        val key = SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        return key.toHex()
    }

    /** Constant-time comparison so timing does not leak how many characters matched. */
    fun verify(pin: String, saltHex: String, expectedHashHex: String): Boolean {
        val actual = hash(pin, saltHex)
        if (actual.length != expectedHashHex.length) return false
        var diff = 0
        for (i in actual.indices) diff = diff or (actual[i].code xor expectedHashHex[i].code)
        return diff == 0
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray =
        ByteArray(length / 2) { i -> substring(i * 2, i * 2 + 2).toInt(16).toByte() }
}
