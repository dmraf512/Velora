package com.example.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.securityDataStore by preferencesDataStore(name = "velora_security_prefs")

object SecurityManager {
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH = 256
    private const val SALT_LENGTH = 32

    private val PIN_HASH_KEY = stringPreferencesKey("security_pin_hash")
    private val PIN_SALT_KEY = stringPreferencesKey("security_pin_salt")
    private val PIN_ENABLED_KEY = booleanPreferencesKey("security_pin_enabled")
    private val BIOMETRIC_ENABLED_KEY = booleanPreferencesKey("security_biometric_enabled")
    private val LOCK_TIMEOUT_KEY = intPreferencesKey("security_lock_timeout_minutes")
    private val LAST_BACKGROUND_AT_KEY = longPreferencesKey("security_last_background_at_millis")

    fun hashPin(pin: String, salt: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val hash = factory.generateSecret(spec).encoded
        return Base64Utils.encode(hash)
    }

    fun generateSalt(): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LENGTH)
        random.nextBytes(salt)
        return salt
    }

    suspend fun isPinEnabled(context: Context): Boolean {
        return context.securityDataStore.data.map { it[PIN_ENABLED_KEY] ?: false }.first()
    }

    fun isPinEnabledFlow(context: Context): Flow<Boolean> {
        return context.securityDataStore.data.map { it[PIN_ENABLED_KEY] ?: false }
    }

    fun isBiometricEnabledFlow(context: Context): Flow<Boolean> {
        return context.securityDataStore.data.map { it[BIOMETRIC_ENABLED_KEY] ?: false }
    }

    fun lockTimeoutMinutesFlow(context: Context): Flow<Int> {
        return context.securityDataStore.data.map { it[LOCK_TIMEOUT_KEY] ?: 1 }
    }

    suspend fun getLockTimeoutMinutes(context: Context): Int {
        return context.securityDataStore.data.map { it[LOCK_TIMEOUT_KEY] ?: 1 }.first()
    }

    suspend fun setLockTimeoutMinutes(context: Context, minutes: Int) {
        context.securityDataStore.edit { prefs ->
            prefs[LOCK_TIMEOUT_KEY] = minutes.coerceAtLeast(-1)
        }
    }

    suspend fun markBackgroundedAt(context: Context, millis: Long = System.currentTimeMillis()) {
        context.securityDataStore.edit { prefs ->
            prefs[LAST_BACKGROUND_AT_KEY] = millis
        }
    }

    suspend fun shouldAutoLockOnForeground(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val prefs = context.securityDataStore.data.first()
        val pinEnabled = prefs[PIN_ENABLED_KEY] ?: false
        if (!pinEnabled) return false
        val timeoutMin = prefs[LOCK_TIMEOUT_KEY] ?: 1
        if (timeoutMin < 0) return false
        val bgAt = prefs[LAST_BACKGROUND_AT_KEY] ?: 0L
        if (bgAt <= 0L) return false
        if (timeoutMin == 0) return true
        return (nowMillis - bgAt) >= (timeoutMin.toLong() * 60_000L)
    }

    suspend fun setPin(context: Context, pin: String) {
        val salt = generateSalt()
        val saltStr = Base64Utils.encode(salt)
        val hashStr = hashPin(pin, salt)

        context.securityDataStore.edit { prefs ->
            prefs[PIN_SALT_KEY] = saltStr
            prefs[PIN_HASH_KEY] = hashStr
            prefs[PIN_ENABLED_KEY] = true
        }
    }

    suspend fun verifyPin(context: Context, enteredPin: String): Boolean {
        val prefs = context.securityDataStore.data.first()
        val saltStr = prefs[PIN_SALT_KEY] ?: return false
        val savedHash = prefs[PIN_HASH_KEY] ?: return false
        val salt = Base64Utils.decode(saltStr)
        val computedHash = hashPin(enteredPin, salt)
        return computedHash == savedHash
    }

    suspend fun disablePin(context: Context) {
        context.securityDataStore.edit { prefs ->
            prefs[PIN_ENABLED_KEY] = false
            prefs[BIOMETRIC_ENABLED_KEY] = false
            prefs.remove(PIN_HASH_KEY)
            prefs.remove(PIN_SALT_KEY)
        }
    }

    suspend fun setBiometricEnabled(context: Context, enabled: Boolean) {
        context.securityDataStore.edit { prefs ->
            prefs[BIOMETRIC_ENABLED_KEY] = enabled
        }
    }

    fun isBiometricHardwareAvailable(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val res = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)
        return res == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun launchBiometricPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onFailureOrError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onFailureOrError(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onFailureOrError("Biometric mismatch")
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        prompt.authenticate(info)
    }
}
