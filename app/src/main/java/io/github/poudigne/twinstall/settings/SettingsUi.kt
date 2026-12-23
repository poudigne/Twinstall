package io.github.poudigne.twinstall.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import android.text.format.DateFormat
import androidx.compose.ui.platform.LocalContext
import java.util.Date
import io.github.poudigne.twinstall.apps.PrimaryAction
import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.release.ResolutionError
import io.github.poudigne.twinstall.selfupdate.SelfUpdateState
import android.view.View
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.install.dialogButton
import io.github.poudigne.twinstall.ui.browse.ButtonChip
import io.github.poudigne.twinstall.ui.browse.awaitFocus

/** What the Settings screen shows (app-settings spec). The token itself is never part of it. */
data class SettingsUiState(
    val interval: UpdateInterval = UpdateInterval.H24,
    val channel: UpdateChannel = UpdateChannel.STABLE,
    val tokenSet: Boolean = false,
    val tokenRejected: Boolean = false,
    val notificationsEnabled: Boolean = true,
)

/** What the Start menu, Settings and About can ask for; implemented by MainActivity (and fakes in tests). */
interface SettingsActions {
    fun cycleInterval()

    /** Switches Twinstall's update channel, Stable or Nightly. */
    fun cycleChannel()
    fun saveToken(token: String?)
    fun openNotificationSettings()

    /** About: download and install Twinstall's latest release (self-update spec). */
    fun updateSelf()

    /** About: stop a queued or running self-update download. */
    fun cancelSelfUpdate()

    /** About: look up Twinstall's latest release now, ignoring the cache. */
    fun checkSelf()
}

/** Which Start-menu dialog is open, if any. Hoisted so the update notification can open About. */
enum class StartDialog { MENU, SETTINGS, ABOUT }

@Stable
class StartMenuState {
    var open by mutableStateOf<StartDialog?>(null)
}

@Composable
fun intervalLabel(interval: UpdateInterval): String = when (interval) {
    UpdateInterval.OFF -> stringResource(R.string.settings_interval_off)
    else -> stringResource(R.string.settings_interval_hours, interval.hours.toInt())
}

/** Gamepad B closes a dialog even if the system doesn't turn it into Back. */
private fun Modifier.closeOnB(onClose: () -> Unit): Modifier = onPreviewKeyEvent {
    if (it.key != Key.ButtonB) return@onPreviewKeyEvent false
    if (it.type == KeyEventType.KeyUp) onClose()
    true
}

/**
 * The Twinstall menu opened with Start (app-settings spec): Settings and About (Sort and filter
 * later). About says when Twinstall has an update.
 */
@Composable
fun TwinstallMenuDialog(onSettings: () -> Unit, onAbout: () -> Unit, onDismiss: () -> Unit, selfUpdateAvailable: Boolean = false) {
    val first = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_title)) },
        text = {
            Column(Modifier.closeOnB(onDismiss)) {
                TextButton(
                    onClick = onSettings,
                    modifier = Modifier.fillMaxWidth().focusRequester(first).dialogButton(onSettings).testTag("menu-settings"),
                ) { Text(stringResource(R.string.settings_title), modifier = Modifier.padding(vertical = 4.dp)) }
                TextButton(
                    onClick = onAbout,
                    modifier = Modifier.fillMaxWidth().dialogButton(onAbout).testTag("menu-about"),
                ) {
                    val about = stringResource(R.string.about_title)
                    Text(
                        if (selfUpdateAvailable) about + " · " + stringResource(R.string.about_update_badge) else about,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
                LaunchedEffect(Unit) { first.awaitFocus() }
            }
        },
        confirmButton = {},
        dismissButton = { CloseButton(onDismiss) },
        modifier = Modifier.testTag("twinstall-menu"),
    )
}

