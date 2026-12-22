package cl.nheox.quests.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Workload
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Arriving
import cl.nheox.quests.ui.Commands
import cl.nheox.quests.ui.LocalWindowChrome
import cl.nheox.quests.ui.Overlay
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.EmptyState
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.MenuButton
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.QuestTextField
import cl.nheox.quests.ui.components.ScreenHeader
import cl.nheox.quests.ui.components.SegmentSwitch
import cl.nheox.quests.ui.components.floating
import cl.nheox.quests.ui.planner.PlanBoard
import cl.nheox.quests.ui.planner.PlannerBoard
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * Every way of looking at quests: the week, the tree, and the flat lists.
 *
 * One screen for all of them, so the bar across the top — and with it the
 * search being typed there — stays put while what is under it changes.
 */
@Composable
public fun QuestsScreen(app: AppState, state: QuestsState, commands: Commands, modifier: Modifier = Modifier) {
    val view = app.currentView ?: return
    Column(modifier.fillMaxSize()) {
        if (app.planning) {
            PlannerHeader(app, remember(state.quests, app.planner.firstDay, app.today) { app.planBoard(state) }, commands)
            Arriving(view) { PlannerBoard(app, state) }
            return@Column
        }

        val found = remember(state, view, app.sort, app.searchQuery, app.searchOpen, app.skillFilter, app.randomSeed, app.today, app.treeCollapsed) {
            app.visibleQuests(state)
        }
        if (app.searchOpen) SearchHeader(app, found.size) else ListHeader(app, state, view, found, commands)
        Arriving(if (app.searching) "search" else view) {
            when {
                found.isEmpty() -> NothingHere(app, state, view)
                view == QuestView.PLAN && !app.searching -> QuestTree(app, state)
                else -> QuestList(app, state, app.sections(state))
            }
        }
    }
}

/** The week's own bar: which days these are, how much is on them, and the ways to other days. */
@Composable
private fun PlannerHeader(app: AppState, board: PlanBoard, commands: Commands) {
    val text = strings
    if (app.searchOpen) {
        SearchHeader(app, found = null)
        return
    }
    val days = board.days
    val open = days.flatMap { it.planned }
    val range = text.weekRange(days.first().date, days.last().date)
    ScreenHeader(
        text.view(QuestView.WEEK),
        subtitle = range + " · " + text.workSummary(open.size, days.sumOf { it.load.minutes }, days.any { it.load.rough }),
        shorter = listOf(range, text.weekRangeShort(days.first().date, days.last().date)),
    ) {
        // Comes and goes, so it is the outermost: the others stay where they were clicked.
        if (!app.planner.isThisWeek) {
            QuestButton(text.navToday, onClick = { app.planner.showThisWeek() }, style = ButtonStyle.QUIET, compact = true, shortcut = "H")
        }
        IconAction(Glyph.CHEVRON_LEFT, text.actionPreviousWeek, onClick = { app.planner.turnPage(-1) }, shortcut = "Ctrl+Left")
        IconAction(Glyph.CHEVRON_RIGHT, text.actionNextWeek, onClick = { app.planner.turnPage(1) }, shortcut = "Ctrl+Right")
        PlannerSwitch(app)
        SearchAndMore(app)
        // Open, it has its own way to close.
        if (!app.planner.trayOpen) {
            IconAction(Glyph.PANEL, text.actionShowUnscheduled, onClick = { app.planner.showTray(true) }, shortcut = "U")
        }
        NewQuestButton(commands)
    }
}

/** The week as days, or as one list of everything ahead. */
@Composable
private fun PlannerSwitch(app: AppState) {
    val text = strings
    SegmentSwitch(
        options = listOf(text.viewWeek to Glyph.WEEK, text.viewList to Glyph.LIST),
        selected = if (app.currentView == QuestView.WEEK) 0 else 1,
        onSelect = { app.goToView(if (it == 0) QuestView.WEEK else QuestView.UPCOMING) },
    )
}

@Composable
private fun ListHeader(app: AppState, state: QuestsState, view: QuestView, found: List<Quest>, commands: Commands) {
    val text = strings
    val skill = state.skill(app.skillFilter)
    ScreenHeader(
        title = skill?.name ?: listTitle(view, text),
        subtitle = when {
            view.isHistory -> text.countQuests(found.size)
            view == QuestView.TODAY -> text.longDate(app.today) + " · " + summary(state, found, text)
            else -> summary(state, found, text)
        },
        shorter = listOfNotNull(text.longDate(app.today).takeIf { view == QuestView.TODAY }),
    ) {
        if (skill != null) {
            QuestButton(text.actionShowAll, onClick = { app.clearSkillFilter() }, glyph = Glyph.CROSS, compact = true)
        }
        when (view) {
            QuestView.UPCOMING -> PlannerSwitch(app)
            QuestView.ALL, QuestView.PLAN -> SegmentSwitch(
                options = listOf(text.viewList to Glyph.LIST, text.viewTree to Glyph.TREE),
                selected = if (view == QuestView.PLAN) 1 else 0,
                onSelect = { index ->
                    // The same quests, drawn differently: the cursor stays on the one it was on.
                    val selected = app.selectedId
                    app.goToView(if (index == 1) QuestView.PLAN else QuestView.ALL)
                    app.selectedId = selected
                },
            )

            QuestView.COMPLETED, QuestView.FAILED -> SegmentSwitch(
                options = listOf(text.view(QuestView.COMPLETED) to Glyph.CHECK, text.view(QuestView.FAILED) to Glyph.CROSS),
                selected = if (view == QuestView.FAILED) 1 else 0,
                onSelect = { app.goToView(if (it == 1) QuestView.FAILED else QuestView.COMPLETED) },
            )

            else -> Unit
        }
        if (view == QuestView.PLAN) {
            MenuButton(Glyph.DOTS, text.actionMore) { commands.folding() }
        } else {
            MenuButton(Glyph.SORT, text.sortedBy(text.sortKey(app.sort.key))) { commands.sorting() }
        }
        SearchAndMore(app)
        if (!view.isHistory) NewQuestButton(commands)
    }
}

