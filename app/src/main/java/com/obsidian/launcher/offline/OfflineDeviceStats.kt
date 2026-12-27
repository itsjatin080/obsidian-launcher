package com.obsidian.launcher.offline

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import java.util.Locale

data class DeviceGlanceStats(
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val storageFreeGb: Float = 0f,
    val storageTotalGb: Float = 0f
) {
    fun ramSummary(): String =
        if (ramTotalGb > 0f) String.format(Locale.US, "%.1f / %.1f GB RAM", ramUsedGb, ramTotalGb) else "-- GB RAM"

    fun storageSummary(): String =
        if (storageTotalGb > 0f) String.format(Locale.US, "%.1f GB Free", storageFreeGb) else "-- GB Free"
}

object OfflineDeviceStats {
    private const val GB = 1024f * 1024f * 1024f

    fun read(context: Context): DeviceGlanceStats {
        val appContext = context.applicationContext
        var batteryPct = -1
        var charging = false
        try {
            val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) batteryPct = (level * 100) / scale
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        } catch (_: Exception) {}

        var ramUsed = 0f
        var ramTotal = 0f
        try {
            val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val info = ActivityManager.MemoryInfo()
                am.getMemoryInfo(info)
                ramTotal = info.totalMem / GB
                ramUsed = ((info.totalMem - info.availMem).coerceAtLeast(0L)) / GB
            }
        } catch (_: Exception) {}

        var storageFree = 0f
        var storageTotal = 0f
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            storageFree = stat.availableBytes / GB
            storageTotal = stat.totalBytes / GB
        } catch (_: Exception) {}

        return DeviceGlanceStats(
            batteryPercent = batteryPct,
            isCharging = charging,
            ramUsedGb = ramUsed,
            ramTotalGb = ramTotal,
            storageFreeGb = storageFree,
            storageTotalGb = storageTotal
        )
    }
}
