package cl.nheox.quests.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import cl.nheox.quests.Os
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.planner.planAcross
import cl.nheox.quests.ui.planner.planShift
import cl.nheox.quests.ui.planner.planStep

/**
 * The keyboard.
 *
 * Three rules decide the whole layout:
 *
 *  1. Single letters act on the selected quests, and wait while a text field
 *     has the keyboard. Without that, typing "dar" into a title would
 *     duplicate, suggest and pick at random.
 *  2. Ctrl plus a key — Cmd on a Mac — is global and always available, except
 *     for the few that mean something inside text everywhere else.
 *  3. A key held down goes on moving, and does everything else once. Leaning
 *     on "D" must not make copy after copy.
 *
 * Which key does what is not decided here: a key looks up its [Commands]
 * entry, the same one the menus show it beside. Only moving around is this
 * file's own, since "down" is not something to choose from a menu.
 */
public object Shortcuts {
    /** What a text field does with these is what the person typing in it means. */
    public val textKeys: Set<String> = setOf("Ctrl+A", "Ctrl+C", "Ctrl+V", "Ctrl+X", "Ctrl+Z", "Ctrl+Left", "Ctrl+Right")

    /**
     * Keys that come first, whatever has the focus: Esc, the function keys,
     * and anything with Ctrl. Space and Enter too, where a button only has the
     * focus from being [clicked]. [held] says that this is one more of a key
     * that is held down.
     */
    public fun before(
        event: KeyEvent,
        app: AppState,
        state: QuestsState,
        commands: Commands,
        held: Boolean = false,
        clicked: Boolean = false,
    ): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        val spec = event.spec() ?: return false
        // Always works, even mid-typing: it is the way out.
        if (spec == "Esc") {
            if (!held) app.escape()
            return true
        }
        if (!spec.startsWith("Ctrl+") && spec !in functionKeys) {
            return clicked && spec in pressing && after(event, app, state, commands, held)
        }
        if (app.typing && spec in textKeys) return false
        return run(spec, commands, held)
    }

    /**
     * Everything else, once whatever has the focus has had its chance: a
     * button reached with Tab is pressed by Space before Space completes a
     * quest.
     */
    public fun after(event: KeyEvent, app: AppState, state: QuestsState, commands: Commands, held: Boolean = false): Boolean {
        if (event.type != KeyEventType.KeyDown) return false
        // A dialog is about itself: "X" in one must not fail the quest behind it.
        if (app.typing || app.overlay != null) return false
        val spec = event.spec() ?: return false
        // So is the column of a new quest, where Enter creates it.
        if (app.writing) {
            if (spec == "Enter" && !held) app.submitDraft()
            return spec == "Enter"
        }
        if (held && app.planning && spec in opening) return true
        return navigate(spec, app, state) || run(spec, commands, held)
    }

    private fun run(spec: String, commands: Commands, held: Boolean): Boolean {
        val command = commands.forKey(spec) ?: return false
        if (!held || spec in turning) command.run()
        return true
    }

    private fun navigate(spec: String, app: AppState, state: QuestsState): Boolean = when {
        app.planning -> inPlanner(spec, app, state)
        app.route is Route.Quests -> inList(spec, app, state)
        else -> false
    }

    private fun inPlanner(spec: String, app: AppState, state: QuestsState): Boolean {
        when (spec) {
            "Down", "J" -> app.planStep(state, 1)
            "Up", "K" -> app.planStep(state, -1)
            "Right" -> app.planAcross(state, 1)
            "Left" -> app.planAcross(state, -1)
            "Shift+Right" -> app.planShift(1)
            "Shift+Left" -> app.planShift(-1)
            "Enter" -> if (app.selectedId == null) app.planner.startAdding(app.planner.slot) else app.planner.inspecting = !app.planner.inspecting
            "N" -> app.planner.startAdding(app.planner.slot)
            else -> return false
        }
        return true
    }

    private fun inList(spec: String, app: AppState, state: QuestsState): Boolean {
        when (spec) {
            "Down", "J" -> app.moveCursor(app.visibleQuests(state), 1)
            "Up", "K" -> app.moveCursor(app.visibleQuests(state), -1)
            "Right", "Left" -> return app.currentView == QuestView.PLAN && fold(app, state, open = spec == "Right")
            else -> return false
        }
        return true
    }

    /**
     * The way every tree on the desktop works: right unfolds a branch, left
     * folds it, and left on a folded or bare row goes up to its parent.
     */
    private fun fold(app: AppState, state: QuestsState, open: Boolean): Boolean {
        val quest = state.quest(app.selectedId) ?: return false
        val unfolded = quest.id !in app.treeCollapsed && state.children(quest.id).any { it.isOpen }
        if (open || unfolded) {
            app.setCollapsed(quest.id, collapsed = !open)
        } else {
            state.quest(quest.parentId)?.takeIf { it.isOpen }?.let { app.selectedId = it.id }
        }
        return true
    }

    /**
     * The table the manual shows: moving around, then every command that has
     * a key, under the menu it is in.
     */
    public fun reference(commands: Commands, text: Strings): List<KeyGroup> =
        listOf(KeyGroup(text.keysMoving, text.keysMovingRows)) +
            commands.all.filter { it.item.shortcut != null }
                .groupBy({ it.path.first() }, { it.item.shortcut.orEmpty() to it.item.label })
                .map { (menu, rows) -> KeyGroup(menu, rows) }
}