internal val QuestView.isHistory: Boolean
    get() = this == QuestView.COMPLETED || this == QuestView.FAILED || this == QuestView.LAST_SEVEN_DAYS

private fun listTitle(view: QuestView, text: Strings): String = when (view) {
    QuestView.UPCOMING -> text.view(QuestView.WEEK)
    QuestView.PLAN -> text.view(QuestView.ALL)
    QuestView.COMPLETED, QuestView.FAILED -> text.navLogbook
    else -> text.view(view)
}

private fun summary(state: QuestsState, quests: List<Quest>, text: Strings): String {
    val load = Workload(state.quests.values).of(quests)
    return text.workSummary(quests.size, load.minutes, load.rough)
}

/** What every bar over a list of quests has: search, and what to do when it is not clear what to do. */
@Composable
private fun SearchAndMore(app: AppState) {
    val text = strings
    IconAction(Glyph.SEARCH, text.actionSearch, onClick = { app.openSearch() }, shortcut = "Ctrl+F")
    IconAction(Glyph.TARGET, text.actionWhatNow, onClick = { app.openSuggester() }, shortcut = "A")
}

@Composable
private fun NewQuestButton(commands: Commands) {
    val new = commands.newHere
    QuestButton(new.label, onClick = new.run, glyph = Glyph.PLUS, style = ButtonStyle.PRIMARY, shrinks = true, shortcut = new.shortcut)
}

/** The bar while searching: the field takes its whole width, over whichever list was showing. */
@Composable
private fun SearchHeader(app: AppState, found: Int?) {
    val text = strings
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = LocalWindowChrome.current.titleBar)
            .height(Space.toolbarHeight)
            .padding(start = Space.xl + LocalWindowChrome.current.leading, end = Space.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        QuestTextField(
            value = app.searchQuery,
            onValueChange = { app.searchQuery = it },
            placeholder = text.messageSearchPlaceholder,
            leading = Glyph.SEARCH,
            modifier = Modifier.weight(1f).widthIn(max = 560.dp).focusRequester(focus),
        )
        if (found != null && app.searching) {
            Text(text.countQuests(found), style = MaterialTheme.typography.labelMedium, color = theme.textMuted)
        }
        QuestButton(text.actionDone, onClick = { app.closeSearch() }, shortcut = "Esc")
    }
}

/** An empty list, said in a way that fits why it is empty, with the way to put something in it. */
@Composable
private fun NothingHere(app: AppState, state: QuestsState, view: QuestView) {
    val text = strings
    val fresh = state.quests.isEmpty()
    val (message, hint) = when {
        app.searching -> text.messageNoResults to text.searchHint
        app.skillFilter != null -> text.messageNoSkillQuests to null
        fresh -> text.questsEmpty to text.questsEmptyHint
        view == QuestView.TODAY -> text.messageNothingDueToday to text.todayEmptyHint
        view == QuestView.OVERDUE -> text.messageNoOverdue to null
        view == QuestView.UPCOMING -> text.messageNothingUpcoming to null
        view == QuestView.REMINDERS -> text.messageNoReminders to null
        view == QuestView.COMPLETED -> text.logbookEmpty to null
        else -> text.messageNoQuests to null
    }
    EmptyState(
        message,
        glyph = when {
            app.searching -> Glyph.SEARCH
            view == QuestView.OVERDUE -> Glyph.CHECK
            view == QuestView.TODAY -> Glyph.SUN
            view == QuestView.REMINDERS -> Glyph.BELL
            view.isHistory -> Glyph.ARCHIVE
            else -> Glyph.INBOX
        },
        hint = hint,
        action = if (app.searching || view.isHistory || view == QuestView.REMINDERS || view == QuestView.OVERDUE) {
            null
        } else {
            {
                Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    QuestButton(text.actionNewQuest, onClick = { app.openQuickAdd() }, glyph = Glyph.PLUS)
                    if (view == QuestView.TODAY) QuestButton(text.actionPlanTheWeek, onClick = { app.goToView(QuestView.WEEK) }, glyph = Glyph.WEEK)
                }
            }
        },
    )
}

/**
 * What can be done to the quests that are marked, over the foot of the list
 * while any are, so choosing the first one does not push the others down.
 */
@Composable
internal fun SelectionBar(app: AppState, commands: Commands, modifier: Modifier = Modifier) {
    val text = strings
    val ids = app.marked.toList()
    Row(
        modifier
            .shadow(12.dp, RoundedCornerShape(Radii.lg))
            .floating()
            .padding(start = Space.md, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text.countSelected(ids.size),
            style = MaterialTheme.typography.labelLarge,
            color = theme.text,
            modifier = Modifier.padding(end = Space.sm),
        )
        QuestButton(text.actionComplete, onClick = { app.complete(ids) }, glyph = Glyph.CHECK, shortcut = "Space")
        QuestButton(text.menuPlanFor, onClick = { app.overlay = Overlay.Reschedule(ids) }, glyph = Glyph.CALENDAR, shortcut = "Y")
        MenuButton(Glyph.DOTS, text.actionMore) { commands.questMenu(ids) }
        IconAction(Glyph.CROSS, text.actionClearSelection, onClick = { app.clearMarks() }, shortcut = "Esc")
    }
}
