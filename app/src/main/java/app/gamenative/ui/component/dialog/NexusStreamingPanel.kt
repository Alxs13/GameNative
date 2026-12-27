package app.gamenative.ui.component.dialog

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.gamenative.R
import app.gamenative.connect.NexusStreamingClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException

private data class StreamingNetwork(val transport: Int, val metered: Boolean?, val validated: Boolean?)

@Composable
fun NexusStreamingPanel(offline: Boolean) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var refresh by remember { mutableStateOf(0) }
    var availability by remember { mutableStateOf<Map<NexusStreamingClient, Boolean?>>(emptyMap()) }
    var network by remember { mutableStateOf<StreamingNetwork?>(null) }
    var failed by remember { mutableStateOf(false) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh++
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(refresh) {
        val snapshot = withContext(Dispatchers.IO) {
            val clients = NexusStreamingClient.entries.associateWith { client ->
                runCatching { context.packageManager.getLaunchIntentForPackage(client.packageId) != null }.getOrNull()
            }
            val link = runCatching {
                val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                val caps = manager?.activeNetwork?.let { manager.getNetworkCapabilities(it) }
                val transport = when {
                    caps == null -> R.string.nexus_stream_network_unknown
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> R.string.nexus_stream_network_vpn
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> R.string.nexus_stream_network_ethernet
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> R.string.nexus_stream_network_wifi
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> R.string.nexus_stream_network_cellular
                    else -> R.string.nexus_stream_network_unknown
                }
                StreamingNetwork(transport, manager?.isActiveNetworkMetered,
                    caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
            }.getOrNull()
            clients to link
        }
        availability = snapshot.first
        network = snapshot.second
    }
    fun launch(client: NexusStreamingClient, installed: Boolean) {
        failed = false
        try {
            val intent = if (installed) context.packageManager.getLaunchIntentForPackage(client.packageId)
                ?.takeIf { it.component?.packageName == client.packageId || it.`package` == client.packageId }
                ?: throw IllegalStateException("unavailable")
            else Intent(Intent.ACTION_VIEW, Uri.parse(client.storeUrl))
            context.startActivity(intent)
        } catch (_: Exception) {
            failed = true
            refresh++
        }
    }
    Text(stringResource(R.string.nexus_stream_title), style = MaterialTheme.typography.titleSmall)
    Text(stringResource(R.string.nexus_stream_scope), style = MaterialTheme.typography.bodySmall)
    network?.let { n ->
        Text(stringResource(n.transport), style = MaterialTheme.typography.bodySmall)
        if (n.metered == true) Text(stringResource(R.string.nexus_stream_metered), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        if (n.validated == false) Text(stringResource(R.string.nexus_stream_not_validated), style = MaterialTheme.typography.bodySmall)
    }
    NexusStreamingClient.entries.forEach { client ->
        val state = availability[client]
        Column(Modifier.fillMaxWidth().padding(vertical=3.dp)) {
            Text(client.displayName, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(when(state) {
                true -> R.string.nexus_stream_installed
                false -> R.string.nexus_stream_not_detected
                null -> R.string.nexus_stream_network_unknown
            }),style=MaterialTheme.typography.bodySmall)
            TextButton(enabled=state != null && (state == true || !offline),onClick={launch(client,state == true)}) {
                Text(stringResource(if (state == true) R.string.nexus_stream_launch else R.string.nexus_stream_get))
            }
        }
    }
    if (failed) Text(stringResource(R.string.nexus_stream_launch_failed),color=MaterialTheme.colorScheme.error)
    TextButton(onClick={refresh++}){Text(stringResource(R.string.nexus_stream_refresh))}
}
