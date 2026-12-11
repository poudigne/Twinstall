package io.github.poudigne.twinstall.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme

/**
 * Launch screen. One element takes focus on launch so the app is usable with a
 * controller alone, and the focused element gets a thick border so focus is always
 * visible. B / Back is left to the system, which finishes the activity.
 */
@Composable
fun HomeScreen(versionName: String?, modifier: Modifier = Modifier) {
    val focusRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Twinstall", style = MaterialTheme.typography.displayMedium)
            Text(
                versionLabel(versionName),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            )
            Spacer(Modifier.height(32.dp))
            OutlinedButton(
                onClick = { /* The catalog arrives in the catalog-browsing-ui milestone. */ },
                border = BorderStroke(
                    width = if (focused) 3.dp else 1.dp,
                    color = if (focused) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .focusRequester(focusRequester)
                    .onFocusChanged { focused = it.isFocused },
            ) {
                Text(stringResource(R.string.home_catalog_placeholder))
            }
        }
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
}

@Preview(widthDp = 640, heightDp = 480)
@Composable
private fun HomeScreenPreview() {
    TwinstallTheme { HomeScreen(versionName = "0.1.0") }
}
