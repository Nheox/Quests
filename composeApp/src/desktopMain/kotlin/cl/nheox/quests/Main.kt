package cl.nheox.quests

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.application
import cl.nheox.quests.domain.ThemeMode
import cl.nheox.quests.events.DeviceIdentity
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.platform.AppPaths
import cl.nheox.quests.platform.DataFolder
import cl.nheox.quests.platform.FolderSwitch
import cl.nheox.quests.platform.LaunchPlan
import cl.nheox.quests.platform.MacInstall
import cl.nheox.quests.platform.MacIntegration
import cl.nheox.quests.platform.SingleInstance
import cl.nheox.quests.platform.SwitchOutcome
import cl.nheox.quests.ui.Route
import java.io.InputStream
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import javax.imageio.ImageIO
import kotlin.system.exitProcess

/**
 * The command line.
 *
 * Tiny on purpose. `--capture` is the one that matters: it is what a key
 * outside the app runs, and it is handed to the running app rather than
 * starting a second one (§8.6).
 */
private object Cli {
    const val CAPTURE = "--capture"
    const val VERSION = "--version"
    val HELP = setOf("--help", "-h")

    fun usage(folder: Path?): String = """
        Quests ${BuildInfo.VERSION}, a local-first gamified planner.

          quests              Open the main window.
          quests --capture    Open the quick-capture field. Bind this to a key
                              in your desktop environment's keyboard settings.
          quests --show       Bring the running window to the front.
          quests --version    Print the version and exit.
          quests --help       Print this and exit.

        ${folder?.let { "Your data lives in ${AppPaths.display(it)} as plain JSONL." } ?: "The first launch asks where your data should live."}
        Sync that folder with whatever you already use; Quests never touches
        the network.
    """.trimIndent()
}

public fun main(args: Array<String>) {
    // AWT reads these once, as it starts; nothing above this line may touch it.
    MacIntegration.configureProcess()

    if (Cli.VERSION in args) {
        println(BuildInfo.VERSION)
        return
    }
    if (args.any { it in Cli.HELP }) {
        println(Cli.usage(AppPaths.storedVault()))
        return
    }

    // From the disk image there is one thing to do, whatever was asked for.
    if (Os.isMac) MacInstall.source(AppPaths.launcher())?.let(::runInstaller)

    val capturing = Cli.CAPTURE in args
    val instance = SingleInstance()

    // If Quests is already running, hand it the request and leave. This is the
    // whole of quick capture from the caller's side.
    if (!instance.claim()) {
        val delivered = instance.send(if (capturing) SingleInstance.Command.CAPTURE else SingleInstance.Command.SHOW)
        if (!delivered) System.err.println("Quests is already running but did not answer. Try closing it from the tray.")
        return
    }
    Runtime.getRuntime().addShutdownHook(Thread(instance::release))

    // A capture-only launch leaves a waiting folder change for the next full
    // one: it has no window to report the outcome in, and the outcome of a
    // folder change is not something to learn about by its absence. What it
    // captures goes to the current folder and is copied along with the rest.
    val (stored, notice) = if (capturing) AppPaths.storedVault() to null else switchToPendingFolder(AppPaths.storedVault())
    val plan = LaunchPlan.decide(stored, AppPaths.defaultVault(), DataFolder::inspect)

    // Replaying the folder and starting the windowing system are the two long
    // parts of a launch. Neither needs the other, so they run side by side.
    val opening = CompletableFuture.supplyAsync {
        when (plan) {
            is LaunchPlan.Ask -> Start.Asking(plan)
            // A folder that looked fine but still fails to open is asked about
            // again, not reported with a stack trace.
            is LaunchPlan.Open -> runCatching { Start.Opened(Session.open(plan.folder)) }
                .getOrElse { Start.Asking(LaunchPlan.Ask(plan.folder, previousUnavailable = true)) }
        }
    }
    runWindows(opening, notice, instance, Shell(onlyCapturing = capturing))
}

/** What a launch begins with: the quests, or the question where they are to live. */
private sealed interface Start {
    class Opened(val session: Session) : Start

    class Asking(val ask: LaunchPlan.Ask) : Start
}

/**
 * Finishes a data-folder change chosen in Settings during an earlier session
 * (see [FolderSwitch]). Returns the folder to open and, if a change was
 * waiting, what to tell the user about it.
 */
