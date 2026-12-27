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
import app.gamenative.optimize.NexusSessionHistory
import app.gamenative.ui.component.RingTextButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun NexusIntelligenceCard(gameId: String) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var sample by remember(gameId) { mutableStateOf<NexusSessionAdvice?>(null) }
    var loaded by remember(gameId) { mutableStateOf(false) }
    var clearing by remember(gameId) { mutableStateOf(false) }
    LaunchedEffect(gameId) {
        sample = withContext(Dispatchers.IO) { NexusSessionHistory.read(context, gameId) }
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
                RingTextButton(enabled = !clearing, onClick = {
                    clearing = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { NexusSessionHistory.clear(context, gameId) }
                            sample = withContext(Dispatchers.IO) { NexusSessionHistory.read(context, gameId) }
                        } finally { clearing = false }
                    }
                }) { Text(stringResource(R.string.nexus_intel_clear)) }
            }
            Text(stringResource(R.string.nexus_intel_local), style = MaterialTheme.typography.labelSmall)
        }
    }
}
