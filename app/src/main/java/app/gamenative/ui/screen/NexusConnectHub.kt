package app.gamenative.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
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

/** Launches official external clients only; never collects console credentials or tokens. */
private object ConsoleLinks {
    const val PS_PACKAGE = "com.playstation.remoteplay"
    const val PS_STORE = "https://play.google.com/store/apps/details?id=com.playstation.remoteplay"
    const val PS_HELP = "https://www.playstation.com/es-cl/remote-play/"
    const val XBOX_REMOTE = "https://www.xbox.com/remoteplay"
    const val XBOX_CLOUD = "https://www.xbox.com/play"
    const val XBOX_HELP = "https://www.xbox.com/es-CL/consoles/remote-play/"
    fun open(context: Context, url: String): Boolean = runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)
    fun playStation(context: Context): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(PS_PACKAGE)
        return if (launch != null && runCatching {
                context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }.getOrDefault(false)) true else open(context, PS_STORE)
    }
}

@Composable
fun NexusConnectHub() {
    val context = LocalContext.current
    var launchFailed by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Text("NEXUS CONNECT", style = MaterialTheme.typography.titleLarge, color = colors.primary)
    Text(stringResource(R.string.nexus_connect_intro), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    Surface(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("PlayStation", style = MaterialTheme.typography.titleLarge)
            Text("PS4 / PS5 · Remote Play", style = MaterialTheme.typography.labelMedium, color = colors.primary)
            Text(stringResource(R.string.nexus_connect_ps_desc), style = MaterialTheme.typography.bodySmall)
            Button(onClick = { launchFailed = !ConsoleLinks.playStation(context) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nexus_connect_ps_open))
            }
            TextButton(onClick = { launchFailed = !ConsoleLinks.open(context, ConsoleLinks.PS_HELP) }) {
                Text(stringResource(R.string.nexus_connect_setup))
            }
        }
    }
    Surface(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Xbox", style = MaterialTheme.typography.titleLarge)
            Text("Xbox One / Series X|S · Remote Play", style = MaterialTheme.typography.labelMedium, color = colors.primary)
            Text(stringResource(R.string.nexus_connect_xbox_desc), style = MaterialTheme.typography.bodySmall)
            Button(onClick = { launchFailed = !ConsoleLinks.open(context, ConsoleLinks.XBOX_REMOTE) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.nexus_connect_xbox_open))
            }
            OutlinedButton(onClick = { launchFailed = !ConsoleLinks.open(context, ConsoleLinks.XBOX_CLOUD) }, modifier = Modifier.fillMaxWidth()) {
                Text("Xbox Cloud Gaming")
            }
            TextButton(onClick = { launchFailed = !ConsoleLinks.open(context, ConsoleLinks.XBOX_HELP) }) {
                Text(stringResource(R.string.nexus_connect_setup))
            }
        }
    }
    if (launchFailed) Text(stringResource(R.string.nexus_connect_error), color = colors.error)
    Text(stringResource(R.string.nexus_connect_disclosure), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
}
