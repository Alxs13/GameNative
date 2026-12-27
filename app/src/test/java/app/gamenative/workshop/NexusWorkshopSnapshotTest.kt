package app.gamenative.workshop
import org.junit.Assert.*
import org.junit.Test

class NexusWorkshopSnapshotTest {
    private fun item(id: Long, app: Int = 10) = WorkshopItem(id,app,"Mod",0,0,0)
    @Test fun completeOnlyAfterUniqueExpectedItems() {
        val s = NexusWorkshopSnapshot(10,5000)
        assertEquals(NexusWorkshopSnapshot.State.MORE,s.accept(listOf(item(1)),2))
        assertEquals(NexusWorkshopSnapshot.State.COMPLETE,s.accept(listOf(item(2)),2))
        assertEquals(2,s.items.size)
        assertEquals(NexusWorkshopSnapshot.State.COMPLETE,NexusWorkshopSnapshot(10,5000).accept(emptyList(),0))
    }
    @Test fun partialAndDuplicatePagesCannotAuthorizeCleanup() {
        for (page in listOf(emptyList(),listOf(item(1)),listOf(item(2,20)))) {
            val s = NexusWorkshopSnapshot(10,5000)
            s.accept(listOf(item(1)),2)
            assertEquals(NexusWorkshopSnapshot.State.INCONSISTENT,s.accept(page,2))
            assertEquals(NexusWorkshopSnapshot.State.INCONSISTENT,s.accept(listOf(item(2)),2))
        }
    }
    @Test fun rejectsChangingTotalsAndUnboundedResponses() {
        val s = NexusWorkshopSnapshot(10,5000)
        s.accept(listOf(item(1)),2)
        assertEquals(NexusWorkshopSnapshot.State.INCONSISTENT,s.accept(listOf(item(2)),3))
        assertEquals(NexusWorkshopSnapshot.State.INCONSISTENT,NexusWorkshopSnapshot(10,5000).accept(emptyList(),5001))
    }
}