/** Settings (app-settings spec): one row per setting, D-pad to move, A to change, B to close. */
@Composable
fun SettingsDialog(state: SettingsUiState, actions: SettingsActions, onDismiss: () -> Unit) {
    val first = remember { FocusRequester() }
    var editingToken by remember { mutableStateOf(false) }
    // One dialog at a time: the token dialog replaces Settings, which comes back when it closes.
    if (editingToken) {
        TokenDialog(
            tokenSet = state.tokenSet,
            onSave = { token ->
                actions.saveToken(token)
                editingToken = false
            },
            onDismiss = { editingToken = false },
        )
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_title)) },
        text = {
            Column(Modifier.closeOnB(onDismiss), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SettingRow(
                    label = stringResource(R.string.settings_interval),
                    value = intervalLabel(state.interval),
                    onClick = actions::cycleInterval,
                    tag = "setting-interval",
                    modifier = Modifier.focusRequester(first),
                )
                SettingRow(
                    label = stringResource(R.string.settings_channel),
                    value = stringResource(if (state.channel == UpdateChannel.NIGHTLY) R.string.settings_channel_nightly else R.string.settings_channel_stable),
                    onClick = actions::cycleChannel,
                    tag = "setting-channel",
                )
                SettingRow(
                    label = stringResource(R.string.settings_token),
                    value = stringResource(
                        when {
                            !state.tokenSet -> R.string.settings_token_not_set
                            state.tokenRejected -> R.string.settings_token_rejected
                            else -> R.string.settings_token_set
                        },
                    ),
                    onClick = { editingToken = true },
                    tag = "setting-token",
                )
                SettingRow(
                    label = stringResource(R.string.settings_notifications),
                    value = stringResource(if (state.notificationsEnabled) R.string.settings_notifications_on else R.string.settings_notifications_off),
                    onClick = actions::openNotificationSettings,
                    tag = "setting-notifications",
                )
                LaunchedEffect(Unit) { first.awaitFocus() }
            }
        },
        confirmButton = {},
        dismissButton = { CloseButton(onDismiss) },
        modifier = Modifier.testTag("settings"),
    )
}

/** The status line of About, from the latest release lookup and any self-update download. */
@Composable
fun selfUpdateStatus(state: SelfUpdateState): String {
    when (val download = state.download) {
        DownloadState.Queued -> return stringResource(R.string.about_status_downloading, state.latestVersion.orEmpty())
        is DownloadState.Downloading -> return stringResource(R.string.about_status_downloading, state.latestVersion.orEmpty()) +
            (download.percent?.let { " $it%" } ?: "")
        DownloadState.Installing -> return stringResource(R.string.about_status_installing)
        is DownloadState.Failed, null -> Unit
    }
    if (state.checking) return stringResource(R.string.about_status_checking)
    val checkedAt = state.checkedAt?.let {
        " " + stringResource(R.string.about_checked_at, DateFormat.getTimeFormat(LocalContext.current).format(Date.from(it)))
    } ?: ""
    return when {
        state.updateAvailable -> stringResource(R.string.about_status_available, state.latestVersion.orEmpty())
        state.release == null || state.release is ReleaseInfo.Loading -> stringResource(R.string.about_status_checking)
        (state.release as? ReleaseInfo.Failed)?.error == ResolutionError.NoMatchingApk -> stringResource(R.string.about_status_no_release)
        state.release is ReleaseInfo.Failed -> stringResource(R.string.about_status_failed)
        else -> stringResource(R.string.about_status_up_to_date)
    } + checkedAt + if (state.download is DownloadState.Failed) " " + stringResource(R.string.about_status_install_failed) else ""
}

/**
 * About (self-update spec): Twinstall's version and whether a newer release exists, with Update
 * (first, when there is one), Check for updates and Close. B closes.
 */
