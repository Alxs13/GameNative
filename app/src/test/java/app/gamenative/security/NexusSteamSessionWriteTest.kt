package app.gamenative.security

import org.junit.Assert.*
import org.junit.Test

class NexusSteamSessionWriteTest {
    private val seal: (ByteArray)->ByteArray = { byteArrayOf(7) + it }
    @Test fun optionalAccessTokenDoesNotBlockPersistingRefresh() {
        val record=NexusSteamSessionWrite.prepare("", "test-refresh", 12L,true,seal)
        assertNull(record.access)
        assertArrayEquals(byteArrayOf(7)+"test-refresh".toByteArray(),record.refresh)
        assertEquals(12L,record.clientId)
    }
    @Test fun nonpersistentLoginDoesNotWriteTokens() {
        val record=NexusSteamSessionWrite.prepare("test-access","test-refresh",12L,false) { error("unexpected encryption") }
        assertNull(record.access)
        assertNull(record.refresh)
        assertNull(record.clientId)
    }
    @Test fun rejectsMissingRefreshAndEncryptionFailure() {
        assertTrue(runCatching { NexusSteamSessionWrite.prepare("test-access","",null,true,seal) }.isFailure)
        assertTrue(runCatching { NexusSteamSessionWrite.prepare(null,"test-refresh",null,true) { error("test keystore failure") } }.isFailure)
    }
}
