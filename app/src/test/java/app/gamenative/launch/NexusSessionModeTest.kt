package app.gamenative.launch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NexusSessionModeTest {
    @Test fun offlineChoiceOverridesConnection() {
        assertTrue(NexusSessionMode.resolve(NexusSessionMode.Mode.OFFLINE, false))
        assertFalse(NexusSessionMode.resolve(NexusSessionMode.Mode.ONLINE, true))
        assertTrue(NexusSessionMode.resolve(NexusSessionMode.Mode.AUTO, true))
    }
    @Test fun choiceIsScopedAndConsumed() {
        NexusSessionMode.request("STEAM_250900", NexusSessionMode.Mode.OFFLINE)
        assertEquals(NexusSessionMode.Mode.OFFLINE, NexusSessionMode.consume("STEAM_250900"))
        assertEquals(NexusSessionMode.Mode.AUTO, NexusSessionMode.consume("STEAM_250900"))
        NexusSessionMode.request("STEAM_250900", NexusSessionMode.Mode.ONLINE)
        assertEquals(NexusSessionMode.Mode.AUTO, NexusSessionMode.consume("STEAM_3241660"))
        assertEquals(NexusSessionMode.Mode.AUTO, NexusSessionMode.consume("STEAM_250900"))
    }
}