@Composable
fun AboutDialog(state: SelfUpdateState, actions: SettingsActions, onDismiss: () -> Unit) {
    val first = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.app_title)) },
        text = {
            Column(Modifier.closeOnB(onDismiss), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.about_version, state.versionName), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(selfUpdateStatus(state), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("about-status"))
                if (state.onNightlyWhileStable) {
                    Text(stringResource(R.string.about_nightly_on_stable), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("about-nightly-on-stable"))
                }
                when (state.action) {
                    PrimaryAction.UPDATE -> AboutButton(
                        stringResource(R.string.about_update, state.latestVersion.orEmpty()),
                        actions::updateSelf,
                        "about-update",
                        Modifier.focusRequester(first),
                    )
                    PrimaryAction.CANCEL -> AboutButton(stringResource(R.string.action_cancel), actions::cancelSelfUpdate, "about-cancel", Modifier.focusRequester(first))
                    else -> Unit
                }
                val checkFirst = state.action != PrimaryAction.UPDATE && state.action != PrimaryAction.CANCEL
                // While checking, the button keeps focus but reads "Checking…" and ignores presses.
                AboutButton(
                    stringResource(if (state.checking) R.string.about_checking else R.string.about_check),
                    { if (!state.checking) actions.checkSelf() },
                    "about-check",
                    if (checkFirst) Modifier.focusRequester(first) else Modifier,
                )
                LaunchedEffect(Unit) { first.awaitFocus() }
            }
        },
        confirmButton = {},
        dismissButton = { CloseButton(onDismiss) },
        modifier = Modifier.testTag("about"),
    )
}

@Composable
private fun AboutButton(label: String, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.fillMaxWidth().dialogButton(onClick).testTag(tag)) {
        Text(label, modifier = Modifier.padding(vertical = 4.dp))
    }
}

@Composable
private fun SettingRow(label: String, value: String, onClick: () -> Unit, tag: String, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.fillMaxWidth().dialogButton(onClick).testTag(tag)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/**
 * Enter, replace or clear the GitHub token. What is typed is masked, and never shown afterwards.
 * A plain Dialog (not AlertDialog, whose intrinsic measuring doesn't suit a text field).
 */
@Composable
private fun TokenDialog(tokenSet: Boolean, onSave: (String?) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val field = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss) {
        // The dialog's own focus manager: read inside the Dialog, or it would move focus in the
        // screen behind it.
        val focusManager = LocalFocusManager.current
        // No autofill here: a password manager's popup takes key focus away from the dialog, and
        // the controller ends up driving the screen behind it.
        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            dialogView.rootView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            onDispose { }
        }
        Surface(shape = MaterialTheme.shapes.extraLarge, tonalElevation = 6.dp, modifier = Modifier.testTag("token-dialog")) {
            Column(
                Modifier.padding(24.dp).closeOnB(onDismiss),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.settings_token), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.settings_token_help), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    placeholder = { Text("github_pat_…") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) onSave(text) }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(field)
                        // The text field keeps D-pad down; move on to the buttons instead.
                        .onPreviewKeyEvent {
                            if (it.key != Key.DirectionDown) return@onPreviewKeyEvent false
                            if (it.type == KeyEventType.KeyDown) focusManager.moveFocus(FocusDirection.Down)
                            true
                        }
                        .testTag("token-field"),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    if (tokenSet) {
                        TextButton(onClick = { onSave(null) }, modifier = Modifier.dialogButton { onSave(null) }.testTag("token-clear")) {
                            Text(stringResource(R.string.settings_token_clear))
                        }
                    }
                    CloseButton(onDismiss)
                    TextButton(
                        onClick = { onSave(text) },
                        enabled = text.isNotBlank(),
                        modifier = Modifier.dialogButton { if (text.isNotBlank()) onSave(text) }.testTag("token-save"),
                    ) {
                        Text(stringResource(R.string.settings_token_save))
                    }
                }
            }
        }
        LaunchedEffect(Unit) { field.awaitFocus() }
    }
}

@Composable
private fun CloseButton(onClose: () -> Unit) {
    TextButton(onClick = onClose, modifier = Modifier.dialogButton(onClose).testTag("dialog-close")) {
        ButtonChip("B")
        Text(" " + stringResource(R.string.menu_close))
    }
}
