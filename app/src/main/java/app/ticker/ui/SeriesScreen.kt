package app.ticker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.ticker.data.Repository
import app.ticker.data.entity.EpisodeStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

data class SeriesStats(val id: String, val name: String, val episodes: Int, val completed: Int, val listenedParts: Int, val totalParts: Int)

@OptIn(ExperimentalCoroutinesApi::class)
class SeriesViewModel(repo: Repository) : ViewModel() {
    val series: StateFlow<List<SeriesStats>?> = repo.series().flatMapLatest { list ->
        if (list.isEmpty()) flowOf(emptyList())
        else combine(list.map { s ->
            repo.episodes(s.id).map { eps ->
                SeriesStats(s.id, s.name, eps.size, eps.count { it.status == EpisodeStatus.COMPLETE }, eps.sumOf { it.listenedParts }, eps.sumOf { it.totalParts })
            }
        }) { it.toList() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesScreen(vm: SeriesViewModel, reviewCount: Int, onReview: () -> Unit, onSettings: () -> Unit, onOpen: (String) -> Unit) {
    val series by vm.series.collectAsStateWithLifecycle()
    val c = MaterialTheme.colorScheme
    Scaffold(
        containerColor = c.background,
        topBar = {
            LargeTopAppBar(
                title = { Text("Hörspiele") },
                actions = {
                    if (reviewCount > 0) IconButton(onReview) {
                        BadgedBox(badge = { Badge { Text("$reviewCount") } }) { Icon(Icons.Default.Notifications, "Zu prüfen") }
                    }
                    IconButton(onSettings) { Icon(Icons.Default.Settings, "Einstellungen") }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(containerColor = c.background),
            )
        },
    ) { pad ->
        val list = series
        if (list == null) {
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(list, key = { it.id }) { s ->
                Surface({ onOpen(s.id) }, shape = MaterialTheme.shapes.large, color = c.primaryContainer, contentColor = c.onPrimaryContainer) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(s.name, style = MaterialTheme.typography.headlineSmall)
                        LinearProgressIndicator(
                            progress = { if (s.totalParts == 0) 0f else s.listenedParts.toFloat() / s.totalParts }, Modifier.fillMaxWidth().height(8.dp),
                            color = c.primary, trackColor = c.onPrimaryContainer.copy(alpha = 0.12f), drawStopIndicator = {},
                        )
                        Text("${s.completed} von ${s.episodes} Folgen abgeschlossen · ${s.listenedParts} gehört", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
