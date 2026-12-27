package app.gamenative.ui.component.dialog

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.gamenative.R
import app.gamenative.connect.NexusRemoteService
import app.gamenative.service.store.StoreAdapters
import app.gamenative.service.store.StoreGames
import app.gamenative.ui.util.SnackbarManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class ConnectAccount(val name: String, val signedIn: Boolean?, val available: Boolean?)

@Composable
fun NexusConnectDialog(
    steamSignedIn: Boolean,
    steamConnected: Boolean,
    gogLoggedIn: Boolean,
    epicLoggedIn: Boolean,
    amazonLoggedIn: Boolean,
    offline: Boolean,
    onDismiss: () -> Unit,
    onManageAccounts: () -> Unit,
    onSteam: () -> Unit,
    onGog: () -> Unit,
    onEpic: () -> Unit,
    onAmazon: () -> Unit,
) {
    val context = LocalContext.current
    var adapters by remember { mutableStateOf<List<ConnectAccount>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    val games by StoreGames.all.collectAsState()
    val helperFailures by StoreGames.helperFailures.collectAsState()
    LaunchedEffect(games, helperFailures) {
        adapters = withContext(Dispatchers.IO) {
            StoreAdapters.all.map { store ->
                ConnectAccount(
                    store.displayName,
                    runCatching { store.isSignedIn(context) }.getOrNull(),
                    when (StoreGames.availability(context,store.source)) {
                        StoreGames.Availability.AVAILABLE -> true
                        StoreGames.Availability.UNAVAILABLE -> false
                        StoreGames.Availability.NOT_CHECKED -> null
                    },
                )
            }
        }
        loading = false
    }
    fun open(service: NexusRemoteService) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(service.officialUrl)))
        } catch (_: ActivityNotFoundException) {
            SnackbarManager.show(context.getString(R.string.nexus_connect_no_browser))
        } catch (_: SecurityException) {
            SnackbarManager.show(context.getString(R.string.nexus_connect_no_browser))
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.nexus_connect_title)) },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.nexus_connect_local), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.nexus_connect_local_note), style = MaterialTheme.typography.bodySmall)
                ConnectAccountRow("Steam", steamSignedIn, true, if (steamSignedIn && !steamConnected) R.string.nexus_connect_disconnected else null,
                    if (!steamSignedIn || !steamConnected) onSteam else null)
                ConnectAccountRow("GOG",gogLoggedIn,true,onConnect=if (!gogLoggedIn && !offline) onGog else null)
                ConnectAccountRow("Epic Games",epicLoggedIn,true,onConnect=if (!epicLoggedIn && !offline) onEpic else null)
                ConnectAccountRow("Amazon Games",amazonLoggedIn,true,onConnect=if (!amazonLoggedIn && !offline) onAmazon else null)
                if (loading) Text(stringResource(R.string.nexus_connect_checking),style=MaterialTheme.typography.bodySmall)
                for (account in adapters) ConnectAccountRow(account.name,account.signedIn,account.available)
                TextButton(onClick=onManageAccounts) { Text(stringResource(R.string.nexus_connect_manage)) }
                HorizontalDivider()
                NexusStreamingPanel(offline)
                HorizontalDivider()
                Text(stringResource(R.string.nexus_connect_remote), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.nexus_connect_remote_note), style = MaterialTheme.typography.bodySmall)
                RemoteRow("Xbox Remote Play", R.string.nexus_connect_xbox_remote, !offline) { open(NexusRemoteService.XBOX_REMOTE) }
                RemoteRow("Xbox Cloud Gaming", R.string.nexus_connect_xbox_cloud, !offline) { open(NexusRemoteService.XBOX_CLOUD) }
                RemoteRow("PlayStation Remote Play", R.string.nexus_connect_ps_remote, !offline) { open(NexusRemoteService.PLAYSTATION_REMOTE) }
                if (offline) Text(stringResource(R.string.nexus_connect_offline), style=MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick=onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun ConnectAccountRow(name: String, signedIn: Boolean?, available: Boolean?, overrideStatus: Int? = null, onConnect: (() -> Unit)? = null) {
    val status = overrideStatus ?: when {
        available == false -> R.string.nexus_connect_unavailable
        available == null -> R.string.nexus_connect_unchecked
        signedIn == true -> R.string.nexus_connect_signed_in
        signedIn == false -> R.string.nexus_connect_signed_out
        else -> R.string.nexus_connect_unchecked
    }
    Surface(shape=RoundedCornerShape(10.dp),color=MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Text(name,style=MaterialTheme.typography.titleSmall)
            Text(stringResource(status),style=MaterialTheme.typography.bodySmall)
            if (onConnect != null) TextButton(onClick=onConnect) { Text(stringResource(R.string.nexus_connect_sign_in)) }
        }
    }
}

@Composable
private fun RemoteRow(name: String, detail: Int, enabled: Boolean, onOpen: () -> Unit) {
    Surface(shape=RoundedCornerShape(10.dp),color=MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Text(name,style=MaterialTheme.typography.titleSmall)
            Text(stringResource(detail),style=MaterialTheme.typography.bodySmall)
            TextButton(enabled=enabled,onClick=onOpen) { Text(stringResource(R.string.nexus_connect_open_official)) }
        }
    }
}
