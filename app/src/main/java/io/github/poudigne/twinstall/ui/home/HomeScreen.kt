package io.github.poudigne.twinstall.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Launch screen. One element takes focus on launch so the app is usable with a
 * controller alone, and the focused element gets a thick border so focus is always
 * visible. B / Back is left to the system, which finishes the activity.
 */
@Composable
fun HomeScreen(versionName: String?, catalogStatus: CatalogStatusLine, modifier: Modifier = Modifier) {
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
            // Plain text, not focusable: D-pad focus stays on the button below.
            Text(
                catalogStatusText(catalogStatus),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(24.dp))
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

@Composable
private fun catalogStatusText(status: CatalogStatusLine): String {
    if (status.kind == CatalogStatusLine.Kind.LOADING && status.date == null) {
        return stringResource(R.string.catalog_status_loading)
    }
    if (status.kind == CatalogStatusLine.Kind.UNAVAILABLE) return stringResource(R.string.catalog_status_unavailable)
    val count = pluralStringResource(R.plurals.catalog_app_count, status.appCount, status.appCount)
    val date = status.date?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)).orEmpty()
    val res = when (status.kind) {
        CatalogStatusLine.Kind.OFFLINE_SAVED -> R.string.catalog_status_offline_saved
        CatalogStatusLine.Kind.OFFLINE_BUNDLED -> R.string.catalog_status_offline_bundled
        CatalogStatusLine.Kind.UPDATE_FAILED -> R.string.catalog_status_update_failed
        CatalogStatusLine.Kind.NEEDS_APP_UPDATE -> R.string.catalog_status_needs_app_update
        // LOADING with a local copy shows that copy as current until the refresh answers.
        else -> R.string.catalog_status_live
    }
    return stringResource(res, count, date)
}

@Preview(widthDp = 640, heightDp = 480)
@Composable
private fun HomeScreenPreview() {
    TwinstallTheme {
        HomeScreen(
            versionName = "0.1.0",
            catalogStatus = CatalogStatusLine(CatalogStatusLine.Kind.LIVE, 11, LocalDate.of(2026, 12, 11)),
        )
    }
}
