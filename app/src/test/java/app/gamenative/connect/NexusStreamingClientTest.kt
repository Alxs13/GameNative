package app.gamenative.connect

import java.net.URI
import org.junit.Assert.*
import org.junit.Test

class NexusStreamingClientTest {
    @Test fun fixedPackageAndStoreDestinations() {
        assertEquals(setOf("com.valvesoftware.steamlink","com.limelight","com.playstation.remoteplay"),NexusStreamingClient.entries.map{it.packageId}.toSet())
        NexusStreamingClient.entries.forEach { client ->
            val uri=URI(client.storeUrl)
            assertEquals("https",uri.scheme)
            assertEquals("play.google.com",uri.host)
            assertEquals("/store/apps/details",uri.path)
            assertEquals("id=${client.packageId}",uri.query)
            assertNull(uri.userInfo)
            assertNull(uri.fragment)
        }
    }
}
