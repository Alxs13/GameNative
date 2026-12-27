package app.gamenative.ui.component.dialog

import android.net.Uri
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.gamenative.R
import app.gamenative.cloud.NexusPortableEnvelope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun NexusPortableCloudDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var decrypt by remember { mutableStateOf(false) }
    var source by remember { mutableStateOf<Uri?>(null) }
    var password by remember { mutableStateOf("") }
    var output by remember { mutableStateOf<ByteArray?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    fun reset() {
        output?.fill(0)
        output=null; source=null; password=""; failed=false; saved=false
    }
    DisposableEffect(Unit) { onDispose { output?.fill(0); password="" } }
    val inputPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { reset(); source=uri }
    }
    val outputPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val data=output
        if (uri != null && data != null && !busy) {
            busy=true; failed=false; saved=false
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        check(uri != source)
                        val stream=context.contentResolver.openOutputStream(uri,"wt") ?: error("unwritable")
                        stream.use { it.write(data) }
                    }
                    saved=true
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { failed=true }
                finally { data.fill(0); output=null; busy=false }
            }
        }
    }
    fun prepare() {
        val uri=source ?: return
        if (busy || password.length !in 12..128) return
        val secret=password.toCharArray()
        password=""; busy=true; failed=false; saved=false
        scope.launch {
            try {
                output=withContext(Dispatchers.IO) {
                    val limit=if(decrypt) NexusPortableEnvelope.MAX_ENVELOPE else NexusPortableEnvelope.MAX_PLAINTEXT
                    val input=context.contentResolver.openInputStream(uri) ?: error("unreadable")
                    val bytes=input.use { stream ->
                        val buffer=ByteArray(32768)
                        val acc=ByteArrayOutputStream()
                        while(true) {
                            val n=stream.read(buffer)
                            if(n<0) break
                            check(n<=limit-acc.size())
                            acc.write(buffer,0,n)
                        }
                        acc.toByteArray()
                    }
                    try {
                        if(decrypt) NexusPortableEnvelope.decrypt(bytes,secret) else NexusPortableEnvelope.encrypt(bytes,secret)
                    } finally { bytes.fill(0) }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { failed=true }
            finally { secret.fill('\u0000'); busy=false }
        }
    }
    AlertDialog(
        onDismissRequest={ if(!busy) onDismiss() },
        title={Text(stringResource(R.string.nexus_portable_title))},
        text={
            Column(Modifier.heightIn(max=440.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.nexus_portable_note),style=MaterialTheme.typography.bodySmall)
                Row {
                    TextButton(enabled=!busy,onClick={reset();decrypt=false}){Text(stringResource(R.string.nexus_portable_encrypt))}
                    TextButton(enabled=!busy,onClick={reset();decrypt=true}){Text(stringResource(R.string.nexus_portable_decrypt))}
                }
                Text(stringResource(if(decrypt) R.string.nexus_portable_decrypt else R.string.nexus_portable_encrypt),style=MaterialTheme.typography.titleSmall)
                TextButton(enabled=!busy,onClick={inputPicker.launch(arrayOf("*/*"))}){Text(stringResource(if(source==null) R.string.nexus_portable_pick else R.string.nexus_portable_picked))}
                if(output==null && !saved) {
                    OutlinedTextField(value=password,onValueChange={password=it.take(128)},enabled=!busy,
                        label={Text(stringResource(R.string.nexus_portable_passphrase))},singleLine=true,
                        visualTransformation=PasswordVisualTransformation())
                    TextButton(enabled=!busy && source!=null && password.length in 12..128,onClick={prepare()}){Text(stringResource(R.string.nexus_portable_prepare))}
                }
                if(busy) CircularProgressIndicator(Modifier.size(24.dp))
                if(output!=null) Text(stringResource(R.string.nexus_portable_ready))
                if(failed) Text(stringResource(R.string.nexus_portable_failed),color=MaterialTheme.colorScheme.error)
                if(saved) Text(stringResource(R.string.nexus_portable_saved))
            }
        },
        confirmButton={TextButton(enabled=!busy && output!=null,onClick={outputPicker.launch(if(decrypt) "nexus-recovered.bin" else "nexus-backup.nxc")}){Text(stringResource(R.string.nexus_portable_save))}},
        dismissButton={TextButton(enabled=!busy,onClick=onDismiss){Text(stringResource(R.string.cancel))}},
    )
}
