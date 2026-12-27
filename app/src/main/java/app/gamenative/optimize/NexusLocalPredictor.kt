package app.gamenative.optimize

import kotlin.math.abs

data class NexusPrediction(
    val estimatedP10: Double,
    val validationMae: Double,
    val baselineMae: Double,
    val observations: Int,
    val validationCount: Int,
    val fpsCap: Int,
)

object NexusLocalPredictor {
    const val MIN_OBSERVATIONS = 8
    private const val WINDOW = 4
    private const val MIN_VALIDATION = 4

    // A rolling median is deliberately low-complexity for the small local dataset.
    private fun median(values: List<Double>): Double {
        val s = values.sorted()
        return (s[(s.size - 1) / 2] + s[s.size / 2]) / 2.0
    }

    // Walk-forward validation: each prediction uses only earlier observations.
    // The comparator is persistence (previous session's observed P10).
    fun estimate(history: List<NexusBenchmarkSample>): NexusPrediction? {
        val cap = history.firstOrNull()?.fpsCap?.takeIf { it in 0..1000 } ?: return null
        val valid = history.take(NexusBenchmark.MAX_SESSIONS).filter { s ->
            s.fpsCap == cap && s.summary.gameplaySec >= 120 &&
                s.recordedAt?.let { it > 0 } == true && !s.sessionKey.isNullOrBlank() &&
                s.summary.fpsP10?.let { it.isFinite() && it > 0 && it <= 1000 } == true
        }.distinctBy { it.sessionKey }.sortedBy { it.recordedAt }
        if (valid.size < MIN_OBSERVATIONS || valid.map { it.recordedAt }.distinct().size != valid.size) return null
        val y = valid.map { requireNotNull(it.summary.fpsP10) }
        val errors = mutableListOf<Double>()
        val baseline = mutableListOf<Double>()
        for (i in WINDOW until y.size) {
            errors.add(abs(median(y.subList(i-WINDOW,i))-y[i]))
            baseline.add(abs(y[i-1]-y[i]))
        }
        if (errors.size < MIN_VALIDATION) return null
        val mae = errors.average()
        val baselineMae = baseline.average()
        // Do not claim predictive value when no improvement over persistence is measured.
        if (mae >= baselineMae || mae > 0.30 * y.average()) return null
        return NexusPrediction(median(y.takeLast(WINDOW)),mae,baselineMae,y.size,errors.size,cap)
    }
}
