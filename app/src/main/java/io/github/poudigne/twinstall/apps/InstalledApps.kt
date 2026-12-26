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
    /** One refresh: the packages it looked up, and those of them that are installed. */
    data class Refresh(val checked: Set<String>, val installed: Map<String, InstalledApp>)

    private val _installed = MutableStateFlow<Map<String, InstalledApp>>(emptyMap())

    @Volatile
    private var lastPackages: List<String> = emptyList()

    /** Installed catalog apps by package name. */
    val installed: StateFlow<Map<String, InstalledApp>> = _installed.asStateFlow()

    /**
     * Re-reads [packages] (by default, the ones from the previous refresh), publishes them in
     * [installed] and returns what this call checked and found. Callers that prune records use the
     * returned value, never [installed]: another refresh may have replaced it (app-tracking spec,
     * "Records survive restarts").
     */
    suspend fun refresh(packages: Collection<String> = lastPackages): Refresh = withContext(Dispatchers.IO) {
        val list = packages.toList()
        lastPackages = list
        val found = list.mapNotNull(::lookup).associateBy { it.packageName }
        _installed.value = found
        Refresh(checked = list.toSet(), installed = found)
    }

    /** [packageName] as installed now, or null; doesn't change [installed]. */
    suspend fun lookupNow(packageName: String): InstalledApp? = withContext(Dispatchers.IO) { lookup(packageName) }

    private fun lookup(packageName: String): InstalledApp? = try {
        val info = packageManager.getPackageInfo(packageName, 0)
        val appInfo = info.applicationInfo
        // Split installs never match a single release asset, so they have no APK to hash.
        val apkPath = appInfo?.sourceDir?.takeIf { appInfo.splitSourceDirs.isNullOrEmpty() }
        InstalledApp(packageName, info.versionName, info.longVersionCode, apkPath, info.lastUpdateTime)
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }
}
