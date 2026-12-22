package com.obsidian.launcher.services

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

@Immutable
data class AppUsageItem(
    val packageName: String,
    val label: String,
    val totalTimeMs: Long
)

data class ScreenTimeSummary(
    val hasPermission: Boolean,
    val totalMs: Long,
    val topApps: List<AppUsageItem>
)

object ScreenTimeRepository {

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun loadTodayUsage(context: Context): ScreenTimeSummary = withContext(Dispatchers.IO) {
        if (!hasUsageAccess(context)) {
            return@withContext ScreenTimeSummary(hasPermission = false, totalMs = 0L, topApps = emptyList())
        }
        val usm = context.getSystemService(UsageStatsManager::class.java)
            ?: return@withContext ScreenTimeSummary(hasPermission = true, totalMs = 0L, topApps = emptyList())

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = System.currentTimeMillis()

        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end).orEmpty()
        val pm = context.packageManager

        val aggregated = stats
            .filter { it.totalTimeInForeground > 0L && it.packageName != context.packageName }
            .groupBy { it.packageName }
            .mapValues { (_, list) -> list.sumOf { it.totalTimeInForeground } }
            .entries
            .sortedByDescending { it.value }

        val total = aggregated.sumOf { it.value }
        val top5 = aggregated.take(5).map { (pkg, ms) ->
            val label = runCatching {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault(pkg)
            AppUsageItem(packageName = pkg, label = label, totalTimeMs = ms)
        }

        ScreenTimeSummary(hasPermission = true, totalMs = total, topApps = top5)
    }
}
