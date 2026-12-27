package app.gamenative.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.gamenative.R

/** Large-screen entry hub; uses existing library and its normal launch checks. */
@Composable
fun NexusConsoleHub(onLibrary: () -> Unit, onRecent: () -> Unit, onFavorites: () -> Unit,
    onDownloads: () -> Unit, onSettings: () -> Unit, onExit: () -> Unit) {
    BackHandler(onBack = onExit)
    val first = remember { FocusRequester() }
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize(), color = colors.background) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
            val wide = maxWidth >= 600.dp
            Column(Modifier.widthIn(max = 1000.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(painterResource(R.drawable.nexus_hub_mark), null, Modifier.size(56.dp))
                    Column {
                        Text("NEXUS GAMING", color = colors.primary, style = MaterialTheme.typography.headlineSmall)
                        Text("BEE GAMES · " + stringResource(R.string.nexus_console_title), style = MaterialTheme.typography.labelLarge)
                    }
                }
                Text(stringResource(R.string.nexus_console_help), style = MaterialTheme.typography.bodyMedium)
                if (wide) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ConsoleTile(stringResource(R.string.nexus_hub_library), onLibrary, Modifier.weight(1f).focusRequester(first))
                        ConsoleTile(stringResource(R.string.nexus_hub_recent), onRecent, Modifier.weight(1f))
                        ConsoleTile(stringResource(R.string.tab_favorites), onFavorites, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ConsoleTile(stringResource(R.string.destination_downloads), onDownloads, Modifier.weight(1f))
                        ConsoleTile(stringResource(R.string.settings_text), onSettings, Modifier.weight(1f))
                        ConsoleTile(stringResource(R.string.nexus_console_exit), onExit, Modifier.weight(1f))
                    }
                } else {
                    ConsoleTile(stringResource(R.string.nexus_hub_library), onLibrary, Modifier.fillMaxWidth().focusRequester(first))
                    ConsoleTile(stringResource(R.string.nexus_hub_recent), onRecent, Modifier.fillMaxWidth())
                    ConsoleTile(stringResource(R.string.tab_favorites), onFavorites, Modifier.fillMaxWidth())
                    ConsoleTile(stringResource(R.string.destination_downloads), onDownloads, Modifier.fillMaxWidth())
                    ConsoleTile(stringResource(R.string.settings_text), onSettings, Modifier.fillMaxWidth())
                    ConsoleTile(stringResource(R.string.nexus_console_exit), onExit, Modifier.fillMaxWidth())
                }
            }
        }
    }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
}

@Composable
private fun ConsoleTile(title: String, action: () -> Unit, modifier: Modifier) {
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    OutlinedButton(onClick = action, modifier = modifier.heightIn(min = 76.dp).onFocusChanged { focused = it.isFocused || it.hasFocus },
        shape = RoundedCornerShape(16.dp), border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) colors.primary else colors.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (focused) colors.secondaryContainer else colors.surface)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
}
