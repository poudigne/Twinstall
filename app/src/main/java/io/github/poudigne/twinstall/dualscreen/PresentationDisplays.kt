package io.github.poudigne.twinstall.dualscreen

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.view.Display
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * The display Twinstall shows details on: the first valid presentation display other than the
 * default one (on the Retroid Pocket Duo, the bottom screen, display 2). Null when there is none.
 */
fun pickPresentationDisplay(displays: List<Display>): Display? =
    displays.firstOrNull { it.displayId != Display.DEFAULT_DISPLAY && it.isValid }

/** Emits the presentation display now and whenever displays are added, removed or changed. */
fun presentationDisplay(context: Context): Flow<Display?> {
    val displayManager = context.getSystemService(DisplayManager::class.java)
    return presentationDisplayFlow(displayManager) {
        pickPresentationDisplay(displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).toList())
    }
}

/** Re-runs [pick] on every display event. Separate so tests can choose how displays are listed. */
internal fun presentationDisplayFlow(displayManager: DisplayManager, pick: () -> Display?): Flow<Display?> = callbackFlow {
    val listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            trySend(pick())
        }

        override fun onDisplayRemoved(displayId: Int) {
            trySend(pick())
        }

        override fun onDisplayChanged(displayId: Int) {
            trySend(pick())
        }
    }
    displayManager.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
    trySend(pick())
    awaitClose { displayManager.unregisterDisplayListener(listener) }
}.distinctUntilChanged { old, new -> old?.displayId == new?.displayId }
