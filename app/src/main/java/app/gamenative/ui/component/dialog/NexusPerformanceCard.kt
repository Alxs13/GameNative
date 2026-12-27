package app.gamenative.ui.component.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import android.text.format.Formatter
import app.gamenative.R
import app.gamenative.powercontrol.NexusPreflight
import app.gamenative.powercontrol.NexusPreflightPolicy
import app.gamenative.powercontrol.NexusPreflightReader
import app.gamenative.powercontrol.NexusPreflightWarning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun NexusPerformanceCard() {
    val context = LocalContext.current
    var reading by remember { mutableStateOf<NexusPreflight?>(null) }
    LaunchedEffect(context) {
        while (true) {
            reading = withContext(Dispatchers.IO) { NexusPreflightReader.read(context.applicationContext) }
            delay(5000L)
        }
    }
    val unknown = stringResource(R.string.nexus_perf_unknown)
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.nexus_perf_title), style = MaterialTheme.typography.titleMedium)
            val snapshot = reading
            if (snapshot == null) {
                Text(stringResource(R.string.nexus_perf_reading), style = MaterialTheme.typography.bodySmall)
            } else {
                val memory = snapshot.availableMemoryBytes?.let { Formatter.formatFileSize(context, it) } ?: unknown
                val total = snapshot.totalMemoryBytes?.let { Formatter.formatFileSize(context, it) } ?: unknown
                val storage = snapshot.freeInternalBytes?.let { Formatter.formatFileSize(context, it) } ?: unknown
                val battery = snapshot.batteryPercent?.let { "$it%" } ?: unknown
                val thermal = when (snapshot.thermalStatus) {
                    0, 1 -> stringResource(R.string.nexus_perf_thermal_normal)
                    2 -> stringResource(R.string.nexus_perf_thermal_moderate)
                    3, 4, 5, 6 -> stringResource(R.string.nexus_perf_thermal_severe)
                    else -> unknown
                }
                Text(stringResource(R.string.nexus_perf_memory, memory, total), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.nexus_perf_storage, storage), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.nexus_perf_battery, battery), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.nexus_perf_thermal, thermal), style = MaterialTheme.typography.bodySmall)
                for (warning in NexusPreflightPolicy.warnings(snapshot)) {
                    Text(stringResource(when (warning) {
                        NexusPreflightWarning.THERMAL_SEVERE -> R.string.nexus_perf_warn_heat
                        NexusPreflightWarning.LOW_MEMORY -> R.string.nexus_perf_warn_memory
                        NexusPreflightWarning.LOW_STORAGE -> R.string.nexus_perf_warn_storage
                        NexusPreflightWarning.LOW_BATTERY -> R.string.nexus_perf_warn_battery
                    }), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Text(stringResource(R.string.nexus_perf_advisory), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
