package app.gamenative.workshop

import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption

/** Conservative AB+ local placement. No changes to Steam authentication or game binaries. */
object IsaacAfterbirthWorkshop {
    const val APP_ID = 250900
    private const val LINK_PREFIX = "nexus_workshop_"
    private const val PAUSE_MARKER = ".nexus-managed-workshop-paused"

    fun paused(prefix: File): Boolean = Files.isRegularFile(File(prefix, PAUSE_MARKER).toPath(), LinkOption.NOFOLLOW_LINKS)

    /** Store only a local mode flag, never a change to the Steam subscription or game data. */
    fun setPaused(prefix: File, paused: Boolean): Boolean = runCatching {
        if (!prefix.isDirectory) return false
        val marker = File(prefix, PAUSE_MARKER).toPath()
        if (Files.exists(marker, LinkOption.NOFOLLOW_LINKS) && !Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS)) return false
        if (paused) { if (!Files.exists(marker, LinkOption.NOFOLLOW_LINKS)) Files.createFile(marker) }
        else Files.deleteIfExists(marker)
        true
    }.getOrDefault(false)
    data class Result(val linked: Int, val missing: Int, val errors: Int)

    /** Require evidence of AB+ first run and refuse an ambiguous Repentance installation. */
    fun target(myGames: File, winePrefix: File, gameRoot: File): File? {
        val children = myGames.listFiles().orEmpty()
        if (children.any { it.isDirectory && it.name.startsWith("Binding of Isaac Repentance", true) }) return null
        if (File(gameRoot, "repentance.exe").exists()) return null
        val data = children.firstOrNull { it.isDirectory && it.name.equals("Binding of Isaac Afterbirth+", true) } ?: return null
        if (!data.isDirectory) return null
        val dest = children.firstOrNull { it.name.equals("Binding of Isaac Afterbirth+ Mods", true) }
            ?: File(myGames, "Binding of Isaac Afterbirth+ Mods")
        return dest.takeIf { runCatching {
            !Files.isSymbolicLink(it.toPath()) && it.canonicalFile.toPath().startsWith(winePrefix.canonicalFile.toPath())
        }.getOrDefault(false) }
    }

    /** Accept direct or single-folder-wrapped mods, not metadata-only/incomplete downloads. */
    fun payloadRoot(itemDir: File): File? = runCatching {
        if (!itemDir.isDirectory || Files.isSymbolicLink(itemDir.toPath())) return null
        val direct = itemDir.listFiles().orEmpty()
        val candidates = listOf(itemDir) + direct.filter { it.isDirectory && !Files.isSymbolicLink(it.toPath()) && !it.name.startsWith(".") }
        candidates.firstOrNull { dir ->
            val metadata = File(dir, "metadata.xml")
            metadata.isFile && metadata.length() > 0 && !Files.isSymbolicLink(metadata.toPath()) &&
                dir.walkTopDown().maxDepth(12)
                    .onEnter { !Files.isSymbolicLink(it.toPath()) && !it.name.startsWith(".") }
                    .any { it.isFile && it.length() > 0 && !Files.isSymbolicLink(it.toPath()) &&
                        !it.name.equals("metadata.xml", true) && !it.name.startsWith("preview.", true) &&
                        !it.name.equals("disable.it", true) && !it.name.startsWith(".") }
        }
    }.getOrNull()

    /** Only remove our links; never remove real directories, saves, or downloaded payloads. */
    fun sync(target: File, cache: File, enabled: Set<Long>, ready: Set<Long>): Result {
        if (enabled.isEmpty() && !target.exists()) return Result(0, 0, 0)
        if (!target.isDirectory && !target.mkdirs()) return Result(0, enabled.size, 1)
        if (Files.isSymbolicLink(target.toPath())) return Result(0, enabled.size, 1)
        val cachePath = cache.canonicalFile.toPath()
        var linked = 0
        var missing = 0
        var errors = 0
        fun ownedLink(file: File): Boolean = runCatching {
            val path = file.toPath()
            if (!Files.isSymbolicLink(path)) return@runCatching false
            val raw = Files.readSymbolicLink(path)
            val resolved = if (raw.isAbsolute) raw else path.parent.resolve(raw)
            resolved.toFile().canonicalFile.toPath().startsWith(cachePath)
        }.getOrDefault(false)
        // An empty list is intentional only when explicitly passed by the selection handler.
        target.listFiles().orEmpty().forEach { entry ->
            if (!entry.name.startsWith(LINK_PREFIX)) return@forEach
            val id = entry.name.removePrefix(LINK_PREFIX).toLongOrNull() ?: return@forEach
            if (id !in enabled && ownedLink(entry)) {
                runCatching { Files.delete(entry.toPath()) }.onFailure { errors++ }
            }
        }
        enabled.sorted().forEach { id ->
            val itemDir = File(cache, id.toString())
            val source = if (id in ready) payloadRoot(itemDir) else null
            if (source == null || !source.canonicalFile.toPath().startsWith(cachePath)) {
                missing++
                return@forEach
            }
            val dest = File(target, LINK_PREFIX + id)
            runCatching {
                if (Files.exists(dest.toPath(), LinkOption.NOFOLLOW_LINKS)) {
                    if (!ownedLink(dest)) { errors++; return@runCatching }
                    if (dest.canonicalFile == source.canonicalFile) { linked++; return@runCatching }
                    Files.delete(dest.toPath())
                }
                Files.createSymbolicLink(dest.toPath(), source.canonicalFile.toPath())
                linked++
            }.onFailure { errors++ }
        }
        return Result(linked, missing, errors)
    }
}
