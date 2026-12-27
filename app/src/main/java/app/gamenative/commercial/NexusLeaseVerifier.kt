package app.gamenative.commercial

import java.security.PublicKey
import java.security.Signature
import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Reference client verifier. The caller must provide a trusted pinned public key and trusted time. */
object NexusLeaseVerifier {
    private const val MAX_SECONDS = 7L * 24 * 60 * 60
    private val encoded = Regex("[A-Za-z0-9_-]+")
    private val fingerprint = Regex("[a-f0-9]{64}")
    data class Authorization(val expiresAt: Long)

    fun verify(token: String, key: PublicKey, accountId: String, deviceFingerprint: String, trustedNow: Long): Authorization? = runCatching {
        require(token.length in 1..8192 && accountId.isNotBlank() && accountId.length <= 256)
        require(fingerprint.matches(deviceFingerprint) && trustedNow >= 0)
        val parts = token.split('.')
        require(parts.size == 2 && parts.all { encoded.matches(it) })
        val signature = decode(parts[1])
        require(signature.size == 64)
        val verifier = Signature.getInstance("Ed25519")
        verifier.initVerify(key)
        verifier.update(parts[0].toByteArray(Charsets.US_ASCII))
        require(verifier.verify(signature))
        val data = Json.parseToJsonElement(decode(parts[0]).toString(Charsets.UTF_8)).jsonObject
        fun text(name: String): String {
            val value = data.getValue(name).jsonPrimitive
            require(value.isString)
            return value.content
        }
        fun time(name: String): Long {
            val value = data.getValue(name).jsonPrimitive
            require(!value.isString)
            return value.content.toLong().also { require(it in 0..9007199254740991L) }
        }
        require(text("iss") == "bee-games" && text("aud") == "nexus-pro")
        require(text("sub") == accountId && text("device") == deviceFingerprint && text("plan") == "nexus-pro-monthly")
        val issued = time("iat")
        val expiry = time("exp")
        require(issued <= trustedNow && expiry > trustedNow && expiry > issued && expiry - issued <= MAX_SECONDS)
        Authorization(expiry)
    }.getOrNull()

    private fun decode(value: String): ByteArray = Base64.getUrlDecoder().decode(value).also {
        require(Base64.getUrlEncoder().withoutPadding().encodeToString(it) == value)
    }
}

/** A process-local trusted time anchor. Reconnect after process loss; never trust wall-clock edits. */
class NexusTrustedClock(private val serverSeconds: Long, private val elapsedAtSyncMs: Long) {
    fun now(elapsedRealtimeMs: Long): Long? {
        if (serverSeconds !in 0..9007199254740991L || elapsedAtSyncMs < 0 || elapsedRealtimeMs < elapsedAtSyncMs) return null
        return runCatching { Math.addExact(serverSeconds, (elapsedRealtimeMs - elapsedAtSyncMs) / 1000) }.getOrNull()
    }
}
