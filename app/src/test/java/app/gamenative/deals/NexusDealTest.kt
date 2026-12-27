package app.gamenative.deals
import org.junit.Assert.*
import org.junit.Test
class NexusDealTest {
 @Test fun verifiesDiscountAndSafeLink() {
  val deal=NexusDeal.validated("a&b","Game","1","Steam","2.50","10.00")!!
  assertEquals(75,deal.discount)
  assertEquals("https://www.cheapshark.com/redirect?dealID=a%26b",deal.url)
 }
 @Test fun rejectsMalformedOrNotDiscountedPrices() {
  for(price in listOf("-1","10","NaN","1E-30","11")) assertNull(NexusDeal.validated("a","Game","1","Steam",price,"10"))
 }
}
