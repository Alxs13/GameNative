package app.gamenative.utils

object NexusCompatibilityRetention {
    const val TTL_MS = 6L * 60 * 60 * 1000
    const val MAX_ENTRIES = 1000
    const val MAX_CACHE_CHARS = 4 * 1024 * 1024

    fun fresh(timestamp: Long, now: Long): Boolean =
        timestamp > 0 && now >= timestamp && now - timestamp < TTL_MS

    fun retainedKeys(timestamps: Map<String,Long>, now: Long): Set<String> =
        timestamps.entries.asSequence().filter { it.key.isNotBlank() && it.key.length <= 300 && fresh(it.value,now) }
            .sortedWith(compareByDescending<Map.Entry<String,Long>> { it.value }.thenBy { it.key })
            .take(MAX_ENTRIES).map { it.key }.toSet()
}
