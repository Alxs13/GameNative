package app.gamenative.optimize

import org.junit.Assert.*
import org.junit.Test

class NexusBenchmarkTest {
    private val baseline=NexusBenchmarkSample(NexusSessionAdvice(180,20.0,0.10,NexusAdvice.GPU),1,30,"one")
    @Test fun comparesObservedMetricsOnly() {
        val next=baseline.copy(summary=baseline.summary.copy(fpsP10=25.0,stutterShare=.05),sessionKey="two")
        val result=NexusBenchmark.compare(next,baseline)!!
        assertEquals(5.0,result.fpsDelta!!,0.0001)
        assertEquals(-5.0,result.stutterPercentagePointDelta!!,0.0001)
    }
    @Test fun incomparableSamplesDoNotProduceClaims() {
        assertNull(NexusBenchmark.compare(baseline,baseline))
        assertNull(NexusBenchmark.compare(baseline.copy(sessionKey="two",fpsCap=60),baseline))
        assertNull(NexusBenchmark.compare(baseline.copy(sessionKey="two",summary=baseline.summary.copy(gameplaySec=119)),baseline))
        assertNull(NexusBenchmark.compare(baseline.copy(sessionKey="two",fpsCap=null),baseline))
    }
    @Test fun boundedAndDeduplicatedHistory() {
        var samples=listOf(baseline)
        assertEquals(samples,NexusBenchmark.append(samples,baseline))
        repeat(20){samples=NexusBenchmark.append(samples,baseline.copy(sessionKey="session$it"))}
        assertEquals(12,samples.size)
        assertEquals("session19",samples.first().sessionKey)
    }
}
