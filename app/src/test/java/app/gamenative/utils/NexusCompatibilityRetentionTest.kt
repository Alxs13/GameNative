package app.gamenative.utils
import org.junit.Assert.*
import org.junit.Test
class NexusCompatibilityRetentionTest {
    @Test fun excludesExpiredFutureAndUnknownTimes() {
        val now=100000000L
        assertTrue(NexusCompatibilityRetention.fresh(now-1,now))
        assertFalse(NexusCompatibilityRetention.fresh(now+1,now))
        assertFalse(NexusCompatibilityRetention.fresh(now-NexusCompatibilityRetention.TTL_MS,now))
        assertFalse(NexusCompatibilityRetention.fresh(0,now))
    }
    @Test fun boundsEntriesAndKeepsNewest() {
        val now=100000000L
        val input=(0..1200).associate { "game$it" to (now-it) }
        val kept=NexusCompatibilityRetention.retainedKeys(input,now)
        assertEquals(1000,kept.size)
        assertTrue("game0" in kept)
        assertFalse("game1200" in kept)
    }
}
