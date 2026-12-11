package io.github.poudigne.twinstall.dualscreen

import androidx.compose.ui.input.key.Key

/** What a key does while details mode drives the second screen (dual-screen spec, "Details mode"). */
enum class DetailsAction { SCROLL_UP, SCROLL_DOWN, PREVIOUS_SCREENSHOT, NEXT_SCREENSHOT, OPEN_HOMEPAGE }

/**
 * Keys handled by details mode. B is not here: it arrives as Back and is handled by a
 * BackHandler. L1, R1 and Y are not here either: they leave details mode and do their usual action.
 */
fun detailsModeAction(key: Key): DetailsAction? = when (key) {
    Key.DirectionUp -> DetailsAction.SCROLL_UP
    Key.DirectionDown -> DetailsAction.SCROLL_DOWN
    Key.DirectionLeft -> DetailsAction.PREVIOUS_SCREENSHOT
    Key.DirectionRight -> DetailsAction.NEXT_SCREENSHOT
    Key.ButtonA, Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> DetailsAction.OPEN_HOMEPAGE
    else -> null
}
