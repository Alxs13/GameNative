package app.gamenative.utils

import android.content.Context
import kotlinx.serialization.Serializable

@Serializable
data class UpdateInfo(
    val updateAvailable: Boolean,
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val releaseNotes: String? = null
)

/** The upstream update feed is not a trusted release channel for NEXUS. */
object UpdateChecker {
    @Suppress("UNUSED_PARAMETER")
    suspend fun checkForUpdate(context: Context): UpdateInfo? = null
}
