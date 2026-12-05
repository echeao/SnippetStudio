package com.aistudio.snippetstudio.data.local

import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * =========================================================================================
 * 架构分层：本地数据持久层 (Local Data Layer)
 * 模块定位：敏感偏好凭据硬件加密器 (AndroidKeyStore AES-256-GCM Cipher)
 *
 * 【安全设计要点】：
 * 1. 零额外第三方依赖：直接基于 Android 原生 `AndroidKeyStore` 与标准 JCE `AES/GCM/NoPadding`
 *    实现带认证标签的对称加密（AEAD），规避已弃用的 `security-crypto` 库。
 * 2. 密钥隔离：主密钥生成并常驻于系统级硬件安全模块/Keystore，永不以明文形式出现在应用内存或磁盘。
 * 3. 无损平滑迁移：通过 `enc_v1:` 版本前缀区分密文与旧版明文，首次读取旧明文后静默加密回写，
 *    保证存量用户的 GitHub PAT 与 AI API Key 升级无感且不丢失。
 * =========================================================================================
 */
object SecretPreferenceCipher {

    private const val TAG = "SecretPreferenceCipher"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "snippet_studio_secret_prefs_aes_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val GCM_IV_LENGTH_BYTES = 12
    internal const val CIPHER_PREFIX = "enc_v1:"

    private val keyLock = Any()

    /**
     * 密钥提供器抽象，默认使用系统 AndroidKeyStore；单元测试可替换为内存密钥以便纯 JVM 验证。
     */
    internal fun interface SecretKeyProvider {
        fun getOrCreateKey(): SecretKey
    }

    private val defaultKeyProvider = SecretKeyProvider {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return@SecretKeyProvider it }

        // 双重检查锁：防止冷启动多线程并发初始化时重复生成并覆盖同一 KEY_ALIAS
        synchronized(keyLock) {
            val freshKeyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existingKey = freshKeyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existingKey != null) {
                existingKey
            } else {
                val keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    KEYSTORE_PROVIDER
                )
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
                keyGenerator.init(spec)
                keyGenerator.generateKey()
            }
        }
    }

    /**
     * 判断给定字符串是否已采用当前密文格式编码
     */
    fun isEncrypted(value: String?): Boolean {
        return !value.isNullOrEmpty() && value.startsWith(CIPHER_PREFIX)
    }

    /**
     * 加密敏感明文字符串（空字符串直接透传为空字符串，不生成无意义密文）
     *
     * @param plainText 待加密的敏感凭据明文
     * @return 带版本前缀的 Base64 密文字符串；若底层 Keystore 在极端环境不可用，记录警告并回退
     */
    fun encrypt(plainText: String): String {
        return encryptInternal(plainText, defaultKeyProvider)
    }

    /**
     * 解密密文字符串；若输入不带密文前缀则按旧版明文兼容返回
     *
     * @param storedValue 从 SharedPreferences 读取的原始字符串
     * @return 解密后的敏感凭据明文；若密文被篡改或密钥失效则安全返回空字符串
     */
    fun decrypt(storedValue: String?): String {
        return decryptInternal(storedValue, defaultKeyProvider)
    }

    /**
     * 从 SharedPreferences 读取敏感字段并在检测到旧版明文时静默回写为密文（无损平滑迁移）
     *
     * @param prefs 目标 SharedPreferences 实例
     * @param key 键名（如 `git_token` 或 `ai_api_key`）
     * @return 解密后的明文凭据
     */
    fun readAndMigrate(prefs: SharedPreferences, key: String): String {
        val raw = prefs.getString(key, null) ?: return ""
        if (raw.isEmpty()) return ""

        if (isEncrypted(raw)) {
            return decrypt(raw)
        }

        // 检测到旧版明文凭据：先保留明文返回值，再异步加密回写落盘完成平滑迁移
        val encrypted = encrypt(raw)
        if (isEncrypted(encrypted)) {
            prefs.edit().putString(key, encrypted).apply()
        }
        return raw
    }

    internal fun encryptInternal(
        plainText: String,
        keyProvider: SecretKeyProvider
    ): String {
        if (plainText.isEmpty()) return ""
        return try {
            val secretKey = keyProvider.getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            // AndroidKeyStore 要求加密时由系统自动生成随机 IV，若为空则不可伪造无关 IV
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = requireNotNull(cipher.iv) { "AES-GCM Cipher 未返回有效随机 IV" }
            val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))

            // 组装载荷：[12 字节 IV][GCM 密文 + 16 字节认证 Tag]
            val payload = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, payload, 0, iv.size)
            System.arraycopy(cipherBytes, 0, payload, iv.size, cipherBytes.size)

            CIPHER_PREFIX + Base64.getEncoder().encodeToString(payload)
        } catch (e: Exception) {
            safeLogWarn("敏感凭据加密失败，已降级保持兼容: ${e.javaClass.simpleName}")
            plainText
        }
    }

    internal fun decryptInternal(
        storedValue: String?,
        keyProvider: SecretKeyProvider
    ): String {
        if (storedValue.isNullOrEmpty()) return ""
        if (!storedValue.startsWith(CIPHER_PREFIX)) {
            // 兼容尚未迁移的旧版明文值
            return storedValue
        }

        return try {
            val encodedPayload = storedValue.removePrefix(CIPHER_PREFIX)
            val payload = Base64.getDecoder().decode(encodedPayload)
            if (payload.size <= GCM_IV_LENGTH_BYTES) {
                safeLogWarn("密文载荷长度异常，已拒绝解析")
                return ""
            }

            val iv = payload.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val cipherBytes = payload.copyOfRange(GCM_IV_LENGTH_BYTES, payload.size)

            val secretKey = keyProvider.getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            val plainBytes = cipher.doFinal(cipherBytes)
            String(plainBytes, StandardCharsets.UTF_8)
        } catch (e: GeneralSecurityException) {
            safeLogWarn("密文认证失败或密钥已重置，已安全清空返回值: ${e.javaClass.simpleName}")
            ""
        } catch (e: IllegalArgumentException) {
            safeLogWarn("密文 Base64 格式损坏，已安全清空返回值")
            ""
        } catch (e: Exception) {
            safeLogWarn("解密发生非预期异常: ${e.javaClass.simpleName}")
            ""
        }
    }

    /**
     * 安全日志输出：兼容纯 JVM 单元测试环境（避免 android.util.Log 未 mock 抛出 RuntimeException）
     */
    private fun safeLogWarn(message: String) {
        try {
            Log.w(TAG, message)
        } catch (_: RuntimeException) {
            // 单元测试环境下 android.util.Log.w 不可用，静默忽略
        }
    }
}
