package io.github.poudigne.twinstall.dualscreen

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.poudigne.twinstall.ui.browse.DetailsController

/**
 * State shared by the top screen and the second display while details are shown on the second
 * display: what the bottom screen's details are scrolled/paged to, and whether details mode is on.
 * [scrollStepPx] is how far one D-pad press scrolls the bottom screen (about 60 % of its height).
 */
@Stable
class SecondScreen(val displayId: Int, val scrollStepPx: Float) {
    val details = DetailsController()
    var detailsMode by mutableStateOf(false)
}
