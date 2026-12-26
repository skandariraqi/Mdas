package com.example.data.local

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object PasswordHasher {
    private const val PBKDF2_PREFIX = "pbkdf2:"
    private const val PBKDF2_ITERATIONS = 32_000
    private const val KEY_LENGTH_BITS = 256

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, salt: String): String {
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt.toByteArray(Charsets.UTF_8),
            PBKDF2_ITERATIONS,
            KEY_LENGTH_BITS
        )
        return runCatching {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val hashBytes = factory.generateSecret(spec).encoded
            PBKDF2_PREFIX + hashBytes.joinToString("") { "%02x".format(it) }
        }.getOrElse {
            legacySha256(password, salt)
        }
    }

    fun verify(password: String, salt: String, expectedHash: String): Boolean {
        val candidate = if (expectedHash.startsWith(PBKDF2_PREFIX)) {
            hashPassword(password, salt)
        } else {
            legacySha256(password, salt)
        }
        return MessageDigest.isEqual(
            candidate.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun legacySha256(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val combined = "$salt:$password".toByteArray(Charsets.UTF_8)
        val hashBytes = digest.digest(combined)
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}

object ChatCryptoHelper {
    private const val CIPHER_PREFIX = "enc:v1:"
    private val VERIFICATION_EMOJIS = listOf(
        "🔐", "🛡️", "🌟", "🧭", "🔑", "💎", "🌿", "⚡",
        "🛰️", "🎯", "🔥", "🌊", "🦅", "🌙", "☀️", "🏛️"
    )

    fun buildKeyFingerprintHex(seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("liqaa-e2e:$seed".toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02X".format(it) }
            .chunked(4)
            .joinToString("-")
    }

    fun buildVerificationEmojis(seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("liqaa-emoji:$seed".toByteArray(Charsets.UTF_8))
        return (0 until 4).joinToString(" ") { idx ->
            val unsigned = digest[idx].toInt() and 0xFF
            VERIFICATION_EMOJIS[unsigned % VERIFICATION_EMOJIS.size]
        }
    }

    fun encryptText(plainText: String, conversationSecret: String): String {
        if (plainText.isBlank() || plainText.startsWith(CIPHER_PREFIX)) return plainText
        return runCatching {
            val keyBytes = MessageDigest.getInstance("SHA-256")
                .digest(conversationSecret.toByteArray(Charsets.UTF_8))
            val keySpec = SecretKeySpec(keyBytes, "AES")
            val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = iv + encrypted
            CIPHER_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrDefault(plainText)
    }

    fun decryptText(payload: String, conversationSecret: String): String {
        if (!payload.startsWith(CIPHER_PREFIX)) return payload
        return runCatching {
            val raw = Base64.decode(payload.removePrefix(CIPHER_PREFIX), Base64.NO_WRAP)
            if (raw.size <= 12) return payload
            val iv = raw.copyOfRange(0, 12)
            val cipherBytes = raw.copyOfRange(12, raw.size)
            val keyBytes = MessageDigest.getInstance("SHA-256")
                .digest(conversationSecret.toByteArray(Charsets.UTF_8))
            val keySpec = SecretKeySpec(keyBytes, "AES")
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault(payload)
    }
}
