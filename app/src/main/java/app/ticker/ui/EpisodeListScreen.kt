package app.ticker.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.ticker.data.Repository
import app.ticker.data.entity.EpisodeProgress
import app.ticker.data.entity.EpisodeStatus
import kotlinx.coroutines.flow.*

data class ListState(
    val items: List<EpisodeProgress>,
    val completedEpisodes: Int,
    val totalEpisodes: Int,
    val listenedParts: Int,
    val totalParts: Int,
    val unheardIds: List<Long>,
)

class ListViewModel(repo: Repository, seriesId: String) : ViewModel() {
    val query = MutableStateFlow("")
    val filter = MutableStateFlow(StatusFilter.IN_PROGRESS)
    val sort = MutableStateFlow(SortOrder.DATE)

    private val all = repo.episodes(seriesId)
    val title = repo.series().map { list -> list.firstOrNull { it.id == seriesId }?.name.orEmpty() }

    val state: StateFlow<ListState?> = combine(all, query, filter, sort) { all, q, f, s ->
        ListState(
            items = filterEpisodes(all, q, f, s),
            completedEpisodes = all.count { it.status == EpisodeStatus.COMPLETE },
            totalEpisodes = all.size,
            listenedParts = all.sumOf { it.listenedParts },
            totalParts = all.sumOf { it.totalParts },
            unheardIds = all.filter { it.status == EpisodeStatus.NONE }.map { it.episode.id },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodeListScreen(vm: ListViewModel, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val title by vm.title.collectAsStateWithLifecycle("")
    val state by vm.state.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    var q by rememberSaveable { mutableStateOf("") }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val c = MaterialTheme.colorScheme

    Scaffold(
        Modifier.nestedScroll(scroll.nestedScrollConnection),
        floatingActionButton = {
            val pool = state?.unheardIds.orEmpty()
            if (pool.isNotEmpty()) ExtendedFloatingActionButton(
                onClick = { onOpen(pool.random()) },
                icon = { Icon(Icons.Default.Refresh, null) }, text = { Text("Zufällige Folge") },
            )
        },
        topBar = {
            LargeTopAppBar(
                title = { Text(title) },
                navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") } },
                scrollBehavior = scroll,
                colors = TopAppBarDefaults.largeTopAppBarColors(containerColor = c.background, scrolledContainerColor = c.surfaceContainer),
            )
        },
    ) { pad ->
        val s = state
        if (s == null) {
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(
            Modifier.padding(pad), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { StatsCard(s) }
            item {
                OutlinedTextField(
                    value = q, onValueChange = { q = it; vm.query.value = it }, singleLine = true,
                    placeholder = { Text("Nummer oder Titel suchen") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = { if (q.isNotEmpty()) IconButton({ q = ""; vm.query.value = "" }) { Icon(Icons.Default.Clear, "Leeren") } },
                    shape = RoundedCornerShape(28.dp), modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusFilter.entries.forEach { f -> FilterChip(filter == f, { vm.filter.value = f }, { Text(f.label) }, leadingIcon = checkIf(filter == f)) }
                    VerticalDivider(Modifier.height(24.dp))
                    SortOrder.entries.forEach { o -> FilterChip(sort == o, { vm.sort.value = o }, { Text(o.label) }, leadingIcon = checkIf(sort == o)) }
                }
            }
            if (s.items.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Search, null, Modifier.size(40.dp), tint = c.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Text(if (filter == StatusFilter.IN_PROGRESS && q.isEmpty()) "Noch nichts angefangen" else "Keine Folgen gefunden", color = c.onSurfaceVariant)
                    if (filter != StatusFilter.ALL) TextButton({ vm.filter.value = StatusFilter.ALL }) { Text("Alle Folgen anzeigen") }
                }
            }
            items(s.items, key = { it.episode.id }) { EpisodeRow(it, Modifier.animateItem()) { onOpen(it.episode.id) } }
        }
    }
}

private fun checkIf(selected: Boolean): (@Composable () -> Unit)? =
    if (selected) ({ Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }) else null

@Composable
private fun StatsCard(s: ListState) {
    val c = MaterialTheme.colorScheme
    val fraction by animateFloatAsState(if (s.totalParts == 0) 0f else s.listenedParts.toFloat() / s.totalParts, label = "overall")
    Surface(shape = MaterialTheme.shapes.large, color = c.primaryContainer, contentColor = c.onPrimaryContainer) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Bisher gehört", style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${s.listenedParts}", style = MaterialTheme.typography.headlineLarge)
                Text(" von ${s.totalParts} Teilen", Modifier.padding(bottom = 4.dp), style = MaterialTheme.typography.bodyLarge)
            }
            LinearProgressIndicator(
                progress = { fraction }, Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = c.primary, trackColor = c.onPrimaryContainer.copy(alpha = 0.12f), drawStopIndicator = {},
            )
            Text("${s.completedEpisodes} von ${s.totalEpisodes} Folgen abgeschlossen", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun EpisodeRow(p: EpisodeProgress, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val year = p.episode.releaseDate?.take(4)
    Surface(onClick, modifier, shape = MaterialTheme.shapes.medium, color = c.surfaceContainerLow) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            NumberBadge(p.episode.number, p.status)
            Column(Modifier.weight(1f)) {
                Text(p.episode.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(year, if (p.status == EpisodeStatus.PARTIAL) "${p.listenedParts} von ${p.totalParts} Teilen" else "${p.totalParts} Teile").joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant,
                )
            }
            when (p.status) {
                EpisodeStatus.COMPLETE -> Icon(Icons.Default.CheckCircle, "Abgeschlossen", tint = c.tertiary)
                EpisodeStatus.PARTIAL -> CircularProgressIndicator(
                    progress = { p.listenedParts.toFloat() / p.totalParts }, Modifier.size(26.dp), strokeWidth = 3.dp, trackColor = c.surfaceContainerHigh,
                )
                EpisodeStatus.NONE -> {}
            }
        }
    }
}
