package app.gamenative.deals

import android.content.Context
import android.os.SystemClock
import org.json.JSONArray
import java.security.MessageDigest
import java.net.URL
import javax.net.ssl.HttpsURLConnection

object NexusDealsRepository {
    private const val BASE = "https://www.cheapshark.com/api/1.0/"
    private const val TTL = 60 * 60 * 1000L
    private const val LIMIT = 512 * 1024
    private var checkedAt: Long? = null
    private var cached: List<NexusDeal> = emptyList()
    private var lastFailureAt: Long? = null
    private const val FAILURE_COOLDOWN = 60_000L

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
        if (lastFailureAt?.let { now - it in 0 until FAILURE_COOLDOWN } == true) error("deals_cooldown")
        try {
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
        lastFailureAt = null
        return result
        } catch (e: Exception) {
            lastFailureAt = SystemClock.elapsedRealtime()
            throw e
        }
    }

    // Hash untrusted provider IDs before storage. Preserve recency instead of sorting IDs.
    private fun key(deal: NexusDeal): String = MessageDigest.getInstance("SHA-256")
        .digest(deal.fingerprint.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it.toInt() and 255) }

    private fun seen(context: Context): List<String> {
        val raw = context.getSharedPreferences("nexus_deals_seen", Context.MODE_PRIVATE)
            .getString("shown_v2", "").orEmpty()
        return raw.take(128 * 65).split(',').filter { it.matches(Regex("[a-f0-9]{64}")) }.distinct().take(128)
    }

    @Synchronized
    fun newBanner(context: Context, deals: List<NexusDeal>): NexusDeal? {
        val alreadyShown = seen(context).toSet()
        return deals.firstOrNull { key(it) !in alreadyShown }
    }

    @Synchronized
    fun markBannerShown(context: Context, deal: NexusDeal) {
        val fingerprint = key(deal)
        val ordered = (listOf(fingerprint) + seen(context)).distinct().take(128)
        context.getSharedPreferences("nexus_deals_seen", Context.MODE_PRIVATE)
            .edit().putString("shown_v2", ordered.joinToString(",")).remove("fingerprints").apply()
    }
}
