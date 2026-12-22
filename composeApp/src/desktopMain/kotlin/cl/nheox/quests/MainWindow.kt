package cl.nheox.quests

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import cl.nheox.quests.platform.MacIntegration
import cl.nheox.quests.platform.WindowBounds
import cl.nheox.quests.platform.WindowMemory
import cl.nheox.quests.ui.AppActions
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.QuestsApp
import cl.nheox.quests.ui.WindowChrome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.jetbrains.skiko.SkiaLayer
import java.awt.Container
import java.awt.Dimension
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import kotlin.coroutines.resume

@Composable
internal fun MainWindow(
    app: AppState,
    actions: AppActions,
    shell: Shell,
    frame: MainFrame,
    title: String,
    icon: Painter?,
    dark: Boolean,
    onClose: () -> Unit,
) {
    Window(
        onCloseRequest = onClose,
        // Hidden, not removed: the window keeps its size, place and scroll
        // position for when the Dock or the tray brings it back.
        visible = shell.mainVisible,
        title = title,
        icon = icon,
        state = frame.state,
    ) {
        DisposableEffect(window) {
            frame.window = window
            onDispose { frame.window = null }
        }
        LaunchedEffect(window) {
            MacIntegration.drawBehindTitleBar(window.rootPane)
            // Only once it is open. AWT grows a window to its new minimum from
            // the size it heard of last, and before then that can be the size
            // it was created with: it would open that small and stay so.
            window.awaitOpen()
            window.minimumSize = Dimension(WindowMemory.MIN_WIDTH, WindowMemory.MIN_HEIGHT)
        }
        // To the front, without asking for the focus: that would put the
        // keyboard on the frame, and the app inside it would hear nothing.
        LaunchedEffect(shell.raises) {
            if (shell.raises > 0 && shell.mainVisible) {
                frame.state.isMinimized = false
                window.toFront()
                MacIntegration.takeKeyboard()
            }
        }
        // In full screen a Mac puts the title bar away.
        val titleBar = if (Os.isMac && !frame.isFullScreen) MacIntegration.TITLE_BAR.dp else 0.dp
        QuestsApp(app, actions, darkTheme = dark, chrome = remember(titleBar) { WindowChrome(titleBar) })
    }
}

/** Returns when the window is on screen for the first time, which one that starts hidden may only be much later. */
private suspend fun ComposeWindow.awaitOpen() {
    if (isShowing) return
    suspendCancellableCoroutine { waiting ->
        val listener = object : WindowAdapter() {
            override fun windowOpened(event: WindowEvent) {
                removeWindowListener(this)
                waiting.resume(Unit)
            }
        }
        addWindowListener(listener)
        waiting.invokeOnCancellation { removeWindowListener(listener) }
    }
}

/** Where the main window is, and what the menus can do with it as a whole. */
internal class MainFrame(val state: WindowState) {
    /** The window itself, while there is one. */
    var window: ComposeWindow? = null

    val isFullScreen: Boolean get() = state.placement == WindowPlacement.Fullscreen

    fun minimise() {
        state.isMinimized = true
    }

    fun toggleZoom() {
        state.placement = if (state.placement == WindowPlacement.Maximized) WindowPlacement.Floating else WindowPlacement.Maximized
    }

    /** Not through [state], which on the way out also takes back the zoom: a window that filled the screen would return smaller. */
    fun toggleFullScreen() {
        val layer = window?.let(::layerIn) ?: return
        layer.fullscreen = !layer.fullscreen
    }

    /** Null while it is not a window with a size of its own: minimised, zoomed or in full screen. */
    fun bounds(): WindowBounds? {
        val at = state.position
        val size = state.size
        if (state.isMinimized || state.placement != WindowPlacement.Floating || at !is WindowPosition.Absolute || !size.isSpecified) return null
        return WindowBounds(at.x.value.toInt(), at.y.value.toInt(), size.width.value.toInt(), size.height.value.toInt())
    }

    /** What the window draws on. */
    private fun layerIn(container: Container): SkiaLayer? =
        container.components.firstNotNullOfOrNull { it as? SkiaLayer ?: (it as? Container)?.let(::layerIn) }
}

/** The main window's frame, where it was left last time or, on the very first launch, over the whole usable screen (§7.4). */
@Composable
internal fun rememberMainFrame(): MainFrame {
    val frame = remember {
        MainFrame(
            when (val bounds = WindowMemory.load() ?: WindowMemory.filledScreen()) {
                null -> WindowState(size = DpSize(1280.dp, 820.dp))
                else -> WindowState(
                    position = WindowPosition(bounds.x.dp, bounds.y.dp),
                    size = DpSize(bounds.width.dp, bounds.height.dp),
                )
            },
        )
    }
    LaunchedEffect(frame) {
        // Once it has stopped moving, and off the windows' thread.
        snapshotFlow { frame.bounds() }.filterNotNull().collectLatest { bounds ->
            delay(600)
            withContext(Dispatchers.IO) { WindowMemory.save(bounds) }
        }
    }
    return frame
}
