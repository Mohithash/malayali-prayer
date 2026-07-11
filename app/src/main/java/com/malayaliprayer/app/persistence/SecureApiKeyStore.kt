package com.malayaliprayer.app.persistence

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecureApiKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): String? {
        val stored = prefs.getString(KEY_SECRET, null) ?: return null
        return runCatching { decrypt(stored) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun save(secret: String) {
        val trimmed = secret.trim()
        if (trimmed.isBlank()) {
            clear()
            return
        }
        prefs.edit().putString(KEY_SECRET, encrypt(trimmed)).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_SECRET).apply()
    }

    fun hasSecret(): Boolean = !load().isNullOrBlank()

    fun masked(): String {
        return maskSecret(load())
    }

    private fun encrypt(secret: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(secret.toByteArray(StandardCharsets.UTF_8))
        val payload = ByteBuffer.allocate(4 + iv.size + ciphertext.size)
            .putInt(iv.size)
            .put(iv)
            .put(ciphertext)
            .array()
        return Base64.getEncoder().encodeToString(payload)
    }

    private fun decrypt(encoded: String): String {
        val payload = Base64.getDecoder().decode(encoded)
        val buffer = ByteBuffer.wrap(payload)
        val ivLength = buffer.int
        require(ivLength in 12..32) { "Unexpected IV length." }
        val iv = ByteArray(ivLength).also(buffer::get)
        val ciphertext = ByteArray(buffer.remaining()).also(buffer::get)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return keyGenerator.generateKey()
    }

    companion object {
        private const val PREFS_NAME = "malayali_prayer_secure"
        private const val KEY_SECRET = "ai_api_key_encrypted"
        private const val KEY_ALIAS = "malayali_prayer_ai_api_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128

        fun maskSecret(secret: String?): String {
            val normalized = secret?.trim().orEmpty()
            if (normalized.isBlank()) return ""
            if (normalized.length <= 8) return "\u2022".repeat(normalized.length)
            return buildString {
                append(normalized.take(4))
                append("\u2022\u2022\u2022\u2022")
                append(normalized.takeLast(4))
            }
        }
    }
}
