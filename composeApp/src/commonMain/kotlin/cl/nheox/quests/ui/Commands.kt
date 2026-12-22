package cl.nheox.quests.ui

import cl.nheox.quests.Os
import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.SortDirection
import cl.nheox.quests.domain.SortKey
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.export.QuestText
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.components.MenuDivider
import cl.nheox.quests.ui.components.MenuEntry
import cl.nheox.quests.ui.components.MenuItem
import cl.nheox.quests.ui.components.Submenu
import cl.nheox.quests.ui.components.tidied
import cl.nheox.quests.ui.theme.Glyph
import java.time.LocalDate

/**
 * What the app can ask of the computer it runs on, handed in by the desktop
 * side so that nothing here has to know which computer that is.
 */
public class AppActions(
    public val exportNow: () -> Unit,
    public val compact: () -> String?,
    /** Sets up the key that opens the capture box from anywhere; null where the app has no way to do that itself. */
    public val installHotkey: (() -> Boolean)?,
    /** The command such a key has to run, for setting it up by hand. */
    public val captureCommand: String = "quests --capture",
    public val openFolder: () -> Unit,
    public val chooseFolder: () -> Unit,
    /** Writes a quest and everything under it as Markdown, and copies it. */
    public val exportBranch: (String) -> Unit,
    /** Puts text on the clipboard; false when it could not. */
    public val copyText: (String) -> Boolean,
    /** Opens the quick-capture box; null where there is no window to open it in. */
    public val openCapture: (() -> Unit)? = null,
    /** Closes the window; null while there is none open. */
    public val closeWindow: (() -> Unit)? = null,
    /** Into full screen, or back out of it. */
    public val toggleFullScreen: (() -> Unit)? = null,
    public val isFullScreen: () -> Boolean = { false },
    /** These two and [quit] are null where the system itself offers them, or has no such thing. */
    public val minimise: (() -> Unit)? = null,
    public val zoom: (() -> Unit)? = null,
    public val quit: (() -> Unit)? = null,
    /** Whether Quests opens at login on this computer; null where it cannot. */
    public val openAtLogin: () -> Boolean? = { null },
    public val setOpenAtLogin: (Boolean) -> Boolean = { false },
)

/** One thing the app can be told to do, and the menus it is found under, outermost first. */
public data class Command(val path: List<String>, val item: MenuItem)

/**
 * Everything the app can be told to do, said once (§7.4).
 *
 * The menu bar, the menu a right-click opens, the command palette, the
 * keyboard and the manual's table of keys are all read from here. They cannot
 * disagree, and none of them can lack a command another one has — which is
 * the usual way an app ends up with mouse-only actions despite claiming to be
 * keyboard-complete.
 *
 * Built afresh for the state it describes: it is a few dozen small objects,
 * and a menu that is always true is worth more than the microseconds.
 */
