package com.chjulian.journal.data.backup

import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts and decrypts backup archives using PBKDF2WithHmacSHA256 + AES/GCM/NoPadding.
 *
 * Binary layout:
 * - Magic: "JRNB" (4 bytes ASCII)
 * - Version: 1 (1 byte)
 * - Salt: 16 bytes
 * - IV: 12 bytes
 * - SHA-256(plaintext): 32 bytes
 * - Ciphertext + 128-bit GCM tag: remaining bytes
 *
 * The 65-byte header is also authenticated as GCM Additional Authenticated Data (AAD).
 */
object BackupCrypto {
    private val MAGIC = "JRNB".toByteArray(StandardCharsets.US_ASCII)
    private const val VERSION: Byte = 1
    private const val SALT_LENGTH = 16
    private const val IV_LENGTH = 12
    private const val HASH_LENGTH = 32
    private const val HEADER_LENGTH = 4 + 1 + SALT_LENGTH + IV_LENGTH + HASH_LENGTH
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val CIPHER_ALGORITHM = "AES/GCM/NoPadding"

    private val secureRandom = SecureRandom()

    fun encrypt(plaintext: ByteArray, passphrase: String): ByteArray {
        require(passphrase.isNotEmpty()) { "The password cannot be empty." }

        val salt = ByteArray(SALT_LENGTH).also(secureRandom::nextBytes)
        val iv = ByteArray(IV_LENGTH).also(secureRandom::nextBytes)
        val plaintextHash = sha256(plaintext)

        val header = ByteArray(HEADER_LENGTH)
        var offset = 0
        System.arraycopy(MAGIC, 0, header, offset, MAGIC.size)
        offset += MAGIC.size
        header[offset++] = VERSION
        System.arraycopy(salt, 0, header, offset, salt.size)
        offset += salt.size
        System.arraycopy(iv, 0, header, offset, iv.size)
        offset += iv.size
        System.arraycopy(plaintextHash, 0, header, offset, plaintextHash.size)

        val keyBytes = deriveKey(passphrase, salt)
        return try {
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            cipher.init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(keyBytes, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv),
            )
            cipher.updateAAD(header)
            val ciphertext = cipher.doFinal(plaintext)

            ByteArray(header.size + ciphertext.size).also { output ->
                System.arraycopy(header, 0, output, 0, header.size)
                System.arraycopy(ciphertext, 0, output, header.size, ciphertext.size)
            }
        } finally {
            keyBytes.fill(0)
        }
    }

    fun decrypt(payload: ByteArray, passphrase: String): ByteArray {
        require(passphrase.isNotEmpty()) { "The password cannot be empty." }
        if (payload.size <= HEADER_LENGTH) {
            throw BackupCryptoException(
                message = "The backup file is incomplete or damaged.",
                error = BackupCryptoError.CORRUPTED_OR_INCOMPLETE,
            )
        }

        val header = payload.copyOfRange(0, HEADER_LENGTH)
        val ciphertext = payload.copyOfRange(HEADER_LENGTH, payload.size)

        val magicMatches = header.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)
        if (!magicMatches) {
            throw BackupCryptoException(
                message = "The backup file format is not valid.",
                error = BackupCryptoError.INVALID_FORMAT,
            )
        }
        val version = header[MAGIC.size]
        if (version != VERSION) {
            throw BackupCryptoException(
                message = "This backup version is not supported.",
                error = BackupCryptoError.UNSUPPORTED_VERSION,
            )
        }

        var offset = MAGIC.size + 1
        val salt = header.copyOfRange(offset, offset + SALT_LENGTH)
        offset += SALT_LENGTH
        val iv = header.copyOfRange(offset, offset + IV_LENGTH)
        offset += IV_LENGTH
        val expectedHash = header.copyOfRange(offset, offset + HASH_LENGTH)

        val keyBytes = deriveKey(passphrase, salt)
        val plaintext = try {
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(keyBytes, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv),
            )
            cipher.updateAAD(header)
            cipher.doFinal(ciphertext)
        } catch (_: GeneralSecurityException) {
            throw BackupCryptoException(
                message = "Could not unlock the backup. Check the password or file integrity.",
                error = BackupCryptoError.DECRYPT_FAILED,
            )
        } finally {
            keyBytes.fill(0)
        }

        val actualHash = sha256(plaintext)
        if (!MessageDigest.isEqual(expectedHash, actualHash)) {
            plaintext.fill(0)
            throw BackupCryptoException(
                message = "The backup integrity check failed.",
                error = BackupCryptoError.INTEGRITY_FAILED,
            )
        }
        return plaintext
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): ByteArray {
        val chars = passphrase.toCharArray()
        return try {
            val spec = PBEKeySpec(chars, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
            try {
                SecretKeyFactory.getInstance(KDF_ALGORITHM).generateSecret(spec).encoded
            } finally {
                spec.clearPassword()
            }
        } finally {
            chars.fill('\u0000')
        }
    }

    private fun sha256(bytes: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(bytes)
}

enum class BackupCryptoError {
    CORRUPTED_OR_INCOMPLETE,
    INVALID_FORMAT,
    UNSUPPORTED_VERSION,
    DECRYPT_FAILED,
    INTEGRITY_FAILED,
}

class BackupCryptoException(
    message: String,
    val error: BackupCryptoError? = null,
) : SecurityException(message)
