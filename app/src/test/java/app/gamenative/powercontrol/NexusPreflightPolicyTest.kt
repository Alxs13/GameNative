package app.gamenative.powercontrol

import org.junit.Assert.assertEquals
import org.junit.Test

class NexusPreflightPolicyTest {
    private val unknown = NexusPreflight(null,null,null,null,null,null,null)
    @Test fun missingSensorsAreNotInvented() {
        assertEquals(emptyList<NexusPreflightWarning>(), NexusPreflightPolicy.warnings(unknown))
    }
    @Test fun actualPressureProducesOrderedAdvisories() {
        val reading = unknown.copy(lowMemory=true,freeInternalBytes=1024,batteryPercent=15,plugged=false,thermalStatus=3)
        assertEquals(NexusPreflightWarning.entries, NexusPreflightPolicy.warnings(reading))
    }
    @Test fun chargingAndBoundaryDoNotTriggerWarnings() {
        val reading = unknown.copy(lowMemory=false,freeInternalBytes=NexusPreflightPolicy.STORAGE_ADVISORY_BYTES,batteryPercent=10,plugged=true,thermalStatus=2)
        assertEquals(emptyList<NexusPreflightWarning>(), NexusPreflightPolicy.warnings(reading))
    }
}
