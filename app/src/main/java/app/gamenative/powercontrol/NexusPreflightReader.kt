package app.gamenative.powercontrol

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.StatFs
import app.gamenative.powercontrol.metrics.ThermalHeadroom

object NexusPreflightReader {
    fun read(context: Context): NexusPreflight {
        val memory = runCatching {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            manager?.let { ActivityManager.MemoryInfo().also(it::getMemoryInfo) }
        }.getOrNull()
        val battery = runCatching { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)?.takeIf { it >= 0 }?.let { it != 0 }
        return NexusPreflight(
            availableMemoryBytes = memory?.availMem?.takeIf { it >= 0 },
            totalMemoryBytes = memory?.totalMem?.takeIf { it > 0 },
            lowMemory = memory?.lowMemory,
            freeInternalBytes = runCatching { StatFs(context.filesDir.absolutePath).availableBytes }.getOrNull()?.takeIf { it >= 0 },
            batteryPercent = if (scale > 0 && level in 0..scale) (100L * level / scale).toInt() else null,
            plugged = plugged,
            thermalStatus = runCatching { ThermalHeadroom.status(context, publish = false) }.getOrNull()?.takeIf { it in 0..6 },
        )
    }
}
