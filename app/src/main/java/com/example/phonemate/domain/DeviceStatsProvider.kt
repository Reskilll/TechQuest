package com.example.phonemate.domain

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.Log

data class DeviceSnapshot(
    val batteryPercentage: Int,
    val isCharging: Boolean,
    val totalStorageGb: Float,
    val usedStorageGb: Float,
    val androidVersion: String,
    val deviceModel: String,
    val topApps: List<AppUsageInfo>? = null
)

class DeviceStatsProvider(private val context: Context) {
    private val appUsageProvider = AppUsageProvider(context)

    fun getSnapshot(): DeviceSnapshot {
        val (battery, charging) = getBatteryStats()
        val (total, used) = getStorageStats()
        
        val topApps = if (appUsageProvider.hasUsageStatsPermission()) {
            appUsageProvider.getTopApps(5)
        } else {
            null
        }

        return DeviceSnapshot(
            batteryPercentage = battery,
            isCharging = charging,
            totalStorageGb = total,
            usedStorageGb = used,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            deviceModel = Build.MODEL ?: "Unknown",
            topApps = topApps
        )
    }

    private fun getBatteryStats(): Pair<Int, Boolean> {
        return try {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val intent = context.registerReceiver(null, filter)
            
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            
            val batteryPct = if (level != -1 && scale != -1) {
                (level * 100 / scale.toFloat()).toInt()
            } else {
                -1
            }

            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL

            Pair(batteryPct, isCharging)
        } catch (e: Exception) {
            Log.e("DeviceStatsProvider", "Error getting battery stats", e)
            Pair(-1, false)
        }
    }

    private fun getStorageStats(): Pair<Float, Float> {
        return try {
            val path = Environment.getDataDirectory()
            val stat = StatFs(path.path)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val availableBlocks = stat.availableBlocksLong

            val totalBytes = totalBlocks * blockSize
            val availableBytes = availableBlocks * blockSize
            val usedBytes = totalBytes - availableBytes

            val bytesToGb = 1024f * 1024f * 1024f
            
            val totalGb = totalBytes / bytesToGb
            val usedGb = usedBytes / bytesToGb

            Pair(totalGb, usedGb)
        } catch (e: Exception) {
            Log.e("DeviceStatsProvider", "Error getting storage stats", e)
            Pair(0f, 0f)
        }
    }
}
