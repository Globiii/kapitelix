package app.ticker.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.ticker.tracking.MediaLog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.ticker.TickerApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(app: TickerApp, theme: ThemeMode, onTheme: (ThemeMode) -> Unit, onSetup: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }
    val ui = remember { ctx.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE) }
    var autoTrack by remember { mutableStateOf(ui.getBoolean("autoTrack", true)) }
    var threshold by remember { mutableFloatStateOf(ui.getFloat("threshold", 0.7f)) }
    var showLog by remember { mutableStateOf(ui.getBoolean("showLog", false)) }
    var blocked by remember { mutableStateOf(ui.getStringSet("blockedPlayers", emptySet())!!.toSet()) }
    val seen = remember { ui.getStringSet("seenPlayers", emptySet())!!.sorted() }
    fun playerName(pkg: String) = try {
        ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: android.content.pm.PackageManager.NameNotFoundException) { pkg }
    var listenerOn by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) { // re-check after the user comes back from the system settings page
        listenerOn = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
        onPauseOrDispose { }
    }
    val log by MediaLog.lines.collectAsStateWithLifecycle()

    // Errors (bad file, newer schema, unreadable uri) are shown, never swallowed.
    fun run(block: suspend () -> String) = scope.launch {
        message = try { withContext(Dispatchers.IO) { block() } } catch (e: Exception) { "Failed: ${e.message}" }
    }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run {
            val text = app.backup.export()
            ctx.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
            "Backup saved."
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) run {
            val r = app.backup.import(ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes().toString(Charsets.UTF_8) })
            "Restored ${r.restored} parts" + if (r.skipped > 0) ", skipped ${r.skipped} not in the catalog." else "."
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { TopAppBar(title = { Text("Settings") }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }) },
    ) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            SectionCard("Theme") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { FilterChip(theme == it, { onTheme(it) }, { Text(it.label) }) }
                }
            }
            SectionCard("Auto-tracking (beta)") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Notification access", Modifier.weight(1f))
                    StatusPill(listenerOn)
                }
                OutlinedButton({ ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Open notification access settings") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tick parts automatically", Modifier.weight(1f))
                    Switch(autoTrack, { autoTrack = it; ui.edit().putBoolean("autoTrack", it).apply() })
                }
                Text("A part counts as listened after ${(threshold * 100).toInt()}% of its length", style = MaterialTheme.typography.bodyMedium)
                Slider(threshold, { threshold = it }, valueRange = 0.5f..0.95f, onValueChangeFinished = { ui.edit().putFloat("threshold", threshold).apply() })
                TextButton(onSetup) { Text("Setup help (permission, battery)") }
            }
            SectionCard("Players that count") {
                if (seen.isEmpty()) Text("Player apps show up here after they have played something while notification access is on.", style = MaterialTheme.typography.bodySmall)
                seen.forEach { pkg ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(pkg !in blocked, { on ->
                            blocked = if (on) blocked - pkg else blocked + pkg
                            ui.edit().putStringSet("blockedPlayers", blocked).apply()
                        })
                        Text(playerName(pkg))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Show detection log (for troubleshooting)", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(showLog, { showLog = it; ui.edit().putBoolean("showLog", it).apply() })
                }
                if (showLog) Text(if (log.isEmpty()) "Nothing yet. Play something." else log.joinToString("\n"), style = MaterialTheme.typography.bodySmall)
            }
            SectionCard("Progress backup") {
                Text("Import adds the backup's ticks to your current progress; it never removes any.", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ export.launch("ticker-backup.json") }) { Text("Export") }
                    OutlinedButton({ import.launch(arrayOf("application/json", "*/*")) }) { Text("Import") }
                }
            }
            SectionCard("Catalog") {
                if (app.updatesEnabled) OutlinedButton({ app.updateCatalogNow(); message = "Checking for catalog updates…" }) { Text("Check for new episodes") }
                else Text("Automatic updates are off: this build has no catalog URL.", style = MaterialTheme.typography.bodySmall)
            }
            SectionCard("Danger zone") {
                OutlinedButton({ confirmReset = true }, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Text("Reset all progress")
                }
            }
            if (message.isNotEmpty()) Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 4.dp))
        }
    }
    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("Reset all progress?") },
        text = { Text("Every part of every episode will be marked as not listened. Export a backup first if unsure.") },
        confirmButton = { TextButton({ confirmReset = false; run { app.db.progressDao().resetAll(); "All progress reset." } }) { Text("Reset") } },
        dismissButton = { TextButton({ confirmReset = false }) { Text("Cancel") } },
    )
}
