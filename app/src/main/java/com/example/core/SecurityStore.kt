package com.example.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

private val Context.growPrefsDataStore by preferencesDataStore(name = "grow_secure_prefs")

/**
 * Stores theme preferences, biometric toggle, lockout timers, and AES-GCM Keystore-wrapped
 * PBKDF2-HMAC-SHA256 salted 6-digit PIN hashes. Never stores plaintext PINs anywhere.
 */
class SecurityStore(private val context: Context) {
    private val keyAlias = "grow_group_pin_aes_key"
    private val themeKey = stringPreferencesKey("theme_preference")

    private fun pinHashKey(uid: String) = stringPreferencesKey("pin_hash_$uid")
    private fun pinSaltKey(uid: String) = stringPreferencesKey("pin_salt_$uid")
    private fun biometricKey(uid: String) = booleanPreferencesKey("bio_enabled_$uid")
    private fun failedAttemptsKey(uid: String) = intPreferencesKey("pin_fails_$uid")
    private fun lockoutUntilKey(uid: String) = longPreferencesKey("pin_lock_until_$uid")

    val themePreference: Flow<ThemePreference> = context.growPrefsDataStore.data.map { prefs ->
        ThemePreference.fromRaw(prefs[themeKey])
    }

    suspend fun setThemePreference(pref: ThemePreference) {
        context.growPrefsDataStore.edit { prefs ->
            prefs[themeKey] = pref.name
        }
    }

    suspend fun hasPin(uid: String): Boolean {
        val prefs = context.growPrefsDataStore.data.first()
        return !prefs[pinHashKey(uid)].isNullOrBlank() && !prefs[pinSaltKey(uid)].isNullOrBlank()
    }

    suspend fun isBiometricEnabled(uid: String): Boolean {
        val prefs = context.growPrefsDataStore.data.first()
        return prefs[biometricKey(uid)] ?: false
    }

    suspend fun setBiometricEnabled(uid: String, enabled: Boolean) {
        context.growPrefsDataStore.edit { prefs ->
            prefs[biometricKey(uid)] = enabled
        }
    }

    suspend fun savePin(uid: String, pin: String) {
        require(pin.length == 6 && pin.all { it.isDigit() }) { "PIN must be exactly 6 digits." }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2Hash(pin, salt)
        val encryptedHash = encryptWithKeystore(hash)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        context.growPrefsDataStore.edit { prefs ->
            prefs[pinHashKey(uid)] = encryptedHash
            prefs[pinSaltKey(uid)] = saltB64
            prefs[failedAttemptsKey(uid)] = 0
            prefs[lockoutUntilKey(uid)] = 0L
        }
    }

    suspend fun clearPin(uid: String) {
        context.growPrefsDataStore.edit { prefs ->
            prefs.remove(pinHashKey(uid))
            prefs.remove(pinSaltKey(uid))
            prefs[failedAttemptsKey(uid)] = 0
            prefs[lockoutUntilKey(uid)] = 0L
        }
    }

    suspend fun getLockoutRemainingSeconds(uid: String): Int {
        val prefs = context.growPrefsDataStore.data.first()
        val until = prefs[lockoutUntilKey(uid)] ?: 0L
        val diffMs = until - System.currentTimeMillis()
        return if (diffMs > 0L) ((diffMs + 999L) / 1000L).toInt() else 0
    }

    suspend fun verifyPin(uid: String, pin: String): PinVerifyResult {
        val lockSecs = getLockoutRemainingSeconds(uid)
        if (lockSecs > 0) return PinVerifyResult.Locked(lockSecs)

        val prefs = context.growPrefsDataStore.data.first()
        val encHash = prefs[pinHashKey(uid)] ?: return PinVerifyResult.NotConfigured
        val saltB64 = prefs[pinSaltKey(uid)] ?: return PinVerifyResult.NotConfigured

        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val storedHash = try {
            decryptWithKeystore(encHash)
        } catch (_: Exception) {
            return PinVerifyResult.NotConfigured
        }
        val candidateHash = pbkdf2Hash(pin, salt)
        val matches = MessageDigest.isEqual(storedHash, candidateHash)

        if (matches) {
            context.growPrefsDataStore.edit { p ->
                p[failedAttemptsKey(uid)] = 0
                p[lockoutUntilKey(uid)] = 0L
            }
            return PinVerifyResult.Success
        }

        val nextFails = (prefs[failedAttemptsKey(uid)] ?: 0) + 1
        var lockSeconds = 0
        if (nextFails >= 5) {
            lockSeconds = when {
                nextFails >= 10 -> 300
                nextFails >= 7 -> 120
                else -> 30
            }
        }
        context.growPrefsDataStore.edit { p ->
            p[failedAttemptsKey(uid)] = nextFails
            if (lockSeconds > 0) {
                p[lockoutUntilKey(uid)] = System.currentTimeMillis() + lockSeconds * 1000L
            }
        }
        return if (lockSeconds > 0) {
            PinVerifyResult.Locked(lockSeconds)
        } else {
            PinVerifyResult.Invalid(remainingAttempts = (5 - nextFails).coerceAtLeast(0))
        }
    }

    private fun pbkdf2Hash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 12_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        gen.init(spec)
        return gen.generateKey()
    }

    private fun encryptWithKeystore(plain: ByteArray): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plain)
        val combined = ByteArray(1 + iv.size + cipherBytes.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptWithKeystore(encoded: String): ByteArray {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        val ivLen = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(cipherBytes)
    }
}

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data object NotConfigured : PinVerifyResult
    data class Invalid(val remainingAttempts: Int) : PinVerifyResult
    data class Locked(val secondsRemaining: Int) : PinVerifyResult
}
