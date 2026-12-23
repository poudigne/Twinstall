package io.github.poudigne.twinstall.settings

import android.content.Context
import androidx.core.content.edit
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** How often the background update check runs (app-settings spec). */
enum class UpdateInterval(val hours: Long) {
    OFF(0),
    H6(6),
    H12(12),
    H24(24);

    /** The next value, for the Settings row that cycles with A. */
    fun next(): UpdateInterval = entries[(ordinal + 1) % entries.size]

    val millis: Long get() = TimeUnit.HOURS.toMillis(hours)
}

/** Which of Twinstall's own releases it updates to (self-update spec, "Update channel"). */
enum class UpdateChannel {
    STABLE,
    NIGHTLY;

    /** The other value, for the Settings row that switches with A. */
    fun next(): UpdateChannel = entries[(ordinal + 1) % entries.size]
}

/**
 * Twinstall's settings, kept in app-private SharedPreferences (app-settings spec). The GitHub
 * token is stored as is: app storage is private to Twinstall, the token is revocable, and it is
 * never logged or shown again once saved.
 */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _updateInterval = MutableStateFlow(
        prefs.getString(KEY_INTERVAL, null)?.let { name -> UpdateInterval.entries.firstOrNull { it.name == name } } ?: UpdateInterval.H24,
    )
    private val _updateChannel = MutableStateFlow(
        prefs.getString(KEY_CHANNEL, null)?.let { name -> UpdateChannel.entries.firstOrNull { it.name == name } } ?: UpdateChannel.STABLE,
    )
    private val _githubToken = MutableStateFlow(prefs.getString(KEY_TOKEN, null))
    private val _tokenRejected = MutableStateFlow(prefs.getBoolean(KEY_TOKEN_REJECTED, false))

    val updateInterval: StateFlow<UpdateInterval> = _updateInterval.asStateFlow()
    val updateChannel: StateFlow<UpdateChannel> = _updateChannel.asStateFlow()
    val githubToken: StateFlow<String?> = _githubToken.asStateFlow()
    val tokenRejected: StateFlow<Boolean> = _tokenRejected.asStateFlow()

    fun setUpdateInterval(value: UpdateInterval) {
        prefs.edit { putString(KEY_INTERVAL, value.name) }
        _updateInterval.value = value
    }

    fun setUpdateChannel(value: UpdateChannel) {
        prefs.edit { putString(KEY_CHANNEL, value.name) }
        _updateChannel.value = value
    }

    /** Saves (or, with null or blank, clears) the token; a new token is no longer "rejected". */
    fun setGithubToken(value: String?) {
        val token = value?.trim()?.takeIf { it.isNotEmpty() }
        prefs.edit {
            if (token == null) remove(KEY_TOKEN) else putString(KEY_TOKEN, token)
            putBoolean(KEY_TOKEN_REJECTED, false)
        }
        _githubToken.value = token
        _tokenRejected.value = false
    }

    /** GitHub answered 401 to the stored token. */
    fun markTokenRejected() {
        prefs.edit { putBoolean(KEY_TOKEN_REJECTED, true) }
        _tokenRejected.value = true
    }

    private companion object {
        const val KEY_INTERVAL = "update_interval"
        const val KEY_CHANNEL = "update_channel"
        const val KEY_TOKEN = "github_token"
        const val KEY_TOKEN_REJECTED = "github_token_rejected"
    }
}
