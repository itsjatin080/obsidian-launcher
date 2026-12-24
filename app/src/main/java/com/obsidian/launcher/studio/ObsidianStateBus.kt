package com.obsidian.launcher.studio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ObsidianStateBus {
    private val _configRevision = MutableStateFlow(0L)
    val configRevision: StateFlow<Long> = _configRevision.asStateFlow()

    private val _appliedToast = MutableStateFlow<String?>(null)
    val appliedToast: StateFlow<String?> = _appliedToast.asStateFlow()

    fun bumpRevision(message: String? = "Applied to Home \u2713") {
        _configRevision.value = _configRevision.value + 1L
        if (message != null) {
            _appliedToast.value = message
        }
    }

    fun clearToast() {
        _appliedToast.value = null
    }
}
