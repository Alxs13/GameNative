package app.gamenative.security

/** Exported activities are untrusted entry points, even when the Intent is explicit. */
internal object NexusExternalLaunchPolicy {
    private val allowedExtras = setOf("app_id", "game_source")
    private val allowedQuery = setOf("appid", "gamesource")

    fun extrasAllowed(keys: Set<String>): Boolean = keys.all { it in allowedExtras }
    fun queryAllowed(keys: Set<String>): Boolean = keys.all { it in allowedQuery }

    fun validLink(scheme: String?, host: String?, port: Int, path: String?, userInfo: String?, fragment: String?, length: Int): Boolean =
        scheme == "gamenative" && host == "run" && port == -1 &&
            (path.isNullOrEmpty() || path == "/") && userInfo == null && fragment == null &&
            length in 1..512

    fun source(raw: String?, supported: Set<String>, default: String): String? =
        if (raw == null) default.takeIf { it in supported }
        else raw.takeIf { it.length in 1..32 && it.all { c -> c in 'a'..'z' || c in 'A'..'Z' || c == '_' } }
            ?.uppercase(java.util.Locale.ROOT)?.takeIf { it in supported }
}
