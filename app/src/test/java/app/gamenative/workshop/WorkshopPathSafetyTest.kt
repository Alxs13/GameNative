package app.gamenative.workshop

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class WorkshopPathSafetyTest {
    @Test fun rejectsTraversalAndCrossGameLinks() {
        val temp = Files.createTempDirectory("workshop-path").toFile()
        try {
            val game = File(temp, "game").apply { mkdirs() }
            val other = File(temp, "game-other").apply { mkdirs() }
            val roots = listOf(game)
            assertFalse(WorkshopPathSafety.permitted(game, roots))
            assertFalse(WorkshopPathSafety.permitted(File(game, "../game-other/mods"), roots))
            assertFalse(WorkshopPathSafety.permitted(File(other, "mods"), roots))
            Files.createSymbolicLink(File(game, "foreign").toPath(), other.toPath())
            assertFalse(WorkshopPathSafety.permitted(File(game, "foreign/mods"), roots))
            val mods = WorkshopPathSafety.createModsFolder(game, roots)!!
            assertTrue(mods.isDirectory)
            val cache = File(temp, "cache/123").apply { mkdirs() }
            val otherCache = File(temp, "cache/1234").apply { mkdirs() }
            val link = File(mods, "other")
            Files.createSymbolicLink(link.toPath(), otherCache.toPath())
            assertFalse(WorkshopPathSafety.ownedLink(link, cache))
        } finally { temp.deleteRecursively() }
    }
}
