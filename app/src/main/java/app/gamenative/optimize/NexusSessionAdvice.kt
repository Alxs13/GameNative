package app.gamenative.optimize

enum class NexusAdvice { GPU, CPU, THERMAL, MEMORY, PRESENTATION, INSUFFICIENT }

data class NexusSessionAdvice(
    val gameplaySec: Int,
    val fpsP10: Double?,
    val stutterShare: Double?,
    val advice: NexusAdvice,
) {
    companion object {
        fun fromReport(report: Map<String, Any>): NexusSessionAdvice? {
            val verdict = report["perf_verdict"] as? Map<*, *> ?: return null
            val seconds = (verdict["gameplay_s"] as? Number)?.toInt()?.takeIf { it in 60..86400 } ?: return null
            val fps = (verdict["fps_p10"] as? Number)?.toDouble()?.takeIf { it.isFinite() && it > 0 && it <= 1000 }
            val stutter = (report["stutter_share"] as? Number)?.toDouble()?.takeIf { it.isFinite() && it in 0.0..1.0 }
            val advice = if (verdict["confident"] != true) NexusAdvice.INSUFFICIENT else when (verdict["class"]) {
                "thermal_gpu" -> NexusAdvice.THERMAL
                "gpu" -> NexusAdvice.GPU
                "cpu_single", "cpu_multi" -> NexusAdvice.CPU
                "memory" -> NexusAdvice.MEMORY
                "present_locked" -> NexusAdvice.PRESENTATION
                else -> NexusAdvice.INSUFFICIENT
            }
            return NexusSessionAdvice(seconds, fps, stutter, advice)
        }
    }
}
