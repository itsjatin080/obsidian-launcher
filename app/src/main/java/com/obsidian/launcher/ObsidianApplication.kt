package com.obsidian.launcher

import android.app.Application
import com.obsidian.launcher.core.ObsidianCrashGuard

class ObsidianApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ObsidianCrashGuard.install(this)
    }
}
