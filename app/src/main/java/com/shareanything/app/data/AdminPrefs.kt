package com.shareanything.app.data

import android.content.Context
import android.util.Base64
import com.shareanything.app.AppConfig
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Stores the admin passcode (salted PBKDF2 hash, never the plain text) and the fingerprint
 * setting on this device. Until the passcode is changed, [AppConfig.ADMIN_PASSCODE] is used.
 */
class AdminPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("admin_prefs", Context.MODE_PRIVATE)

    var biometricEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC, false)
        set(value) {
            prefs.edit().putBoolean(KEY_BIOMETRIC, value).apply()
        }

    fun verify(code: String): Boolean {
        val salt = prefs.getString(KEY_SALT, null)
        val hash = prefs.getString(KEY_HASH, null)
        if (salt == null || hash == null) return code == AppConfig.ADMIN_PASSCODE
        return MessageDigest.isEqual(hash(code, salt).toByteArray(), hash.toByteArray())
    }

    fun change(newCode: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        prefs.edit()
            .putString(KEY_SALT, salt)
            .putString(KEY_HASH, hash(newCode, salt))
            .apply()
    }

    private fun hash(code: String, salt: String): String {
        val spec = PBEKeySpec(code.toCharArray(), Base64.decode(salt, Base64.NO_WRAP), ITERATIONS, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    private companion object {
        const val KEY_SALT = "salt"
        const val KEY_HASH = "hash"
        const val KEY_BIOMETRIC = "biometric"
        const val ITERATIONS = 20_000
    }
}
