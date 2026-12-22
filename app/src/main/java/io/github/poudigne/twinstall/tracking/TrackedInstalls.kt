package io.github.poudigne.twinstall.tracking

import io.github.poudigne.twinstall.apps.InstalledApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * The tracked installs, by package name, and the rules that keep them honest (app-tracking spec):
 * a record only counts while its package is installed with the recorded version code.
 */
class TrackedInstalls(private val dao: TrackedInstallDao, scope: CoroutineScope) {
    val records: StateFlow<Map<String, TrackedInstall>> =
        dao.observeAll().map { list -> list.associateBy { it.packageName } }
            .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    suspend fun record(install: TrackedInstall) = dao.upsert(install)

    /** The records as stored now (the [records] flow may lag right after a change). */
    suspend fun current(): Map<String, TrackedInstall> = dao.all().associateBy { it.packageName }

    /**
     * Drops records whose package was [checked] and found gone (uninstalled) or with another version
     * code (replaced by another installer). Packages that weren't checked keep their records
     * (app-tracking spec, "Records survive restarts"). Called after every refresh of the installed apps.
     */
    suspend fun prune(checked: Set<String>, installed: Map<String, InstalledApp>) {
        for (record in dao.all()) {
            if (record.packageName in checked && !isValid(record, installed[record.packageName])) dao.delete(record.packageName)
        }
    }

    companion object {
        fun isValid(record: TrackedInstall, installed: InstalledApp?): Boolean =
            installed != null && installed.versionCode == record.versionCode
    }
}
