package app.gamenative.runtime

data class NexusRuntimeComponent(val type: String, val version: String, val code: Int)

object NexusRuntimeInventory {
    private val supported = setOf("Wine","Proton","Turnip","Vortek","Wrapper","VirGL","DXVK","VKD3D","Box64","WOWBox64","FEXCore")
    fun normalize(rows: List<NexusRuntimeComponent>): List<NexusRuntimeComponent> =
        rows.asSequence().filter { it.type in supported && it.version.isNotBlank() && it.version.length <= 120 &&
            it.version.none { c -> c.isISOControl() } && it.code >= 0 }
            .distinct().sortedWith(compareBy<NexusRuntimeComponent> { it.type }.thenByDescending { it.code }.thenBy { it.version })
            .take(300).toList()
}
