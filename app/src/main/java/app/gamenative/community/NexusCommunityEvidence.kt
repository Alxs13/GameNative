package app.gamenative.community

import app.gamenative.optimize.NexusBenchmarkSample
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class NexusCommunityOutcome { NOT_RATED, PLAYABLE, MIXED, UNPLAYABLE }

@Serializable
data class NexusCommunityEvidence(
    val schema: Int = 1,
    val source: String = "local_self_report",
    val gameDisplayName: String,
    val outcome: String,
    val appVersionCode: Int,
    val androidSdk: Int,
    val optionalDeviceModel: String? = null,
    val measuredGameplaySeconds: Int,
    val measuredP10Fps: Double? = null,
    val measuredStutterShare: Double? = null,
    val configuredFpsCap: Int? = null,
) {
    fun preview(): String = Json { prettyPrint = true; encodeDefaults = true }.encodeToString(this)

    companion object {
        private fun label(value: String?, limit: Int): String? =
            value?.trim()?.takeIf { it.isNotEmpty() && it.length <= limit &&
                it.none { c -> c.isISOControl() || c == '/' || c == '\\' || c.category == CharCategory.FORMAT } }

        fun create(gameName: String, sample: NexusBenchmarkSample, outcome: NexusCommunityOutcome,
                   appVersion: Int, sdk: Int, deviceModel: String? = null): NexusCommunityEvidence? {
            val name = label(gameName,120) ?: return null
            val summary = sample.summary
            if (summary.gameplaySec !in 120..86400 || appVersion <= 0 || sdk !in 21..100) return null
            val fps = summary.fpsP10?.takeIf { it.isFinite() && it > 0 && it <= 1000 }
            val stutter = summary.stutterShare?.takeIf { it.isFinite() && it in 0.0..1.0 }
            if (fps == null && stutter == null) return null
            return NexusCommunityEvidence(gameDisplayName=name,outcome=outcome.name,appVersionCode=appVersion,
                androidSdk=sdk,optionalDeviceModel=label(deviceModel,100),measuredGameplaySeconds=summary.gameplaySec,
                measuredP10Fps=fps,measuredStutterShare=stutter,configuredFpsCap=sample.fpsCap?.takeIf { it in 0..1000 })
        }
    }
}
