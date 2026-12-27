package app.gamenative.deals

import android.content.Context
import android.os.SystemClock
import org.json.JSONArray
import java.net.URL
import javax.net.ssl.HttpsURLConnection

object NexusDealsRepository {
    private const val BASE = "https://www.cheapshark.com/api/1.0/"
    private const val TTL = 60 * 60 * 1000L
    private const val LIMIT = 512 * 1024
    private var checkedAt: Long? = null
    private var cached: List<NexusDeal> = emptyList()

    private fun fetch(path: String): JSONArray {
        val connection = URL(BASE + path).openConnection() as HttpsURLConnection
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        connection.setRequestProperty("User-Agent", "BeeGames-NEXUS/0.1 (Android deals browser)")
        connection.setRequestProperty("Accept", "application/json")
        try {
            if (connection.responseCode != 200) error("deals_unavailable")
            val body = connection.inputStream.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val bytes = ByteArray(8192)
                while (true) {
                    val count = input.read(bytes)
                    if (count < 0) break
                    check(output.size() + count <= LIMIT)
                    output.write(bytes, 0, count)
                }
                output.toString("UTF-8")
            }
            return JSONArray(body)
        } finally { connection.disconnect() }
    }

    @Synchronized
    fun refresh(): List<NexusDeal> {
        val now = SystemClock.elapsedRealtime()
        if (checkedAt?.let { now - it in 0 until TTL } == true) return cached
        val storeRows = fetch("stores")
        val stores = (0 until minOf(storeRows.length(), 150)).mapNotNull { i ->
            val o = storeRows.optJSONObject(i) ?: return@mapNotNull null
            if (o.optInt("isActive") != 1) return@mapNotNull null
            o.optString("storeID") to o.optString("storeName")
        }.toMap()
        val rows = fetch("deals?onSale=1&pageSize=30&sortBy=Deal%20Rating")
        val result = (0 until minOf(rows.length(),30)).mapNotNull { i ->
            val o = rows.optJSONObject(i) ?: return@mapNotNull null
            val storeId = o.optString("storeID")
            NexusDeal.validated(o.optString("dealID"),o.optString("title"),storeId,
                stores[storeId] ?: return@mapNotNull null,o.optString("salePrice"),o.optString("normalPrice"))
        }.distinctBy { it.id }
        cached = result
        checkedAt = SystemClock.elapsedRealtime()
        return result
    }

    /** A bounded set of previously displayed deals. Never stores store-account data. */
    @Synchronized
    fun newBanner(context: Context, deals: List<NexusDeal>): NexusDeal? {
        val prefs = context.getSharedPreferences("nexus_deals_seen", Context.MODE_PRIVATE)
        val seen = prefs.getStringSet("fingerprints", emptySet()).orEmpty()
        val next = deals.firstOrNull { it.fingerprint !in seen }
        if (next != null) prefs.edit().putStringSet("fingerprints", (listOf(next.fingerprint) + seen.sorted()).take(128).toSet()).apply()
        return next
    }
}
