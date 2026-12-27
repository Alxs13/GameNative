package app.gamenative.runtime
import org.junit.Assert.*
import org.junit.Test
class NexusRuntimeInventoryTest {
    @Test fun normalizesOnlyKnownProfiles() {
        val wine=NexusRuntimeComponent("Wine","10.0",10)
        val rows=NexusRuntimeInventory.normalize(listOf(wine,wine,NexusRuntimeComponent("Unknown","1",1),NexusRuntimeComponent("Proton","",1),NexusRuntimeComponent("Box64","0.3",3)))
        assertEquals(listOf("Box64","Wine"),rows.map { it.type })
    }
}
