package app.ticker.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.ticker.TickerApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as TickerApp
        val repo = app.repository
        val ui = getSharedPreferences("ui", MODE_PRIVATE)
        setContent {
            var theme by remember { mutableStateOf(ThemeMode.valueOf(ui.getString("theme", ThemeMode.SYSTEM.name)!!)) }
            val dark = when (theme) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.DARK -> true; ThemeMode.LIGHT -> false }
            // The in-app theme can differ from the system one, so the bar icons must follow it.
            SideEffect {
                val bar = android.graphics.Color.TRANSPARENT
                enableEdgeToEdge(SystemBarStyle.auto(bar, bar) { dark }, SystemBarStyle.auto(bar, bar) { dark })
            }
            TickerTheme(dark) {
                // A few screens, so a route string plus a nullable episode id beats a navigation library.
                var screen by rememberSaveable { mutableStateOf(if (ui.getBoolean("onboarded", false)) "series" else "onboarding") }
                var seriesId by rememberSaveable { mutableStateOf<String?>(null) }
                var selected by rememberSaveable { mutableStateOf<Long?>(null) }
                BackHandler(enabled = screen != "series") {
                    if (screen == "list" && selected == null) screen = "series" else if (screen == "list") selected = null else screen = "series"
                }
                val id = selected
                when (screen) {
                    "onboarding" -> OnboardingScreen(ui) { screen = "series" }
                    "settings" -> SettingsScreen(app, theme, { theme = it; ui.edit().putString("theme", it.name).apply() }, { screen = "onboarding" }) { screen = "series" }
                    "review" -> {
                        val vm = viewModel<ReviewViewModel>(factory = viewModelFactory { initializer { ReviewViewModel(app.db.reviewDao(), app.db.progressDao()) } })
                        ReviewScreen(vm) { screen = "series" }
                    }
                    "list" -> if (id == null) {
                        val sid = seriesId!!
                        val vm = viewModel<ListViewModel>(key = "list$sid", factory = viewModelFactory { initializer { ListViewModel(repo, sid) } })
                        EpisodeListScreen(vm, onBack = { screen = "series" }) { selected = it }
                    } else {
                        val vm = viewModel<DetailViewModel>(key = "detail$id", factory = viewModelFactory { initializer { DetailViewModel(repo, id) } })
                        EpisodeDetailScreen(vm) { selected = null }
                    }
                    else -> {
                        val vm = viewModel<SeriesViewModel>(factory = viewModelFactory { initializer { SeriesViewModel(repo) } })
                        val reviewCount by app.db.reviewDao().count().collectAsStateWithLifecycle(0)
                        SeriesScreen(vm, reviewCount, onReview = { screen = "review" }, onSettings = { screen = "settings" }) { seriesId = it; screen = "list" }
                    }
                }
            }
        }
    }
}
