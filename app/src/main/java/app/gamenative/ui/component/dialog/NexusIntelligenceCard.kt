package app.gamenative.ui.component.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.gamenative.R
import app.gamenative.optimize.NexusAdvice
import app.gamenative.optimize.NexusSessionAdvice
import app.gamenative.optimize.NexusBenchmark
import app.gamenative.optimize.NexusBenchmarkSample
import app.gamenative.optimize.NexusLocalPredictor
import app.gamenative.optimize.NexusSessionHistory
import app.gamenative.ui.component.RingTextButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun NexusIntelligenceCard(gameId: String, gameName: String = "") {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var sessions by remember(gameId) { mutableStateOf<List<NexusBenchmarkSample>>(emptyList()) }
    val sample = sessions.firstOrNull()?.summary
    val prediction = remember(sessions) { NexusLocalPredictor.estimate(sessions) }
    var loaded by remember(gameId) { mutableStateOf(false) }
    var clearing by remember(gameId) { mutableStateOf(false) }
    var showCommunity by remember(gameId) { mutableStateOf(false) }
    val evidenceSample = sessions.firstOrNull()
    if (showCommunity && evidenceSample != null) NexusCommunityEvidenceDialog(gameName,evidenceSample,onDismiss={showCommunity=false})
    LaunchedEffect(gameId) {
        sessions = withContext(Dispatchers.IO) { NexusSessionHistory.readAll(context, gameId) }
        loaded = true
    }
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.nexus_intel_title), style = MaterialTheme.typography.titleMedium)
            val s = sample
            if (s == null) {
                Text(stringResource(if (loaded) R.string.nexus_intel_empty else R.string.nexus_perf_reading), style = MaterialTheme.typography.bodySmall)
            } else {
                Text(stringResource(R.string.nexus_intel_duration, s.gameplaySec), style = MaterialTheme.typography.bodySmall)
                s.fpsP10?.let { Text(stringResource(R.string.nexus_intel_fps, it), style = MaterialTheme.typography.bodySmall) }
                s.stutterShare?.let { Text(stringResource(R.string.nexus_intel_stutter, (it * 100).roundToInt()), style = MaterialTheme.typography.bodySmall) }
                Text(stringResource(when (s.advice) {
                    NexusAdvice.GPU -> R.string.nexus_intel_gpu
                    NexusAdvice.CPU -> R.string.nexus_intel_cpu
                    NexusAdvice.THERMAL -> R.string.nexus_intel_heat
                    NexusAdvice.MEMORY -> R.string.nexus_intel_memory
                    NexusAdvice.PRESENTATION -> R.string.nexus_intel_present
                    NexusAdvice.INSUFFICIENT -> R.string.nexus_intel_uncertain
                }), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.nexus_bench_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.nexus_bench_count,sessions.size),style=MaterialTheme.typography.bodySmall)
                val previous = sessions.getOrNull(1)
                if (previous != null) {
                    Text(stringResource(R.string.nexus_bench_previous,previous.summary.gameplaySec),style=MaterialTheme.typography.bodySmall)
                    previous.summary.fpsP10?.let { Text(stringResource(R.string.nexus_intel_fps,it),style=MaterialTheme.typography.bodySmall) }
                    val comparison = NexusBenchmark.compare(sessions.first(),previous)
                    if (comparison == null) Text(stringResource(R.string.nexus_bench_not_comparable),style=MaterialTheme.typography.bodySmall)
                    else {
                        comparison.fpsDelta?.let { Text(stringResource(R.string.nexus_bench_fps_delta,it),style=MaterialTheme.typography.bodySmall) }
                        comparison.stutterPercentagePointDelta?.let { Text(stringResource(R.string.nexus_bench_stutter_delta,it),style=MaterialTheme.typography.bodySmall) }
                    }
                }
                Text(stringResource(R.string.nexus_bench_note),style=MaterialTheme.typography.labelSmall)
                Text(stringResource(R.string.nexus_ai_lab_title),style=MaterialTheme.typography.titleSmall)
                val p = prediction
                if (p == null) {
                    Text(stringResource(R.string.nexus_ai_lab_unavailable),style=MaterialTheme.typography.bodySmall)
                } else {
                    Text(stringResource(R.string.nexus_ai_lab_estimate,p.estimatedP10),style=MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.nexus_ai_lab_evidence,p.observations,p.validationCount),style=MaterialTheme.typography.bodySmall)
                    Text(stringResource(R.string.nexus_ai_lab_mae,p.validationMae,p.baselineMae),style=MaterialTheme.typography.bodySmall)
                }
                Text(stringResource(R.string.nexus_ai_lab_scope),style=MaterialTheme.typography.labelSmall)
                if (gameName.isNotBlank() && evidenceSample != null) RingTextButton(enabled = !clearing, onClick = { showCommunity = true }) { Text(stringResource(R.string.nexus_community_title)) }
                RingTextButton(enabled = !clearing, onClick = {
                    clearing = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { NexusSessionHistory.clear(context, gameId) }
                            sessions = withContext(Dispatchers.IO) { NexusSessionHistory.readAll(context, gameId) }
                        } finally { clearing = false }
                    }
                }) { Text(stringResource(R.string.nexus_bench_clear)) }
            }
            Text(stringResource(R.string.nexus_intel_local), style = MaterialTheme.typography.labelSmall)
        }
    }
}
