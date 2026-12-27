package app.gamenative.security

import java.io.File

/** Preserve the Amazon v1 key and domain when sharing the storage implementation. */
internal object NexusAmazonVault {
    private val delegate = NexusProviderVault("bee_nexus_amazon_v1","amazon")
    fun exists(file: File) = delegate.exists(file)
    fun read(file: File) = delegate.read(file)
    fun write(file: File, json: String) = delegate.write(file,json)
    fun delete(file: File) = delegate.delete(file)
}
