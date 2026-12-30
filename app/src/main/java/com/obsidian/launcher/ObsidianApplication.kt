package com.obsidian.launcher

import android.app.Application
import com.obsidian.launcher.core.ObsidianCrashGuard
import com.obsidian.launcher.osbuilder.OsBlueprintStore
import com.obsidian.launcher.packs.ui.UiLayoutPackStore

class ObsidianApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ObsidianCrashGuard.install(this)
        UiLayoutPackStore.init(this)
        OsBlueprintStore.init(this)
    }
}
