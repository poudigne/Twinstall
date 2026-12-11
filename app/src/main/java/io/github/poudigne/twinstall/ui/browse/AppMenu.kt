package io.github.poudigne.twinstall.ui.browse

import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.install.dialogButton

/** Android's uninstall request for [packageName]: it shows its own confirmation (app-menu spec, "Uninstall"). */
fun uninstallIntent(packageName: String): Intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))

/** An action of the "More options" menu (app-menu spec). Later actions (e.g. switching channel) go here. */
enum class MenuAction(@param:StringRes val label: Int) {
    UNINSTALL(R.string.menu_uninstall),
}

/** The menu's actions for [app]: Uninstall when it is installed. Empty means Select does nothing. */
fun menuActions(app: CatalogApp, state: BrowseUiState): List<MenuAction> = buildList {
    if (app.packageName in state.installed) add(MenuAction.UNINSTALL)
}

/**
 * Which app's menu is open. Shared by the top screen and the second display, so a tap on "More"
 * in the bottom screen's details opens the menu on the top screen, where the controller is.
 */
@Stable
class AppMenuState {
    var openFor by mutableStateOf<String?>(null)
}

/**
 * The "More options" menu (app-menu spec): one row per action, the first focused. D-pad and A
 * choose; B (or a tap outside) closes it without doing anything.
 */
@Composable
fun AppMenuDialog(app: CatalogApp, actions: List<MenuAction>, onChoose: (MenuAction) -> Unit, onDismiss: () -> Unit) {
    val firstFocus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.name) },
        text = {
            // Gamepad B closes the menu even if the system doesn't turn it into Back.
            Column(
                Modifier.onPreviewKeyEvent {
                    if (it.key != Key.ButtonB) return@onPreviewKeyEvent false
                    if (it.type == KeyEventType.KeyUp) onDismiss()
                    true
                },
            ) {
                actions.forEachIndexed { index, action ->
                    TextButton(
                        onClick = { onChoose(action) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (index == 0) Modifier.focusRequester(firstFocus) else Modifier)
                            .dialogButton { onChoose(action) }
                            .testTag("menu-${action.name.lowercase()}"),
                    ) {
                        Text(stringResource(action.label), modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
                LaunchedEffect(Unit) { firstFocus.awaitFocus() }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.dialogButton(onDismiss).testTag("menu-close")) {
                ButtonChip("B")
                Text(" " + stringResource(R.string.menu_close))
            }
        },
        modifier = Modifier.testTag("app-menu"),
    )
}
