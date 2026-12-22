package cl.nheox.quests

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import cl.nheox.quests.domain.Language
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.i18n.Translations
import cl.nheox.quests.platform.AppPaths
import cl.nheox.quests.platform.DataFolder
import cl.nheox.quests.platform.DesktopServices
import cl.nheox.quests.platform.FolderStatus
import cl.nheox.quests.platform.LaunchPlan
import cl.nheox.quests.platform.MacIntegration
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.FocusArea
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.card
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.QuestsTheme
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.file.Path

/** The first-run window: one question, then the app, in the same process. */
@Composable
internal fun ApplicationScope.FirstRunWindow(shell: Shell, icon: Painter?, dark: Boolean, ask: LaunchPlan.Ask, onOpened: (Session) -> Unit) {
    val text = remember { Translations.of(Language.EN) }
    // Room for one more message where last time's folder did not open.
    val height = if (ask.previousUnavailable) 460.dp else 420.dp
    val frame = rememberWindowState(size = DpSize(560.dp, height), position = WindowPosition(Alignment.Center))
    Window(onCloseRequest = ::exitApplication, title = text.appName, icon = icon, resizable = false, state = frame) {
        // Any request to see the app lands here until there is an app to see.
        // Restored first, since toFront does not bring a minimised window
        // back. And only to the front, without asking for the focus: that
        // would take it from the content and leave the keyboard dead.
        LaunchedEffect(shell.raises, shell.captures) {
            if (shell.raises + shell.captures > 0) {
                frame.isMinimized = false
                window.toFront()
                MacIntegration.takeKeyboard()
            }
        }
        QuestsTheme(dark = dark, strings = text) {
            FirstRunContent(
                // Drawn large, so it is filtered properly rather than nearest-neighbour.
                mark = remember { BitmapPainter(bundledImage(APP_ICON), filterQuality = FilterQuality.High) },
                suggested = ask.suggested,
                previousUnavailable = ask.previousUnavailable,
                chooseFolder = { start -> DesktopServices.chooseFolder(text.folderChooserTitle, start) },
                confirm = { folder ->
                    when (val opened = withContext(Dispatchers.IO) { openChosen(folder) }) {
                        is Opening.Opened -> {
                            onOpened(opened.session)
                            null
                        }

                        is Opening.Failed -> opened.why
                    }
                },
            )
        }
    }
}

private sealed interface Opening {
    class Opened(val session: Session) : Opening

    class Failed(val why: FirstRunFailure) : Opening
}

/**
 * Creates the chosen folder, proves it writable, replays it, and only then
 * writes the choice down — so a folder that cannot be opened is never left as
 * the one the next launch tries.
 */
private fun openChosen(folder: Path): Opening {
    if (!DataFolder.prepare(folder)) return Opening.Failed(FirstRunFailure.CANNOT_CREATE)
    val session = runCatching { Session.open(folder) }.getOrElse { return Opening.Failed(FirstRunFailure.CANNOT_OPEN) }
    if (AppPaths.rememberVault(folder)) return Opening.Opened(session)
    session.close()
    return Opening.Failed(FirstRunFailure.CANNOT_REMEMBER)
}

/** Why a folder confirmed on first run did not open. */
internal enum class FirstRunFailure {
    /** Creating it, or writing a test file into it, failed. */
    CANNOT_CREATE,

    /** The choice could not be written to the config directory. */
    CANNOT_REMEMBER,

    /** The folder was writable but replaying it failed. */
    CANNOT_OPEN,
}

/**
 * First run: one question, where the data lives (§1.2), asked before anything
 * is loaded or written.
 *
 * Two ways to answer, because there are two kinds of user. Most want the
 * default and should get it in one click. The rest want the folder inside a
 * sync tool's folder, and the native chooser is where they can both find that
 * folder and create a new one inside it.
 *
 * The selected path is always on screen, with a line saying what is in it —
 * above all whether quests are already there — so choosing an existing synced
 * folder on a second computer is visibly the right move rather than a leap of
 * faith. The line is re-read whenever the window regains focus, which covers
 * the user who goes off to plug in a drive or create the folder in Finder. It
 * is read off the UI thread: a sleeping network mount or a sync client's
 * placeholder folder can take seconds to answer, and the window must not
 * freeze meanwhile.
 *
 * Every slot whose content depends on state — the status line, the error line
 * — is always laid out, so nothing jumps when a folder is picked or a problem
 * reported; the buttons are pinned to the bottom edge.
 */
