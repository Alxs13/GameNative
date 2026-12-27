package app.gamenative.ui.screen

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import kotlinx.coroutines.delay

private data class NexusNetworkReading(
    val available: Boolean, val validated: Boolean, val metered: Boolean,
    val wifi: Boolean, val ethernet: Boolean, val cellular: Boolean, val vpn: Boolean,
    val downKbps: Int, val upKbps: Int,
)
private fun networkReading(context: Context): NexusNetworkReading? = runCatching {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return@runCatching null
    val caps = cm.activeNetwork?.let(cm::getNetworkCapabilities)
        ?: return@runCatching NexusNetworkReading(false, false, false, false, false, false, false, 0, 0)
    NexusNetworkReading(true, caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
        cm.isActiveNetworkMetered, caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET), caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN), caps.linkDownstreamBandwidthKbps, caps.linkUpstreamBandwidthKbps)
}.getOrNull()

@Composable
fun NexusNetworkCard() {
    val context = LocalContext.current
    val reading by produceState<NexusNetworkReading?>(null, context) {
        while (true) {
            value = networkReading(context)
            delay(5000)
        }
    }
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("NEXUS NETWORK", style = MaterialTheme.typography.titleMedium, color = colors.primary)
            val data = reading
            if (data == null) {
                Text(stringResource(R.string.nexus_hub_unknown))
            } else if (!data.available) {
                Text(stringResource(R.string.nexus_network_none), color = colors.error)
            } else {
                val transports = buildList {
                    if (data.wifi) add("Wi-Fi")
                    if (data.ethernet) add("Ethernet")
                    if (data.cellular) add("4G / 5G")
                    if (data.vpn) add("VPN")
                }.joinToString(" · ").ifBlank { stringResource(R.string.nexus_hub_unknown) }
                Text(transports, style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(if (data.validated) R.string.nexus_network_validated else R.string.nexus_network_unvalidated),
                    color = if (data.validated) colors.primary else colors.error)
                if (data.metered) Text(stringResource(R.string.nexus_network_metered), style = MaterialTheme.typography.bodySmall)
                if (data.downKbps > 0 && data.upKbps > 0) {
                    Text(stringResource(R.string.nexus_network_bandwidth, data.downKbps / 1000f, data.upKbps / 1000f), style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(stringResource(R.string.nexus_network_disclosure), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}
