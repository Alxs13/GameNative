package app.gamenative.launch

/** One-shot user choice for the normal library launch. Never changes ownership checks. */
object NexusSessionMode {
    enum class Mode { AUTO, OFFLINE, ONLINE }
    private var pending: Pair<String, Mode>? = null

    @Synchronized fun request(appId: String, mode: Mode) {
        pending = appId to mode
    }

    @Synchronized fun consume(appId: String): Mode {
        val choice = pending
        pending = null
        return if (choice?.first == appId) choice.second else Mode.AUTO
    }

    /** Explicit online never silently falls back to offline. */
    fun resolve(mode: Mode, automaticOffline: Boolean): Boolean = when (mode) {
        Mode.AUTO -> automaticOffline
        Mode.OFFLINE -> true
        Mode.ONLINE -> false
    }
}
