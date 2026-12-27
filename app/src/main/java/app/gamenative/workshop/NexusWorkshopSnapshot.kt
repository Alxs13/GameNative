package app.gamenative.workshop

/** A complete, coherent subscription listing is required before removing existing selections. */
internal class NexusWorkshopSnapshot(private val appId: Int, private val maxItems: Int) {
    enum class State { MORE, COMPLETE, INCONSISTENT }
    private val unique = linkedMapOf<Long, WorkshopItem>()
    private var expected: Int? = null
    private var invalid = false
    val items: List<WorkshopItem> get() = unique.values.toList()
    fun accept(page: List<WorkshopItem>, total: Int): State {
        if (invalid || total !in 0..maxItems || (expected != null && expected != total)) {
            invalid = true
            return State.INCONSISTENT
        }
        expected = total
        if (page.any { it.publishedFileId == 0L || it.appId != appId } ||
            page.map { it.publishedFileId }.distinct().size != page.size ||
            page.any { it.publishedFileId in unique } ||
            unique.size + page.size > total ||
            (page.isEmpty() && unique.size != total)) {
            invalid = true
            return State.INCONSISTENT
        }
        page.forEach { unique[it.publishedFileId] = it }
        return if (unique.size == total) State.COMPLETE else State.MORE
    }
}
