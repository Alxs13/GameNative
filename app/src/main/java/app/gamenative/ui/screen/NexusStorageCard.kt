package app.gamenative.ui.screen

import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.gamenative.R
import app.gamenative.utils.NexusStorageSnapshot

@Composable
fun NexusStorageCard() {
    val context = LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    val snapshot by produceState<NexusStorageSnapshot.Snapshot?>(null, revision, context) {
        value = null
        value = NexusStorageSnapshot.read(context)
    }
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("NEXUS VAULT / STORAGE", style = MaterialTheme.typography.titleMedium, color = colors.primary)
            val current = snapshot
            if (current == null) {
                Text(stringResource(R.string.nexus_storage_reading), style = MaterialTheme.typography.bodySmall)
            } else {
                val total = current.capacity
                val free = current.available
                if (total != null && total > 0 && free != null) {
                    LinearProgressIndicator(progress = { (1f - free.toFloat() / total).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Text(stringResource(R.string.nexus_storage_free_total, Formatter.formatFileSize(context, free), Formatter.formatFileSize(context, total)))
                }
                val unknown = stringResource(R.string.nexus_hub_unknown)
                fun label(value: NexusStorageSnapshot.Estimate?): String =
                    value?.let { (if (it.complete) "" else "≥ ") + Formatter.formatFileSize(context, it.bytes) } ?: unknown
                Text(stringResource(R.string.nexus_storage_backups, label(current.backups)))
                Text(stringResource(R.string.nexus_storage_cache, label(current.cache)))
                if (current.backups?.complete == false || current.cache?.complete == false)
                    Text(stringResource(R.string.nexus_storage_partial), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.nexus_storage_explain), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            TextButton(enabled = current != null, onClick = { revision++ }) { Text(stringResource(R.string.nexus_storage_refresh)) }
        }
    }
}
