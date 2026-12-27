package app.gamenative.ui.component.dialog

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
import app.gamenative.R
import app.gamenative.update.NexusApkInspection
import app.gamenative.update.NexusApkInspector
import app.gamenative.update.NexusUpdateStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun NexusUpdateDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<NexusApkInspection?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            busy = true
            failed = false
            result = null
            scope.launch {
                try { result = NexusApkInspector.inspect(context.applicationContext,uri) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { failed = true }
                finally { busy = false }
            }
        }
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.nexus_update_title)) },
        text = {
            Column(Modifier.heightIn(max=400.dp).verticalScroll(rememberScrollState()), verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.nexus_update_note))
                Text(stringResource(R.string.nexus_security_update_channel),style=MaterialTheme.typography.bodySmall)
                TextButton(enabled=!busy,onClick={picker.launch(arrayOf("application/vnd.android.package-archive","application/octet-stream","*/*"))}) {
                    Text(stringResource(R.string.nexus_update_choose))
                }
                if (busy) CircularProgressIndicator(Modifier.size(24.dp))
                if (failed) Text(stringResource(R.string.nexus_update_failed),color=MaterialTheme.colorScheme.error)
                result?.let { r ->
                    Text(stringResource(when(r.status){
                        NexusUpdateStatus.WRONG_PACKAGE -> R.string.nexus_update_wrong_package
                        NexusUpdateStatus.UNKNOWN_SIGNER -> R.string.nexus_update_unknown_signer
                        NexusUpdateStatus.SIGNER_MISMATCH -> R.string.nexus_update_signer_mismatch
                        NexusUpdateStatus.DOWNGRADE -> R.string.nexus_update_downgrade
                        NexusUpdateStatus.SAME_VERSION -> R.string.nexus_update_same
                        NexusUpdateStatus.NEWER_VERSION -> R.string.nexus_update_newer
                    }),style=MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.nexus_update_versions,r.installedVersion,r.candidateVersion))
                    Text("SHA-256: ${r.sha256}",style=MaterialTheme.typography.bodySmall)
                }
                Text(stringResource(R.string.nexus_update_no_install),style=MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton={TextButton(enabled=!busy,onClick=onDismiss){Text(stringResource(R.string.cancel))}},
    )
}
