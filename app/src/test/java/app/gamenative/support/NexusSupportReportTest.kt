package app.gamenative.support
import app.gamenative.powercontrol.NexusPreflight
import org.junit.Assert.*
import org.junit.Test

class NexusSupportReportTest {
    @Test fun unknownReadingsStayUnknownAndExitCodesAreBounded() {
        val text = NexusSupportReport.create(30,36,NexusPreflight(null,null,null,null,null,null,null),listOf(3,5,6,999,0,4))
        assertTrue(text.contains("ram_available_mib=unknown"))
        assertTrue(text.contains("recent_exit_categories=LOW_MEMORY,CRASH_NATIVE,ANR,UNKNOWN,UNKNOWN"))
        assertFalse(text.contains("recent_exit_categories=LOW_MEMORY,CRASH_NATIVE,ANR,UNKNOWN,UNKNOWN,CRASH"))
    }
    @Test fun actualAdvisoriesAreReported() {
        val text = NexusSupportReport.create(30,36,NexusPreflight(1048576,2097152,true,1024,5,false,3),emptyList())
        assertTrue(text.contains("ram_available_mib=1"))
        assertTrue(text.contains("THERMAL_SEVERE,LOW_MEMORY,LOW_STORAGE,LOW_BATTERY"))
    }
}
