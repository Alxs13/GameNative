package app.gamenative.optimize

data class NexusBenchmarkSample(
    val summary: NexusSessionAdvice,
    val recordedAt: Long?,
    val fpsCap: Int?,
    val sessionKey: String?,
)

data class NexusBenchmarkComparison(val fpsDelta: Double?, val stutterPercentagePointDelta: Double?)

object NexusBenchmark {
    const val MAX_SESSIONS = 12

    fun append(samples: List<NexusBenchmarkSample>, next: NexusBenchmarkSample): List<NexusBenchmarkSample> {
        if (next.sessionKey != null && samples.any { it.sessionKey == next.sessionKey }) return samples.take(MAX_SESSIONS)
        return (listOf(next) + samples).take(MAX_SESSIONS)
    }

    /** Observational comparison only; duration and a known identical FPS cap do not control scene or graphics settings. */
    fun compare(latest: NexusBenchmarkSample, previous: NexusBenchmarkSample): NexusBenchmarkComparison? {
        val a = latest.summary
        val b = previous.summary
        if (a.gameplaySec < 120 || b.gameplaySec < 120 || latest.fpsCap == null || previous.fpsCap == null ||
            latest.fpsCap != previous.fpsCap || latest.sessionKey == null || previous.sessionKey == null ||
            latest.sessionKey == previous.sessionKey) return null
        val fps = if (a.fpsP10 != null && b.fpsP10 != null) a.fpsP10 - b.fpsP10 else null
        val stutter = if (a.stutterShare != null && b.stutterShare != null) 100 * (a.stutterShare - b.stutterShare) else null
        if (fps == null && stutter == null) return null
        return NexusBenchmarkComparison(fps,stutter)
    }
}
