package app.gamenative.community
import app.gamenative.optimize.*
import org.junit.Assert.*
import org.junit.Test

class NexusCommunityEvidenceTest {
    private val sample=NexusBenchmarkSample(NexusSessionAdvice(180,30.0,0.1,NexusAdvice.GPU),123456L,60,"private-session-key")
    @Test fun exportsOnlyExplicitMeasuredFields() {
        val report=NexusCommunityEvidence.create("Example Game",sample,NexusCommunityOutcome.MIXED,30,36)!!
        assertEquals(30.0,report.measuredP10Fps!!,0.0)
        assertEquals("MIXED",report.outcome)
        assertNull(report.optionalDeviceModel)
        assertFalse(report.preview().contains("private-session-key"))
        assertFalse(report.preview().contains("123456"))
        assertEquals("Example Device",NexusCommunityEvidence.create("Example Game",sample,NexusCommunityOutcome.PLAYABLE,30,36,"Example Device")!!.optionalDeviceModel)
    }
    @Test fun rejectsInvalidLabelsAndInsufficientMeasurements() {
        assertNull(NexusCommunityEvidence.create("/private/path",sample,NexusCommunityOutcome.NOT_RATED,30,36))
        assertNull(NexusCommunityEvidence.create("Game",sample.copy(summary=sample.summary.copy(gameplaySec=60)),NexusCommunityOutcome.NOT_RATED,30,36))
        assertNull(NexusCommunityEvidence.create("Game",sample.copy(summary=sample.summary.copy(fpsP10=Double.NaN,stutterShare=null)),NexusCommunityOutcome.NOT_RATED,30,36))
    }
}
