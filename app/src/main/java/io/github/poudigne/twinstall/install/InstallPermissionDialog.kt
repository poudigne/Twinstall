package io.github.poudigne.twinstall.install

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.ui.browse.ButtonChip
import io.github.poudigne.twinstall.ui.browse.awaitFocus

/**
 * Why Twinstall needs "install unknown apps", before opening that setting (app-install spec,
 * "Install through Android's installer"). A opens the setting (its button has focus), B cancels.
 */
@Composable
fun InstallPermissionDialog(appName: String, onOpenSettings: () -> Unit, onDismiss: () -> Unit) {
    val confirmFocus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.install_permission_title)) },
        text = { Text(stringResource(R.string.install_permission_text, appName)) },
        confirmButton = {
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier.focusRequester(confirmFocus).dialogButton(onOpenSettings).testTag("permission-open"),
            ) {
                ButtonChip("A")
                Text(" " + stringResource(R.string.install_permission_open))
            }
            LaunchedEffect(Unit) { confirmFocus.awaitFocus() }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.dialogButton(onDismiss).testTag("permission-cancel")) {
                ButtonChip("B")
                Text(" " + stringResource(R.string.install_permission_cancel))
            }
        },
        modifier = Modifier.testTag("permission-dialog"),
    )
}

/**
 * Focusable even in touch mode (the controller needs focus from the start), and gamepad A clicks:
 * `clickable` doesn't map it on every device.
 */
internal fun Modifier.dialogButton(onClick: () -> Unit): Modifier = this
    .focusProperties { canFocus = true }
    .onPreviewKeyEvent {
        if (it.key != Key.ButtonA) return@onPreviewKeyEvent false
        if (it.type == KeyEventType.KeyUp) onClick()
        true
    }