/** Tells a key that is held down from one pressed again, which the events themselves do not say. */
internal class HeldKey {
    private var down: Key? = null

    /** Whether the key heard last is one more of a key that has not been let go. */
    var repeating: Boolean = false
        private set

    fun hear(event: KeyEvent) {
        when (event.type) {
            KeyEventType.KeyDown -> {
                repeating = event.key == down
                down = event.key
            }

            KeyEventType.KeyUp -> forget()
        }
    }

    fun forget() {
        down = null
        repeating = false
    }
}

/** Keys that belong together, each with what it does. */
public data class KeyGroup(val name: String, val rows: List<Pair<String, String>>)

/**
 * How a key is written in [Commands]: "Ctrl+K", "Shift+T", "Space". Null for
 * a key no command could have.
 *
 * "Ctrl" is the key commands are given with, which on a Mac is Cmd. "Meta" is
 * the other one of the two — Control on a Mac, the Windows key on a PC — and
 * only counts together with it: by itself it belongs to the system, and on a
 * Mac to the text field, where Control+F is one character forward.
 *
 * Punctuation goes by the character it types and not by where it is, because
 * that differs: on a Spanish keyboard "/" is Shift+7 and "[" needs Alt, and
 * matching on the American key would leave those commands without one.
 */
internal fun KeyEvent.spec(mac: Boolean = Os.isMac): String? {
    val command = if (mac) isMetaPressed else isCtrlPressed
    val other = if (mac) isCtrlPressed else isMetaPressed
    if (other && !command) return null
    if (!command) {
        val typed = utf16CodePoint.takeIf { it in 33..126 }?.toChar()
        if (typed != null && typed in "[]\\/?") return typed.toString()
        if (key == Key.Slash) return if (isShiftPressed) "?" else "/"
    }
    if (isAltPressed) return null
    val name = keyNames[key] ?: return null
    return buildString {
        if (command) append("Ctrl+")
        if (other) append("Meta+")
        if (isShiftPressed) append("Shift+")
        append(name)
    }
}

private val functionKeys: Set<String> = setOf("F1", "F11")

/** The commands that turn the page, which go on for as long as their key is held down. */
private val turning: Set<String> = setOf("Ctrl+Left", "Ctrl+Right", "PageUp", "PageDown")

/** What a button is pressed with. */
private val pressing: Set<String> = setOf("Space", "Enter")

/** The keys of the week that open something rather than move. */
private val opening: Set<String> = setOf("Enter", "N")

private val keyNames: Map<Key, String> = buildMap {
    listOf(
        Key.A, Key.B, Key.C, Key.D, Key.E, Key.F, Key.G, Key.H, Key.I, Key.J, Key.K, Key.L, Key.M,
        Key.N, Key.O, Key.P, Key.Q, Key.R, Key.S, Key.T, Key.U, Key.V, Key.W, Key.X, Key.Y, Key.Z,
    ).forEachIndexed { index, key -> put(key, ('A' + index).toString()) }
    listOf(Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine)
        .forEachIndexed { digit, key -> put(key, digit.toString()) }
    listOf(
        Key.NumPad0, Key.NumPad1, Key.NumPad2, Key.NumPad3, Key.NumPad4,
        Key.NumPad5, Key.NumPad6, Key.NumPad7, Key.NumPad8, Key.NumPad9,
    ).forEachIndexed { digit, key -> put(key, digit.toString()) }
    put(Key.DirectionUp, "Up")
    put(Key.DirectionDown, "Down")
    put(Key.DirectionLeft, "Left")
    put(Key.DirectionRight, "Right")
    put(Key.MoveHome, "Home")
    put(Key.PageUp, "PageUp")
    put(Key.PageDown, "PageDown")
    put(Key.Enter, "Enter")
    put(Key.NumPadEnter, "Enter")
    put(Key.Escape, "Esc")
    put(Key.Spacebar, "Space")
    put(Key.Delete, "Del")
    put(Key.Backspace, "Del")
    put(Key.Comma, ",")
    put(Key.LeftBracket, "[")
    put(Key.RightBracket, "]")
    put(Key.Backslash, "\\")
    put(Key.F1, "F1")
    put(Key.F11, "F11")
}
