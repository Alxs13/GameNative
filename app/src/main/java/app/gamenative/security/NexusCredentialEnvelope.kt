package app.gamenative.security

import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** New authenticated format. A provider-specific key and AAD separate credential domains. */
internal object NexusCredentialEnvelope {
    private val magic = byteArrayOf(0x4e,0x58,0x56,0x31)
    const val MAX_BYTES = 128 * 1024
    fun encrypted(bytes: ByteArray): Boolean = bytes.size >= magic.size && bytes.copyOfRange(0,magic.size).contentEquals(magic)
    private fun aad(domain: String) = "BeeGames:NexusVault:v1:$domain".toByteArray(Charsets.UTF_8)
    fun seal(key: SecretKey, domain: String, plaintext: ByteArray): ByteArray {
        require(plaintext.size in 1..MAX_BYTES)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key)
        require(cipher.iv.size==12)
        cipher.updateAAD(aad(domain))
        return magic+cipher.iv+cipher.doFinal(plaintext)
    }
    fun open(key: SecretKey, domain: String, bytes: ByteArray): ByteArray {
        require(encrypted(bytes) && bytes.size in 33..(MAX_BYTES+32))
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key,GCMParameterSpec(128,bytes.copyOfRange(4,16)))
        cipher.updateAAD(aad(domain))
        return cipher.doFinal(bytes,16,bytes.size-16)
    }
}
