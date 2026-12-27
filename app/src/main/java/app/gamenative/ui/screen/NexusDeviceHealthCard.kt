package app.gamenative.ui.screen

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.gamenative.R
import app.gamenative.utils.NexusPerformanceAdvice
import kotlinx.coroutines.delay

private data class DeviceHealth(val battery: Int?, val ram: Long?, val thermal: Int?, val lowMemory: Boolean, val powerSave: Boolean)

private fun readDeviceHealth(context: Context): DeviceHealth {
    val battery = runCatching {
        context.getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
    }.getOrNull()
    val memory = runCatching {
        val manager = context.getSystemService(ActivityManager::class.java) ?: return@runCatching null
        ActivityManager.MemoryInfo().also { manager.getMemoryInfo(it) }
    }.getOrNull()
    val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) runCatching {
        context.getSystemService(PowerManager::class.java)?.currentThermalStatus
    }.getOrNull() else null
    val powerSave = runCatching { context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true }.getOrDefault(false)
    return DeviceHealth(battery, memory?.availMem, thermal, memory?.lowMemory == true, powerSave)
}

@Composable
fun NexusDeviceHealthCard() {
    val context = LocalContext.current
    val health by produceState<DeviceHealth?>(null, context) {
        while (true) {
            value = readDeviceHealth(context)
            delay(5000)
        }
    }
    val data = health
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("NEXUS PERFORMANCE", style = MaterialTheme.typography.titleMedium, color = colors.primary)
            Text(stringResource(R.string.nexus_health_battery, data?.battery?.let { "$it%" } ?: stringResource(R.string.nexus_hub_unknown)))
            data?.battery?.let { percent ->
                LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
            }
            Text(stringResource(R.string.nexus_health_memory, data?.ram?.let { Formatter.formatFileSize(context, it) } ?: stringResource(R.string.nexus_hub_unknown)))
            val thermalLabel = when (data?.thermal) {
                null -> R.string.nexus_hub_unknown
                0, 1 -> R.string.nexus_health_normal
                2 -> R.string.nexus_health_moderate
                else -> R.string.nexus_health_high
            }
            Text(stringResource(R.string.nexus_health_thermal, stringResource(thermalLabel)), color = if ((data?.thermal ?: 0) >= 3) colors.error else colors.onSurface)
            if (data?.lowMemory == true || (data?.thermal ?: 0) >= 3) {
                Text(stringResource(R.string.nexus_health_warning), color = colors.error, style = MaterialTheme.typography.bodySmall)
            }
            data?.let { sample ->
                val advice = NexusPerformanceAdvice.recommend(sample.battery, sample.thermal, sample.lowMemory, sample.powerSave)
                val message = when (advice) {
                    NexusPerformanceAdvice.Advice.COOL_DOWN -> R.string.nexus_advice_cool
                    NexusPerformanceAdvice.Advice.REDUCE_MEMORY -> R.string.nexus_advice_memory
                    NexusPerformanceAdvice.Advice.SAVE_BATTERY -> R.string.nexus_advice_eco
                    NexusPerformanceAdvice.Advice.BALANCED -> R.string.nexus_advice_balanced
                    NexusPerformanceAdvice.Advice.UNAVAILABLE -> R.string.nexus_advice_unknown
                }
                HorizontalDivider()
                Text("NEXUS INTELLIGENCE", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                Text(stringResource(message), style = MaterialTheme.typography.bodySmall)
            }
            Text(stringResource(R.string.nexus_health_local), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}
