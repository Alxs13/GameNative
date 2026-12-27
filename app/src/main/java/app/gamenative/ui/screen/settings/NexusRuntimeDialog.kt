package app.gamenative.ui.screen.settings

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
import app.gamenative.runtime.NexusRuntimeComponent
import app.gamenative.runtime.NexusRuntimeInventory
import com.winlator.contents.ContentProfile
import com.winlator.contents.ContentsManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun NexusRuntimeDialog(onDismiss: () -> Unit, onWine: () -> Unit, onContents: () -> Unit, onDrivers: () -> Unit, onBox64: () -> Unit, onFex: () -> Unit) {
    val context = LocalContext.current.applicationContext
    var rows by remember { mutableStateOf<List<NexusRuntimeComponent>>(emptyList()) }
    var busy by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(refresh) {
        busy = true
        failed = false
        try {
            rows = withContext(Dispatchers.IO) {
                val mgr = ContentsManager(context)
                mgr.syncContents()
                NexusRuntimeInventory.normalize(ContentProfile.ContentType.values().flatMap { type ->
                    mgr.getProfiles(type).orEmpty().mapNotNull { p ->
                        if (p.remoteUrl != null || p.type == null || p.verName == null) null
                        else NexusRuntimeComponent(p.type.toString(),p.verName,p.verCode)
                    }
                })
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { rows = emptyList(); failed = true }
        finally { busy = false }
    }
    AlertDialog(
        onDismissRequest=onDismiss,
        title={Text(stringResource(R.string.nexus_runtime_title))},
        text={
            Column(Modifier.heightIn(max=440.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.nexus_runtime_scope),style=MaterialTheme.typography.bodySmall)
                if (busy) CircularProgressIndicator(Modifier.size(24.dp))
                else if (failed) Text(stringResource(R.string.nexus_runtime_failed))
                else {
                    Text(stringResource(R.string.nexus_runtime_count,rows.size),style=MaterialTheme.typography.titleSmall)
                    if (rows.isEmpty()) Text(stringResource(R.string.nexus_runtime_empty))
                    rows.groupBy { it.type }.forEach { (type, components) ->
                        Text(type,style=MaterialTheme.typography.titleSmall)
                        components.forEach { Text("${it.version} (${it.code})",style=MaterialTheme.typography.bodySmall) }
                    }
                }
                HorizontalDivider()
                TextButton(enabled=!busy,onClick=onWine){Text(stringResource(R.string.settings_emulation_wine_proton_manager_title))}
                TextButton(enabled=!busy,onClick=onContents){Text(stringResource(R.string.settings_emulation_contents_manager_title))}
                TextButton(enabled=!busy,onClick=onDrivers){Text(stringResource(R.string.settings_emulation_driver_manager_title))}
                TextButton(enabled=!busy,onClick=onBox64){Text(stringResource(R.string.settings_emulation_box64_presets_title))}
                TextButton(enabled=!busy,onClick=onFex){Text(stringResource(R.string.fexcore_presets))}
            }
        },
        confirmButton={TextButton(enabled=!busy,onClick={refresh++}){Text(stringResource(R.string.nexus_runtime_refresh))}},
        dismissButton={TextButton(onClick=onDismiss){Text(stringResource(R.string.cancel))}},
    )
}
