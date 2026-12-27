package app.gamenative.utils

import android.content.Context
import android.os.StatFs
import java.io.File
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Read-only estimates. Never follow symlinks or delete files. */
object NexusStorageSnapshot {
    data class Estimate(val bytes: Long, val complete: Boolean)
    data class Snapshot(val available: Long?, val capacity: Long?, val backups: Estimate?, val cache: Estimate?)

    internal fun estimate(root: File, maxEntries: Int = 20000, maxNanos: Long = 1_000_000_000): Estimate {
        if (!root.exists()) return Estimate(0, true)
        if (Files.isSymbolicLink(root.toPath())) return Estimate(0, false)
        var bytes = 0L
        var count = 0
        var complete = true
        val start = System.nanoTime()
        fun next(): FileVisitResult {
            count++
            if (count > maxEntries || System.nanoTime() - start > maxNanos) {
                complete = false
                return FileVisitResult.TERMINATE
            }
            return FileVisitResult.CONTINUE
        }
        try {
            Files.walkFileTree(root.toPath(), object : SimpleFileVisitor<Path>() {
                override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes) = next()
                override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                    val result = next()
                    if (result == FileVisitResult.CONTINUE && attrs.isRegularFile) bytes += attrs.size()
                    return result
                }
                override fun visitFileFailed(file: Path, exc: java.io.IOException): FileVisitResult {
                    complete = false
                    return next()
                }
            })
        } catch (_: Exception) { complete = false }
        return Estimate(bytes, complete)
    }

    suspend fun read(context: Context): Snapshot = withContext(Dispatchers.IO) {
        val fs = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
        Snapshot(fs?.availableBytes, fs?.totalBytes,
            runCatching { estimate(File(context.filesDir, "save_backups")) }.getOrNull(),
            runCatching { estimate(context.cacheDir) }.getOrNull())
    }
}
