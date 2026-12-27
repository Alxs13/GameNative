package app.gamenative.mods

import java.io.IOException

/** Prevent ambiguous overwrite and Windows aliasing before content becomes installable. */
internal class ModArchiveNamespaceGuard {
    private data class Node(val displayName: String, val directory: Boolean, var explicit: Boolean)
    private val entries = mutableMapOf<String, Node>()

    fun register(path: String, directory: Boolean) {
        // Check before WindowsPathIdentity can trim or normalize ambiguous segments.
        if (path.replace('\\', '/').split('/').any { it.isNotEmpty() && (it.endsWith(' ') || (it != "." && it.endsWith('.'))) }) {
            throw IOException("Ambiguous Windows archive entry name")
        }
        val segments = WindowsPathIdentity.relativeSegments(path)
            ?.takeIf { it.isNotEmpty() }
            ?: throw IOException("Unsafe archive entry name")
        if (segments.any { it.endsWith(' ') || it.endsWith('.') }) {
            throw IOException("Ambiguous Windows archive entry name")
        }
        var key = ""
        segments.forEachIndexed { index, segment ->
            key += "/" + WindowsPathIdentity.segmentKey(segment)
            val leaf = index == segments.lastIndex
            val isDirectory = !leaf || directory
            val existing = entries[key]
            if (existing == null) {
                entries[key] = Node(segment, isDirectory, leaf)
            } else {
                if (existing.directory != isDirectory || existing.displayName != segment ||
                    (leaf && !directory && existing.explicit)) {
                    throw IOException("Conflicting archive entries")
                }
                if (leaf) existing.explicit = true
            }
        }
    }
}
