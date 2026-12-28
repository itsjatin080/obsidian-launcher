package com.obsidian.launcher.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.obsidian.launcher.crash.CrashRecoveryActivity
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

object ObsidianCrashGuard {
    private const val PREFS = "obsidian_crash_guard"
    private const val KEY_LAST_CRASH = "last_crash_trace"
    private const val KEY_LAST_CRASH_TIME = "last_crash_time"
    private const val MIN_RECOVERY_INTERVAL_MS = 10_000L

    @Volatile
    private var installed = false
    private var defaultHandler: Thread.UncaughtExceptionHandler? = null

    fun install(context: Context) {
        if (installed) return
        val appContext = context.applicationContext
        defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        installed = true

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val trace = throwableToString(throwable)
                val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                val lastTime = prefs.getLong(KEY_LAST_CRASH_TIME, 0L)

                prefs.edit()
                    .putString(KEY_LAST_CRASH, trace.take(4000))
                    .putLong(KEY_LAST_CRASH_TIME, now)
                    .commit()

                // Anti-loop guard: only open recovery screen if not crashing repeatedly within 10s
                if (now - lastTime > MIN_RECOVERY_INTERVAL_MS) {
                    val intent = Intent(appContext, CrashRecoveryActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK or
                                Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                        )
                        putExtra(CrashRecoveryActivity.EXTRA_ERROR, trace.take(3000))
                    }
                    appContext.startActivity(intent)
                    android.os.Process.killProcess(android.os.Process.myPid())
                    exitProcess(10)
                }
            } catch (e: Exception) {
                Log.e("ObsidianCrashGuard", "Crash guard failed", e)
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    fun recordNonFatal(throwable: Throwable) {
        Log.w("ObsidianCrashGuard", "Non-fatal: ${throwable.javaClass.simpleName}:${throwable.message}")
    }

    fun getLastCrashTrace(context: Context): String? {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_CRASH, null)
    }

    fun clearLastCrash(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LAST_CRASH)
            .apply()
    }

    private fun throwableToString(throwable: Throwable): String {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        return sw.toString()
    }
}
