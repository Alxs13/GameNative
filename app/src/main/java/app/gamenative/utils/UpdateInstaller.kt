package app.gamenative.utils

import android.content.Context

/** No automatic upstream APK download or install in NEXUS.
 * Use the manual NEXUS Update Center to inspect a manually obtained APK. */
object UpdateInstaller {
    @Suppress("UNUSED_PARAMETER")
    suspend fun downloadAndInstall(
        context: Context,
        downloadUrl: String,
        versionName: String,
        onProgress: (Float) -> Unit
    ): Boolean = false
}
