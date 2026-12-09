package app.ticker

import android.app.Application
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat
import app.ticker.tracking.MediaListenerService
import androidx.room.Room
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.ticker.data.AppDatabase
import app.ticker.data.CatalogImporter
import app.ticker.data.CatalogUpdateWorker
import app.ticker.data.ProgressBackup
import app.ticker.data.Repository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class TickerApp : Application() {
    val db by lazy { Room.databaseBuilder(this, AppDatabase::class.java, "ticker.db").addMigrations(app.ticker.data.MIGRATION_1_2, app.ticker.data.MIGRATION_2_3, app.ticker.data.MIGRATION_3_4).build() }
    val repository by lazy { Repository(db.catalogDao(), db.progressDao()) }
    val backup by lazy { ProgressBackup(db) }
    val prefs by lazy { getSharedPreferences("catalog", MODE_PRIVATE) }
    // Never cancelled: writes started while the listener service shuts down must still finish.
    val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val updatesEnabled get() = BuildConfig.CATALOG_URL.isNotBlank()
    private val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    override fun onCreate() {
        super.onCreate()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            CatalogImporter(db).importIfNewer(assets.open("catalog.json").bufferedReader().use { it.readText() }, prefs)
        }
        // Some phones drop the listener binding without telling us; asking for a rebind at every start is a cheap no-op otherwise.
        if (NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName))
            NotificationListenerService.requestRebind(ComponentName(this, MediaListenerService::class.java))
        if (updatesEnabled) WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "catalog-update", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<CatalogUpdateWorker>(1, TimeUnit.DAYS).setConstraints(net).build(),
        )
    }

    fun updateCatalogNow() = WorkManager.getInstance(this).enqueue(
        OneTimeWorkRequestBuilder<CatalogUpdateWorker>().setConstraints(net).build(),
    )
}
