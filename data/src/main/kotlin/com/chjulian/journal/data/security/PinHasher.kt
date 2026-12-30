package com.chjulian.journal.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

data class HashedPin(
    val hashBase64: String,
    val saltBase64: String,
)

/**
 * Pure JVM PBKDF2-HMAC-SHA256 PIN hasher with constant-time verification.
 */
@Singleton
class PinHasher @Inject constructor() {

    private val secureRandom = SecureRandom()

    fun hash(pin: String): HashedPin {
        val salt = ByteArray(SALT_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
        val derived = deriveKey(pin, salt)
        return try {
            val encoder = Base64.getEncoder()
            HashedPin(
                hashBase64 = encoder.encodeToString(derived),
                saltBase64 = encoder.encodeToString(salt),
            )
        } finally {
            derived.fill(0)
        }
    }

    fun verify(pin: String, expectedHashBase64: String, saltBase64: String): Boolean {
        if (expectedHashBase64.isBlank() || saltBase64.isBlank()) return false
        val decoder = Base64.getDecoder()
        val expectedHash = try {
            decoder.decode(expectedHashBase64)
        } catch (_: IllegalArgumentException) {
            return false
        }
        val salt = try {
            decoder.decode(saltBase64)
        } catch (_: IllegalArgumentException) {
            return false
        }
        val actualHash = deriveKey(pin, salt)
        return try {
            MessageDigest.isEqual(actualHash, expectedHash)
        } finally {
            actualHash.fill(0)
        }
    }

    private fun deriveKey(pin: String, salt: ByteArray): ByteArray {
        val pinChars = pin.toCharArray()
        val spec = PBEKeySpec(pinChars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            pinChars.fill('\u0000')
        }
    }

    companion object {
        const val ALGORITHM = "PBKDF2WithHmacSHA256"
        const val ITERATIONS = 120_000
        const val SALT_LENGTH_BYTES = 16
        const val KEY_LENGTH_BITS = 256
    }
}
