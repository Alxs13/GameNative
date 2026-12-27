package app.gamenative.utils

import org.junit.Assert.*
import org.junit.Test
import app.gamenative.utils.NexusPerformanceAdvice.Advice

class NexusPerformanceAdviceTest {
    @Test fun protectionPriorityAndUnknownReadings() {
        assertEquals(Advice.COOL_DOWN, NexusPerformanceAdvice.recommend(90, 3, true, true))
        assertEquals(Advice.REDUCE_MEMORY, NexusPerformanceAdvice.recommend(10, 0, true, false))
        assertEquals(Advice.SAVE_BATTERY, NexusPerformanceAdvice.recommend(20, 0, false, false))
        assertEquals(Advice.SAVE_BATTERY, NexusPerformanceAdvice.recommend(90, 2, false, false))
        assertEquals(Advice.BALANCED, NexusPerformanceAdvice.recommend(90, 0, false, false))
        assertEquals(Advice.UNAVAILABLE, NexusPerformanceAdvice.recommend(null, null, false, false))
    }
}
