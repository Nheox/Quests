package cl.nheox.quests.platform

import cl.nheox.quests.Os
import java.awt.Desktop
import java.awt.desktop.AppReopenedListener
import java.awt.desktop.QuitResponse
import javax.swing.JRootPane

/**
 * Where Quests behaves like a Mac app rather than a Java program running on
 * one: the name in the menu bar, a window that reaches up to its own top edge,
 * the Dock icon that brings the window back, and the About, Settings and Quit
 * items of the application menu.
 *
 * Everything here is asked of `java.awt.Desktop` only when it says it supports
 * it, so on Linux, where none of these exist, every call does nothing and
 * nothing needs an `if (mac)` around it.
 */
public object MacIntegration {
    /**
     * What the application menu and the Dock ask for. AWT promises no
     * particular thread for these, so each should only record the request.
     */
    public class Handlers(
        public val quit: () -> Unit,
        public val reopen: (() -> Unit)? = null,
        public val about: (() -> Unit)? = null,
        public val settings: (() -> Unit)? = null,
    )

    /** The height of a Mac window's title bar, in points. */
    public const val TITLE_BAR: Int = 28

    @Volatile
    private var pendingQuit: QuitResponse? = null

    private val desktop: Desktop? by lazy { runCatching { if (Desktop.isDesktopSupported()) Desktop.getDesktop() else null }.getOrNull() }

    /**
     * Process-wide properties AWT reads once, when it first starts.
     *
     * Must run before anything touches AWT — a window, the toolkit, the
     * clipboard — or macOS has already named the app after its main class and
     * fixed the title bars to the light appearance. Setting a system property
     * loads nothing, so this is safe as the first line of `main`.
     */
    public fun configureProcess() {
        System.setProperty("apple.awt.application.name", APP_NAME)
        System.setProperty("apple.awt.application.appearance", "system")
        // Swing's menus go to the top of the screen, where a Mac has them.
        System.setProperty("apple.laf.useScreenMenuBar", "true")
        // Menu-bar icons are template images on macOS: drawn from alpha alone
        // and recoloured by the system — white on a dark bar, black on a light
        // one, dimmed when inactive. Without this, AWT shows the tray mark as
        // a fixed-colour picture, the odd one out among every other app's.
        System.setProperty("apple.awt.enableTemplateImages", "true")
    }

    /**
     * Connects the Dock and the application menu.
     *
     * Returns true when a Dock click will now reopen the window. That is the
     * fact the close button depends on: hiding a window is only safe when
     * something can bring it back.
     */
    public fun install(handlers: Handlers): Boolean {
        val reopens = handlers.reopen?.let { reopen ->
            onDesktop(Desktop.Action.APP_EVENT_REOPENED) { addAppEventListener(AppReopenedListener { reopen() }) }
        } ?: false
        handlers.about?.let { about -> onDesktop(Desktop.Action.APP_ABOUT) { setAboutHandler { about() } } }
        handlers.settings?.let { settings -> onDesktop(Desktop.Action.APP_PREFERENCES) { setPreferencesHandler { settings() } } }
        // Cmd-Q, the Dock's Quit and logging out all arrive here. The answer to
        // macOS is held back until the windows have closed properly — see
        // [finishQuit] — rather than given now: agreeing at once exits the JVM
        // under the UI's feet, and refusing tells a logging-out Mac that
        // Quests cancelled the logout.
        onDesktop(Desktop.Action.APP_QUIT_HANDLER) {
            setQuitHandler { _, response ->
                pendingQuit = response
                handlers.quit()
            }
        }
        return reopens
    }

    /**
     * Answers a quit that macOS asked for, once the application has wound down.
     * Agreeing ends the process, so this does not return in that case; with no
     * quit pending it does nothing.
     */
    public fun finishQuit() {
        pendingQuit?.let { response ->
            pendingQuit = null
            response.performQuit()
        }
    }

    /**
     * Lets the app draw all the way up to the window's top edge, behind the
     * three buttons, as Mac apps with a sidebar do. The top [TITLE_BAR] points
     * still belong to the title bar: they move the window, so nothing to click
     * on may be there.
     */
    public fun drawBehindTitleBar(window: JRootPane) {
        if (!Os.isMac) return
        window.putClientProperty("apple.awt.fullWindowContent", true)
        window.putClientProperty("apple.awt.transparentTitleBar", true)
        window.putClientProperty("apple.awt.windowTitleVisible", false)
    }

    /**
     * Makes Quests the app that has the keyboard. Bringing a window to the
     * front does not do that on a Mac while another app is in use, and a box
     * to type in that does not hear the typing is worse than none.
     */
    public fun takeKeyboard() {
        onDesktop(Desktop.Action.APP_REQUEST_FOREGROUND) { requestForeground(false) }
    }

    /** Runs [use] where the system has [action], and says whether it did. */
    internal fun onDesktop(action: Desktop.Action, use: Desktop.() -> Unit): Boolean = runCatching {
        val desktop = desktop?.takeIf { it.isSupported(action) } ?: return false
        desktop.use()
        true
    }.getOrDefault(false)

    private const val APP_NAME: String = "Quests"
}
