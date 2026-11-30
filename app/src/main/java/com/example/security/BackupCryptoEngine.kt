package com.example.security

import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object BackupCryptoEngine {
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val AES_GCM_ALGORITHM = "AES/GCM/NoPadding"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH = 256
    private const val SALT_LENGTH = 32
    private const val IV_LENGTH = 12
    private const val TAG_LENGTH_BITS = 128

    fun computeSha256(data: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(data.toByteArray(StandardCharsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }

    /**
     * Encrypts plain JSON payload with AES-256-GCM using key derived from user passphrase.
     */
    fun encryptBackup(payloadJson: String, passphrase: String): ByteArray {
        require(passphrase.isNotBlank()) { "Backup passphrase cannot be empty" }

        val random = SecureRandom()
        val salt = ByteArray(SALT_LENGTH)
        random.nextBytes(salt)

        val iv = ByteArray(IV_LENGTH)
        random.nextBytes(iv)

        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val keyBytes = factory.generateSecret(spec).encoded
        val secretKey = SecretKeySpec(keyBytes, "AES")

        val cipher = Cipher.getInstance(AES_GCM_ALGORITHM)
        val gcmSpec = GCMParameterSpec(TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec)

        val ciphertext = cipher.doFinal(payloadJson.toByteArray(StandardCharsets.UTF_8))

        // Encapsulate into JSON container with base64 components
        val container = JSONObject().apply {
            put("version", 1)
            put("salt", Base64Utils.encode(salt))
            put("iv", Base64Utils.encode(iv))
            put("ciphertext", Base64Utils.encode(ciphertext))
            put("checksum", computeSha256(payloadJson))
        }

        return container.toString(2).toByteArray(StandardCharsets.UTF_8)
    }

    /**
     * Decrypts backup file bytes with user passphrase and verifies SHA-256 integrity.
     */
    fun decryptBackup(encryptedBytes: ByteArray, passphrase: String): String {
        require(passphrase.isNotBlank()) { "Backup passphrase cannot be empty" }

        val containerStr = String(encryptedBytes, StandardCharsets.UTF_8)
        val container = JSONObject(containerStr)

        val salt = Base64Utils.decode(container.getString("salt"))
        val iv = Base64Utils.decode(container.getString("iv"))
        val ciphertext = Base64Utils.decode(container.getString("ciphertext"))
        val expectedChecksum = container.getString("checksum")

        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val keyBytes = factory.generateSecret(spec).encoded
        val secretKey = SecretKeySpec(keyBytes, "AES")

        val cipher = Cipher.getInstance(AES_GCM_ALGORITHM)
        val gcmSpec = GCMParameterSpec(TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)

        val decryptedBytes = cipher.doFinal(ciphertext)
        val decryptedJson = String(decryptedBytes, StandardCharsets.UTF_8)

        val actualChecksum = computeSha256(decryptedJson)
        if (actualChecksum != expectedChecksum) {
            throw SecurityException("Backup integrity check failed: payload checksum mismatch")
        }

        return decryptedJson
    }
}
