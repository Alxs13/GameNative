package app.gamenative.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.gamenative.R
import app.gamenative.deals.NexusDeal
import app.gamenative.deals.NexusDealsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import android.content.Intent
import android.net.Uri

@Composable
fun NexusDealsOverlay(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var deals by remember { mutableStateOf<List<NexusDeal>>(emptyList()) }
    var banner by remember { mutableStateOf<NexusDeal?>(null) }
    var linkFailed by remember { mutableStateOf(false) }
    fun load() {
        if (busy) return
        busy = true
        failed = false
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { NexusDealsRepository.refresh() }
                deals = result
                banner = withContext(Dispatchers.IO) { NexusDealsRepository.newBanner(context.applicationContext, result) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { deals = emptyList(); failed = true }
            finally { busy = false }
        }
    }
    fun open(deal: NexusDeal) {
        linkFailed = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(deal.url))) }.isFailure
    }
    LaunchedEffect(banner, show) {
        val current = banner
        if (current != null && !show) {
            withContext(Dispatchers.IO) { NexusDealsRepository.markBannerShown(context.applicationContext, current) }
            delay(8000)
            banner = null
        }
    }
    Column(modifier.widthIn(max = 280.dp)) {
        TextButton(onClick = { show = true; load() }) { Text(stringResource(R.string.nexus_deals_title)) }
        val b = banner
        if (b != null && !show) {
            Surface(shape = RoundedCornerShape(12.dp), tonalElevation = 6.dp) {
                Column(Modifier.padding(12.dp)) {
                    Text(b.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.nexus_deals_price,b.store,b.price.toPlainString(),b.discount))
                    Row {
                        TextButton(onClick = { open(b); if (!linkFailed) banner = null }) { Text(stringResource(R.string.nexus_deals_open)) }
                        TextButton(onClick = { banner = null }) { Text(stringResource(R.string.cancel)) }
                    }
                }
            }
        }
    }
    if (linkFailed) AlertDialog(
        onDismissRequest = { linkFailed = false },
        title = { Text(stringResource(R.string.nexus_deals_title)) },
        text = { Text(stringResource(R.string.nexus_deals_link_failed)) },
        confirmButton = { TextButton(onClick = { linkFailed = false }) { Text(stringResource(android.R.string.ok)) } },
    )
    if (show && !linkFailed) AlertDialog(
        onDismissRequest = { show = false },
        title = { Text(stringResource(R.string.nexus_deals_title)) },
        text = {
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.nexus_deals_source), style = MaterialTheme.typography.bodySmall)
                if (busy) CircularProgressIndicator(Modifier.size(24.dp))
                else if (failed) Text(stringResource(R.string.nexus_deals_error))
                else if (deals.isEmpty()) Text(stringResource(R.string.nexus_deals_empty))
                for (deal in deals) {
                    Text(deal.title, style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.nexus_deals_price,deal.store,deal.price.toPlainString(),deal.discount))
                    TextButton(onClick = { open(deal) }) { Text(stringResource(R.string.nexus_deals_open)) }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = { TextButton(onClick = { show = false }) { Text(stringResource(R.string.cancel)) } },
        dismissButton = { TextButton(enabled = !busy, onClick = { load() }) { Text(stringResource(R.string.nexus_deals_refresh)) } },
    )
}
