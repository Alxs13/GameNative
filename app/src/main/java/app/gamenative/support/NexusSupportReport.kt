package app.gamenative.support

import app.gamenative.powercontrol.NexusPreflight
import app.gamenative.powercontrol.NexusPreflightPolicy

/** Only fixed fields and numeric readings; no arbitrary maps, log text, paths or account identifiers. */
object NexusSupportReport {
    private const val MIB = 1024L * 1024L
    private val reasons = mapOf(
        0 to "UNKNOWN", 1 to "EXIT_SELF", 2 to "SIGNALED", 3 to "LOW_MEMORY",
        4 to "CRASH", 5 to "CRASH_NATIVE", 6 to "ANR", 7 to "INITIALIZATION_FAILURE",
        8 to "PERMISSION_CHANGE", 9 to "EXCESSIVE_RESOURCE_USAGE", 10 to "USER_REQUESTED",
        11 to "USER_STOPPED", 12 to "DEPENDENCY_DIED", 13 to "OTHER",
        14 to "FREEZER", 15 to "PACKAGE_STATE_CHANGE", 16 to "PACKAGE_UPDATED",
    )

    fun create(versionCode: Int, sdk: Int, reading: NexusPreflight, exitReasons: List<Int>): String = buildString {
        appendLine("NEXUS Support / diagnostic v1")
        appendLine("app_version_code=${versionCode.takeIf { it > 0 } ?: "unknown"}")
        appendLine("android_sdk=${sdk.takeIf { it in 1..200 } ?: "unknown"}")
        appendLine("ram_available_mib=${reading.availableMemoryBytes?.takeIf { it >= 0 }?.div(MIB) ?: "unknown"}")
        appendLine("ram_total_mib=${reading.totalMemoryBytes?.takeIf { it > 0 }?.div(MIB) ?: "unknown"}")
        appendLine("storage_free_mib=${reading.freeInternalBytes?.takeIf { it >= 0 }?.div(MIB) ?: "unknown"}")
        appendLine("battery_percent=${reading.batteryPercent?.takeIf { it in 0..100 } ?: "unknown"}")
        appendLine("plugged=${reading.plugged ?: "unknown"}")
        appendLine("thermal_status=${reading.thermalStatus?.takeIf { it in 0..6 } ?: "unknown"}")
        appendLine("low_memory=${reading.lowMemory ?: "unknown"}")
        val warnings = NexusPreflightPolicy.warnings(reading)
        appendLine("advisories=${warnings.joinToString(",") { it.name }.ifEmpty { "none_reported" }}")
        appendLine("recent_exit_categories=${exitReasons.take(5).joinToString(",") { reasons[it] ?: "UNKNOWN" }.ifEmpty { "none_available" }}")
        appendLine("Scope: local device and application diagnostics; no raw logs or account data.")
        appendLine("Exit categories describe Android application process exits, not necessarily game crashes.")
    }
}
