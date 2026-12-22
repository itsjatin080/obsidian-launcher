package com.obsidian.launcher.services

import android.content.Context
import android.content.pm.ApplicationInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object GameModeRepository {
    private val KNOWN_GAMES = setOf(
        "com.dts.freefireth",
        "com.dts.freefiremax",
        "com.dts.freefireindia"
    )

    private val _isGameActive = MutableStateFlow(false)
    val isGameActive: StateFlow<Boolean> = _isGameActive.asStateFlow()

    fun updateForegroundPackage(context: Context, packageName: String?) {
        if (packageName.isNullOrBlank() || packageName == context.packageName || packageName == "com.android.systemui") {
            return
        }
        val isGame = if (packageName in KNOWN_GAMES) {
            true
        } else {
            runCatching {
                context.packageManager.getApplicationInfo(packageName, 0).category == ApplicationInfo.CATEGORY_GAME
            }.getOrDefault(false)
        }
        if (_isGameActive.value != isGame) {
            _isGameActive.value = isGame
        }
    }
}
