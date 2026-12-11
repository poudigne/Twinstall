package io.github.poudigne.twinstall.ui.browse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RightStickTest {
    @Test
    fun deadZoneIsStill() {
        assertEquals(0f, stickScrollFactor(0f), 0f)
        assertEquals(0f, stickScrollFactor(0.15f), 0f)
        assertEquals(0f, stickScrollFactor(-0.2f), 0f)
    }

    @Test
    fun fullTiltIsFullSpeedBothWays() {
        assertEquals(1f, stickScrollFactor(1f), 0.0001f)
        assertEquals(-1f, stickScrollFactor(-1f), 0.0001f)
        assertEquals(1f, stickScrollFactor(1.3f), 0.0001f) // clamped
    }

    @Test
    fun smallTiltsScrollSlowly() {
        val half = stickScrollFactor(0.6f) // halfway between dead zone and full tilt
        assertEquals(0.25f, half, 0.0001f) // quadratic
        assertTrue(stickScrollFactor(0.3f) < stickScrollFactor(0.6f))
    }
}
