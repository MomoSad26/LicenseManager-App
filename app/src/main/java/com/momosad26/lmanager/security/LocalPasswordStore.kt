package com.momosad26.lmanager.security

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Stores a salted PBKDF2 verifier for the local app gate.
 * This gates the LManager UI; it is not a replacement for device-level security.
 */
class LocalPasswordStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun isConfigured(): Boolean = preferences.contains(KEY_HASH) && preferences.contains(KEY_SALT)

    fun savePassword(password: String) {
        require(password.length >= MIN_PASSWORD_LENGTH)
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val hash = derive(password, salt)
        preferences.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
    }

    fun verifyPassword(password: String): Boolean {
        val saltText = preferences.getString(KEY_SALT, null) ?: return false
        val expectedText = preferences.getString(KEY_HASH, null) ?: return false
        return runCatching {
            val salt = Base64.decode(saltText, Base64.DEFAULT)
            val expected = Base64.decode(expectedText, Base64.DEFAULT)
            val actual = derive(password, salt)
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 10
        private const val PREFERENCES = "lmanager_local_security"
        private const val KEY_SALT = "password_salt"
        private const val KEY_HASH = "password_hash"
        private const val SALT_BYTES = 16
        private const val PBKDF2_ITERATIONS = 210_000
        private const val HASH_BITS = 256
    }
}
