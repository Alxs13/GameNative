package app.gamenative.connect

/** Explicit package allowlist; no arbitrary intent URLs, credentials or host discovery. */
enum class NexusStreamingClient(val displayName: String, val packageId: String) {
    STEAM_LINK("Steam Link", "com.valvesoftware.steamlink"),
    MOONLIGHT("Moonlight", "com.limelight"),
    PS_REMOTE_PLAY("PS Remote Play", "com.playstation.remoteplay");

    val storeUrl: String get() = "https://play.google.com/store/apps/details?id=$packageId"
}
