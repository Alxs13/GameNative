package app.gamenative.security

import org.junit.Assert.*
import org.junit.Test

class NexusExternalLaunchPolicyTest {
    @Test fun onlyGameIdentityAllowed() {
        assertTrue(NexusExternalLaunchPolicy.extrasAllowed(setOf("app_id","game_source")))
        assertFalse(NexusExternalLaunchPolicy.extrasAllowed(setOf("app_id","container_config")))
        assertFalse(NexusExternalLaunchPolicy.extrasAllowed(setOf("app_id","exec_args")))
        assertFalse(NexusExternalLaunchPolicy.queryAllowed(setOf("appid","exe")))
        assertTrue(NexusExternalLaunchPolicy.queryAllowed(setOf("appid","gamesource")))
    }
    @Test fun exactLinkBoundary() {
        assertTrue(NexusExternalLaunchPolicy.validLink("gamenative","run",-1,"",null,null,40))
        assertFalse(NexusExternalLaunchPolicy.validLink("https","run",-1,"",null,null,40))
        assertFalse(NexusExternalLaunchPolicy.validLink("gamenative","run",123,"",null,null,40))
        assertFalse(NexusExternalLaunchPolicy.validLink("gamenative","run",-1,"/other",null,null,40))
        assertFalse(NexusExternalLaunchPolicy.validLink("gamenative","run",-1,"","user",null,40))
        assertFalse(NexusExternalLaunchPolicy.validLink("gamenative","run",-1,"",null,"fragment",40))
        assertFalse(NexusExternalLaunchPolicy.validLink("gamenative","run",-1,"",null,null,513))
    }
    @Test fun invalidExplicitSourceDoesNotFallBack() {
        val supported=setOf("STEAM","GOG")
        assertEquals("STEAM",NexusExternalLaunchPolicy.source(null,supported,"STEAM"))
        assertEquals("GOG",NexusExternalLaunchPolicy.source("gog",supported,"STEAM"))
        assertNull(NexusExternalLaunchPolicy.source("other",supported,"STEAM"))
        assertNull(NexusExternalLaunchPolicy.source(" STEAM",supported,"STEAM"))
    }
}
