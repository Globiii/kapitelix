package app.ticker.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Before

/** Base for Robolectric tests: a fresh in-memory database per test. */
abstract class DbTest {
    protected lateinit var db: AppDatabase

    @Before fun openDb() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After fun closeDb() = db.close()
}
