package app.gamenative.security

/** Prepare all encrypted fields before committing a single session transaction. */
internal class NexusSteamSessionWrite private constructor(
    val access: ByteArray?, val refresh: ByteArray?, val clientId: Long?,
) {
    companion object {
        fun prepare(access: String?, refresh: String?, clientId: Long?, remember: Boolean,
                    encrypt: (ByteArray) -> ByteArray): NexusSteamSessionWrite {
            if (!remember) return NexusSteamSessionWrite(null,null,null)
            require(!refresh.isNullOrBlank()) { "Missing Steam refresh token" }
            fun seal(value: String): ByteArray {
                val bytes=value.toByteArray(Charsets.UTF_8)
                return try { encrypt(bytes).also { check(it.isNotEmpty()) } } finally { bytes.fill(0) }
            }
            return NexusSteamSessionWrite(access?.takeIf { it.isNotBlank() }?.let(::seal),seal(refresh),clientId)
        }
    }
}
