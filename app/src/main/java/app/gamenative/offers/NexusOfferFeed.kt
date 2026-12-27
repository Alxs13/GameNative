package app.gamenative.offers

import java.math.BigDecimal
import java.net.URLEncoder
import java.time.Instant
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.OkHttpClient
import okhttp3.Request

data class NexusOffer(
    val id: String,
    val store: String,
    val title: String,
    val discount: Int,
    val usdReference: String?,
    val url: String,
    val endsAt: Instant? = null,
)

object NexusOfferFeed {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS).readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).build()
    private val mutex = Mutex()
    private const val MAX_BODY = 2L * 1024 * 1024
    private const val CACHE_MS = 6L * 60 * 60 * 1000
    private var cached: List<NexusOffer> = emptyList()
    private var checkedAt = -1L
    private var checkedCountry = ""
    private fun JsonElement.obj() = this as? JsonObject
    private fun JsonElement?.array() = this as? JsonArray ?: JsonArray(emptyList())
    private fun JsonObject.str(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.child(key: String) = get(key)?.obj()
    private fun encode(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun clean(s: String?) = s?.trim()?.takeIf { it.isNotEmpty() && it.length <= 180 && it.none { c -> c.isISOControl() } }

    private fun get(url: String): String? = runCatching {
        client.newCall(Request.Builder().url(url).header("Accept", "application/json").build()).execute().use { response ->
            if (!response.isSuccessful) return@use null
            val body = response.body ?: return@use null
            if (body.contentLength() > MAX_BODY || body.source().request(MAX_BODY + 1)) return@use null
            body.string()
        }
    }.getOrNull()

    internal fun parseCheapShark(storesJson: String, dealsJson: String): List<NexusOffer> = runCatching {
        val stores = Json.parseToJsonElement(storesJson).array().mapNotNull { el ->
            val row = el.obj() ?: return@mapNotNull null
            val id = row.str("storeID") ?: return@mapNotNull null
            val name = clean(row.str("storeName")) ?: return@mapNotNull null
            if (row.str("isActive") != "1") null else id to name
        }.toMap()
        Json.parseToJsonElement(dealsJson).array().mapNotNull { el ->
            val row = el.obj() ?: return@mapNotNull null
            if (row.str("isOnSale") != "1") return@mapNotNull null
            val store = stores[row.str("storeID")] ?: return@mapNotNull null
            val title = clean(row.str("title")) ?: return@mapNotNull null
            val id = row.str("dealID")?.takeIf { it.length in 1..256 && it.none { c -> c.isISOControl() } } ?: return@mapNotNull null
            val normal = row.str("normalPrice")?.toBigDecimalOrNull() ?: return@mapNotNull null
            val sale = row.str("salePrice")?.toBigDecimalOrNull() ?: return@mapNotNull null
            if (sale < BigDecimal.ZERO || normal <= sale || normal > BigDecimal("10000")) return@mapNotNull null
            val discount = ((normal - sale).toDouble() / normal.toDouble() * 100).toInt().coerceIn(0, 100)
            if (discount < 25) return@mapNotNull null
            NexusOffer("cs:$id", store, title, discount, sale.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
                "https://www.cheapshark.com/redirect?dealID=" + encode(id))
        }.distinctBy { it.id }.sortedByDescending { it.discount }
    }.getOrDefault(emptyList())

    internal fun parseEpic(body: String, now: Instant): List<NexusOffer> = runCatching {
        val root = Json.parseToJsonElement(body).obj()
        root?.child("data")?.child("Catalog")?.child("searchStore")?.get("elements").array().mapNotNull { el ->
            val row = el.obj() ?: return@mapNotNull null
            val title = clean(row.str("title")) ?: return@mapNotNull null
            val id = row.str("id")?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{1,128}")) } ?: return@mapNotNull null
            val prices = row.child("price")?.child("totalPrice") ?: return@mapNotNull null
            if ((prices.str("originalPrice")?.toLongOrNull() ?: 0) <= 0 || prices.str("discountPrice")?.toLongOrNull() != 0L) return@mapNotNull null
            val active = row.child("promotions")?.get("promotionalOffers").array().flatMap { group ->
                group.obj()?.get("promotionalOffers").array()
            }.mapNotNull { offer ->
                val item = offer.obj() ?: return@mapNotNull null
                if (item.child("discountSetting")?.str("discountPercentage")?.toIntOrNull() != 0) return@mapNotNull null
                val start = runCatching { Instant.parse(item.str("startDate")) }.getOrNull() ?: return@mapNotNull null
                val end = runCatching { Instant.parse(item.str("endDate")) }.getOrNull() ?: return@mapNotNull null
                end.takeIf { !now.isBefore(start) && now.isBefore(end) }
            }.minOrNull() ?: return@mapNotNull null
            val slug = row.str("productSlug")?.takeIf { it.matches(Regex("[a-z0-9][a-z0-9_-]{0,119}")) }
            NexusOffer("epic:$id:$active", "Epic Games", title, 100, null,
                if (slug != null) "https://store.epicgames.com/p/$slug" else "https://store.epicgames.com/free-games", active)
        }.distinctBy { it.id }
    }.getOrDefault(emptyList())

    /** Foreground, opt-in lookup only. No account IDs, cookies, telemetry or background worker. */
    suspend fun load(country: String): List<NexusOffer> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val elapsed = android.os.SystemClock.elapsedRealtime()
            val region = country.uppercase(Locale.ROOT).takeIf { it.matches(Regex("[A-Z]{2}")) }.orEmpty()
            if (checkedCountry == region && checkedAt >= 0 && elapsed - checkedAt in 0 until CACHE_MS) {
                return@withLock cached.filter { it.endsAt == null || Instant.now().isBefore(it.endsAt) }
            }
            val stores = get("https://www.cheapshark.com/api/1.0/stores")
            val deals = get("https://www.cheapshark.com/api/1.0/deals?pageSize=40&sortBy=DealRating&onSale=1")
            val pc = if (stores != null && deals != null) parseCheapShark(stores, deals) else emptyList()
            val epic = if (region.isNotEmpty()) get("https://store-site-backend-static.ak.epicgames.com/freeGamesPromotions?locale=en-US&country=$region&allowCountries=$region")
                ?.let { parseEpic(it, Instant.now()) }.orEmpty() else emptyList()
            // Surface different stores; do not imply comprehensive coverage.
            cached = (epic + pc).distinctBy { it.store.lowercase(Locale.ROOT) }.take(8)
            checkedAt = elapsed
            checkedCountry = region
            cached
        }
    }
}
