package com.obsidian.launcher.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ObsidianBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val safeMode = context.getSharedPreferences("obsidian_crash", Context.MODE_PRIVATE)
            .getBoolean("safe_mode", false)
        if (safeMode) return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            ObsidianKeepAliveService.start(context)
        }
    }
}
