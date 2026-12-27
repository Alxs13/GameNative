package app.gamenative.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class NexusApkInspection(val status: NexusUpdateStatus, val installedVersion: Long, val candidateVersion: Long, val sha256: String)

object NexusApkInspector {
    private const val MAX_BYTES = 768L * 1024 * 1024
    @Suppress("DEPRECATION")
    private fun identity(info: PackageInfo): NexusPackageIdentity {
        val signatures = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures
        val signers = signatures.orEmpty().map { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()).hex()
        }.toSet()
        val version = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
        return NexusPackageIdentity(info.packageName, version, signers)
    }
    private fun ByteArray.hex(): String = joinToString("") { "%02x".format(it.toInt() and 255) }

    @Suppress("DEPRECATION")
    suspend fun inspect(context: Context, uri: Uri): NexusApkInspection = withContext(Dispatchers.IO) {
        require(uri.scheme == "content")
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val pm = context.packageManager
        val installed = identity(pm.getPackageInfo(context.packageName, flags))
        val file = File.createTempFile("nexus-inspection-", ".apk", context.cacheDir)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(64 * 1024)
            var total = 0L
            val input = context.contentResolver.openInputStream(uri) ?: error("unreadable")
            input.use { source ->
                file.outputStream().buffered().use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = source.read(buffer)
                        if (count < 0) break
                        total += count
                        check(total <= MAX_BYTES) { "archive_too_large" }
                        check(context.cacheDir.usableSpace > 16L * 1024 * 1024) { "low_space" }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                }
            }
            check(total > 0)
            val parsed = pm.getPackageArchiveInfo(file.absolutePath, flags) ?: error("invalid_apk")
            val candidate = identity(parsed)
            NexusApkInspection(NexusUpdatePolicy.compare(installed,candidate),installed.version,candidate.version,digest.digest().hex())
        } finally { file.delete() }
    }
}
