package app.gamenative

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import app.gamenative.security.NexusCredentialEnvelope
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec

/** New writes use authenticated encryption. Legacy CBC is read-only for account migration. */
object Crypto {
    private const val LEGACY_ALIAS = "pluvia_secret"
    private const val GCM_ALIAS = "bee_nexus_shared_gcm_v1"
    private const val DOMAIN = "legacy-crypto-replacement"
    private val keyStore by lazy { KeyStore.getInstance("AndroidKeyStore").apply { load(null) } }

    @Synchronized
    private fun existing(alias: String): SecretKey? =
        (keyStore.getEntry(alias,null) as? KeyStore.SecretKeyEntry)?.secretKey

    @Synchronized
    private fun gcmKey(create: Boolean): SecretKey {
        existing(GCM_ALIAS)?.let { return it }
        check(create) { "Credential key unavailable" }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(GCM_ALIAS,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256).build())
        }.generateKey()
    }
    fun encrypt(bytes: ByteArray): ByteArray =
        NexusCredentialEnvelope.seal(gcmKey(true),DOMAIN,bytes)

    fun decrypt(bytes: ByteArray): ByteArray {
        if (NexusCredentialEnvelope.encrypted(bytes)) {
            // Never retry a failed authenticated record as CBC.
            return NexusCredentialEnvelope.open(gcmKey(false),DOMAIN,bytes)
        }
        require(bytes.size >= 32 && bytes.size % 16 == 0 && bytes.size <= NexusCredentialEnvelope.MAX_BYTES+32)
        val key = existing(LEGACY_ALIAS) ?: error("Legacy credential key unavailable")
        val cipher = Cipher.getInstance("AES/CBC/PKCS7Padding")
        cipher.init(Cipher.DECRYPT_MODE,key,IvParameterSpec(bytes.copyOfRange(0,16)))
        return cipher.doFinal(bytes,16,bytes.size-16)
    }
}
