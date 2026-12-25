package com.example.performance

import android.app.ActivityManager
import android.content.Context
import android.os.Build

data class DeviceHealthSnapshot(
    val usedMemoryMb: Long,
    val maxMemoryMb: Long,
    val availableSystemMb: Long,
    val isLowRamDevice: Boolean,
    val recommendedEffectTier: String,
    val androidVersionLabel: String
)

object PerformanceMonitor {
    fun captureSnapshot(context: Context): DeviceHealthSnapshot {
        val runtime = Runtime.getRuntime()
        val usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L)
        val maxMb = runtime.maxMemory() / (1024L * 1024L)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val availSysMb = memInfo.availMem / (1024L * 1024L)
        val lowRam = am?.isLowRamDevice ?: false
        val totalSysMb = memInfo.totalMem / (1024L * 1024L)

        val recommended = when {
            lowRam || totalSysMb in 1..3200 -> "Performans (Hafif)"
            totalSysMb in 3201..5500 -> "Dengeli"
            else -> "Yüksek (3D & Işık)"
        }

        return DeviceHealthSnapshot(
            usedMemoryMb = usedMb,
            maxMemoryMb = maxMb,
            availableSystemMb = availSysMb,
            isLowRamDevice = lowRam,
            recommendedEffectTier = recommended,
            androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        )
    }
}
