package cl.nheox.quests

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.TrayState
import androidx.compose.ui.window.isTraySupported
import androidx.compose.ui.window.rememberTrayState
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.i18n.Translations
import cl.nheox.quests.platform.MacMenuBar
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppActions
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Commands
import cl.nheox.quests.ui.theme.QuestsTheme
import java.time.LocalDate

/** Everything on screen for an opened data folder: the main window, quick capture, the menu bar and the tray. */
@Composable
internal fun ApplicationScope.AppWindows(
    session: Session,
    shell: Shell,
    icon: Painter?,
    dark: Boolean,
    dockReopens: Boolean,
    onLaunch: (AppState, Strings) -> Unit,
) {
    val state by session.store.state.collectAsState()
    val text = remember(state.settings.language) { Translations.of(state.settings.language) }
    val app = remember { AppState(session.store, session.clock) }
    val tray = rememberTrayState()

    // A headless session, a stripped desktop or a sandbox without a status
    // area has no tray. Hiding the window there would leave the app running
    // with no way to get it back, so something has to be able to restore it —
    // the tray, or on a Mac the Dock — before the close button may mean
    // "hide". Where it may, reminders keep coming with the window out of the
    // way (§7.4).
    val inTray = isTraySupported && state.settings.trayEnabled
    val close = { if (inTray || dockReopens) shell.hideMain() else exitApplication() }

    val notifies by rememberUpdatedState(inTray)
    LaunchedEffect(Unit) {
        session.start(onReminder = { quest ->
            val details = text.whenAndHowLong(quest, app.today)
            // The system only takes notifications from what is in the tray.
            // Without one, the window is the only place left to say it.
            if (notifies) {
                tray.sendNotification(Notification(quest.title, details, Notification.Type.Info))
            } else {
                app.notify(listOf(quest.title, details).filter { it.isNotEmpty() }.joinToString(" · "))
            }
        })
        onLaunch(app, text)
        if (Rehearsal.isOn) Rehearsal.run(app, shell)
    }
    LaunchedEffect(shell.route) {
        shell.route?.let(app::go)
        shell.route = null
    }

    val frame = rememberMainFrame()
    val scope = rememberCoroutineScope()
    val computer = remember(text) { DesktopActions(session, app, text, scope) }
    val actions = remember(computer, shell.mainVisible, inTray) {
        computer.with(
            openCapture = shell::showCapture,
            closeWindow = close.takeIf { shell.mainVisible },
            toggleFullScreen = frame::toggleFullScreen.takeIf { shell.mainVisible },
            isFullScreen = { frame.isFullScreen },
            // A Mac has these in its Window menu, and Quit in the menu with the app's name.
            minimise = frame::minimise.takeIf { Os.isMac },
            zoom = frame::toggleZoom.takeIf { Os.isMac },
            quit = shell::quit.takeUnless { Os.isMac },
        )
    }

    if (Os.isMac) ScreenMenuBar(app, actions, text, shell)
    MainWindow(app, actions, shell, frame, text.appName, icon, dark, onClose = close)
    if (shell.captureVisible) {
        QuickCaptureWindow(shell, icon, text.actionQuickCapture) {
            QuestsTheme(dark = dark, strings = text, clock = session.clock) {
                QuickCaptureContent(
                    session.store,
                    today = app.today,
                    onDismiss = {
                        shell.hideCapture()
                        // Started only to capture, there is no other window. Left
                        // running it would be out of sight and hold the lock.
                        if (!shell.mainVisible && shell.onlyCapturing) exitApplication()
                    },
                )
            }
        }
    }
    if (inTray) AppTray(app, state, text, shell, tray)
}

/** "Today 15:00 · 45 min": what a reminder says under the name of the quest. */
private fun Strings.whenAndHowLong(quest: Quest, today: LocalDate): String =
    listOfNotNull(quest.dueDate?.let { dayAndTime(it, quest.dueTime, today) }, quest.estimatedMinutes?.let(::durationShort)).joinToString(" · ")

/** The menu bar at the top of a Mac's screen. It is there before the window is, or macOS would only notice it at the next change of window. */
@Composable
private fun ScreenMenuBar(app: AppState, actions: AppActions, text: Strings, shell: Shell) {
    val current by rememberUpdatedState(actions)
    DisposableEffect(text) {
        MacMenuBar(
            text = text,
            commands = { Commands(app, app.store.state.value, current, text) },
            typing = { app.typing },
            choose = { command ->
                val closed = !shell.mainVisible
                command.run()
                // Chosen while no window was open: show the one it happened in.
                if (closed && !shell.captureVisible) shell.showMain()
            },
        ).install()
        onDispose {}
    }
}

@Composable
private fun ApplicationScope.AppTray(app: AppState, state: QuestsState, text: Strings, shell: Shell, tray: TrayState) {
    Tray(
        icon = remember { BitmapPainter(bundledImage("icons/quests-tray-44.png"), filterQuality = FilterQuality.High) },
        state = tray,
        tooltip = "${text.appName} — ${text.countOpen(state.openQuests.size)}",
        onAction = shell::showMain,
        menu = { TrayMenu(app, state, text, shell) },
    )
}
