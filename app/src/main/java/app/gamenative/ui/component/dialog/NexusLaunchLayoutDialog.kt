package app.gamenative.ui.component.dialog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.unit.dp
import app.gamenative.R
import app.gamenative.ui.component.RingTextButton
import app.gamenative.ui.theme.ThemedAlertDialog

@Composable
fun NexusLaunchLayoutDialog(gameName: String, busy: Boolean, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    var mode by remember(gameName) { mutableStateOf("current") }
    val modes = listOf(
        Triple("current", R.string.nexus_launch_current, R.string.nexus_launch_current_desc),
        Triple("gamepad", R.string.nexus_launch_gamepad, R.string.nexus_launch_gamepad_desc),
        Triple("desktop", R.string.nexus_launch_desktop, R.string.nexus_launch_desktop_desc),
        Triple("fps", R.string.nexus_launch_fps, R.string.nexus_launch_fps_desc),
        Triple("original", R.string.nexus_launch_original, R.string.nexus_launch_original_desc),
    )
    ThemedAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.nexus_launch_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(gameName, style = MaterialTheme.typography.titleMedium)
                modes.forEach { (id, title, description) ->
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = !busy) { mode = id }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = mode == id, onClick = null, enabled = !busy)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(description), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { RingTextButton(enabled = !busy, onClick = { onSelect(mode) }) { Text(stringResource(R.string.nexus_launch_play)) } },
        dismissButton = { RingTextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
