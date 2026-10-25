package cl.nheox.quests.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.projection.QuestsState

/**
 * Everything the app can be told to do, with no UI attached.
 *
 * Shared by the keyboard handler and the command palette, so a command cannot
 * exist in one and be missing from the other — which is the usual way an app
 * ends up with mouse-only actions despite claiming to be keyboard-complete.
 */
public class AppActions(
    public val quickAdd: (String) -> Unit,
    public val exportNow: () -> Unit,
    public val compact: () -> String?,
    public val installHotkey: () -> Boolean,
    public val openFolder: () -> Unit,
    public val chooseFolder: () -> Unit,
    public val copyQuestAsText: (String) -> Unit,
    /** Writes a quest and everything under it as Markdown, and copies it. */
    public val exportBranch: (String) -> Unit,
    public val copyText: (String) -> Boolean,
    /** Whether Quests opens at login on this computer; null where it cannot. */
    public val openAtLogin: () -> Boolean? = { null },
    public val setOpenAtLogin: (Boolean) -> Boolean = { false },
)

/**
 * The keyboard map.
 *
 * Two rules decide the whole layout:
 *
 *  1. Single letters act on the selected quest, and are *suspended entirely*
 *     while a text field has focus. Without that, typing "dar" into a title
 *     would duplicate, add and reschedule.
 *  2. Ctrl (or Cmd) plus a key is global and always available.
 */
public object Shortcuts {
    /** Ctrl on Linux and Windows, Cmd on macOS — both accepted everywhere. */
    private val KeyEvent.command: Boolean get() = isCtrlPressed || isMetaPressed

    public fun handle(
        event: KeyEvent,
        app: AppState,
        state: QuestsState,
        actions: AppActions,
    ): Boolean {
        if (event.type != KeyEventType.KeyDown) return false

        // F1 is the manual's key on every desktop, typing or not.
        if (event.key == Key.F1) {
            app.toggleManual()
            return true
        }

        // Escape always works, even mid-typing: it is the way out.
        if (event.key == Key.Escape) {
            app.escape()
            return true
        }

        if (event.command) {
            return handleCommandKey(event, app, state, actions)
        }

        // Anything below acts on the list, so it must not fire while typing.
        if (app.typing) return false

        return handleBareKey(event, app, state, actions)
    }

    private fun handleCommandKey(
        event: KeyEvent,
        app: AppState,
        state: QuestsState,
        actions: AppActions,
    ): Boolean = when (event.key) {
        Key.K -> {
            app.overlay = if (app.overlay == Overlay.CommandPalette) null else Overlay.CommandPalette
            true
        }

        Key.N -> {
            when (app.route) {
                Route.Skills, Route.Rewards, Route.Inventory, Route.Scratchpad -> app.adding = true
                else -> app.openQuickAdd()
            }
            true
        }

        Key.F -> {
            app.openSearch()
            true
        }

        Key.Z -> {
            app.store.undo()
            true
        }

        Key.R -> {
            app.store.reload()
            true
        }

        Key.E -> {
            actions.exportNow()
            true
        }

        Key.Comma -> {
            app.go(Route.Settings)
            true
        }

        Key.Zero -> {
            app.go(Route.Standing)
            true
        }

        Key.One -> jump(app, QuestView.TODAY)
        Key.Two -> jump(app, QuestView.UPCOMING)
        Key.Three -> jump(app, QuestView.ALL)
        Key.Four -> jump(app, QuestView.REMINDERS)
        Key.Five -> jump(app, QuestView.COMPLETED)
        Key.Six -> jump(app, QuestView.PLAN)

        Key.Seven -> {
            app.go(Route.Shop)
            true
        }

        Key.Eight -> {
            app.go(Route.Skills)
            true
        }

        Key.Nine -> {
            app.go(Route.Insight)
            true
        }

        Key.A -> {
            app.markAll(app.visibleQuests(state).map { it.id })
            true
        }

        else -> false
    }

