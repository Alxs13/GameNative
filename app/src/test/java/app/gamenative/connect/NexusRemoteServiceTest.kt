package app.gamenative.connect
import java.net.URI
import org.junit.Assert.*
import org.junit.Test
class NexusRemoteServiceTest {
    @Test fun onlyOfficialHttpsDestinations() {
        assertEquals(3,NexusRemoteService.entries.size)
        for (service in NexusRemoteService.entries) {
            val uri=URI(service.officialUrl)
            assertEquals("https",uri.scheme)
            assertTrue(uri.host in setOf("www.xbox.com","www.playstation.com"))
            assertNull(uri.userInfo)
            assertNull(uri.query)
            assertNull(uri.fragment)
        }
    }
}
