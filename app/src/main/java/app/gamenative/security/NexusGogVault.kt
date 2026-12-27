package app.gamenative.security

import java.io.File
import org.json.JSONObject

/** Keep all known GOG readers on the same storage boundary. */
internal object NexusGogVault {
    private val vault = NexusProviderVault("bee_nexus_gog_v1","gog")
    @Synchronized fun exists(file: File) = vault.exists(file)
    @Synchronized fun read(file: File): JSONObject {
        val record = vault.read(file) ?: error("GOG credentials unavailable")
        val json = JSONObject(record.first)
        // Preserve the whole per-client map; never rewrite an invalid legacy object.
        check(json.length() > 0 && json.keys().asSequence().all { json.optJSONObject(it) != null })
        if (record.second) vault.write(file,json.toString())
        return json
    }
    @Synchronized fun write(file: File, json: JSONObject) = vault.write(file,json.toString())
    @Synchronized fun delete(file: File) = vault.delete(file)
}
