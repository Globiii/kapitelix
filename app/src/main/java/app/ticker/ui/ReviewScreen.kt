package app.ticker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.ticker.data.dao.ProgressDao
import app.ticker.data.dao.ReviewDao
import app.ticker.data.entity.ReviewRow
import kotlinx.coroutines.launch

class ReviewViewModel(private val review: ReviewDao, private val progress: ProgressDao) : ViewModel() {
    val rows = review.rows()

    fun confirm(r: ReviewRow) = viewModelScope.launch {
        progress.setListened(r.item.partId, true, System.currentTimeMillis()) // a manual tick: the user vouched for it
        review.delete(r.item.id)
    }

    fun reject(r: ReviewRow) = viewModelScope.launch { review.delete(r.item.id) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(vm: ReviewViewModel, onBack: () -> Unit) {
    val rows by vm.rows.collectAsStateWithLifecycle(emptyList())
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { TopAppBar(title = { Text("Zu prüfen") }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") } }) },
    ) { pad ->
        if (rows.isEmpty()) Text("Nichts zu prüfen.", Modifier.padding(pad).padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(rows, key = { it.item.id }) { r ->
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Gespielt: ${r.item.playedTitle}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Vermutlich: ${r.episodeNumber?.let { "#$it " }.orEmpty()}${r.episodeTitle} · ${r.partTitle}", style = MaterialTheme.typography.titleSmall)
                        Text("Sicherheit ${(r.item.confidence * 100).toInt()} % · nicht abgehakt", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            Button({ vm.confirm(r) }) { Text("Ja, abhaken") }
                            OutlinedButton({ vm.reject(r) }) { Text("Nein") }
                        }
                    }
                }
            }
        }
    }
}
