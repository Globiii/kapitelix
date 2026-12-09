package app.ticker.ui

import android.content.Intent
import android.content.SharedPreferences
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** Also serves as the prominent in-app disclosure that Google Play requires before sending users to the permission screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(ui: SharedPreferences, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val name = ctx.applicationInfo.loadLabel(ctx.packageManager).toString()
    var listenerOn by remember { mutableStateOf(false) }
    var batteryOk by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { ui.edit().putBoolean("onboarded", true).apply() }
    LifecycleResumeEffect(Unit) {
        listenerOn = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
        batteryOk = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
        onPauseOrDispose { }
    }
    Scaffold(containerColor = MaterialTheme.colorScheme.surface) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Automatic tick-off", style = MaterialTheme.typography.headlineMedium)
                Text("$name can tick off parts for you while you listen, in any player app.", style = MaterialTheme.typography.bodyLarge)
                Text("To do that it needs notification access. Android uses this permission to let an app see which media is playing. " +
                    "$name reads only the title, artist, album and length of what is playing, compares it with its own catalog on this phone, " +
                    "and ignores everything else. Nothing leaves your phone, and $name never reads your notifications.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SectionCard("1  Notification access") {
                StatusPill(listenerOn)
                Button({ ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Open notification access settings") }
                Text("If Android greys out the switch, open the app's info page, tap ⋮ and choose \"Allow restricted settings\".", style = MaterialTheme.typography.bodySmall)
            }
            SectionCard("2  Keep it running in the background") {
                StatusPill(batteryOk, "OK", "RESTRICTED")
                Text("Some phones stop background apps to save battery, which would make ticks miss. Set $name to unrestricted.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton({ ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }) { Text("Open battery settings") }
            }
            Button(onDone, Modifier.fillMaxWidth()) { Text(if (listenerOn) "Done" else "Skip, I'll tick by hand") }
        }
    }
}
