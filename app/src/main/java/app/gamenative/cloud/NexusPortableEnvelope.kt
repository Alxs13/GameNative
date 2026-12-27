package app.gamenative.cloud

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Versioned password-encrypted portable file. No paths, account IDs or filenames in header. */
object NexusPortableEnvelope {
    const val MAX_PLAINTEXT = 16 * 1024 * 1024
    private const val ITERATIONS = 600_000
    private val MAGIC = byteArrayOf(0x4e,0x58,0x43,0x31)
    private const val SALT = 16
    private const val NONCE = 12
    private const val TAG = 16
    private const val HEADER = 32
    const val MAX_ENVELOPE = MAX_PLAINTEXT + HEADER + TAG

    private fun cipher(mode: Int, password: CharArray, header: ByteArray): Cipher {
        require(password.size in 12..128)
        val spec = PBEKeySpec(password,header.copyOfRange(4,4+SALT),ITERATIONS,256)
        val raw = try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
        try {
            return Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode,SecretKeySpec(raw,"AES"),GCMParameterSpec(128,header.copyOfRange(4+SALT,HEADER)))
                updateAAD(header)
            }
        } finally { raw.fill(0) }
    }

    fun encrypt(data: ByteArray, password: CharArray): ByteArray {
        require(data.size in 1..MAX_PLAINTEXT)
        val header = ByteArray(HEADER).also { SecureRandom().nextBytes(it); MAGIC.copyInto(it) }
        return header + cipher(Cipher.ENCRYPT_MODE,password,header).doFinal(data)
    }

    fun decrypt(data: ByteArray, password: CharArray): ByteArray {
        require(data.size in (HEADER+TAG+1)..MAX_ENVELOPE)
        val header = data.copyOfRange(0,HEADER)
        require(header.copyOfRange(0,MAGIC.size).contentEquals(MAGIC))
        // Authenticate the entire envelope before returning any plaintext.
        return cipher(Cipher.DECRYPT_MODE,password,header).doFinal(data,HEADER,data.size-HEADER)
    }
}
