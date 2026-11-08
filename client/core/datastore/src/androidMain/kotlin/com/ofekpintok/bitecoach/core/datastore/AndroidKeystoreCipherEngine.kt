package com.ofekpintok.bitecoach.core.datastore

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

public class AndroidKeystoreCipherEngine(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) : CipherEngine {

    @Synchronized
    override fun encrypt(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plaintext)
        return ByteArray(1 + iv.size + encrypted.size).apply {
            this[0] = iv.size.toByte()
            iv.copyInto(this, destinationOffset = 1)
            encrypted.copyInto(this, destinationOffset = 1 + iv.size)
        }
    }

    @Synchronized
    override fun decrypt(ciphertext: ByteArray): ByteArray {
        require(ciphertext.size > 1) { "Invalid ciphertext payload" }
        val ivSize = ciphertext[0].toInt() and 0xFF
        require(ivSize in 12..16 && ciphertext.size > 1 + ivSize) { "Invalid GCM IV length" }
        val iv = ciphertext.copyOfRange(1, 1 + ivSize)
        val payload = ciphertext.copyOfRange(1 + ivSize, ciphertext.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return cipher.doFinal(payload)
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
        if (existing != null) {
            return existing.secretKey
        }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(AES_KEY_SIZE_BITS)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    public companion object {
        private const val ANDROID_KEYSTORE: String = "AndroidKeyStore"
        private const val TRANSFORMATION: String = "AES/GCM/NoPadding"
        private const val AES_KEY_SIZE_BITS: Int = 256
        private const val GCM_TAG_LENGTH_BITS: Int = 128
        public const val DEFAULT_KEY_ALIAS: String = "bitecoach_secure_storage_master_key_v1"
    }
}

internal class JvmAesGcmCipherEngine(
    private val secretKey: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
) : CipherEngine {
    private val secureRandom = SecureRandom()

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val iv = ByteArray(12).also(secureRandom::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plaintext)
        return ByteArray(1 + iv.size + encrypted.size).apply {
            this[0] = iv.size.toByte()
            iv.copyInto(this, destinationOffset = 1)
            encrypted.copyInto(this, destinationOffset = 1 + iv.size)
        }
    }

    override fun decrypt(ciphertext: ByteArray): ByteArray {
        require(ciphertext.size > 1) { "Invalid ciphertext payload" }
        val ivSize = ciphertext[0].toInt() and 0xFF
        require(ivSize == 12 && ciphertext.size > 1 + ivSize) { "Invalid GCM IV length" }
        val iv = ciphertext.copyOfRange(1, 1 + ivSize)
        val payload = ciphertext.copyOfRange(1 + ivSize, ciphertext.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        return cipher.doFinal(payload)
    }
}

public actual object PlatformTestCipherEngine {
    public actual fun createAesGcmEngine(): CipherEngine = JvmAesGcmCipherEngine()
}
