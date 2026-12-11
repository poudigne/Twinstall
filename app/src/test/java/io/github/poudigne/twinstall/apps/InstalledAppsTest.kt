package io.github.poudigne.twinstall.apps

import android.content.Context
import android.content.pm.PackageInfo
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class InstalledAppsTest {
    @Test
    fun readsInstalledVersionsOfCatalogPackagesOnly() = runTest {
        val pm = ApplicationProvider.getApplicationContext<Context>().packageManager
        shadowOf(pm).installPackage(
            PackageInfo().apply {
                packageName = "io.github.khumam.gbaduo"
                versionName = "1.0.5"
                longVersionCode = 6
            },
        )
        shadowOf(pm).installPackage(PackageInfo().apply { packageName = "com.other"; versionName = "9" })

        val apps = InstalledApps(pm)
        apps.refresh(listOf("io.github.khumam.gbaduo", "com.pokedaisy"))
        assertEquals(mapOf("io.github.khumam.gbaduo" to InstalledApp("io.github.khumam.gbaduo", "1.0.5", 6)), apps.installed.value)

        shadowOf(pm).deletePackage("io.github.khumam.gbaduo")
        apps.refresh()
        assertEquals(emptyMap<String, InstalledApp>(), apps.installed.value)
    }
}
