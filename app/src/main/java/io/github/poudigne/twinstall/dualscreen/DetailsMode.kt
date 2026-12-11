package io.github.poudigne.twinstall.dualscreen

import androidx.compose.ui.input.key.Key

/**
 * Buttons that act on the shown details without moving grid focus, in every layout
 * (dual-screen spec, "Details controls"). The right stick scrolls; see RightStick.kt.
 */
enum class DetailsButton { OPEN_HOMEPAGE, PREVIOUS_SCREENSHOT, NEXT_SCREENSHOT }

/**
 * X opens the homepage, L2/R2 page screenshots. X must always be consumed by the caller: the
 * Duo turns an unhandled BUTTON_X into KEYCODE_DEL, which would delete text in the search field.
 */
fun detailsButtonAction(key: Key): DetailsButton? = when (key) {
    Key.ButtonX -> DetailsButton.OPEN_HOMEPAGE
    Key.ButtonL2 -> DetailsButton.PREVIOUS_SCREENSHOT
    Key.ButtonR2 -> DetailsButton.NEXT_SCREENSHOT
    else -> null
}
