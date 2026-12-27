package app.gamenative.utils

import java.io.File
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class NexusStorageSnapshotTest {
    @Test fun countsRegularFilesWithoutFollowingLinks() {
        val parent = Files.createTempDirectory("nexus-storage").toFile()
        try {
            val root = File(parent, "root").apply { mkdirs() }
            File(root, "save").writeBytes(ByteArray(25))
            val outside = File(parent, "outside").apply { mkdirs() }
            File(outside, "large").writeBytes(ByteArray(100))
            Files.createSymbolicLink(File(root, "linked").toPath(), outside.toPath())
            val full = NexusStorageSnapshot.estimate(root)
            assertEquals(25L, full.bytes)
            assertTrue(full.complete)
            assertFalse(NexusStorageSnapshot.estimate(root, maxEntries = 1).complete)
        } finally { parent.deleteRecursively() }
    }
}
