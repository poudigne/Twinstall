package io.github.poudigne.twinstall.dualscreen

import androidx.compose.runtime.Stable
import io.github.poudigne.twinstall.ui.browse.DetailsController

/**
 * State shared by the top screen and the second display while details are shown on the second
 * display: what the bottom screen's details are scrolled and paged to. Kept across stop/start for
 * the same display, so coming back (e.g. from the browser) lands where the user left off.
 */
@Stable
class SecondScreen(val displayId: Int) {
    val details = DetailsController()
}
