package com.chjulian.journal.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {

    private val hasher = PinHasher()

    @Test
    fun `hash and verify returns true for matching pin`() {
        val hashed = hasher.hash("4829")

        assertTrue(hashed.hashBase64.isNotBlank())
        assertTrue(hashed.saltBase64.isNotBlank())
        assertTrue(hasher.verify("4829", hashed.hashBase64, hashed.saltBase64))
    }

    @Test
    fun `verify returns false for wrong pin`() {
        val hashed = hasher.hash("123456")

        assertFalse(hasher.verify("123455", hashed.hashBase64, hashed.saltBase64))
        assertFalse(hasher.verify("1234", hashed.hashBase64, hashed.saltBase64))
    }

    @Test
    fun `hash uses unique random salt for identical pins`() {
        val first = hasher.hash("9988")
        val second = hasher.hash("9988")

        assertNotEquals(first.saltBase64, second.saltBase64)
        assertNotEquals(first.hashBase64, second.hashBase64)
        assertTrue(hasher.verify("9988", first.hashBase64, first.saltBase64))
        assertTrue(hasher.verify("9988", second.hashBase64, second.saltBase64))
    }

    @Test
    fun `verify returns false safely for blank or invalid base64`() {
        assertFalse(hasher.verify("1234", "", ""))
        assertFalse(hasher.verify("1234", "%%%invalid%%%", "%%%invalid%%%"))
    }
}
