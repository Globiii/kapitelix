package app.ticker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
fun StatusPill(on: Boolean, onText: String = "ON", offText: String = "OFF") {
    val c = MaterialTheme.colorScheme
    Surface(shape = CircleShape, color = if (on) c.tertiaryContainer else c.surfaceContainerHigh) {
        Text(
            if (on) onText else offText, Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium, color = if (on) c.onTertiaryContainer else c.onSurfaceVariant,
        )
    }
}
