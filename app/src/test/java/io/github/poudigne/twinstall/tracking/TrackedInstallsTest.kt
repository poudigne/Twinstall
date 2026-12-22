package io.github.poudigne.twinstall.tracking

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.poudigne.twinstall.apps.InstalledApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TrackedInstallsTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), TwinstallDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val dao = db.trackedInstalls()

    @After
    fun tearDown() = db.close()

    private fun record(pkg: String, tag: String = "v1.0.6", code: Long = 7) =
        TrackedInstall(pkg, pkg.substringAfterLast('.'), tag = tag, assetUrl = "https://x/$pkg.apk", versionCode = code, installedAt = 1)

    @Test
    fun upsertReplaceAndDelete() = runTest {
        dao.upsert(record("com.a"))
        dao.upsert(record("com.b"))
        dao.upsert(record("com.a", tag = "v1.0.7", code = 8))
        val all = dao.observeAll().first().associateBy { it.packageName }
        assertEquals(setOf("com.a", "com.b"), all.keys)
        assertEquals("v1.0.7", all.getValue("com.a").tag)
        assertEquals(DEFAULT_CHANNEL, all.getValue("com.a").channel)

        dao.delete("com.b")
        assertEquals(listOf("com.a"), dao.all().map { it.packageName })
    }

    @Test
    fun pruneDropsUninstalledAndReplacedApps() = runTest {
        dao.upsert(record("com.kept", code = 7))
        dao.upsert(record("com.gone", code = 7))
        dao.upsert(record("com.replaced", code = 7))
        val installed = mapOf(
            "com.kept" to InstalledApp("com.kept", "1.0.6", 7),
            "com.replaced" to InstalledApp("com.replaced", "1.0.6", 9),
        )
        val tracked = TrackedInstalls(dao, backgroundScope)
        tracked.prune(setOf("com.kept", "com.gone", "com.replaced"), installed)
        assertEquals(listOf("com.kept"), dao.all().map { it.packageName })
        assertTrue(TrackedInstalls.isValid(record("com.kept"), installed["com.kept"]))
    }

    @Test
    fun pruneKeepsRecordsOfPackagesThatWereNotChecked() = runTest {
        dao.upsert(record("com.balatro", code = 1))
        val tracked = TrackedInstalls(dao, backgroundScope)
        // A check with nothing in it (e.g. a cold start before the catalog) proves nothing.
        tracked.prune(emptySet(), emptyMap())
        tracked.prune(setOf("com.other"), emptyMap())
        assertEquals(listOf("com.balatro"), dao.all().map { it.packageName })
    }
}
