package app.gamenative.inputcontrols

import org.junit.Assert.*
import org.junit.Test

class NexusStudioSearchTest {
    @Test fun ignoresCaseAndAccents() {
        assertTrue(NexusStudioSearch.matches("Mando Clásico","CLASICO",NexusStudioFilter.ALL,false,true))
        assertFalse(NexusStudioSearch.matches("Desktop","Gamepad",NexusStudioFilter.ALL,false,false))
    }
    @Test fun filtersUseActualProfileFlags() {
        assertTrue(NexusStudioSearch.matches("FPS","",NexusStudioFilter.APPLIED,true,false))
        assertFalse(NexusStudioSearch.matches("FPS","",NexusStudioFilter.APPLIED,false,false))
        assertTrue(NexusStudioSearch.matches("FPS","",NexusStudioFilter.CUSTOM,true,false))
        assertFalse(NexusStudioSearch.matches("FPS","",NexusStudioFilter.CUSTOM,false,true))
        assertTrue(NexusStudioSearch.matches("FPS","",NexusStudioFilter.BUILT_IN,false,true))
    }
}
