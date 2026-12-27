package app.gamenative.powercontrol

data class NexusPreflight(
    val availableMemoryBytes: Long?,
    val totalMemoryBytes: Long?,
    val lowMemory: Boolean?,
    val freeInternalBytes: Long?,
    val batteryPercent: Int?,
    val plugged: Boolean?,
    val thermalStatus: Int?,
)

enum class NexusPreflightWarning { THERMAL_SEVERE, LOW_MEMORY, LOW_STORAGE, LOW_BATTERY }

object NexusPreflightPolicy {
    const val STORAGE_ADVISORY_BYTES = 2L * 1024 * 1024 * 1024
    fun warnings(data: NexusPreflight): List<NexusPreflightWarning> = buildList {
        if (data.thermalStatus?.let { it in 3..6 } == true) add(NexusPreflightWarning.THERMAL_SEVERE)
        if (data.lowMemory == true) add(NexusPreflightWarning.LOW_MEMORY)
        if (data.freeInternalBytes?.let { it in 0 until STORAGE_ADVISORY_BYTES } == true) add(NexusPreflightWarning.LOW_STORAGE)
        if (data.plugged == false && data.batteryPercent?.let { it in 0..15 } == true) add(NexusPreflightWarning.LOW_BATTERY)
    }
}
