package io.github.poudigne.twinstall.apps

import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Which catalog packages are installed, and at which version, read from Android (no database).
 * Seeing other apps' packages needs QUERY_ALL_PACKAGES, since the catalog's package list changes
 * at runtime. Refreshed when Twinstall returns to the foreground and after an install.
 */
class InstalledApps(private val packageManager: PackageManager) {
    private val _installed = MutableStateFlow<Map<String, InstalledApp>>(emptyMap())

    @Volatile
    private var lastPackages: List<String> = emptyList()

    /** Installed catalog apps by package name. */
    val installed: StateFlow<Map<String, InstalledApp>> = _installed.asStateFlow()

    /** Re-reads [packages] (by default, the ones from the previous refresh). */
    suspend fun refresh(packages: Collection<String> = lastPackages) = withContext(Dispatchers.IO) {
        val list = packages.toList()
        lastPackages = list
        _installed.value = list.mapNotNull(::lookup).associateBy { it.packageName }
    }

    private fun lookup(packageName: String): InstalledApp? = try {
        val info = packageManager.getPackageInfo(packageName, 0)
        InstalledApp(packageName, info.versionName, info.longVersionCode)
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }
}
