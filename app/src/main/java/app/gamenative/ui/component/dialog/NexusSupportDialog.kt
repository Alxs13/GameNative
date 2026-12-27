package app.gamenative.ui.component.dialog

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.gamenative.BuildConfig
import app.gamenative.R
import app.gamenative.powercontrol.NexusPreflightReader
import app.gamenative.support.NexusSupportReport
import app.gamenative.utils.AppExitRecorder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NexusSupportDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var exported by remember { mutableStateOf(false) }

    fun collect() {
        if (busy) return
        busy = true
        failed = false
        exported = false
        report = null
        scope.launch {
            try {
                report = withContext(Dispatchers.IO) {
                    val reading = NexusPreflightReader.read(context)
                    val exits = AppExitRecorder.recentExits(context, System.currentTimeMillis() - 7L * 86400000L, 5)
                        .map { it.optInt("reasonCode", 0) }
                    NexusSupportReport.create(BuildConfig.VERSION_CODE, Build.VERSION.SDK_INT, reading, exits)
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed = true }
            finally { busy = false }
        }
    }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val snapshot = report
        if (uri != null && snapshot != null && !busy) {
            busy = true
            failed = false
            exported = false
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("unwritable")
                        output.use { it.write(snapshot.toByteArray(Charsets.UTF_8)) }
                    }
                    exported = true
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { failed = true }
                finally { busy = false }
            }
        }
    }
    LaunchedEffect(Unit) { collect() }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.nexus_support_title)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.nexus_support_note))
                if (busy) CircularProgressIndicator(Modifier.size(24.dp))
                report?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                if (failed) Text(stringResource(R.string.nexus_support_failed), color = MaterialTheme.colorScheme.error)
                if (exported) Text(stringResource(R.string.nexus_support_saved))
                TextButton(enabled = !busy, onClick = { collect() }) { Text(stringResource(R.string.nexus_support_refresh)) }
            }
        },
        confirmButton = { TextButton(enabled = !busy && report != null, onClick = { export.launch("nexus-diagnostic.txt") }) { Text(stringResource(R.string.nexus_support_export)) } },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
