package app.gamenative.optimize

import android.content.Context
import android.util.AtomicFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/** Local bounded summaries. No raw traces, account data or network access. */
object NexusSessionHistory {
    private const val MAX_GAMES = 64
    private const val MAX_FILE_BYTES = 16384L
    private fun directory(context: Context) = File(context.noBackupFilesDir, "nexus-intelligence")
    private fun hash(value: String): String = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it.toInt() and 255) }
    private fun file(context: Context, gameId: String) = File(directory(context), "${hash(gameId)}.json")

    private fun encode(s: NexusBenchmarkSample) = JSONObject().apply {
        put("gameplay", s.summary.gameplaySec)
        s.summary.fpsP10?.let { put("fpsP10", it) }
        s.summary.stutterShare?.let { put("stutter", it) }
        put("advice", s.summary.advice.name)
        s.recordedAt?.let { put("at", it) }
        s.fpsCap?.let { put("fpsCap", it) }
        s.sessionKey?.let { put("sessionKey", it) }
    }

    private fun decode(json: JSONObject): NexusBenchmarkSample? = runCatching {
        val seconds = json.optInt("gameplay").takeIf { it in 60..86400 } ?: return null
        NexusBenchmarkSample(
            NexusSessionAdvice(seconds,
                json.optDouble("fpsP10").takeIf { it.isFinite() && it > 0 && it <= 1000 },
                json.optDouble("stutter").takeIf { it.isFinite() && it in 0.0..1.0 },
                NexusAdvice.valueOf(json.getString("advice"))),
            json.optLong("at",-1).takeIf { it > 0 },
            json.optInt("fpsCap",-1).takeIf { it in 0..1000 },
            json.optString("sessionKey").takeIf { it.matches(Regex("[a-f0-9]{64}")) },
        )
    }.getOrNull()

    @Synchronized
    fun record(context: Context, gameId: String, report: Map<String, Any>) {
        if (gameId.isBlank()) return
        val summary = NexusSessionAdvice.fromReport(report) ?: return
        val dir = directory(context)
        if (!dir.isDirectory && !dir.mkdirs()) return
        val next = NexusBenchmarkSample(summary, System.currentTimeMillis(),
            (report["fps_cap_configured"] as? Number)?.toInt()?.takeIf { it in 0..1000 },
            (report["session_uuid"] as? String)?.takeIf { it.isNotBlank() && it.length <= 128 }?.let(::hash))
        val before = readAll(context,gameId)
        val after = NexusBenchmark.append(before,next)
        if (before == after) return
        val data = JSONObject().put("sessions", JSONArray().apply { after.forEach { put(encode(it)) } }).toString().toByteArray(Charsets.UTF_8)
        check(data.size <= MAX_FILE_BYTES)
        val target = AtomicFile(file(context,gameId))
        val stream = target.startWrite()
        try { stream.write(data); target.finishWrite(stream) }
        catch (e: Exception) { target.failWrite(stream); throw e }
        dir.listFiles()?.filter { it.isFile && it.name.matches(Regex("[a-f0-9]{64}\\.json")) }
            ?.sortedByDescending { it.lastModified() }?.drop(MAX_GAMES)?.forEach { AtomicFile(it).delete() }
    }

    @Synchronized
    fun readAll(context: Context, gameId: String): List<NexusBenchmarkSample> = runCatching {
        if (gameId.isBlank()) return emptyList()
        val f = file(context,gameId)
        val bytes = AtomicFile(f).openRead().use { stream ->
            val buffer = ByteArray(4096)
            val out = java.io.ByteArrayOutputStream()
            while (true) {
                val n = stream.read(buffer)
                if (n < 0) break
                if (out.size().toLong() + n > MAX_FILE_BYTES) return emptyList()
                out.write(buffer,0,n)
            }
            out.toByteArray()
        }
        val json = JSONObject(String(bytes,Charsets.UTF_8))
        val array = json.optJSONArray("sessions")
        if (array == null) listOfNotNull(decode(json))
        else (0 until minOf(array.length(),NexusBenchmark.MAX_SESSIONS)).mapNotNull { i -> array.optJSONObject(i)?.let(::decode) }
    }.getOrDefault(emptyList())

    fun read(context: Context, gameId: String): NexusSessionAdvice? = readAll(context,gameId).firstOrNull()?.summary

    @Synchronized
    fun clear(context: Context, gameId: String) { if (gameId.isNotBlank()) AtomicFile(file(context,gameId)).delete() }
}
