package io.github.poudigne.twinstall.ui.browse

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.sign

/**
 * The right stick's vertical deflection, -1 (up) to 1 (down). Compose gets no joystick events,
 * so MainActivity feeds this from `AXIS_RZ` (the Duo's right stick vertical axis, checked on the
 * device) and the browser scrolls the details from it every frame.
 */
@Stable
class RightStickState {
    var vertical by mutableFloatStateOf(0f)
}

/** Deflection below which the stick counts as centered. */
const val STICK_DEAD_ZONE = 0.2f

/**
 * Scroll speed factor for a stick deflection: 0 inside the dead zone, then quadratic up to ±1, so
 * small tilts scroll slowly for reading and full tilt scrolls fast.
 */
fun stickScrollFactor(deflection: Float, deadZone: Float = STICK_DEAD_ZONE): Float {
    val magnitude = abs(deflection).coerceAtMost(1f)
    if (magnitude <= deadZone) return 0f
    val normalized = (magnitude - deadZone) / (1f - deadZone)
    return sign(deflection) * normalized * normalized
}
