package com.malayaliprayer.app.persistence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecureApiKeyStoreTest {
    @Test
    fun masksSecretsWithoutExposingMiddleCharacters() {
        val masked = SecureApiKeyStore.maskSecret("sk-test-1234567890")

        assertTrue(masked.startsWith("sk-t"))
        assertTrue(masked.endsWith("7890"))
        assertTrue(masked.contains("\u2022"))
    }

    @Test
    fun shortSecretsAreFullyMasked() {
        assertEquals("\u2022\u2022\u2022\u2022", SecureApiKeyStore.maskSecret("abcd"))
        assertEquals("", SecureApiKeyStore.maskSecret(null))
    }
}
