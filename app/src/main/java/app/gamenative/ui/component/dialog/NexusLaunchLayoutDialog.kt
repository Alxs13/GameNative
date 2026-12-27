package app.gamenative.ui.component.dialog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import app.gamenative.launch.NexusSessionMode
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.gamenative.R
import app.gamenative.ui.component.RingTextButton
import app.gamenative.ui.theme.ThemedAlertDialog

@Composable
fun NexusLaunchLayoutDialog(
    gameName: String,
    busy: Boolean,
    steamGame: Boolean,
    steamOnline: Boolean,
    offlineAvailable: Boolean,
    onDismiss: () -> Unit,
    html5Runtime: Boolean = false,
    gameId: String? = null,
    onConfigureRuntime: (() -> Unit)? = null,
    onSelect: (String, NexusSessionMode.Mode) -> Unit,
) {
    var mode by remember(gameName) { mutableStateOf("current") }
    var connection by remember(gameName) { mutableStateOf(NexusSessionMode.Mode.AUTO) }
    val modes = listOf(
        Triple("current", R.string.nexus_launch_current, R.string.nexus_launch_current_desc),
        Triple("gamepad", R.string.nexus_launch_gamepad, R.string.nexus_launch_gamepad_desc),
        Triple("desktop", R.string.nexus_launch_desktop, R.string.nexus_launch_desktop_desc),
        Triple("fps", R.string.nexus_launch_fps, R.string.nexus_launch_fps_desc),
        Triple("original", R.string.nexus_launch_original, R.string.nexus_launch_original_desc),
    )
    ThemedAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("BEE GAMES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.nexus_launch_brand), style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(gameName, style = MaterialTheme.typography.titleLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text(stringResource(R.string.nexus_launch_ready), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(stringResource(if (html5Runtime) R.string.nexus_engine_webview else R.string.nexus_engine_wine), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(if (html5Runtime) R.string.nexus_engine_webview_desc else R.string.nexus_engine_wine_desc), style = MaterialTheme.typography.bodySmall)
                        if (onConfigureRuntime != null) RingTextButton(enabled = !busy, onClick = onConfigureRuntime) { Text(stringResource(R.string.nexus_engine_settings)) }
                        if (steamGame && !html5Runtime) Text(
                            stringResource(if (steamOnline) R.string.nexus_session_connected else R.string.nexus_session_disconnected),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                NexusPerformanceCard()
                if (!html5Runtime && gameId != null) NexusIntelligenceCard(gameId, gameName)
                if (steamGame && !html5Runtime) {
                    Text(stringResource(R.string.nexus_session_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    val connectionModes = listOf(
                        Triple(NexusSessionMode.Mode.AUTO, R.string.nexus_session_auto, R.string.nexus_session_auto_desc),
                        Triple(NexusSessionMode.Mode.OFFLINE, R.string.nexus_session_offline, R.string.nexus_session_offline_desc),
                        Triple(NexusSessionMode.Mode.ONLINE, R.string.nexus_session_online, R.string.nexus_session_online_desc),
                    )
                    connectionModes.forEach { (id, title, description) ->
                        val enabled = !busy && (id != NexusSessionMode.Mode.OFFLINE || offlineAvailable)
                        Surface(shape = RoundedCornerShape(12.dp), color = if (connection == id) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface) {
                            Row(
                                Modifier.fillMaxWidth().clickable(enabled = enabled) { connection = id }.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = connection == id, onClick = null, enabled = enabled)
                                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                    Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
                                    Text(stringResource(description), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (!offlineAvailable) Text(stringResource(R.string.nexus_session_offline_unavailable), style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                }
                if (!html5Runtime) {
                Text(stringResource(R.string.nexus_launch_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                modes.forEach { (id, title, description) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (mode == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().clickable(enabled = !busy) { mode = id }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = mode == id, onClick = null, enabled = !busy)
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(stringResource(description), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                }
            }
        },
        confirmButton = { RingTextButton(enabled = !busy, onClick = { onSelect(if (html5Runtime) "current" else mode, if (html5Runtime) NexusSessionMode.Mode.AUTO else connection) }) { Text(stringResource(R.string.nexus_launch_play)) } },
        dismissButton = { RingTextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
