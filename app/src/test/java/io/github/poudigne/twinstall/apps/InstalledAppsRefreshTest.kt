package io.github.poudigne.twinstall.apps

import android.content.Context
import android.content.pm.PackageInfo
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class InstalledAppsRefreshTest {
    private val pm = ApplicationProvider.getApplicationContext<Context>().packageManager.also { pm ->
        listOf("com.a", "com.b").forEach { pkg ->
            shadowOf(pm).installPackage(PackageInfo().apply { packageName = pkg; versionName = "1"; longVersionCode = 3 })
        }
    }

    @Test
    fun eachRefreshReturnsWhatItChecked() = runBlocking {
        val apps = InstalledApps(pm)
        val first = apps.refresh(listOf("com.a", "com.gone"))
        val second = apps.refresh(listOf("com.b"))

        assertEquals(setOf("com.a", "com.gone"), first.checked)
        assertEquals(setOf("com.a"), first.installed.keys)
        assertEquals(setOf("com.b"), second.checked)
        assertEquals(setOf("com.b"), apps.installed.value.keys) // the shared map follows the last refresh
    }

    @Test
    fun freshInstanceStillFindsAPackageDirectly() = runBlocking {
        val apps = InstalledApps(pm) // a new process: no previous list
        assertEquals(emptySet<String>(), apps.refresh().checked)
        assertEquals(InstalledApp("com.b", "1", 3), apps.lookupNow("com.b"))
        assertEquals(null, apps.lookupNow("com.gone"))
    }
}
