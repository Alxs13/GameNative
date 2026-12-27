package app.gamenative.optimize
import org.junit.Assert.*
import org.junit.Test
class NexusSessionAdviceTest {
    private fun report(seconds: Int, confident: Boolean, cls: String, fps: Double = 24.0): Map<String, Any> =
        mapOf("perf_verdict" to mapOf("gameplay_s" to seconds,"confident" to confident,"class" to cls,"fps_p10" to fps), "stutter_share" to .03)
    @Test fun absentOrShortEvidenceIsRejected() {
        assertNull(NexusSessionAdvice.fromReport(emptyMap()))
        assertNull(NexusSessionAdvice.fromReport(report(59,true,"gpu")))
    }
    @Test fun confidentGpuEvidenceProducesAdvice() {
        val r=NexusSessionAdvice.fromReport(report(120,true,"gpu"))!!
        assertEquals(NexusAdvice.GPU,r.advice)
        assertEquals(24.0,r.fpsP10!!,0.001)
    }
    @Test fun uncertainOrUnknownDoesNotInventDiagnosis() {
        assertEquals(NexusAdvice.INSUFFICIENT,NexusSessionAdvice.fromReport(report(120,false,"gpu"))!!.advice)
        assertEquals(NexusAdvice.INSUFFICIENT,NexusSessionAdvice.fromReport(report(120,true,"other"))!!.advice)
        assertNull(NexusSessionAdvice.fromReport(report(120,true,"gpu",Double.NaN))!!.fpsP10)
    }
}
