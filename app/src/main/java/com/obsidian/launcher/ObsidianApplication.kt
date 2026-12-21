package com.obsidian.launcher

import android.app.Application
import android.content.Intent
import android.util.Log
import com.obsidian.launcher.crash.CrashRecoveryActivity
import kotlin.system.exitProcess

class ObsidianApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("ObsidianCrash", "Uncaught exception on ${thread.name}", throwable)
            runCatching {
                val intent = Intent(this, CrashRecoveryActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    putExtra(CrashRecoveryActivity.EXTRA_ERROR, throwable.stackTraceToString().take(1500))
                }
                startActivity(intent)
            }.onFailure {
                defaultHandler?.uncaughtException(thread, throwable)
            }
            exitProcess(1)
        }
    }
}