@Composable
internal fun FirstRunContent(
    mark: Painter,
    suggested: Path,
    previousUnavailable: Boolean,
    chooseFolder: suspend (startingAt: Path) -> Path?,
    confirm: suspend (Path) -> FirstRunFailure?,
) {
    val text = strings
    val scope = rememberCoroutineScope()
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val rootFocus = remember { FocusRequester() }

    var selected by remember { mutableStateOf(suggested) }
    var failure by remember { mutableStateOf<FirstRunFailure?>(null) }
    var busy by remember { mutableStateOf(false) }
    // Paired with the folder it describes, so the answer for a folder just
    // left behind never stands in for the one now selected.
    val inspected by produceState<Inspected?>(null, selected, windowFocused) {
        val folder = selected
        value = Inspected(folder, withContext(Dispatchers.IO) { DataFolder.inspect(folder) })
    }
    val status = inspected?.takeIf { it.folder == selected }?.status

    fun choose() {
        if (busy) return
        busy = true
        scope.launch {
            try {
                chooseFolder(selected)?.let { chosen ->
                    selected = chosen
                    failure = null
                    // Off the Choose button, so the Enter that naturally
                    // follows a choice accepts it rather than asking again.
                    rootFocus.requestFocus()
                }
            } finally {
                busy = false
            }
        }
    }

    fun accept() {
        if (busy || status?.usable != true) return
        busy = true
        scope.launch {
            failure = confirm(selected)
            busy = false
        }
    }

    FocusArea(
        Modifier
            .fillMaxSize()
            .background(theme.background)
            // After the focused control, not before it: Enter on "Choose…"
            // presses that button, and only Enter that nothing else took
            // accepts the folder.
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && (event.key == Key.Enter || event.key == Key.NumPadEnter)) {
                    accept()
                    true
                } else {
                    false
                }
            }
            .focusRequester(rootFocus)
            .focusable(),
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = Space.xxl, vertical = Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(mark, contentDescription = null, modifier = Modifier.size(MARK_SIZE))
            Spacer(Modifier.height(Space.lg))
            Text(
                text.firstRunTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = theme.text,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Space.sm))
            Text(
                text.firstRunBody,
                style = MaterialTheme.typography.bodyLarge,
                color = theme.textMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Space.xl))

            if (previousUnavailable) {
                Text(
                    text.firstRunPreviousUnavailable,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = Space.sm),
                )
            }

            FolderCard(selected, status, text)

            Box(Modifier.fillMaxWidth().padding(top = Space.sm).heightIn(min = ERROR_SLOT)) {
                failure?.let { Problem(failureText(it, text)) }
            }

            Spacer(Modifier.weight(1f))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuestButton(text.firstRunChoose, onClick = ::choose, glyph = Glyph.FOLDER, enabled = !busy)
                QuestButton(
                    // The label keeps the last answer while a new one is read,
                    // rather than flicking to another wording for a frame.
                    firstRunAction(selected, AppPaths.defaultVault(), status ?: inspected?.status, text),
                    onClick = ::accept,
                    // One width for every label it can show, so "Create this
                    // folder" and "Use this folder" swap without the button
                    // changing size under the pointer.
                    modifier = Modifier.widthIn(min = PRIMARY_MIN_WIDTH),
                    style = ButtonStyle.PRIMARY,
                    enabled = !busy && status?.usable == true,
                )
            }
        }
    }

    LaunchedEffect(Unit) { rootFocus.requestFocus() }
}

/** What [DataFolder.inspect] said about [folder]. */
private class Inspected(val folder: Path, val status: FolderStatus)

/**
 * The path and what is in it. [status] is null while the folder is being read;
 * its line stays laid out, empty, so nothing below it moves.
 */
@Composable
private fun FolderCard(folder: Path, status: FolderStatus?, text: Strings) {
    Row(
        Modifier
            .fillMaxWidth()
            .card()
            .padding(Space.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        QuestIcon(Glyph.FOLDER, size = 18.dp, tint = theme.textMuted)
        Column(Modifier.weight(1f)) {
            // Monospace is the point here: a path is read character by
            // character. The middle goes first when it is too long, because
            // the two ends are what identify a folder.
            Text(
                AppPaths.display(folder),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                color = theme.text,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
            )
            Spacer(Modifier.height(Space.xxs))
            if (status == null || status.usable) {
                Text(
                    status?.let { folderStatusText(it, text) }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Problem(folderStatusText(status, text))
            }
        }
    }
}

/**
 * A problem, marked by a red glyph rather than by red text: colour must not
 * carry the meaning alone.
 */
@Composable
private fun Problem(message: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        QuestIcon(Glyph.CROSS, size = 14.dp, tint = theme.danger)
        Text(message, style = MaterialTheme.typography.bodySmall, color = theme.text)
    }
}

/**
 * The primary button's label. The default folder is named, because "Create
 * ~/Quests" says exactly what one click will do; any other folder is "this
 * folder", since its path is right above the button.
 */
internal fun firstRunAction(selected: Path, default: Path, status: FolderStatus?, text: Strings): String {
    val creates = status == FolderStatus.Missing
    val isDefault = selected.toAbsolutePath().normalize() == default.toAbsolutePath().normalize()
    return when {
        isDefault && creates -> text.firstRunCreate(AppPaths.display(default))
        isDefault -> text.firstRunUse(AppPaths.display(default))
        creates -> text.firstRunCreateFolder
        else -> text.firstRunUseFolder
    }
}

internal fun folderStatusText(status: FolderStatus, text: Strings): String = when (status) {
    FolderStatus.Missing -> text.firstRunNewFolder
    FolderStatus.Empty -> text.firstRunEmptyFolder
    is FolderStatus.HasQuests -> text.firstRunExisting(status.devices)
    FolderStatus.HasOtherFiles -> text.firstRunOtherFiles
    FolderStatus.NotAFolder -> text.folderNotAFolder
    FolderStatus.NotWritable -> text.folderNotWritable
}

private fun failureText(failure: FirstRunFailure, text: Strings): String = when (failure) {
    FirstRunFailure.CANNOT_CREATE -> text.firstRunCannotCreate
    FirstRunFailure.CANNOT_REMEMBER -> text.folderCannotRemember(AppPaths.display(AppPaths.configDir()))
    FirstRunFailure.CANNOT_OPEN -> text.firstRunCannotOpen
}

private val MARK_SIZE = 72.dp

/** Wide enough for the longest label, "Create this folder". */
private val PRIMARY_MIN_WIDTH = 180.dp

/** Two lines of error text, reserved whether or not there is an error to show. */
private val ERROR_SLOT = 32.dp
