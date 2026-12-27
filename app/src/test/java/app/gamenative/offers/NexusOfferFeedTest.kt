package app.gamenative.offers

import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class NexusOfferFeedTest {
    @Test fun onlyRealDiscountsAndActiveStores() {
        val stores = """[{"storeID":"1","storeName":"Steam","isActive":1},{"storeID":"2","storeName":"Closed","isActive":0}]"""
        val deals = """[{"storeID":"1","title":"Example","dealID":"abc+def","isOnSale":"1","normalPrice":"20.00","salePrice":"5.00"},{"storeID":"2","title":"Closed","dealID":"b","isOnSale":"1","normalPrice":"20","salePrice":"0"},{"storeID":"1","title":"Not discounted","dealID":"c","isOnSale":"1","normalPrice":"0","salePrice":"0"}]"""
        val offers = NexusOfferFeed.parseCheapShark(stores, deals)
        assertEquals(1, offers.size)
        assertEquals(75, offers.single().discount)
        assertEquals("5.00", offers.single().usdReference)
        assertEquals("https://www.cheapshark.com/redirect?dealID=abc%2Bdef", offers.single().url)
    }
    @Test fun epicRequiresActiveTimeAndActuallyFreePrice() {
        val body = """{"data":{"Catalog":{"searchStore":{"elements":[{"id":"abc","title":"Example","productSlug":"example","price":{"totalPrice":{"originalPrice":1999,"discountPrice":0}},"promotions":{"promotionalOffers":[{"promotionalOffers":[{"startDate":"2026-12-01T00:00:00Z","endDate":"2026-12-08T00:00:00Z","discountSetting":{"discountPercentage":0}}]}]}}]}}}}"""
        assertEquals(1, NexusOfferFeed.parseEpic(body, Instant.parse("2026-12-04T00:00:00Z")).size)
        assertTrue(NexusOfferFeed.parseEpic(body, Instant.parse("2026-12-09T00:00:00Z")).isEmpty())
        assertTrue(NexusOfferFeed.parseEpic(body.replace("\"discountPrice\":0", "\"discountPrice\":100"), Instant.parse("2026-12-04T00:00:00Z")).isEmpty())
    }
}
