package com.chjulian.journal.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores the user's cloud backup passphrase wrapped with a hardware-backed Android Keystore
 * AES-256-GCM key so scheduled background backups can encrypt archives without prompting.
 * Passphrase material is never logged.
 */
@Singleton
class CloudBackupPassphraseStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val lock = Any()

    private val storeFile: File
        get() = File(File(context.filesDir, SECURITY_DIR), STORE_FILE_NAME)

    fun save(passphrase: String) {
        if (passphrase.isBlank()) return
        synchronized(lock) {
            val plaintext = passphrase.toByteArray(StandardCharsets.UTF_8)
            try {
                val destination = storeFile
                val parent = destination.parentFile
                if (parent != null && !parent.exists()) {
                    parent.mkdirs()
                }
                val secretKey = getOrCreateMasterKey()
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, secretKey)
                val iv = cipher.iv
                val encrypted = cipher.doFinal(plaintext)

                val tempFile = File(destination.parentFile, "${destination.name}.tmp")
                DataOutputStream(FileOutputStream(tempFile)).use { output ->
                    output.writeInt(iv.size)
                    output.write(iv)
                    output.writeInt(encrypted.size)
                    output.write(encrypted)
                    output.flush()
                }
                if (destination.exists() && !destination.delete()) {
                    tempFile.delete()
                    error("No se pudo reemplazar la clave protegida de respaldo.")
                }
                if (!tempFile.renameTo(destination)) {
                    tempFile.delete()
                    error("No se pudo guardar la clave protegida de respaldo.")
                }
            } finally {
                plaintext.fill(0)
            }
        }
    }

    fun load(): String? = synchronized(lock) {
        val source = storeFile
        if (!source.exists() || source.length() <= 0L) return@synchronized null
        return@synchronized runCatching {
            val (iv, encrypted) = DataInputStream(FileInputStream(source)).use { input ->
                val ivLength = input.readInt()
                require(ivLength in 1..MAX_IV_BYTES) { "Longitud de IV inválida." }
                val ivBytes = ByteArray(ivLength)
                input.readFully(ivBytes)

                val cipherLength = input.readInt()
                require(cipherLength in 1..MAX_CIPHERTEXT_BYTES) { "Longitud de clave cifrada inválida." }
                val cipherBytes = ByteArray(cipherLength)
                input.readFully(cipherBytes)

                ivBytes to cipherBytes
            }

            val secretKey = getExistingMasterKey() ?: return@runCatching null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            val decrypted = cipher.doFinal(encrypted)
            try {
                String(decrypted, StandardCharsets.UTF_8).takeIf { it.isNotBlank() }
            } finally {
                decrypted.fill(0)
            }
        }.getOrNull()
    }

    fun hasSaved(): Boolean = synchronized(lock) {
        val file = storeFile
        file.exists() && file.length() > 0L
    }

    fun clear() = synchronized(lock) {
        val file = storeFile
        if (file.exists()) {
            file.delete()
        }
    }

    private fun getOrCreateMasterKey(): SecretKey {
        getExistingMasterKey()?.let { return it }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setKeySize(MASTER_KEY_SIZE_BITS)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun getExistingMasterKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(MASTER_KEY_ALIAS, null) as? SecretKey
    }

    companion object {
        const val MASTER_KEY_ALIAS = "journal_cloud_backup_passphrase_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val MASTER_KEY_SIZE_BITS = 256
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val SECURITY_DIR = "security"
        private const val STORE_FILE_NAME = "cloud_backup_passphrase.enc"
        private const val MAX_IV_BYTES = 32
        private const val MAX_CIPHERTEXT_BYTES = 4096
    }
}
