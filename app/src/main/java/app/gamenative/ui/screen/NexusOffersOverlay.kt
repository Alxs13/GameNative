package app.gamenative.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.gamenative.R
import app.gamenative.offers.NexusOffer
import app.gamenative.offers.NexusOfferFeed
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.delay

object NexusOfferPreferences {
    private const val NAME = "nexus_offer_alerts"
    private const val ENABLED = "enabled"
    private const val LAST_SHOWN = "last_shown"
    private const val RECENT_IDS = "recent_ids"
    private const val LAST_STORE = "last_store"
    fun prefs(context: Context) = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
    fun enabled(context: Context) = prefs(context).getBoolean(ENABLED, false)
    fun setEnabled(context: Context, enabled: Boolean) { prefs(context).edit().putBoolean(ENABLED, enabled).apply() }
    fun canShow(context: Context): Boolean {
        val last = prefs(context).getLong(LAST_SHOWN, 0L)
        return System.currentTimeMillis() - last >= 12L * 60 * 60 * 1000
    }
    fun choose(context: Context, candidates: List<NexusOffer>): NexusOffer? {
        val prefs = prefs(context)
        val recent = prefs.getString(RECENT_IDS, "").orEmpty().lineSequence().filter { it.isNotEmpty() }.toSet()
        val lastStore = prefs.getString(LAST_STORE, "")
        val fresh = candidates.filter { it.id !in recent && (it.endsAt == null || Instant.now().isBefore(it.endsAt)) }
        return fresh.firstOrNull { it.store != lastStore } ?: fresh.firstOrNull()
    }
    fun shown(context: Context, offer: NexusOffer) {
        val p = prefs(context)
        val recent = (listOf(offer.id) + p.getString(RECENT_IDS, "").orEmpty().lines()).filter { it.isNotEmpty() }.distinct().take(32)
        p.edit().putLong(LAST_SHOWN, System.currentTimeMillis())
            .putString(LAST_STORE, offer.store).putString(RECENT_IDS, recent.joinToString("\n")).apply()
    }
}

@Composable
fun NexusOffersControl() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(NexusOfferPreferences.enabled(context)) }
    Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.nexus_offers_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.nexus_offers_opt_in), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = enabled, onCheckedChange = { enabled = it; NexusOfferPreferences.setEnabled(context, it) })
        }
    }
}

@Composable
fun NexusOffersOverlay(isOffline: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateFlow.collectAsStateWithLifecycle()
    var enabled by remember { mutableStateOf(NexusOfferPreferences.enabled(context)) }
    DisposableEffect(context) {
        val pref = NexusOfferPreferences.prefs(context)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            enabled = NexusOfferPreferences.enabled(context)
        }
        pref.registerOnSharedPreferenceChangeListener(listener)
        onDispose { pref.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var offer by remember { mutableStateOf<NexusOffer?>(null) }
    val active = lifecycleState == Lifecycle.State.RESUMED && enabled && !isOffline
    LaunchedEffect(active) {
        offer = null
        if (!active || !NexusOfferPreferences.canShow(context)) return@LaunchedEffect
        delay(1800)
        val region = Locale.getDefault().country
        val candidates = NexusOfferFeed.load(region)
        if (!NexusOfferPreferences.enabled(context) || !NexusOfferPreferences.canShow(context)) return@LaunchedEffect
        val candidate = NexusOfferPreferences.choose(context, candidates) ?: return@LaunchedEffect
        NexusOfferPreferences.shown(context, candidate)
        offer = candidate
        delay(10000)
        offer = null
    }
    if (!active) return
    val current = offer ?: return
    Surface(modifier = modifier.widthIn(max = 300.dp).padding(10.dp),
        shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary), shadowElevation = 6.dp) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("NEXUS DEALS · " + current.store, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = { offer = null }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) { Text(stringResource(R.string.close)) }
            }
            Text(current.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.nexus_offers_discount, current.discount), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            if (current.usdReference != null) Text(stringResource(R.string.nexus_offers_usd, current.usdReference), style = MaterialTheme.typography.bodySmall)
            else Text(stringResource(R.string.nexus_offers_epic), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = {
                offer = null
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(current.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }) { Text(stringResource(R.string.nexus_offers_open)) }
        }
    }
}
