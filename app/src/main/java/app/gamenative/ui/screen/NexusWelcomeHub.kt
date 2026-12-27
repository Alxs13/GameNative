package app.gamenative.ui.screen

import android.content.Context
import android.os.Build
import android.os.StatFs
import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.gamenative.BuildConfig
import app.gamenative.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NexusHubPreferences {
    const val ROUTE = "nexus-welcome-hub"
    fun enabled(context: Context): Boolean = context.getSharedPreferences("nexus_hub", Context.MODE_PRIVATE).getBoolean("startup", true)
    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences("nexus_hub", Context.MODE_PRIVATE).edit().putBoolean("startup", enabled).apply()
    }
}

@Composable
fun NexusWelcomeHub(
    isOffline: Boolean,
    isSteamConnected: Boolean,
    onContinue: () -> Unit,
    onLibrary: () -> Unit,
    onDownloads: () -> Unit,
    onRecent: () -> Unit,
    onFavorites: () -> Unit,
    onSettings: () -> Unit,
) {
    val context = LocalContext.current
    var consoleMode by rememberSaveable { mutableStateOf(false) }
    if (consoleMode) {
        NexusConsoleHub(onLibrary, onRecent, onFavorites, onDownloads, onSettings, onExit = { consoleMode = false })
        return
    }
    var showAtStartup by remember { mutableStateOf(NexusHubPreferences.enabled(context)) }
    val freeStorage by produceState<String?>(null, context) {
        value = withContext(Dispatchers.IO) {
            runCatching { Formatter.formatFileSize(context, StatFs(context.filesDir.absolutePath).availableBytes) }.getOrNull()
        }
    }
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.background) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 720.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, Color(0xFF65502D))) {
                    Column(
                        Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF101113), Color(0xFF302619), Color(0xFF17191D)))).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Image(painterResource(R.drawable.nexus_hub_mark), contentDescription = null, modifier = Modifier.size(84.dp))
                        Text("NEXUS GAMING", style = MaterialTheme.typography.headlineMedium, color = Color(0xFFF6F2EA), fontWeight = FontWeight.Bold)
                        Text("BEE GAMES", style = MaterialTheme.typography.labelLarge, color = Color(0xFFFFBF47), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.nexus_hub_tagline), style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD2CBC0))
                    }
                }
                Text(stringResource(R.string.nexus_hub_welcome), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.nexus_hub_intro), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onLibrary, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.nexus_hub_library)) }
                OutlinedButton(onClick = { consoleMode = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.nexus_console_title)) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDownloads, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.destination_downloads)) }
                    OutlinedButton(onClick = onSettings, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.settings_text)) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRecent, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.nexus_hub_recent)) }
                    OutlinedButton(onClick = onFavorites, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.tab_favorites)) }
                }
                Surface(shape = RoundedCornerShape(16.dp), color = colors.surfaceVariant) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.nexus_hub_device), style = MaterialTheme.typography.titleMedium)
                        Text(Build.MANUFACTURER + " " + Build.MODEL, style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.nexus_hub_storage, freeStorage ?: stringResource(R.string.nexus_hub_unknown)), style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(if (isOffline) R.string.nexus_hub_offline else if (isSteamConnected) R.string.nexus_session_connected else R.string.nexus_session_disconnected), style = MaterialTheme.typography.labelMedium)
                        Text(stringResource(R.string.nexus_hub_build, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
                Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, colors.outlineVariant)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.nexus_hub_privacy_title), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.nexus_hub_privacy_desc), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        Text(stringResource(R.string.nexus_hub_dev_notice), style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    }
                }
                NexusOffersControl()
                NexusDeviceHealthCard()
                NexusStorageCard()
                NexusNetworkCard()
                NexusConnectHub()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.nexus_hub_startup), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = showAtStartup, onCheckedChange = { showAtStartup = it; NexusHubPreferences.setEnabled(context, it) })
                }
                TextButton(onClick = onContinue, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.nexus_hub_continue)) }
            }
        }
    }
}
