package app.gamenative.deals

import java.math.BigDecimal
import java.net.URLEncoder

data class NexusDeal(val id: String, val title: String, val storeId: String, val store: String, val price: BigDecimal, val regular: BigDecimal) {
    val discount: Int get() = regular.subtract(price).multiply(BigDecimal(100)).divide(regular, 0, java.math.RoundingMode.DOWN).toInt()
    val url: String get() = "https://www.cheapshark.com/redirect?dealID=" + URLEncoder.encode(id, "UTF-8")
    val fingerprint: String get() = "$id:${price.stripTrailingZeros().toPlainString()}"
    companion object {
        fun validated(id: String, title: String, storeId: String, store: String, price: String, regular: String): NexusDeal? {
            val sale = price.toBigDecimalOrNull() ?: return null
            val normal = regular.toBigDecimalOrNull() ?: return null
            if (id.isBlank() || id.length > 512 || title.isBlank() || title.length > 180 || store.isBlank() ||
                store.length > 100 || !storeId.matches(Regex("[0-9]{1,5}")) || sale.signum() < 0 ||
                normal.signum() <= 0 || sale >= normal || normal > BigDecimal("100000") ||
                sale.scale() !in 0..2 || normal.scale() !in 0..2 ||
                title.any { it.isISOControl() } || store.any { it.isISOControl() } || id.any { it.isISOControl() }) return null
            return NexusDeal(id,title,storeId,store,sale,normal)
        }
    }
}