public class Commands(
    private val app: AppState,
    private val state: QuestsState,
    private val actions: AppActions,
    private val text: Strings,
) {
    private val store = app.store

    /** The menu bar, in the order it is drawn. */
    public val menus: List<Submenu>
        get() = listOf(
            text.menuFile to file,
            text.menuEdit to edit,
            text.menuQuest to quest(app.targets()),
            text.menuView to view,
            text.menuGo to go,
            text.menuWindow to window,
            text.menuHelp to help,
        ).filter { (_, entries) -> entries.isNotEmpty() }.map { (name, entries) -> Submenu(name, entries = entries.tidied()) }

    private val file: List<MenuEntry>
        get() = listOfNotNull(
            newHere,
            MenuItem(text.actionQuickCapture, Glyph.BOLT, enabled = actions.openCapture != null) { actions.openCapture?.invoke() },
            MenuDivider,
            MenuItem(text.actionExportNow, Glyph.CALENDAR, "Ctrl+E", run = actions.exportNow),
            MenuItem(text.actionOpenFolder, Glyph.FOLDER, run = actions.openFolder),
            MenuItem(text.actionReload, Glyph.REPEAT, "Ctrl+R") { store.load() },
            MenuItem(text.actionCompact, Glyph.ARCHIVE) { app.notify(actions.compact() ?: text.messageNothingToCompact) },
            MenuDivider,
            MenuItem(text.actionCloseWindow, Glyph.CROSS, "Ctrl+W", enabled = actions.closeWindow != null) { actions.closeWindow?.invoke() },
            actions.quit?.let { quit -> MenuItem(text.actionQuit, shortcut = "Ctrl+Q", run = quit) },
        )

    /** "New", which is a quest everywhere but on the screens that hold something else. */
    public val newHere: MenuItem
        get() {
            fun new(label: String, run: () -> Unit) = MenuItem(label, Glyph.PLUS, "Ctrl+N", run = run)
            return when (app.route) {
                Route.Skills -> new(text.actionNewSkill) { app.overlay = Overlay.SkillForm() }
                Route.Rewards -> new(text.actionNewReward) { app.overlay = Overlay.RewardForm() }
                Route.Inventory -> new(text.actionNewItem) { app.overlay = Overlay.ItemForm() }
                Route.Scratchpad -> new(text.actionNewNote) { app.adding = true }
                // In the week, a bare N types straight into the day instead.
                else -> MenuItem(text.actionNewQuest, Glyph.PLUS, "Ctrl+N", alsoOn = listOfNotNull("N".takeUnless { app.planning })) {
                    app.openQuickAdd()
                }
            }
        }

    private val edit: List<MenuEntry>
        get() = listOf(
            MenuItem(text.actionUndo, Glyph.UNDO, "Ctrl+Z", enabled = store.undoable.value != null) { store.undo() },
            MenuDivider,
            MenuItem(text.actionSearch, Glyph.SEARCH, "Ctrl+F", alsoOn = listOf("/")) {
                if (app.route !is Route.Quests) app.go(Route.Planner)
                app.openSearch()
            },
            MenuItem(text.actionSelectAll, Glyph.CHECK, "Ctrl+A", enabled = app.route is Route.Quests) {
                app.markAll(app.visibleQuests(state).map { it.id })
            },
            MenuDivider,
            MenuItem(text.actionCommandPalette, Glyph.COMMAND, "Ctrl+K") {
                app.overlay = if (app.overlay == Overlay.CommandPalette) null else Overlay.CommandPalette
            },
        )

    /**
     * What can be done to quests: the menu bar's Quest menu, the one behind a
     * right-click, and the "•••" over a quest's details.
     */
    public fun quest(ids: List<String>): List<MenuEntry> {
        val quests = ids.mapNotNull { state.quests[it] }
        val one = quests.singleOrNull()
        val open = quests.any { it.isOpen }
        val some = quests.isNotEmpty()
        val today = app.today
        fun onDay(label: String, shortcut: String?, date: LocalDate?) =
            MenuItem(label, shortcut = shortcut, enabled = open, checked = if (some) quests.all { it.dueDate == date } else null) {
                app.moveToDay(ids, date)
            }
        return listOf(
            MenuItem(text.actionComplete, Glyph.CHECK, "Space", enabled = open, alsoOn = listOf("C")) { app.complete(ids) },
            MenuItem(text.actionFail, Glyph.CROSS, "X", enabled = open) { app.fail(ids) },
            MenuItem(text.actionReopen, Glyph.UNDO, "O", enabled = quests.any { !it.isOpen }) { store.reopenAll(ids) },
            MenuItem(text.actionMarkWorked, Glyph.CLOCK, "G", enabled = open) {
                store.markWorked(ids)
                app.confirm(text.messageMarkedWorked)
            },
            MenuDivider,
            Submenu(
                text.menuPlanFor,
                Glyph.CALENDAR,
                listOf(
                    onDay(text.rescheduleToday, "T", today),
                    onDay(text.rescheduleTomorrow, "Shift+T", today.plusDays(1)),
                    onDay(text.reschedulePlusWeek, "W", today.plusWeeks(1)),
                    onDay(text.reschedulePlusMonth, "Shift+W", today.plusMonths(1)),
                    MenuDivider,
                    MenuItem(text.reschedulePickDay, shortcut = "Y", enabled = open) { app.overlay = Overlay.Reschedule(ids) },
                    MenuItem(text.rescheduleNextRepetition, enabled = quests.any { it.isOpen && it.isRepeating }) {
                        store.skipToNextRepetition(ids)
                    },
                    MenuDivider,
                    onDay(text.unscheduled, "0", null),
                ),
            ),
            Submenu(
                text.menuRate,
                Glyph.WEIGHT,
                listOf(
                    rating(text.fieldDifficulty, Difficulty.entries, quests, { it.difficulty }, text::difficulty) { store.setDifficultyForAll(ids, it) },
                    rating(text.fieldFear, Fear.entries, quests, { it.fear }, text::fear) { store.setFearForAll(ids, it) },
                    rating(text.fieldUrgency, Urgency.entries, quests, { it.urgency }, text::urgency) { store.setUrgencyForAll(ids, it) },
                ),
            ),
            MenuItem(text.actionSkills, Glyph.SPARK, "L", enabled = some) { app.overlay = Overlay.SkillPicker(ids) },
            Submenu(
                text.menuOrganise,
                Glyph.TREE,
                listOf(
                    MenuItem(text.actionMoveUnder, shortcut = "Shift+M", enabled = open) { app.overlay = Overlay.MoveUnder(ids) },
                    MenuItem(text.actionPromote, shortcut = "P", enabled = quests.any { it.parentId != null }) { store.moveUnder(ids, null) },
                    MenuItem(text.actionAddSubQuest, enabled = one?.isOpen == true) { one?.let(app::openSubQuest) },
                    MenuItem(text.actionShowInTree, shortcut = "Shift+P", enabled = one?.isOpen == true) {
                        one?.let { app.showInTree(it.id, state) }
                    },
                    MenuDivider,
                    MenuItem(text.actionPinToTop, shortcut = "[", enabled = open) { ids.forEach(store::pinToTop) },
                    MenuItem(text.actionPinToBottom, shortcut = "]", enabled = open) { ids.forEach(store::pinToBottom) },
                    MenuItem(text.actionClearPin, shortcut = "\\", enabled = quests.any { it.manualOrder != null }) { ids.forEach(store::clearPin) },
                ),
            ),
            MenuDivider,
            MenuItem(text.actionDuplicate, Glyph.COPY, "D", enabled = one != null) {
                one?.let { quest -> store.duplicateQuest(quest.id)?.let { app.selectedId = it } }
            },
            MenuItem(text.actionShareAsText, shortcut = "S", enabled = one != null) { one?.let(::copyAsText) },
            MenuItem(text.actionExportBranch, shortcut = "Shift+S", enabled = one != null) { one?.let { actions.exportBranch(it.id) } },
            MenuDivider,
            MenuItem(
                if (app.marked.isNotEmpty() && ids.toSet() == app.marked) text.actionClearSelection else text.actionSelect,
                shortcut = "M",
                enabled = some,
            ) {
                if (app.marked.isNotEmpty() && ids.toSet() == app.marked) app.clearMarks() else ids.forEach(app::toggleMark)
            },
            MenuItem(text.actionDelete, Glyph.TRASH, "Del", enabled = some, danger = true) { app.delete(ids) },
        )
    }

    private fun copyAsText(quest: Quest) {
        if (actions.copyText(QuestText.render(quest, state, text))) app.notify(text.messageCopied)
    }

    /** The same menu for a right-click, where a line that cannot be chosen is only in the way. */
    public fun questMenu(ids: List<String>): List<MenuEntry> = available(quest(ids))

    private fun available(entries: List<MenuEntry>): List<MenuEntry> = entries.mapNotNull { entry ->
        when (entry) {
            is MenuItem -> entry.takeIf { it.enabled }
            is Submenu -> entry.copy(entries = available(entry.entries).tidied()).takeIf { it.entries.isNotEmpty() }
            MenuDivider -> entry
        }
    }.tidied()

    /** One of the three ratings, ticked where every one of the quests already has it. */
    private fun <T> rating(
        name: String,
        scale: List<T>,
        quests: List<Quest>,
        of: (Quest) -> T,
        label: (T) -> String,
        set: (T) -> Unit,
    ): Submenu = Submenu(
        name,
        entries = scale.map { step ->
            MenuItem(label(step), enabled = quests.isNotEmpty(), checked = quests.isNotEmpty() && quests.all { of(it) == step }) { set(step) }
        },
    )

    private val view: List<MenuEntry>
        get() {
            val planning = app.planning
            val inTree = app.currentView == QuestView.PLAN
            val listed = app.route is Route.Quests && !planning && !inTree
            return listOf(
                MenuItem(text.actionSidebar, Glyph.SIDEBAR, "Ctrl+B", checked = app.sidebarOpen) { app.toggleSidebar() },
                MenuItem(
                    text.actionFullScreen,
                    shortcut = if (Os.isMac) "Ctrl+Meta+F" else "F11",
                    enabled = actions.toggleFullScreen != null,
                    checked = actions.isFullScreen(),
                ) { actions.toggleFullScreen?.invoke() },
                MenuDivider,
                MenuItem(text.actionThisWeek, Glyph.SUN, "H", enabled = planning, alsoOn = listOf("Home")) { app.planner.showThisWeek() },
                MenuItem(text.actionPreviousWeek, Glyph.CHEVRON_LEFT, "Ctrl+Left", enabled = planning, alsoOn = listOf("PageUp")) {
                    app.planner.turnPage(-1)
                },
                MenuItem(text.actionNextWeek, Glyph.CHEVRON_RIGHT, "Ctrl+Right", enabled = planning, alsoOn = listOf("PageDown")) {
                    app.planner.turnPage(1)
                },
                MenuItem(text.unscheduled, Glyph.PANEL, "U", enabled = planning, checked = app.planner.trayOpen) {
                    app.planner.showTray(!app.planner.trayOpen)
                },
                MenuDivider,
                MenuItem(text.actionWhatNow, Glyph.TARGET, "A") { app.openSuggester() },
                MenuItem(text.actionPickRandom, Glyph.SHUFFLE, "R", enabled = app.route is Route.Quests) {
                    app.selectRandom(app.visibleQuests(state), state)
                },
                MenuDivider,
                Submenu(text.sortBy, Glyph.SORT, sorting(enabled = listed)),
            ) + folding(enabled = inTree)
        }

    /** The branches of the tree, all at once. */
    public fun folding(enabled: Boolean = true): List<MenuEntry> = listOf(
        MenuItem(text.actionExpandAll, Glyph.CHEVRON_DOWN, enabled = enabled) { app.expandAll() },
        MenuItem(text.actionCollapseAll, Glyph.CHEVRON_RIGHT, enabled = enabled) { app.collapseAll(state) },
    )

    /** What a list can be sorted by; choosing the current one again turns it round. */
    public fun sorting(enabled: Boolean = true): List<MenuEntry> = SortKey.entries.map { key ->
        MenuItem(text.sortKey(key), enabled = enabled, checked = app.sort.key == key) {
            app.sort = when {
                app.sort.key == key -> app.sort.copy(direction = app.sort.direction.flipped())
                else -> app.sort.copy(key = key, direction = startingDirection(key))
            }
            if (key == SortKey.RANDOM) app.randomSeed = app.clock.nowMillis()
        }
    } + listOf(
        MenuDivider,
        MenuItem(text.sortAscending, enabled = enabled, checked = app.sort.direction == SortDirection.ASCENDING) {
            app.sort = app.sort.copy(direction = SortDirection.ASCENDING)
        },
        MenuItem(text.sortDescending, enabled = enabled, checked = app.sort.direction == SortDirection.DESCENDING) {
            app.sort = app.sort.copy(direction = SortDirection.DESCENDING)
        },
    )

    private val go: List<MenuEntry>
        get() {
            fun to(label: String, glyph: Glyph, shortcut: String?, route: Route) =
                MenuItem(label, glyph, shortcut, checked = app.route == route) { app.go(route) }
            fun to(view: QuestView, glyph: Glyph? = null, shortcut: String? = null, label: String = text.view(view)) =
                MenuItem(label, glyph, shortcut, checked = app.currentView == view) { app.goToView(view) }
            return listOf(
                to(QuestView.WEEK, Glyph.WEEK, "Ctrl+1"),
                to(QuestView.TODAY, Glyph.SUN, "Ctrl+2"),
                to(QuestView.ALL, Glyph.LIST, "Ctrl+3"),
                to(QuestView.REMINDERS, Glyph.BELL, "Ctrl+4"),
                to(QuestView.COMPLETED, Glyph.ARCHIVE, "Ctrl+5", text.navLogbook),
                to(QuestView.PLAN, Glyph.TREE, "Ctrl+6"),
                Submenu(
                    text.menuMoreLists,
                    entries = listOf(
                        QuestView.UPCOMING,
                        QuestView.OVERDUE,
                        QuestView.TOMORROW,
                        QuestView.NEXT,
                        QuestView.NO_DUE_DATE,
                        QuestView.LAST_SEVEN_DAYS,
                        QuestView.FAILED,
                    ).map { to(it) },
                ),
                MenuDivider,
                to(text.navStanding, Glyph.SHIELD, "Ctrl+0", Route.Standing),
                to(text.navSkills, Glyph.SPARK, "Ctrl+8", Route.Skills),
                to(text.navStats, Glyph.CHART, "Ctrl+9", Route.Insight),
                to(text.navScratchpad, Glyph.PENCIL, null, Route.Scratchpad),
                MenuDivider,
                to(text.navRewards, Glyph.GIFT, null, Route.Rewards),
                to(text.navShop, Glyph.BAG, "Ctrl+7", Route.Shop),
                to(text.navInventory, Glyph.BOX, null, Route.Inventory),
                MenuDivider,
                to(text.navProfile, Glyph.PERSON, null, Route.Profile),
                to(text.navSettings, Glyph.GEAR, "Ctrl+,", Route.Settings),
            )
        }

    private val window: List<MenuEntry>
        get() = listOfNotNull(
            actions.minimise?.let { MenuItem(text.actionMinimise, shortcut = "Ctrl+M", run = it) },
            actions.zoom?.let { MenuItem(text.actionZoom, run = it) },
        )

    private val help: List<MenuEntry>
        get() = listOf(MenuItem(text.navManual, Glyph.BOOK, "F1", alsoOn = listOf("?")) { app.toggleManual() })

    /** Every command there is: what the palette searches and the keyboard looks keys up in. */
    public val all: List<Command>
        get() = menus.flatMap { menu -> commands(listOf(menu.label), menu.entries) }

    private fun commands(path: List<String>, entries: List<MenuEntry>): List<Command> = entries.flatMap { entry ->
        when (entry) {
            is MenuItem -> listOf(Command(path, entry))
            is Submenu -> commands(path + entry.label, entry.entries)
            MenuDivider -> emptyList()
        }
    }

    /** The command a key gives here and now, or null when it means nothing at the moment. */
    public fun forKey(spec: String): MenuItem? =
        all.firstOrNull { it.item.shortcut == spec || spec in it.item.alsoOn }?.item?.takeIf { it.enabled }

    /** The end of a scale people mean first: biggest payout, latest finish, but A before Z. */
    private fun startingDirection(key: SortKey): SortDirection = when (key) {
        SortKey.NAME, SortKey.MANUAL, SortKey.DUE_DATE, SortKey.REMINDER, SortKey.DURATION, SortKey.XP_TO_NEXT_LEVEL -> SortDirection.ASCENDING
        else -> SortDirection.DESCENDING
    }
}
