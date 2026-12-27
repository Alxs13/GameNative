package app.gamenative.inputcontrols

import java.text.Normalizer
import java.util.Locale

enum class NexusStudioFilter { ALL, APPLIED, CUSTOM, BUILT_IN }

object NexusStudioSearch {
    private fun normalized(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(Locale.ROOT)
            .trim()

    fun matches(name: String, query: String, filter: NexusStudioFilter, applied: Boolean, builtIn: Boolean): Boolean {
        val included = when (filter) {
            NexusStudioFilter.ALL -> true
            NexusStudioFilter.APPLIED -> applied
            NexusStudioFilter.CUSTOM -> !builtIn
            NexusStudioFilter.BUILT_IN -> builtIn
        }
        return included && normalized(name).contains(normalized(query.take(120)))
    }
}
