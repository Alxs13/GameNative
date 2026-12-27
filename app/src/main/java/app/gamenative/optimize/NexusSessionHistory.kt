package app.gamenative.optimize

import android.content.Context
import android.util.AtomicFile
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** Local-only, bounded last-session summaries. No raw traces, account details or network requests. */
object NexusSessionHistory {
    private const val MAX_GAMES = 64
    private const val MAX_FILE_BYTES = 4096L
    private fun directory(context: Context) = File(context.noBackupFilesDir, "nexus-intelligence")
    private fun file(context: Context, gameId: String): File {
        val key = MessageDigest.getInstance("SHA-256").digest(gameId.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 255) }
        return File(directory(context), "$key.json")
    }

    @Synchronized
    fun record(context: Context, gameId: String, report: Map<String, Any>) {
        if (gameId.isBlank()) return
        val sample = NexusSessionAdvice.fromReport(report) ?: return
        val dir = directory(context)
        if (!dir.isDirectory && !dir.mkdirs()) return
        val target = AtomicFile(file(context, gameId))
        val data = JSONObject().apply {
            put("gameplay", sample.gameplaySec)
            sample.fpsP10?.let { put("fpsP10", it) }
            sample.stutterShare?.let { put("stutter", it) }
            put("advice", sample.advice.name)
        }.toString().toByteArray(Charsets.UTF_8)
        val stream = target.startWrite()
        try { stream.write(data); target.finishWrite(stream) }
        catch (e: Exception) { target.failWrite(stream); throw e }
        dir.listFiles()?.filter { it.isFile && it.name.matches(Regex("[a-f0-9]{64}\\.json")) }
            ?.sortedByDescending { it.lastModified() }?.drop(MAX_GAMES)?.forEach { AtomicFile(it).delete() }
    }

    @Synchronized
    fun read(context: Context, gameId: String): NexusSessionAdvice? = runCatching {
        if (gameId.isBlank()) return null
        val f = file(context, gameId)
        if (f.length() > MAX_FILE_BYTES) return null
        val json = JSONObject(String(AtomicFile(f).readFully(), Charsets.UTF_8))
        val seconds = json.optInt("gameplay").takeIf { it in 60..86400 } ?: return null
        NexusSessionAdvice(seconds,
            json.optDouble("fpsP10").takeIf { it.isFinite() && it > 0 && it <= 1000 },
            json.optDouble("stutter").takeIf { it.isFinite() && it in 0.0..1.0 },
            NexusAdvice.valueOf(json.getString("advice")))
    }.getOrNull()

    @Synchronized
    fun clear(context: Context, gameId: String) { AtomicFile(file(context, gameId)).delete() }
}