private fun switchToPendingFolder(stored: Path?): Pair<Path?, ((Strings) -> String)?> {
    val pending = AppPaths.pendingVault() ?: return stored to null
    // Cleared whatever happens: a switch that failed is reported once, not
    // retried silently on every launch.
    AppPaths.clearPendingVault()
    val (folder, outcome) = FolderSwitch.finish(
        stored = stored,
        pending = pending,
        device = { DeviceIdentity.loadOrCreate(AppPaths.deviceFile(), AppPaths::hostname).id },
        remember = AppPaths::rememberVault,
    )
    val shown = AppPaths.display(pending)
    return folder to when (outcome) {
        null, SwitchOutcome.Unchanged -> null
        is SwitchOutcome.Switched -> { text -> text.folderSwitched(shown) }
        is SwitchOutcome.Failed -> { text -> text.folderSwitchFailed(shown) }
        is SwitchOutcome.Conflict -> { text -> text.folderSwitchConflict(outcome.file) }
    }
}

/** Runs the app until it is quit. */
private fun runWindows(opening: CompletableFuture<Start>, notice: ((Strings) -> String)?, instance: SingleInstance, shell: Shell) {
    // Listening starts before any window, so a second launch during first run
    // is heard: SHOW raises the first-run window, and CAPTURE waits for a
    // folder, because there is nowhere to put a quest before then. Without the
    // socket the app carries on; only the capture key stops working.
    val listening = instance.listen { command ->
        when (command) {
            SingleInstance.Command.CAPTURE -> shell.showCapture()
            SingleInstance.Command.SHOW -> shell.showMain()
        }
    }
    val dockReopens = MacIntegration.install(
        MacIntegration.Handlers(
            reopen = shell::showMain,
            // Settings ends with what there is to know about the app: version, licence, folder.
            about = { shell.showMain(at = Route.Settings) },
            settings = { shell.showMain(at = Route.Settings) },
            quit = shell::quit,
        ),
    )

    var session: Session? by mutableStateOf(null)
    application(exitProcessOnExit = false) {
        val start = remember { opening.join().also { session = (it as? Start.Opened)?.session } }
        LaunchedEffect(shell.quitRequested) { if (shell.quitRequested) exitApplication() }

        // A window's icon is also what a Mac draws its minimised tile in the
        // Dock with, instead of a live picture of the window. The Dock's own
        // icon comes from the app bundle, so there the windows go without one.
        val icon = if (Os.isMac) null else remember { BitmapPainter(bundledImage(APP_ICON)) }
        val opened = session
        val dark = isDark(opened)
        if (opened == null) {
            FirstRunWindow(shell, icon, dark, (start as Start.Asking).ask, onOpened = {
                // Asked for while there was nothing to show it in.
                shell.route = null
                shell.showMain()
                session = it
            })
        } else {
            AppWindows(opened, shell, icon, dark, dockReopens, onLaunch = { app, text ->
                if (!listening) app.notify(text.messageCaptureUnavailable)
                notice?.let { app.notify(it(text)) }
            })
        }
    }

    session?.close()
    // macOS asked to quit and is waiting for the answer; give it now that the
    // windows are gone. Then leave, as `application` would have by default:
    // AWT's threads would otherwise keep the process alive.
    MacIntegration.finishQuit()
    exitProcess(0)
}

/** The system's appearance, unless Settings says otherwise. Before a folder is open there are no settings to ask. */
@Composable
private fun isDark(session: Session?): Boolean = when (session?.let { it.store.state.collectAsState().value.settings.theme } ?: ThemeMode.SYSTEM) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
}

internal const val APP_ICON: String = "icons/quests-256.png"

/**
 * A picture that comes with the app.
 *
 * Read straight off the classpath rather than through the Compose resources
 * plugin: it is one line, it needs no generated code, and the same files are
 * what the packages install as the app's icon.
 */
internal fun bundledImage(name: String): ImageBitmap = bundled(name).use { ImageIO.read(it).toComposeImageBitmap() }

internal fun bundledText(name: String): String = bundled(name).use { it.readBytes().decodeToString() }

private fun bundled(name: String): InputStream =
    checkNotNull(Shell::class.java.getResourceAsStream("/$name")) { "missing from the app: $name" }