    private fun handleBareKey(
        event: KeyEvent,
        app: AppState,
        state: QuestsState,
        actions: AppActions,
    ): Boolean {
        val list = app.visibleQuests(state)
        val selected = app.selectedId
        val today = app.clock.today()

        return when (event.key) {
            Key.DirectionDown, Key.J -> {
                app.moveCursor(list, 1)
                true
            }

            Key.DirectionUp, Key.K -> {
                app.moveCursor(list, -1)
                true
            }

            // In the tree, the way every tree on the desktop works: right
            // unfolds a branch, left folds it, and left on a folded or bare
            // row goes up to its parent.
            Key.DirectionRight -> {
                val quest = state.quests[selected ?: return false]
                if (app.currentView != QuestView.PLAN || quest == null) return false
                app.setCollapsed(quest.id, false)
                true
            }

            Key.DirectionLeft -> {
                val quest = state.quests[selected ?: return false]
                if (app.currentView != QuestView.PLAN || quest == null) return false
                val unfolded = quest.id !in app.planCollapsed && state.children(quest.id).any { it.isOpen }
                if (unfolded) {
                    app.setCollapsed(quest.id, true)
                } else {
                    state.quests[quest.parentId]?.takeIf { it.isOpen }?.let { app.selectedId = it.id }
                }
                true
            }

            Key.Slash -> {
                if (event.isShiftPressed) app.toggleManual() else app.openSearch()
                true
            }

            Key.N -> {
                app.openQuickAdd()
                true
            }

            Key.Spacebar, Key.C -> {
                selected?.let { app.store.completeQuest(it) }
                selected != null
            }

            Key.X -> {
                selected?.let { app.store.failQuest(it) }
                selected != null
            }

            Key.O -> {
                selected?.let { app.store.reopenQuest(it) }
                selected != null
            }

            Key.D -> {
                selected?.let { app.store.duplicateQuest(it)?.let { id -> app.selectedId = id } }
                selected != null
            }

            Key.M -> {
                if (event.isShiftPressed) {
                    // Shift-M: Move under… for the marked quests, or the cursor's.
                    val targets = app.targets()
                    if (targets.isNotEmpty()) app.overlay = Overlay.MoveUnder(targets)
                    targets.isNotEmpty()
                } else {
                    selected?.let { app.toggleMark(it) }
                    selected != null
                }
            }

            Key.Delete, Key.Backspace -> {
                val targets = app.targets()
                if (targets.isEmpty()) {
                    false
                } else {
                    app.delete(targets)
                    true
                }
            }

            Key.T -> {
                val targets = app.targets()
                if (targets.isEmpty()) {
                    false
                } else {
                    val date = if (event.isShiftPressed) today.plusDays(1) else today
                    targets.forEach { app.store.reschedule(it, date) }
                    true
                }
            }

            Key.W -> {
                val targets = app.targets()
                if (targets.isEmpty()) {
                    false
                } else {
                    val date = if (event.isShiftPressed) today.plusMonths(1) else today.plusWeeks(1)
                    targets.forEach { app.store.reschedule(it, date) }
                    true
                }
            }

            Key.Zero -> {
                val targets = app.targets()
                targets.forEach { app.store.reschedule(it, null) }
                targets.isNotEmpty()
            }

            Key.P -> {
                if (event.isShiftPressed) {
                    selected?.let { app.showInPlan(it, state) }
                } else {
                    selected?.let { app.store.promoteToTopLevel(it) }
                }
                selected != null
            }

            Key.LeftBracket -> {
                selected?.let { app.store.pinToTop(it) }
                selected != null
            }

            Key.RightBracket -> {
                selected?.let { app.store.pinToBottom(it) }
                selected != null
            }

            Key.Backslash -> {
                selected?.let { app.store.clearPin(it) }
                selected != null
            }

            Key.R -> {
                app.selectRandom(list)
                true
            }

            Key.A -> {
                app.openSuggester()
                true
            }

            Key.S -> {
                if (event.isShiftPressed) {
                    selected?.let { actions.exportBranch(it) }
                } else {
                    selected?.let { actions.copyQuestAsText(it) }
                }
                selected != null
            }

            Key.G -> {
                app.store.markWorked(selected ?: return false)
                true
            }

            else -> false
        }
    }

    private fun jump(app: AppState, view: QuestView): Boolean {
        app.goToView(view)
        return true
    }

    /**
     * The table the help screen renders.
     *
     * Written out by hand rather than derived from [handle], because the
     * descriptions are prose and the key names need to read the way a person
     * says them, not the way `Key` spells them.
     */
    public fun reference(): List<Pair<String, String>> = listOf(
        "Ctrl+N" to "New quest, or whatever the + adds here",
        "Ctrl+K" to "Command palette",
        "Ctrl+F" to "Search",
        "Ctrl+Z" to "Undo the last complete, fail or delete",
        "F1" to "Open or close this manual",
        "Ctrl+0" to "Standing",
        "Ctrl+1" to "Today",
        "Ctrl+2" to "Upcoming",
        "Ctrl+3" to "All",
        "Ctrl+4" to "Reminders",
        "Ctrl+5" to "Logbook",
        "Ctrl+6" to "All, as a tree",
        "Ctrl+7" to "Shop",
        "Ctrl+8" to "Skills",
        "Ctrl+9" to "Insight",
        "Ctrl+," to "Settings",
        "Ctrl+A" to "Select every quest in the list",
        "Ctrl+E" to "Write the calendar and Markdown exports now",
        "Ctrl+R" to "Reload the folder from disk",
        "↑ ↓" to "Move through the list (J and K too)",
        "← →" to "Fold and unfold a branch in the tree",
        "Space" to "Complete the selected quest (C too)",
        "X" to "Fail it",
        "O" to "Reopen it",
        "Del" to "Delete it, or the selection",
        "D" to "Duplicate it",
        "G" to "Mark it as worked on",
        "M" to "Add it to the selection",
        "Shift+M" to "Move it under another quest",
        "P" to "Move it to the top level",
        "Shift+P" to "Show it in the tree",
        "T" to "Due today (Shift+T: tomorrow)",
        "W" to "Due in a week (Shift+W: a month)",
        "0" to "Clear the due date",
        "[  ]" to "Pin to the top or bottom",
        "\\" to "Back to automatic order",
        "R" to "Pick a random open quest",
        "A" to "What now? Three suggestions",
        "S" to "Copy it as text (Shift+S: with its sub-quests)",
        "Esc" to "Close, or clear the selection",
    )
}
