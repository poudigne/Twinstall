package io.github.poudigne.twinstall.ui.browse

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.apps.PrimaryAction
import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.install.InstallFailure

/** The label of A (and of the details' action button) for [action]. */
@StringRes
fun actionLabel(action: PrimaryAction): Int = when (action) {
    PrimaryAction.INSTALL, PrimaryAction.UNAVAILABLE -> R.string.action_install
    PrimaryAction.UPDATE -> R.string.action_update
    PrimaryAction.OPEN -> R.string.action_open
    PrimaryAction.CANCEL -> R.string.action_cancel
    PrimaryAction.BUSY -> R.string.action_installing
    PrimaryAction.GET_FROM_PAGE -> R.string.action_get
}

/** Whether A does anything for [action]. */
val PrimaryAction.runnable: Boolean
    get() = this != PrimaryAction.UNAVAILABLE && this != PrimaryAction.BUSY

/** "Queued", "Downloading… 42 %", "Installing…" or the failure, for the card and the details. */
@Composable
fun downloadStateText(state: DownloadState): String = when (state) {
    DownloadState.Queued -> stringResource(R.string.download_queued)
    is DownloadState.Downloading ->
        state.percent?.let { stringResource(R.string.download_percent, it) } ?: stringResource(R.string.download_running)
    DownloadState.Installing -> stringResource(R.string.action_installing)
    is DownloadState.Failed -> stringResource(installFailureMessage(state.reason))
}

/** The plain-words explanation of an install failure (app-install spec). */
@StringRes
fun installFailureMessage(reason: InstallFailure): Int = when (reason) {
    InstallFailure.CONFLICT -> R.string.install_failed_conflict
    InstallFailure.INCOMPATIBLE -> R.string.install_failed_incompatible
    InstallFailure.STORAGE -> R.string.install_failed_storage
    InstallFailure.DOWNLOAD -> R.string.install_failed_download
    InstallFailure.VERIFICATION -> R.string.install_failed_verification
    InstallFailure.ABORTED -> R.string.install_failed_aborted
    InstallFailure.OTHER -> R.string.install_failed_other
}

/**
 * The details' action: a button with the same label as A (for touch; the controller uses A, so it
 * never takes focus), and the download progress or last failure under it.
 */
@Composable
fun ActionRow(
    appId: String,
    action: PrimaryAction,
    download: DownloadState?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    onMore: (() -> Unit)? = null,
    /** A download page's host: the button then reads "Get it on <host>" (app-install spec). */
    pageHost: String? = null,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val buttonModifier = Modifier.testTag("action-$appId").focusProperties { canFocus = false }
            if (action == PrimaryAction.CANCEL) {
                OutlinedButton(onClick = onAction, modifier = buttonModifier) { Text(stringResource(actionLabel(action))) }
            } else {
                val label = if (action == PrimaryAction.GET_FROM_PAGE && pageHost != null) {
                    stringResource(R.string.action_get_on, pageHost)
                } else {
                    stringResource(actionLabel(action))
                }
                Button(onClick = onAction, enabled = action.runnable, modifier = buttonModifier) { Text(label) }
            }
            // "More" opens the Select menu (for touch; the controller uses Select).
            if (onMore != null) {
                OutlinedButton(onClick = onMore, modifier = Modifier.testTag("more-$appId").focusProperties { canFocus = false }) {
                    Text(stringResource(R.string.legend_more))
                }
            }
            // While installing, the (disabled) button already says so.
            if (download == DownloadState.Queued || download is DownloadState.Downloading) {
                Text(downloadStateText(download), style = MaterialTheme.typography.bodyMedium)
            }
        }
        when (download) {
            is DownloadState.Downloading -> {
                val percent = download.percent
                if (percent != null) {
                    LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth().testTag("progress-$appId"))
                } else {
                    LinearProgressIndicator(Modifier.fillMaxWidth().testTag("progress-$appId"))
                }
            }
            DownloadState.Installing -> LinearProgressIndicator(Modifier.fillMaxWidth().testTag("progress-$appId"))
            is DownloadState.Failed -> Text(
                downloadStateText(download),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("failure-$appId"),
            )
            else -> Unit
        }
    }
}
