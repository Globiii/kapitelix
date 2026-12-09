package app.ticker.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.ticker.data.entity.EpisodeStatus

/** Episode number in a coloured circle: grey = not started, violet = in progress, green = completed. */
@Composable
fun NumberBadge(number: Int?, status: EpisodeStatus) {
    val c = MaterialTheme.colorScheme
    val (bg, fg) = when (status) {
        EpisodeStatus.NONE -> c.surfaceContainerHigh to c.onSurfaceVariant
        EpisodeStatus.PARTIAL -> c.primaryContainer to c.onPrimaryContainer
        EpisodeStatus.COMPLETE -> c.tertiaryContainer to c.onTertiaryContainer
    }
    Box(Modifier.size(46.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
        Text(number?.toString() ?: "–", color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

/** A titled group of settings on a tonal card. */
@Composable
fun SectionCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
    }
}

@Composable
fun StatusPill(on: Boolean, onText: String = "AN", offText: String = "AUS") {
    val c = MaterialTheme.colorScheme
    Surface(shape = CircleShape, color = if (on) c.tertiaryContainer else c.surfaceContainerHigh) {
        Text(
            if (on) onText else offText, Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium, color = if (on) c.onTertiaryContainer else c.onSurfaceVariant,
        )
    }
}

/** Google Play requires an in-app disclosure and explicit consent before sending users to the notification-access screen. */
@Composable
fun NotificationAccessButton(outlined: Boolean = false) {
    val ctx = LocalContext.current
    var ask by remember { mutableStateOf(false) }
    val label = "Benachrichtigungszugriff öffnen"
    if (outlined) OutlinedButton({ ask = true }) { Text(label) } else Button({ ask = true }) { Text(label) }
    if (ask) AlertDialog(
        onDismissRequest = { ask = false },
        title = { Text("Zugriff auf Benachrichtigungen") },
        text = {
            Text(
                "Kapitelix nutzt den Benachrichtigungszugriff nur, um zu sehen, welches Medium gerade in deiner Player-App läuft. " +
                    "Gelesen werden Titel, Interpret, Album und Länge des laufenden Titels. Damit werden Teile automatisch abgehakt. " +
                    "Die Daten werden nur auf deinem Handy mit dem eingebauten Katalog verglichen, nicht gespeichert und nicht weitergegeben. " +
                    "Deine Benachrichtigungen werden nicht gelesen. Du kannst den Zugriff jederzeit in den Android-Einstellungen widerrufen.",
            )
        },
        confirmButton = { TextButton({ ask = false; ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Zustimmen") } },
        dismissButton = { TextButton({ ask = false }) { Text("Ablehnen") } },
    )
}
