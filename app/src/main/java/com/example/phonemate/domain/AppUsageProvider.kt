package com.example.phonemate.domain

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import java.util.Calendar

data class AppUsageInfo(
    val packageName: String,
    val appLabel: String,
    val foregroundTimeMinutes: Long,
    val lastUsedTimestamp: Long
)

class AppUsageProvider(private val context: Context) {

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getTopApps(limit: Int = 5): List<AppUsageInfo> {
        if (!hasUsageStatsPermission()) return emptyList()

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val calendar = Calendar.getInstance()
        val endTime = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val startTime = calendar.timeInMillis

        val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
        if (stats == null || stats.isEmpty()) return emptyList()

        val packageManager = context.packageManager
        
        return stats
            .filter { it.totalTimeInForeground > 0 }
            .mapNotNull { stat ->
                try {
                    val appInfo = packageManager.getApplicationInfo(stat.packageName, 0)
                    val label = packageManager.getApplicationLabel(appInfo).toString()
                    AppUsageInfo(
                        packageName = stat.packageName,
                        appLabel = label,
                        foregroundTimeMinutes = stat.totalTimeInForeground / (1000 * 60),
                        lastUsedTimestamp = stat.lastTimeUsed
                    )
                } catch (e: PackageManager.NameNotFoundException) {
                    null
                }
            }
            .filter { it.foregroundTimeMinutes > 0 }
            .sortedByDescending { it.foregroundTimeMinutes }
            .take(limit)
    }
}
