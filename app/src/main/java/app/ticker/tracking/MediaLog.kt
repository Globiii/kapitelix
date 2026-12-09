package app.ticker.tracking

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Milestone 8 debug aid: newest-first list of what the listener sees, shown in Settings and in Logcat (tag TickerMedia). */
object MediaLog {
    val lines = MutableStateFlow<List<String>>(emptyList())
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun add(msg: String) {
        Log.d("TickerMedia", msg)
        lines.value = (listOf("${fmt.format(Date())} $msg") + lines.value).take(60)
    }
}
