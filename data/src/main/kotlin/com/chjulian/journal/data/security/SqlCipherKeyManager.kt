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
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages the SQLCipher database passphrase wrapped by an Android Keystore AES-256-GCM key.
 * Passphrase bytes and key material are never logged.
 */
@Singleton
class SqlCipherKeyManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val lock = Any()

    @Volatile
    private var sqlCipherLoaded = false

    private val keyFile: File
        get() = File(File(context.filesDir, SECURITY_DIR), KEY_FILE_NAME)

    fun ensureSqlCipherLoaded() {
        if (sqlCipherLoaded) return
        synchronized(lock) {
            if (!sqlCipherLoaded) {
                System.loadLibrary(SQLCIPHER_LIB_NAME)
                sqlCipherLoaded = true
            }
        }
    }

    fun getOrCreatePassphrase(): ByteArray = synchronized(lock) {
        val file = keyFile
        if (file.exists() && file.length() > 0L) {
            return@synchronized unwrapPassphrase(file)
        }
        val passphrase = ByteArray(PASSPHRASE_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
        wrapAndPersist(passphrase, file)
        return@synchronized passphrase
    }

    private fun wrapAndPersist(passphrase: ByteArray, destination: File) {
        val parent = destination.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val secretKey = getOrCreateMasterKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(passphrase)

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
            error("No se pudo reemplazar el archivo de clave cifrada.")
        }
        if (!tempFile.renameTo(destination)) {
            tempFile.delete()
            error("No se pudo persistir el archivo de clave cifrada.")
        }
    }

    private fun unwrapPassphrase(source: File): ByteArray {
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

        val secretKey = getExistingMasterKey()
            ?: error("No se encontró la clave maestra en Android Keystore.")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return cipher.doFinal(encrypted)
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
        const val MASTER_KEY_ALIAS = "journal_sqlcipher_master_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val MASTER_KEY_SIZE_BITS = 256
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val PASSPHRASE_LENGTH_BYTES = 32
        private const val SECURITY_DIR = "security"
        private const val KEY_FILE_NAME = "db_key.enc"
        private const val SQLCIPHER_LIB_NAME = "sqlcipher"
        private const val MAX_IV_BYTES = 32
        private const val MAX_CIPHERTEXT_BYTES = 1024
    }
}
