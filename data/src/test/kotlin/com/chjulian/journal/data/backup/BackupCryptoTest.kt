package com.chjulian.journal.data.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.nio.charset.StandardCharsets

class BackupCryptoTest {

    @Test
    fun `encrypt and decrypt roundtrip preserves plaintext`() {
        val original = "Contenido de prueba de mi diario personal.".toByteArray(StandardCharsets.UTF_8)
        val passphrase = "MiPasswordSegura#2026"

        val encrypted = BackupCrypto.encrypt(original, passphrase)
        assertFalse(encrypted.contentEquals(original))

        val decrypted = BackupCrypto.decrypt(encrypted, passphrase)
        assertArrayEquals(original, decrypted)
    }

    @Test
    fun `decrypt with wrong passphrase throws BackupCryptoException`() {
        val original = "Datos cifrados".toByteArray(StandardCharsets.UTF_8)
        val encrypted = BackupCrypto.encrypt(original, "correcta")

        assertThrows(BackupCryptoException::class.java) {
            BackupCrypto.decrypt(encrypted, "incorrecta")
        }
    }

    @Test
    fun `decrypt with tampered ciphertext fails authentication`() {
        val original = "Integridad verificada".toByteArray(StandardCharsets.UTF_8)
        val encrypted = BackupCrypto.encrypt(original, "clave-prueba")
        val tampered = encrypted.copyOf()
        tampered[tampered.lastIndex] = (tampered.last().toInt() xor 0xFF).toByte()

        assertThrows(BackupCryptoException::class.java) {
            BackupCrypto.decrypt(tampered, "clave-prueba")
        }
    }

    @Test
    fun `decrypt with tampered header fails authentication`() {
        val original = "Cabecera protegida".toByteArray(StandardCharsets.UTF_8)
        val encrypted = BackupCrypto.encrypt(original, "clave-prueba")
        val tamperedHeader = encrypted.copyOf()
        tamperedHeader[6] = (tamperedHeader[6].toInt() xor 0x01).toByte()

        assertThrows(BackupCryptoException::class.java) {
            BackupCrypto.decrypt(tamperedHeader, "clave-prueba")
        }
    }

    @Test
    fun `decrypt rejects invalid magic header`() {
        val invalid = ByteArray(100) { 0x42 }
        assertThrows(BackupCryptoException::class.java) {
            BackupCrypto.decrypt(invalid, "clave")
        }
    }
}
