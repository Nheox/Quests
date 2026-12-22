package cl.nheox.quests

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cl.nheox.quests.events.Compaction
import cl.nheox.quests.export.BranchExport
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.platform.AppPaths
import cl.nheox.quests.platform.DataFolder
import cl.nheox.quests.platform.DesktopServices
import cl.nheox.quests.platform.GnomeKeybinding
import cl.nheox.quests.platform.LoginItem
import cl.nheox.quests.platform.Move
import cl.nheox.quests.projection.FolderProblem
import cl.nheox.quests.ui.AppActions
import cl.nheox.quests.ui.AppState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.nio.file.Path

/** This computer's side of [AppActions]: files, folders, the clipboard, and what is said about them afterwards. */
internal class DesktopActions(
    private val session: Session,
    private val app: AppState,
    private val text: Strings,
    /** Ends with the windows, and whatever is still being waited for ends with it. */
    private val scope: CoroutineScope,
) {
    /** The window's own part is only known where the window is, so it is handed in. */
    fun with(
        openCapture: () -> Unit,
        closeWindow: (() -> Unit)?,
        toggleFullScreen: (() -> Unit)?,
        isFullScreen: () -> Boolean,
        minimise: (() -> Unit)?,
        zoom: (() -> Unit)?,
        quit: (() -> Unit)?,
    ): AppActions = AppActions(
        exportNow = ::exportNow,
        compact = ::compact,
        installHotkey = if (GnomeKeybinding.isGnome()) ({ GnomeKeybinding.install() }) else null,
        captureCommand = captureCommand(),
        openFolder = { DesktopServices.openFolder(session.vault.root) },
        chooseFolder = ::chooseFolder,
        exportBranch = ::exportBranch,
        copyText = DesktopServices::copyToClipboard,
        openCapture = openCapture,
        closeWindow = closeWindow,
        toggleFullScreen = toggleFullScreen,
        isFullScreen = isFullScreen,
        minimise = minimise,
        zoom = zoom,
        quit = quit,
        openAtLogin = { if (LoginItem.isSupported) LoginItem.isEnabled() else null },
        setOpenAtLogin = LoginItem::setEnabled,
    )

    /** Writes both files, whether or not they are also written by themselves: this time they were asked for. */
    private fun exportNow() {
        val state = session.store.state.value
        val both = state.settings.copy(icsExportEnabled = true, markdownExportEnabled = true)
        scope.launch {
            val errors = withContext(Dispatchers.IO) { session.exporter.exportAll(state, both) }
            app.notify(errors.ifEmpty { listOf(text.messageExported) }.joinToString("; "))
        }
    }

    private fun exportBranch(id: String) {
        val state = session.store.state.value
        val quest = state.quests[id] ?: return
        val markdown = BranchExport.render(state, id, session.clock) ?: return
        val savedAs = runCatching { session.exporter.writeBranch(BranchExport.fileName(quest), markdown) }.getOrNull()
        app.notify(text.branchExported(savedAs, DesktopServices.copyToClipboard(markdown)))
    }

    /** Not moved off the windows' thread: nothing may be written to the log while it is being rewritten. */
    private fun compact(): String? {
        val result = try {
            Compaction.run(session.vault, session.device, session.log)
        } catch (error: IOException) {
            return text.notSaved(session.vault.root.toString(), FolderProblem.NotSaved(error).reason)
        }
        session.store.load()
        return result?.takeIf { it.changedAnything }?.let { text.compactedSummary(it.droppedEvents, it.droppedFields) }
    }

    /** The chooser can be a program of its own, which leaves the button live behind it: one at a time. */
    private var choosing by mutableStateOf(false)

    private fun chooseFolder() {
        if (choosing) return
        choosing = true
        scope.launch {
            try {
                val chosen = DesktopServices.chooseFolder(text.folderChooserTitle, session.vault.root) ?: return@launch
                app.notify(withContext(Dispatchers.IO) { scheduleFolderSwitch(chosen) })
                app.pendingFolder = AppPaths.pendingVault()?.let(AppPaths::display)
            } finally {
                choosing = false
            }
        }
    }

    /**
     * Checks a folder chosen in Settings and, if nothing stands in the way, has
     * the next launch take it over. Returns what to say about it.
     *
     * Only checked now. The copy waits for the launch, because anything this
     * session writes after a copy would be left behind in the old folder.
     */
    private fun scheduleFolderSwitch(chosen: Path): String = runCatching {
        when (val check = DataFolder.checkMove(session.vault.root, chosen, session.device.id)) {
            Move.SameFolder -> {
                // Choosing the current folder again also takes back a switch that was waiting.
                AppPaths.clearPendingVault()
                text.folderAlreadyInUse
            }

            is Move.Unusable -> folderStatusText(check.status, text)
            is Move.Conflict -> text.folderSwitchConflict(check.file)
            is Move.Ready -> if (AppPaths.rememberPendingVault(chosen)) {
                text.folderSwitchScheduled(AppPaths.display(chosen))
            } else {
                text.folderCannotRemember(AppPaths.display(AppPaths.configDir()))
            }
        }
    }.getOrElse { text.folderSwitchFailed(AppPaths.display(chosen)) }

    /**
     * What a key that opens the capture box from anywhere has to run. The
     * Linux packages put `quests` on the path. A Mac app is only ever in its
     * bundle, so there it takes the whole way to it.
     */
    private fun captureCommand(): String {
        val launcher = AppPaths.launcher()?.takeIf { Os.isMac } ?: return GnomeKeybinding.COMMAND
        return (if (' ' in launcher) "\"$launcher\"" else launcher) + " --capture"
    }
}
