package app.gamenative.workshop

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class IsaacAfterbirthWorkshopTest {
    @Test fun pauseFlagIsReversibleAndDoesNotTouchPayload() {
        val temp = Files.createTempDirectory("isaac-pause").toFile()
        try {
            val payload = File(temp, "payload").apply { writeText("keep") }
            assertFalse(IsaacAfterbirthWorkshop.paused(temp))
            assertTrue(IsaacAfterbirthWorkshop.setPaused(temp, true))
            assertTrue(IsaacAfterbirthWorkshop.paused(temp))
            assertTrue(IsaacAfterbirthWorkshop.setPaused(temp, false))
            assertFalse(IsaacAfterbirthWorkshop.paused(temp))
            assertEquals("keep", payload.readText())
        } finally { temp.deleteRecursively() }
    }
    @Test fun detectsAfterbirthButNotAmbiguousRepentance() {
        val temp = Files.createTempDirectory("isaac-test").toFile()
        try {
            val games = File(temp, "Documents/My Games").apply { mkdirs() }
            File(games, "Binding of Isaac Afterbirth+").mkdirs()
            assertEquals("Binding of Isaac Afterbirth+ Mods", IsaacAfterbirthWorkshop.target(games, temp, temp)?.name)
            File(games, "Binding of Isaac Repentance+").mkdirs()
            assertNull(IsaacAfterbirthWorkshop.target(games, temp, temp))
        } finally { temp.deleteRecursively() }
    }
    @Test fun linksPayloadAndDisablesWithoutDeletingDownloadOrManualMod() {
        val temp = Files.createTempDirectory("isaac-links").toFile()
        try {
            val cache = File(temp, "cache").apply { mkdirs() }
            val target = File(temp, "mods").apply { mkdirs() }
            val mod = File(cache, "123").apply { mkdirs() }
            File(mod, "metadata.xml").writeText("<metadata/>")
            assertNull(IsaacAfterbirthWorkshop.payloadRoot(mod))
            File(mod, "main.lua").writeText("-- test")
            File(target, "manual").mkdirs()
            assertEquals(1, IsaacAfterbirthWorkshop.sync(target, cache, setOf(123L), setOf(123L)).linked)
            assertTrue(Files.isSymbolicLink(File(target, "nexus_workshop_123").toPath()))
            assertEquals(0, IsaacAfterbirthWorkshop.sync(target, cache, emptySet(), emptySet()).errors)
            assertTrue(File(mod, "main.lua").exists())
            assertTrue(File(target, "manual").exists())
            assertFalse(Files.isSymbolicLink(File(target, "nexus_workshop_123").toPath()))
        } finally { temp.deleteRecursively() }
    }
}
