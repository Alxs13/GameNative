package app.gamenative.utils

/** Recommendations only: no changes to engine, system power controls or graphics settings. */
object NexusPerformanceAdvice {
    enum class Advice { COOL_DOWN, REDUCE_MEMORY, SAVE_BATTERY, BALANCED, UNAVAILABLE }
    fun recommend(battery: Int?, thermal: Int?, lowMemory: Boolean, powerSave: Boolean): Advice = when {
        thermal != null && thermal >= 3 -> Advice.COOL_DOWN
        lowMemory -> Advice.REDUCE_MEMORY
        powerSave || (battery != null && battery in 0..20) || thermal == 2 -> Advice.SAVE_BATTERY
        battery != null && thermal != null -> Advice.BALANCED
        else -> Advice.UNAVAILABLE
    }
}
