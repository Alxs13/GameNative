package app.gamenative.utils

import app.gamenative.PrefManager
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import timber.log.Timber

/**
 * Persistent cache for game compatibility responses with 6-hour TTL and bounded retention.
 * Uses lazy expiration - checks expiration on access, not on load (optimizes performance).
 */
object GameCompatibilityCache {

    private val inMemoryCache = mutableMapOf<String, GameCompatibilityService.GameCompatibilityResponse>()
    private val timestamps = mutableMapOf<String, Long>()
    private var cacheLoaded = false
    internal val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class CachedCompatibilityResponse(
        val response: GameCompatibilityService.GameCompatibilityResponse,
        val timestamp: Long
    )

    /**
     * Loads cache from persistent storage into memory.
     * Only parses JSON, no expiration filtering (lazy expiration).
     */
    private fun loadCache() {
        if (cacheLoaded) return

        try {
            val cacheJson = PrefManager.gameCompatibilityCache
            if (cacheJson.isEmpty() || cacheJson == "{}" || cacheJson.length > NexusCompatibilityRetention.MAX_CACHE_CHARS) {
                cacheLoaded = true
                return
            }

            val parsed = json.decodeFromString<Map<String, CachedCompatibilityResponse>>(cacheJson)
                .filter { (name, entry) -> entry.response.state != null && entry.response.gameName == name }
            val retained = NexusCompatibilityRetention.retainedKeys(parsed.mapValues { it.value.timestamp },System.currentTimeMillis())
            val cacheMap = parsed.filterKeys { it in retained }

            // Load all entries into memory (no expiration check here - lazy expiration)
            // Store both response and timestamp for expiration checking
            cacheMap.forEach { (gameName, cached) ->
                inMemoryCache[gameName] = cached.response
                timestamps[gameName] = cached.timestamp
            }

            Timber.tag("GameCompatibilityCache").d("Loaded ${inMemoryCache.size} cached entries from persistent storage")
            cacheLoaded = true
        } catch (e: Exception) {
            Timber.tag("GameCompatibilityCache").e(e, "Failed to load cache from persistent storage")
            cacheLoaded = true // Mark as loaded to avoid retrying
        }
    }

    /**
     * Saves cache to persistent storage.
     */
    private fun prune(now: Long) {
        val keys = NexusCompatibilityRetention.retainedKeys(timestamps,now)
        inMemoryCache.keys.retainAll(keys)
        timestamps.keys.retainAll(keys)
    }

    private fun saveCache() {
        try {
            val now = System.currentTimeMillis()
            prune(now)
            val cacheMap = inMemoryCache.mapValues { (gameName, response) ->
                val timestamp = timestamps[gameName] ?: now
                CachedCompatibilityResponse(response, timestamp)
            }
            val cacheJson = json.encodeToString(cacheMap)
            PrefManager.gameCompatibilityCache = if (cacheJson.length <= NexusCompatibilityRetention.MAX_CACHE_CHARS) cacheJson else "{}"
            Timber.tag("GameCompatibilityCache").d("Saved ${cacheMap.size} entries to persistent storage")
        } catch (e: Exception) {
            Timber.tag("GameCompatibilityCache").e(e, "Failed to save cache to persistent storage")
        }
    }

    /**
     * Gets cached compatibility response for a game, if available and not expired.
     * Uses lazy expiration - checks expiration on access.
     */
    @Synchronized
    fun getCached(gameName: String): GameCompatibilityService.GameCompatibilityResponse? {
        loadCache()

        val cached = inMemoryCache[gameName] ?: return null
        val timestamp = timestamps[gameName] ?: return null

        // Lazy expiration check - only check when accessing
        val now = System.currentTimeMillis()
        if (!NexusCompatibilityRetention.fresh(timestamp,now)) {
            // Expired - remove from cache
            inMemoryCache.remove(gameName)
            timestamps.remove(gameName)
            Timber.tag("GameCompatibilityCache").d("Removed expired cache entry for: $gameName")
            return null
        }

        return cached
    }

    /**
     * Caches a compatibility response for a game.
     */
    @Synchronized
    fun cache(gameName: String, response: GameCompatibilityService.GameCompatibilityResponse) {
        loadCache()
        val now = System.currentTimeMillis()
        if (gameName.isBlank() || gameName.length > 300 || response.gameName != gameName || response.state == null) return
        inMemoryCache[gameName] = response
        timestamps[gameName] = now
        saveCache()
        Timber.tag("GameCompatibilityCache").d("Cached compatibility for: $gameName")
    }

    /**
     * Caches multiple compatibility responses at once.
     */
    @Synchronized
    fun cacheAll(responses: Map<String, GameCompatibilityService.GameCompatibilityResponse>) {
        loadCache()
        val now = System.currentTimeMillis()
        val valid = responses.filter { (name, response) -> name.isNotBlank() && name.length <= 300 && response.gameName == name && response.state != null }
        inMemoryCache.putAll(valid)
        valid.keys.forEach { gameName ->
            timestamps[gameName] = now
        }
        saveCache()
        Timber.tag("GameCompatibilityCache").d("Cached ${responses.size} compatibility entries")
    }

    /**
     * Checks if a game's compatibility is cached and not expired.
     */
    @Synchronized
    fun isCached(gameName: String): Boolean {
        loadCache()
        return getCached(gameName) != null
    }

    /**
     * Clears the entire cache (both memory and persistent storage).
     */
    @Synchronized
    fun clear() {
        inMemoryCache.clear()
        timestamps.clear()
        PrefManager.gameCompatibilityCache = "{}"
        Timber.tag("GameCompatibilityCache").d("Cache cleared")
    }

    /**
     * Gets the current cache size.
     */
    @Synchronized
    fun size(): Int {
        loadCache()
        return inMemoryCache.size
    }
}
