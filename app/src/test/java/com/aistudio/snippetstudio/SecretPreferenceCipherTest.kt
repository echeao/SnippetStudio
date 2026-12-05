package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.data.local.SecretPreferenceCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * 敏感偏好凭据加密器单元测试：
 * 覆盖 AES-256-GCM 加解密往返、随机 IV 防重放、旧版明文无损兼容与密文篡改拒绝
 */
class SecretPreferenceCipherTest {

    private fun createInMemoryKeyProvider(): SecretPreferenceCipher.SecretKeyProvider {
        val key: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        return SecretPreferenceCipher.SecretKeyProvider { key }
    }

    @Test
    fun testEncryptAndDecryptRoundTrip() {
        val provider = createInMemoryKeyProvider()
        val secret = "ghp_testToken1234567890_sensitive_value"

        val encrypted = SecretPreferenceCipher.encryptInternal(secret, provider)
        assertTrue("密文必须携带版本前缀", SecretPreferenceCipher.isEncrypted(encrypted))
        assertFalse("密文不得包含明文片段", encrypted.contains("ghp_testToken"))

        val decrypted = SecretPreferenceCipher.decryptInternal(encrypted, provider)
        assertEquals("解密后应与原始明文完全一致", secret, decrypted)
    }

    @Test
    fun testEncryptProducesDifferentCiphertextForSamePlaintext() {
        val provider = createInMemoryKeyProvider()
        val secret = "sk-test-api-key-999999"

        val first = SecretPreferenceCipher.encryptInternal(secret, provider)
        val second = SecretPreferenceCipher.encryptInternal(secret, provider)

        assertNotEquals("每次加密应使用随机 IV，生成不同密文", first, second)
        assertEquals(secret, SecretPreferenceCipher.decryptInternal(first, provider))
        assertEquals(secret, SecretPreferenceCipher.decryptInternal(second, provider))
    }

    @Test
    fun testEmptyAndLegacyPlaintextCompatibility() {
        val provider = createInMemoryKeyProvider()

        assertEquals("", SecretPreferenceCipher.encryptInternal("", provider))
        assertEquals("", SecretPreferenceCipher.decryptInternal("", provider))
        assertEquals("", SecretPreferenceCipher.decryptInternal(null, provider))

        // 模拟旧版升级前保存的明文 Token
        val legacyPlain = "ghp_legacy_plaintext_token"
        assertFalse(SecretPreferenceCipher.isEncrypted(legacyPlain))
        assertEquals(legacyPlain, SecretPreferenceCipher.decryptInternal(legacyPlain, provider))
    }

    @Test
    fun testTamperedCiphertextReturnsEmptySafely() {
        val provider = createInMemoryKeyProvider()
        val encrypted = SecretPreferenceCipher.encryptInternal("sk-secret-key", provider)

        // 篡改密文末尾字符，触发 GCM 认证标签校验失败
        val tampered = encrypted.dropLast(2) + if (encrypted.endsWith("AA")) "BB" else "AA"
        assertEquals("被篡改的密文必须安全拒绝并返回空串", "", SecretPreferenceCipher.decryptInternal(tampered, provider))

        // 损坏的 Base64 格式同样不得抛异常崩溃
        assertEquals("", SecretPreferenceCipher.decryptInternal("${SecretPreferenceCipher.CIPHER_PREFIX}!!!invalid!!!", provider))
    }
}
