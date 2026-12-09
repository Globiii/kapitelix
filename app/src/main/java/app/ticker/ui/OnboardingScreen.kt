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
                Text("Automatisches Abhaken", style = MaterialTheme.typography.headlineMedium)
                Text("$name hakt Teile für dich ab, während du hörst – in jeder Player-App.", style = MaterialTheme.typography.bodyLarge)
                Text("Dafür braucht die App Zugriff auf Benachrichtigungen. Android nutzt diese Berechtigung, damit eine App sehen kann, welche Medien gerade laufen. " +
                    "$name liest nur Titel, Interpret, Album und Länge des laufenden Titels und vergleicht sie mit dem eigenen Katalog auf diesem Handy " +
                    "und ignoriert alles andere. Nichts verlässt dein Handy, und $name liest nie deine Benachrichtigungen.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SectionCard("1  Zugriff auf Benachrichtigungen") {
                StatusPill(listenerOn)
                Button({ ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Benachrichtigungszugriff öffnen") }
                Text("Wenn Android den Schalter ausgraut, öffne die App-Info, tippe auf ⋮ und wähle „Eingeschränkte Einstellungen zulassen“.", style = MaterialTheme.typography.bodySmall)
            }
            SectionCard("2  Im Hintergrund aktiv lassen") {
                StatusPill(batteryOk, "OK", "EINGESCHRÄNKT")
                Text("Manche Handys beenden Hintergrund-Apps, um Akku zu sparen, wodurch Haken ausbleiben können. Stelle $name auf „Nicht eingeschränkt“.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton({ ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }) { Text("Akku-Einstellungen öffnen") }
            }
            Button(onDone, Modifier.fillMaxWidth()) { Text(if (listenerOn) "Fertig" else "Überspringen, ich hake selbst ab") }
        }
    }
}
