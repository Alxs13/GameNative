package app.gamenative.workshop

import java.io.File
import java.nio.file.Files

/** Canonical path checks for explicit and detected mod destinations. */
object WorkshopPathSafety {
    fun inside(child: File, root: File, allowRoot: Boolean = false): Boolean = runCatching {
        val r = root.canonicalFile.toPath()
        val c = child.canonicalFile.toPath()
        c.startsWith(r) && (allowRoot || c != r)
    }.getOrDefault(false)

    fun permitted(target: File, roots: List<File>): Boolean =
        target.isAbsolute && !Files.isSymbolicLink(target.toPath()) &&
            roots.any { it.isDirectory && inside(target, it) } &&
            (!target.exists() || target.isDirectory)

    fun createModsFolder(parent: File, roots: List<File>): File? = runCatching {
        val target = File(parent, "mods")
        if (!parent.isDirectory || !permitted(target, roots)) return null
        if (!target.isDirectory && !target.mkdirs()) return null
        target.takeIf { permitted(it, roots) }
    }.getOrNull()

    fun ownedLink(entry: File, cache: File): Boolean = runCatching {
        if (!Files.isSymbolicLink(entry.toPath())) return false
        val raw = Files.readSymbolicLink(entry.toPath())
        val resolved = if (raw.isAbsolute) raw else entry.toPath().parent.resolve(raw)
        inside(resolved.toFile(), cache)
    }.getOrDefault(false)
}
