package app.gamenative.powercontrol

import android.content.Context
import android.os.Build
import app.gamenative.R
import app.gamenative.ui.util.SnackbarManager
import kotlinx.coroutines.delay
import android.os.PowerManager as AndroidPowerManager

/** Thermal protection based on OS-reported status. Does not override hardware safety limits. */
object NexusThermalGuard {
    private const val PREFS = "nexus_thermal_guard"
    fun enabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("enabled", true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", enabled).apply()
    }

    suspend fun monitor(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val thermal = context.getSystemService(AndroidPowerManager::class.java) ?: return
        var warned = false
        while (true) {
            if (enabled(context) && PowerManager.isGameStarted) {
                val status = runCatching { thermal.currentThermalStatus }.getOrNull()
                if (status != null && status >= AndroidPowerManager.THERMAL_STATUS_SEVERE && !warned) {
                    // Avoid competing with the existing adaptive controller. Never raise a lower cap.
                    val cap = PowerManager.targetFps
                    val reduced = !AdaptiveFpsCapController.isRunning() &&
                        (cap == 0 || cap > 30) &&
                        runCatching { PowerManager.applyFpsCapToEngines(30) }.getOrDefault(false)
                    SnackbarManager.show(context.getString(if (reduced) R.string.nexus_thermal_reduced else R.string.nexus_thermal_warning))
                    warned = true
                } else if (status != null && status < AndroidPowerManager.THERMAL_STATUS_MODERATE) {
                    warned = false
                }
            }
            delay(5000)
        }
    }
}
