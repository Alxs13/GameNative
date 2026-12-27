package app.gamenative.connect

/** Fixed official destinations; no arbitrary redirect, embedded login or token capture. */
enum class NexusRemoteService(val officialUrl: String) {
    XBOX_REMOTE("https://www.xbox.com/remoteplay"),
    XBOX_CLOUD("https://www.xbox.com/play"),
    PLAYSTATION_REMOTE("https://www.playstation.com/es-cl/remote-play/"),
}
