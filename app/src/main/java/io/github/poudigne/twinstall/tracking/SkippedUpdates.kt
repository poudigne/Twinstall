package io.github.poudigne.twinstall.tracking

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Releases the user chose to skip, by package name (app-tracking spec, "Skip this version"): the
 * skipped release's tag. A newer release (any other tag) is offered again. Kept in app-private
 * SharedPreferences; [Store] lets tests swap them for a map.
 */
class SkippedUpdates(private val store: Store) {
    interface Store {
        fun read(): Map<String, String>
        fun write(packageName: String, tag: String?)
    }

    private val state = MutableStateFlow(store.read())
    val skipped: StateFlow<Map<String, String>> = state.asStateFlow()

    /** Skips [tag] for [packageName], or stops skipping when [tag] is null. */
    fun set(packageName: String, tag: String?) {
        store.write(packageName, tag)
        state.value = if (tag == null) state.value - packageName else state.value + (packageName to tag)
    }

    /** Forgets skips of packages that were [checked] and are no longer installed. */
    fun prune(checked: Set<String>, installedPackages: Set<String>) {
        state.value.keys.filter { it in checked && it !in installedPackages }.forEach { set(it, null) }
    }

    companion object {
        fun create(context: Context): SkippedUpdates =
            SkippedUpdates(PreferencesStore(context.getSharedPreferences("skipped-updates", Context.MODE_PRIVATE)))
    }

    private class PreferencesStore(private val prefs: SharedPreferences) : Store {
        override fun read(): Map<String, String> =
            prefs.all.mapNotNull { (key, value) -> (value as? String)?.let { key to it } }.toMap()

        override fun write(packageName: String, tag: String?) =
            prefs.edit { if (tag == null) remove(packageName) else putString(packageName, tag) }
    }
}

/** An in-memory [SkippedUpdates.Store], for tests and previews. */
class MemorySkipStore(initial: Map<String, String> = emptyMap()) : SkippedUpdates.Store {
    val values = initial.toMutableMap()
    override fun read(): Map<String, String> = values.toMap()
    override fun write(packageName: String, tag: String?) {
        if (tag == null) values.remove(packageName) else values[packageName] = tag
    }
}
