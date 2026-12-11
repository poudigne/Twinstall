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
    fun detailsModeKeys() {
        assertEquals(DetailsAction.SCROLL_UP, detailsModeAction(Key.DirectionUp))
        assertEquals(DetailsAction.SCROLL_DOWN, detailsModeAction(Key.DirectionDown))
        assertEquals(DetailsAction.PREVIOUS_SCREENSHOT, detailsModeAction(Key.DirectionLeft))
        assertEquals(DetailsAction.NEXT_SCREENSHOT, detailsModeAction(Key.DirectionRight))
        assertEquals(DetailsAction.OPEN_HOMEPAGE, detailsModeAction(Key.ButtonA))
        assertEquals(DetailsAction.OPEN_HOMEPAGE, detailsModeAction(Key.DirectionCenter))
        assertNull(detailsModeAction(Key.ButtonB))
        assertNull(detailsModeAction(Key.ButtonL1))
        assertNull(detailsModeAction(Key.ButtonY))
    }
}
