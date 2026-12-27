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
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.gamenative.BuildConfig
import app.gamenative.R
import app.gamenative.community.NexusCommunityEvidence
import app.gamenative.community.NexusCommunityOutcome
import app.gamenative.optimize.NexusBenchmarkSample
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NexusCommunityEvidenceDialog(gameName: String, sample: NexusBenchmarkSample, onDismiss: () -> Unit) {
    val context=LocalContext.current.applicationContext
    val scope=rememberCoroutineScope()
    var outcome by remember { mutableStateOf(NexusCommunityOutcome.NOT_RATED) }
    var includeDevice by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }
    val preview=remember(gameName,sample,outcome,includeDevice) {
        NexusCommunityEvidence.create(gameName,sample,outcome,BuildConfig.VERSION_CODE,Build.VERSION.SDK_INT,
            if (includeDevice) "${Build.MANUFACTURER} ${Build.MODEL}" else null)?.preview()
    }
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val data=pending
        pending=null
        if(uri!=null && data!=null && !busy) {
            busy=true; saved=false; failed=false
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val stream=context.contentResolver.openOutputStream(uri,"wt") ?: error("unwritable")
                        stream.use { it.write(data.toByteArray(Charsets.UTF_8)) }
                    }
                    saved=true
                } catch(e: CancellationException) { throw e }
                catch(_: Exception) { failed=true }
                finally { busy=false }
            }
        }
    }
    AlertDialog(
        onDismissRequest={if(!busy && pending==null)onDismiss()},
        title={Text(stringResource(R.string.nexus_community_title))},
        text={
            Column(Modifier.heightIn(max=440.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Text(stringResource(R.string.nexus_community_note),style=MaterialTheme.typography.bodySmall)
                val options=listOf(
                    NexusCommunityOutcome.NOT_RATED to R.string.nexus_community_not_rated,
                    NexusCommunityOutcome.PLAYABLE to R.string.nexus_community_playable,
                    NexusCommunityOutcome.MIXED to R.string.nexus_community_mixed,
                    NexusCommunityOutcome.UNPLAYABLE to R.string.nexus_community_unplayable)
                options.forEach { (option,label) ->
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        RadioButton(selected=outcome==option,enabled=!busy && pending==null,onClick={outcome=option; saved=false})
                        Text(stringResource(label))
                    }
                }
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Checkbox(checked=includeDevice,enabled=!busy && pending==null,onCheckedChange={includeDevice=it; saved=false})
                    Text(stringResource(R.string.nexus_community_device))
                }
                HorizontalDivider()
                Text(preview ?: stringResource(R.string.nexus_community_insufficient),style=MaterialTheme.typography.bodySmall)
                if(busy) CircularProgressIndicator(Modifier.size(24.dp))
                if(saved) Text(stringResource(R.string.nexus_community_saved))
                if(failed) Text(stringResource(R.string.nexus_community_failed),color=MaterialTheme.colorScheme.error)
            }
        },
        confirmButton={TextButton(enabled=preview!=null && !busy && pending==null,onClick={pending=preview;export.launch("nexus-compatibility.json")}){Text(stringResource(R.string.nexus_community_export))}},
        dismissButton={TextButton(enabled=!busy && pending==null,onClick=onDismiss){Text(stringResource(R.string.cancel))}},
    )
}
