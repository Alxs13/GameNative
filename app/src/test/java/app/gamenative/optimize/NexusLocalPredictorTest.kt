package app.gamenative.optimize

import org.junit.Assert.*
import org.junit.Test

class NexusLocalPredictorTest {
    // Synthetic fixtures are for deterministic unit tests only, never production training.
    private fun history(values: List<Double>) = values.mapIndexed { i,y ->
        NexusBenchmarkSample(NexusSessionAdvice(180,y,null,NexusAdvice.GPU),i.toLong()+1,60,"session-$i")
    }.reversed()
    @Test fun estimatesOnlyWhenWalkForwardBeatsPersistence() {
        val result = NexusLocalPredictor.estimate(history(listOf(28.0,32.0,28.0,32.0,28.0,32.0,28.0,32.0)))!!
        assertEquals(30.0,result.estimatedP10,0.001)
        assertEquals(2.0,result.validationMae,0.001)
        assertEquals(4.0,result.baselineMae,0.001)
        assertEquals(4,result.validationCount)
    }
    @Test fun abstainsOnSmallOrUnhelpfulSamples() {
        assertNull(NexusLocalPredictor.estimate(history(List(7){30.0})))
        assertNull(NexusLocalPredictor.estimate(history(List(8){30.0})))
        assertNull(NexusLocalPredictor.estimate(history(List(8){20.0+it})))
    }
    @Test fun doesNotMixCapsOrDuplicateObservations() {
        val data=history(listOf(28.0,32.0,28.0,32.0,28.0,32.0,28.0,32.0))
        assertNull(NexusLocalPredictor.estimate(data.mapIndexed { i,s -> if(i==1) s.copy(fpsCap=30) else s }))
        assertNull(NexusLocalPredictor.estimate(data.mapIndexed { i,s -> if(i==1) s.copy(sessionKey=data.first().sessionKey) else s }))
        assertNull(NexusLocalPredictor.estimate(data.map { it.copy(recordedAt=1L) }))
    }
}
