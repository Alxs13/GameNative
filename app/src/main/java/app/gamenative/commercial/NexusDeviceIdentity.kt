package app.gamenative.commercial

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

/** Generates a non-exportable Android Keystore key. Hardware attestation is a separate requirement. */
object NexusDeviceIdentity {
    data class Registration(val publicSpki: String, val fingerprint: String)
    data class Challenge(val accountId: String, val fingerprint: String, val id: String, val nonce: String, val expiresAt: Long)
    data class Proof(val id: String, val fingerprint: String, val signature: String)
    private val accountPattern = Regex("[A-Za-z0-9_-]{1,128}")
    private val fingerprintPattern = Regex("[a-f0-9]{64}")
    private val noncePattern = Regex("[A-Za-z0-9_-]{43}")

    private fun hash(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }
    private fun encode(bytes: ByteArray) = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    private fun alias(accountId: String): String {
        require(accountPattern.matches(accountId))
        return "bee.games.device.v1." + hash(accountId.toByteArray(Charsets.UTF_8))
    }
    private fun store(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    @Synchronized
    fun register(accountId: String): Registration {
        val name = alias(accountId)
        val ks = store()
        if (!ks.containsAlias(name)) {
            val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore")
            generator.initialize(KeyGenParameterSpec.Builder(name, KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .build())
            generator.generateKeyPair()
        }
        val cert = store().getCertificate(name) ?: error("device_key_unavailable")
        val spki = cert.publicKey.encoded
        return Registration(encode(spki), hash(spki))
    }

    /** Exact ASCII JSON array serialization shared with the server; no arbitrary message signing. */
    internal fun challengeMessage(challenge: Challenge): ByteArray {
        require(accountPattern.matches(challenge.accountId) && accountPattern.matches(challenge.id))
        require(fingerprintPattern.matches(challenge.fingerprint) && noncePattern.matches(challenge.nonce))
        require(challenge.expiresAt in 1..9007199254740991L)
        return ("[\"bee-games-device-proof-v1\",\"${challenge.accountId}\",\"${challenge.fingerprint}\",\"${challenge.id}\",\"${challenge.nonce}\",${challenge.expiresAt}]").toByteArray(Charsets.UTF_8)
    }

    @Synchronized
    fun prove(accountId: String, challenge: Challenge, trustedNow: Long): Proof {
        require(challenge.accountId == accountId && trustedNow in 0..9007199254740991L)
        require(challenge.expiresAt > trustedNow && challenge.expiresAt - trustedNow <= 120)
        val entry = store().getEntry(alias(accountId), null) as? KeyStore.PrivateKeyEntry ?: error("device_not_registered")
        require(hash(entry.certificate.publicKey.encoded) == challenge.fingerprint)
        val signature = Signature.getInstance("SHA256withECDSA")
        signature.initSign(entry.privateKey)
        signature.update(challengeMessage(challenge))
        return Proof(challenge.id, challenge.fingerprint, encode(signature.sign()))
    }

    /** Call only after explicit user device removal; server revocation must be performed separately. */
    @Synchronized
    fun removeLocalKey(accountId: String) {
        store().deleteEntry(alias(accountId))
    }
}
