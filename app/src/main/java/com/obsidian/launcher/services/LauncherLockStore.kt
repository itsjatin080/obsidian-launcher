package com.obsidian.launcher.services

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object LauncherLockStore {
    private const val PREFS_NAME = "obsidian_launcher_lock"
    private var prefs: SharedPreferences? = null

    @Volatile
    var isSessionUnlocked: Boolean = false

    @Volatile
    var lastUserPresentMs: Long = 0L

    private val _lockEnabledFlow = MutableStateFlow(false)
    val lockEnabledFlow: StateFlow<Boolean> = _lockEnabledFlow.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            _lockEnabledFlow.value = sp.getBoolean("lock_enabled", false)
        }
    }

    fun hasPinSet(context: Context): Boolean {
        init(context)
        return prefs?.getString("pin_hash", null) != null
    }

    fun enableLock(context: Context) {
        init(context)
        _lockEnabledFlow.value = true
        prefs?.edit()?.putBoolean("lock_enabled", true)?.apply()
    }

    fun disableLock(context: Context) {
        init(context)
        isSessionUnlocked = true
        _lockEnabledFlow.value = false
        prefs?.edit()?.putBoolean("lock_enabled", false)?.apply()
    }

    fun isLockEnabled(context: Context): Boolean {
        init(context)
        return prefs?.getBoolean("lock_enabled", false) ?: false
    }

    fun isBiometricEnabled(context: Context): Boolean {
        init(context)
        return prefs?.getBoolean("biometric_enabled", true) ?: true
    }

    fun getPinLength(context: Context): Int {
        init(context)
        return prefs?.getInt("pin_length", 4) ?: 4
    }

    fun setPin(context: Context, pin: String, biometricEnabled: Boolean) {
        init(context)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        _lockEnabledFlow.value = true
        prefs?.edit()
            ?.putString("pin_hash", Base64.encodeToString(hash, Base64.NO_WRAP))
            ?.putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            ?.putInt("pin_length", pin.length)
            ?.putInt("pin_iters", PBKDF2_ITERATIONS)
            ?.putBoolean("lock_enabled", true)
            ?.putBoolean("biometric_enabled", biometricEnabled)
            ?.apply()
    }

    fun verifyPin(context: Context, pin: String): Boolean {
        init(context)
        val hashB64 = prefs?.getString("pin_hash", null) ?: return false
        val saltB64 = prefs?.getString("pin_salt", null) ?: return false
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expected = Base64.decode(hashB64, Base64.NO_WRAP)
        val iters = prefs?.getInt("pin_iters", 10_000) ?: 10_000
        val actual = pbkdf2(pin, salt, iters)
        return actual.contentEquals(expected)
    }

    fun generateAndStoreRecoveryCode(context: Context): String {
        init(context)
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rnd = SecureRandom()
        val code = (1..8).map { chars[rnd.nextInt(chars.length)] }.joinToString("")
        val salt = ByteArray(16).also { rnd.nextBytes(it) }
        val hash = pbkdf2(code, salt)
        prefs?.edit()
            ?.putString("recovery_hash", Base64.encodeToString(hash, Base64.NO_WRAP))
            ?.putString("recovery_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            ?.putInt("recovery_iters", PBKDF2_ITERATIONS)
            ?.apply()
        return code
    }

    fun verifyRecoveryCode(context: Context, code: String): Boolean {
        init(context)
        val hashB64 = prefs?.getString("recovery_hash", null) ?: return false
        val saltB64 = prefs?.getString("recovery_salt", null) ?: return false
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expected = Base64.decode(hashB64, Base64.NO_WRAP)
        val iters = prefs?.getInt("recovery_iters", 10_000) ?: 10_000
        val actual = pbkdf2(code.trim().uppercase(), salt, iters)
        return actual.contentEquals(expected)
    }

    private const val PBKDF2_ITERATIONS = 100_000

    private fun pbkdf2(input: String, salt: ByteArray, iterations: Int = PBKDF2_ITERATIONS): ByteArray {
        val spec = PBEKeySpec(input.toCharArray(), salt, iterations, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
}
