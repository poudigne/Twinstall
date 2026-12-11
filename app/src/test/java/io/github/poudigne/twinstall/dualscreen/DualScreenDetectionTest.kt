package io.github.poudigne.twinstall.dualscreen

import android.hardware.display.DisplayManager
import android.view.Display
import androidx.compose.ui.input.key.Key
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDisplayManager
import org.robolectric.shadows.ShadowLooper

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DualScreenDetectionTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val displayManager = context.getSystemService(DisplayManager::class.java)

    private fun allDisplays() = displayManager.displays.toList()

    @Test
    fun ignoresTheDefaultDisplay() {
        assertNull(pickPresentationDisplay(allDisplays()))
        val id = ShadowDisplayManager.addDisplay("w640dp-h480dp")
        val picked = pickPresentationDisplay(allDisplays())
        assertEquals(id, picked?.displayId)
        assertEquals(false, picked?.displayId == Display.DEFAULT_DISPLAY)
    }

    @Test
    fun flowEmitsWhenTheSecondDisplayIsAddedAndRemoved() = runTest(UnconfinedTestDispatcher()) {
        // Robolectric doesn't flag added displays as presentation displays, so pick from all of them.
        val values = mutableListOf<Int?>()
        val collector = launch {
            presentationDisplayFlow(displayManager) { pickPresentationDisplay(allDisplays()) }.collect { values += it?.displayId }
        }
        val id = ShadowDisplayManager.addDisplay("w640dp-h480dp")
        ShadowLooper.idleMainLooper()
        ShadowDisplayManager.removeDisplay(id)
        ShadowLooper.idleMainLooper()
        collector.cancel()
        assertEquals(listOf(null, id, null), values)
    }

    @Test
    fun detailsButtons() {
        assertEquals(DetailsButton.OPEN_HOMEPAGE, detailsButtonAction(Key.ButtonX))
        assertEquals(DetailsButton.PREVIOUS_SCREENSHOT, detailsButtonAction(Key.ButtonL2))
        assertEquals(DetailsButton.NEXT_SCREENSHOT, detailsButtonAction(Key.ButtonR2))
        // No details mode: the D-pad and A are never details controls.
        assertNull(detailsButtonAction(Key.DirectionDown))
        assertNull(detailsButtonAction(Key.ButtonA))
        assertNull(detailsButtonAction(Key.ButtonB))
        assertNull(detailsButtonAction(Key.ButtonL1))
    }
}
