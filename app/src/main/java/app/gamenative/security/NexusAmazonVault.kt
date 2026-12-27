package app.gamenative.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Amazon-only initial migration. Never overwrite an unreadable legacy record. */
internal object NexusAmazonVault {
    private const val ALIAS = "bee_nexus_amazon_v1"
    private const val DOMAIN = "amazon"
    private fun key(create: Boolean): SecretKey {
        val ks=KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS,null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        check(create) { "Credential key unavailable" }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256).build())
        }.generateKey()
    }
    @Synchronized fun exists(file: File): Boolean =
        file.isFile || File(file.path+".bak").isFile
    @Synchronized fun read(file: File): Pair<String,Boolean>? {
        if(!exists(file)) return null
        val bytes=AtomicFile(file).openRead().use { input ->
            val acc=java.io.ByteArrayOutputStream()
            val buffer=ByteArray(8192)
            while(true) {
                val n=input.read(buffer)
                if(n<0) break
                require(n <= NexusCredentialEnvelope.MAX_BYTES+32-acc.size())
                acc.write(buffer,0,n)
            }
            acc.toByteArray()
        }
        val sealed=NexusCredentialEnvelope.encrypted(bytes)
        val plain=if(sealed) NexusCredentialEnvelope.open(key(false),DOMAIN,bytes) else bytes
        return try { plain.toString(Charsets.UTF_8) to !sealed }
        finally { plain.fill(0); bytes.fill(0) }
    }
    @Synchronized fun write(file: File, json: String) {
        val bytes=json.toByteArray(Charsets.UTF_8)
        val sealed=try { NexusCredentialEnvelope.seal(key(true),DOMAIN,bytes) } finally { bytes.fill(0) }
        val atomic=AtomicFile(file)
        val out=atomic.startWrite()
        try { out.write(sealed); atomic.finishWrite(out) }
        catch(e: Exception) { atomic.failWrite(out); throw e }
        // AtomicFile may log some rename failures rather than throwing. Verify committed data.
        val persisted=read(file)
        check(persisted != null && !persisted.second && persisted.first == json) { "Credential commit not verified" }
    }
    @Synchronized fun delete(file: File): Boolean {
        AtomicFile(file).delete()
        return !exists(file) && !File(file.path+".new").exists()
    }
}
