package app.gamenative.commercial

import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import org.junit.Assert.*
import org.junit.Test

class NexusLeaseVerifierTest {
    private val key = KeyPairGenerator.getInstance("Ed25519").generateKeyPair()
    private val now = 1700000000L
    private val device = "a".repeat(64)
    private fun sign(json: String): String {
        val enc = Base64.getUrlEncoder().withoutPadding()
        val body = enc.encodeToString(json.toByteArray(Charsets.UTF_8))
        val sig = Signature.getInstance("Ed25519").apply { initSign(key.private); update(body.toByteArray(Charsets.US_ASCII)) }.sign()
        return body + "." + enc.encodeToString(sig)
    }
    private fun token(exp: Long = now + 60): String = sign("""{"iss":"bee-games","aud":"nexus-pro","sub":"owner","device":"$device","plan":"nexus-pro-monthly","iat":$now,"exp":$exp}""")
    @Test fun validLeaseAndInvalidVariants() {
        val token = token()
        assertEquals(now + 60, NexusLeaseVerifier.verify(token, key.public, "owner", device, now)?.expiresAt)
        assertNull(NexusLeaseVerifier.verify(token, key.public, "other", device, now))
        assertNull(NexusLeaseVerifier.verify(token, key.public, "owner", "b".repeat(64), now))
        assertNull(NexusLeaseVerifier.verify(token, key.public, "owner", device, now + 60))
        assertNull(NexusLeaseVerifier.verify(token(now + 604801), key.public, "owner", device, now))
        assertNull(NexusLeaseVerifier.verify(token, KeyPairGenerator.getInstance("Ed25519").generateKeyPair().public, "owner", device, now))
    }
    @Test fun monotonicClockRejectsRollback() {
        val clock = NexusTrustedClock(now, 1000)
        assertEquals(now + 5, clock.now(6000))
        assertNull(clock.now(999))
    }
    @Test fun challengeUsesServerSerialization() {
        val nonce = "b".repeat(43)
        val challenge = NexusDeviceIdentity.Challenge("owner", device, "challenge-1", nonce, now + 120)
        assertEquals("""["bee-games-device-proof-v1","owner","$device","challenge-1","$nonce",1700000120]""", NexusDeviceIdentity.challengeMessage(challenge).toString(Charsets.UTF_8))
    }
}
