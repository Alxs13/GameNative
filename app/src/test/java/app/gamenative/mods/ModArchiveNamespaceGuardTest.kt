package app.gamenative.mods

import org.junit.Assert.assertTrue
import org.junit.Test

class ModArchiveNamespaceGuardTest {
    @Test fun normalFilesAndExplicitDirectoriesAreAccepted() {
        val g = ModArchiveNamespaceGuard()
        g.register("Data/textures/a.dds", false)
        g.register("Data", true)
        g.register("Data/textures", true)
        g.register("Data/textures/b.dds", false)
    }
    @Test fun duplicateFileAndCaseAliasAreRejected() {
        val g = ModArchiveNamespaceGuard()
        g.register("Data/a.txt", false)
        assertTrue(runCatching { g.register("Data/a.txt", false) }.isFailure)
        assertTrue(runCatching { g.register("data/b.txt", false) }.isFailure)
        assertTrue(runCatching { g.register("Data/A.TXT", false) }.isFailure)
    }
    @Test fun fileDirectoryConflictAndWindowsDeviceNamesAreRejected() {
        val g = ModArchiveNamespaceGuard()
        g.register("Data/a", false)
        assertTrue(runCatching { g.register("Data/a/b.txt", false) }.isFailure)
        for (path in listOf("Data/CON.txt", "Data/a:stream", "Data/trailing.", "Data/trailing ", "Data/ /file", "Data/../file", "/absolute")) {
            assertTrue(runCatching { ModArchiveNamespaceGuard().register(path, false) }.isFailure)
        }
    }
}
