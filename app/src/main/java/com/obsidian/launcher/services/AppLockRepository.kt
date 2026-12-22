package com.obsidian.launcher.services

import android.content.Context
import android.content.SharedPreferences
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AppLockRepository {
    private const val PREFS_NAME = "obsidian_app_lock"
    private const val KEY_LOCKED = "locked_packages"
    private const val KEY_HIDDEN = "hidden_packages"

    private var prefs: SharedPreferences? = null

    private val _lockedPackages = MutableStateFlow<Set<String>>(emptySet())
    val lockedPackages: StateFlow<Set<String>> = _lockedPackages.asStateFlow()

    private val _hiddenPackages = MutableStateFlow<Set<String>>(emptySet())
    val hiddenPackages: StateFlow<Set<String>> = _hiddenPackages.asStateFlow()

    private val _strictBiometric = MutableStateFlow(false)
    val strictBiometric: StateFlow<Boolean> = _strictBiometric.asStateFlow()

    private val _cooldownMinutes = MutableStateFlow(0)
    val cooldownMinutes: StateFlow<Int> = _cooldownMinutes.asStateFlow()

    @Volatile
    var temporarilyUnlockedPackage: String? = null

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _lockedPackages.value = sp.getStringSet(KEY_LOCKED, emptySet())?.toSet() ?: emptySet()
        _hiddenPackages.value = sp.getStringSet(KEY_HIDDEN, emptySet())?.toSet() ?: emptySet()
        _strictBiometric.value = sp.getBoolean("strict_bio", false)
        _cooldownMinutes.value = sp.getInt("cooldown_min", 0)
    }

    fun isLocked(packageName: String): Boolean = packageName in _lockedPackages.value

    fun setStrictBiometric(enabled: Boolean) {
        _strictBiometric.value = enabled
        prefs?.edit()?.putBoolean("strict_bio", enabled)?.apply()
    }

    fun cycleCooldownMinutes() {
        val next = when (_cooldownMinutes.value) {
            0 -> 5
            5 -> 15
            15 -> 60
            else -> 0
        }
        _cooldownMinutes.value = next
        prefs?.edit()?.putInt("cooldown_min", next)?.apply()
    }

    fun toggleLock(packageName: String) {
        val next = _lockedPackages.value.toMutableSet()
        if (!next.add(packageName)) next.remove(packageName)
        _lockedPackages.value = next
        prefs?.edit()?.putStringSet(KEY_LOCKED, next)?.apply()
    }

    fun toggleHide(packageName: String) {
        val next = _hiddenPackages.value.toMutableSet()
        if (!next.add(packageName)) next.remove(packageName)
        _hiddenPackages.value = next
        prefs?.edit()?.putStringSet(KEY_HIDDEN, next)?.apply()
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit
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
            }
        )
        val authenticators = if (_strictBiometric.value) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        } else {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)
        if (_strictBiometric.value) {
            builder.setNegativeButtonText("Cancel")
        }
        prompt.authenticate(builder.build())
    }
}
