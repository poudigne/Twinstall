package io.github.poudigne.twinstall.ui.browse

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.poudigne.twinstall.R

/** One control in a legend: the buttons to press and what they do. */
data class LegendItem(val buttons: List<String>, val label: String, val enabled: Boolean = true)

/**
 * A row of button chips with labels. Every legend in the app uses this, in one style that never
 * changes between states (catalog-browsing spec, "Controller-only operation").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControlsLegend(items: List<LegendItem>, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .alpha(if (item.enabled) 1f else 0.38f)
                    .testTag("legend-${item.buttons.joinToString("-")}"),
            ) {
                item.buttons.forEach { ButtonChip(it) }
                Text(item.label, style = legendTextStyle(), color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
private fun legendTextStyle() = MaterialTheme.typography.labelMedium

/** A controller button drawn as a small outlined chip, e.g. "L1" or "X". */
@Composable
fun ButtonChip(button: String, modifier: Modifier = Modifier) {
    Text(
        button,
        style = legendTextStyle(),
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f), RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/**
 * The details controls, pinned under the details wherever they are shown (bottom screen, side
 * pane, full-screen page). [screenshotsEnabled] dims the screenshot chips when there is nothing
 * to page; [showBack] is for the full-screen page.
 */
@Composable
fun DetailsControlsFooter(screenshotsEnabled: Boolean, showBack: Boolean, modifier: Modifier = Modifier) {
    val items = buildList {
        add(LegendItem(listOf("RS"), stringResource(R.string.legend_scroll)))
        add(LegendItem(listOf("L2", "R2"), stringResource(R.string.legend_screenshots), enabled = screenshotsEnabled))
        add(LegendItem(listOf("X"), stringResource(R.string.legend_homepage)))
        if (showBack) add(LegendItem(listOf("B"), stringResource(R.string.legend_back)))
    }
    Column(modifier.fillMaxWidth().testTag("details-footer")) {
        HorizontalDivider()
        ControlsLegend(items, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
    }
}
