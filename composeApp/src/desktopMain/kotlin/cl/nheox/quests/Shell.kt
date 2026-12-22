package cl.nheox.quests

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cl.nheox.quests.ui.Route

/**
 * What sits above any one window: which windows are wanted, and what was asked
 * of the app from outside it — by a second launch, the Dock, the menu bar.
 *
 * Those arrive on other threads and outside composition, so they land here for
 * the windows to act on, instead of each caller needing a window to talk to.
 * On first run there is no main window yet.
 */
internal class Shell(
    /** Started by the capture key alone, and to go again once that is done unless the main window is opened. */
    val onlyCapturing: Boolean,
) {
    var mainVisible: Boolean by mutableStateOf(!onlyCapturing)
        private set
    var captureVisible: Boolean by mutableStateOf(onlyCapturing)
        private set

    /** Counts requests to see the main window; each one brings it to the front once. */
    var raises: Int by mutableIntStateOf(0)
        private set

    /** Counts requests to capture something, for the same reason. During first run they raise its window instead. */
    var captures: Int by mutableIntStateOf(0)
        private set

    /** A screen asked for from outside, until the main window has gone to it. */
    var route: Route? by mutableStateOf(null)

    var quitRequested: Boolean by mutableStateOf(false)
        private set

    fun showMain() {
        mainVisible = true
        raises++
    }

    fun showMain(at: Route) {
        route = at
        showMain()
    }

    fun hideMain() {
        mainVisible = false
    }

    fun showCapture() {
        captureVisible = true
        captures++
    }

    fun hideCapture() {
        captureVisible = false
    }

    fun quit() {
        quitRequested = true
    }
}
