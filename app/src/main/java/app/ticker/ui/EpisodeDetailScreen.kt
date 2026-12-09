package app.ticker.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.ticker.data.Repository
import app.ticker.data.entity.Part
import kotlinx.coroutines.launch

class DetailViewModel(private val repo: Repository, private val episodeId: Long) : ViewModel() {
    val episode = repo.episode(episodeId)
    val parts = repo.parts(episodeId)

    fun toggle(p: Part) = viewModelScope.launch { repo.setListened(p, !p.listened) }
    fun markUpTo(p: Part) = viewModelScope.launch { repo.markUpTo(p) }
    fun markAll() = viewModelScope.launch { repo.markEpisode(episodeId) }
    fun reset() = viewModelScope.launch { repo.resetEpisode(episodeId) }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EpisodeDetailScreen(vm: DetailViewModel, onBack: () -> Unit) {
    val episode by vm.episode.collectAsStateWithLifecycle(null)
    val parts by vm.parts.collectAsStateWithLifecycle(emptyList())
    var confirmReset by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val c = MaterialTheme.colorScheme
    val done = parts.count { it.listened }
    val fraction by animateFloatAsState(if (parts.isEmpty()) 0f else done.toFloat() / parts.size, label = "episode")

    Scaffold(topBar = {
        TopAppBar(
            title = {}, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = c.background),
        )
    }) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    episode?.let { e ->
                        e.number?.let { Text("Folge $it", style = MaterialTheme.typography.labelLarge, color = c.primary) }
                        Text(e.title, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            listOfNotNull(e.releaseDate?.take(4), "${parts.size} Teile", formatDuration(parts.sumOf { it.durationMs })).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { fraction }, Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = if (done == parts.size && parts.isNotEmpty()) c.tertiary else c.primary,
                        trackColor = c.surfaceContainerHigh, drawStopIndicator = {},
                    )
                    Text("$done von ${parts.size} Teilen gehört", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(vm::markAll, enabled = done < parts.size) { Text("Alle gehört") }
                        OutlinedButton({ confirmReset = true }, enabled = done > 0) { Text("Zurücksetzen") }
                    }
                    Text("Tipp: Einen Teil lange drücken, um alles bis dahin zu markieren.", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
            }
            items(parts, key = { it.id }) { p ->
                Row(
                    Modifier.fillMaxWidth().combinedClickable(
                        onClick = { vm.toggle(p) },
                        onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); vm.markUpTo(p) },
                    ).padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(p.listened, onCheckedChange = null, Modifier.padding(12.dp), colors = CheckboxDefaults.colors(checkedColor = c.tertiary))
                    Text(
                        shortPartTitle(p.title), Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge, color = if (p.listened) c.onSurfaceVariant else c.onSurface,
                    )
                    if (p.autoTicked) Surface(shape = CircleShape, color = c.primaryContainer, modifier = Modifier.padding(end = 8.dp)) {
                        Text("auto", Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = c.onPrimaryContainer)
                    }
                    Text(formatDuration(p.durationMs), Modifier.padding(end = 4.dp), style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                }
            }
        }
    }
    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("Folge zurücksetzen?") },
        text = { Text("Alle Teile dieser Folge werden als nicht gehört markiert.") },
        confirmButton = { TextButton({ confirmReset = false; vm.reset() }) { Text("Zurücksetzen") } },
        dismissButton = { TextButton({ confirmReset = false }) { Text("Abbrechen") } },
    )
}
