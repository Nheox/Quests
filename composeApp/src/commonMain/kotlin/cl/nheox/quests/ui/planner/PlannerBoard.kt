package cl.nheox.quests.ui.planner

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.DayLoad
import cl.nheox.quests.domain.DayPlan
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.KeepInView
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.QuestTextField
import cl.nheox.quests.ui.components.QuickAddPreview
import cl.nheox.quests.ui.components.SectionHeading
import cl.nheox.quests.ui.components.StayAtTop
import cl.nheox.quests.ui.components.clickableRow
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * The week, a day at a time: what goes on which day, and whether it fits.
 *
 * Seven columns when the window has room for them. When it does not, today
 * keeps a column of its own as tall as the page, since that is the day most
 * worth reading, and the six after it are laid out beside it.
 */
@Composable
public fun PlannerBoard(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val board = remember(state.quests, app.planner.firstDay, app.today) { app.planBoard(state) }
    val days = board.days

    BoxWithConstraints(modifier.fillMaxSize().padding(start = Space.lg, end = Space.lg, bottom = Space.lg)) {
        val gap = Arrangement.spacedBy(Gap)
        val columns = columnsFor(maxWidth, days.size)
        val narrow = columns > 1 && maxWidth / columns < RoomyDayWidth

        @Composable
        fun Day(index: Int, modifier: Modifier) = DayCell(app, state, days[index], board, narrow, modifier)

        when (columns) {
            days.size -> Row(Modifier.fillMaxSize(), horizontalArrangement = gap) {
                days.indices.forEach { Day(it, Modifier.weight(1f).fillMaxHeight()) }
            }

            // A window this narrow scrolls, rather than squeezing a title to one word a line.
            1 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = gap) {
                days.indices.forEach { Day(it, Modifier.fillMaxWidth().height(StackedDayHeight)) }
            }

            else -> Row(Modifier.fillMaxSize(), horizontalArrangement = gap) {
                Day(0, Modifier.weight(1.12f).fillMaxHeight())
                Column(Modifier.weight(columns - 1f), verticalArrangement = gap) {
                    days.indices.drop(1).chunked(columns - 1).forEach { row ->
                        Row(Modifier.weight(1f), horizontalArrangement = gap) {
                            row.forEach { Day(it, Modifier.weight(1f).fillMaxHeight()) }
                        }
                    }
                }
            }
        }
    }
}

private val Gap = 10.dp
private val MinDayWidth = 160.dp

/** Narrower than this, a day has no room for words on its buttons. */
private val RoomyDayWidth = 196.dp
private val StackedDayHeight = 300.dp

/**
 * How many days to set side by side: all [days] when each has room for a
 * title, or else four or three, which divide the six after today evenly, or
 * just the one.
 */
private fun columnsFor(width: Dp, days: Int): Int {
    val fit = ((width + Gap) / (MinDayWidth + Gap)).toInt()
    return when {
        fit >= days -> days
        fit >= 4 -> 4
        fit == 3 -> 3
        else -> 1
    }
}

@Composable
private fun DayCell(app: AppState, state: QuestsState, plan: DayPlan, board: PlanBoard, narrow: Boolean, modifier: Modifier) {
    val text = strings
    val planner = app.planner
    val slot = remember(plan.date) { PlanSlot(plan.date) }
    val here by remember(slot) { derivedStateOf { planner.slot == slot } }
    val list = rememberLazyListState()

    // Where the selected quest is in this day's list, counting its headings.
    val lateLines = if (plan.late.isEmpty()) 0 else plan.late.size + 1
    val selectedLine by remember(plan) {
        derivedStateOf {
            val late = plan.late.indexOfFirst { it.id == app.selectedId }
            val planned = plan.planned.indexOfFirst { it.id == app.selectedId }
            if (late >= 0) late + 1 else if (planned >= 0) lateLines + planned else -1
        }
    }
    StayAtTop(list)
    KeepInView(list, selectedLine)

    PlanPlace(
        app = app,
        slot = slot,
        highlighted = here,
        onFocus = { app.planFocus(slot, app.store.state.value) },
        modifier = modifier,
    ) {
        DayHeader(app, plan)
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = list,
            contentPadding = PaddingValues(start = Space.sm, end = Space.sm, bottom = Space.sm),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (plan.late.isNotEmpty()) {
                item(key = "late") {
                    SectionHeading(text.overdue, count = plan.late.size, color = theme.danger) {
                        val move = { app.moveToDay(plan.late.map { it.id }, app.today) }
                        if (narrow) {
                            IconAction(Glyph.SUN, text.actionMoveToToday, onClick = move, size = 24.dp)
                        } else {
                            QuestButton(text.actionMoveToToday, onClick = move, style = ButtonStyle.QUIET, compact = true)
                        }
                    }
                }
                items(plan.late, key = { it.id }) { quest -> Card(app, state, quest, narrow, Modifier.animateItem()) }
            }
            items(plan.planned, key = { it.id }) { quest -> Card(app, state, quest, narrow, Modifier.animateItem()) }
            item(key = "add") { AddLine(app, slot, board) }
            items(plan.done, key = { it.id }) { quest -> DoneLine(app, quest, Modifier.animateItem()) }
        }
    }
}

@Composable
private fun Card(app: AppState, state: QuestsState, quest: Quest, narrow: Boolean, modifier: Modifier) {
    PlanCard(
        app = app,
        quest = quest,
        parentTitle = state.quest(quest.parentId)?.title,
        skill = state.skillsOf(quest).firstOrNull()?.let { theme.skill(it.id) },
        narrow = narrow,
        modifier = modifier,
    )
}

/**
 * Somewhere quests can be put: a day, or the column of those with no day yet.
 * Lights up while something is held over it, and carries an edge while the
 * keyboard is on it, so it is always clear where the next quest will land.
 */
@Composable
private fun PlanPlace(
    app: AppState,
    slot: PlanSlot,
    highlighted: Boolean,
    onFocus: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val drag = app.planner.drag
    DisposableEffect(drag, slot) { onDispose { drag.forget(slot) } }
    val under by remember(drag, slot) { derivedStateOf { drag.active && drag.over == slot } }
    val shape = RoundedCornerShape(Radii.lg)
    val fill by animateColorAsState(if (under) theme.accent.copy(alpha = 0.16f) else Color.Transparent, Motion.tween(Motion.SHORT))
    val edge = when {
        under -> theme.accent
        highlighted -> theme.borderStrong
        else -> Color.Transparent
    }
    Column(
        modifier
            .dropSlot(drag, slot)
            .background(theme.surface, shape)
            .background(fill, shape)
            .border(1.dp, edge, shape)
            .clickableRow(focusable = false, onClick = onFocus),
        content = content,
    )
}

@Composable
private fun DayHeader(app: AppState, plan: DayPlan) {
    val text = strings
    Column(
        Modifier.fillMaxWidth().padding(start = Space.md, end = Space.md, top = 10.dp, bottom = Space.sm),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            Text(
                text.dayName(plan.date, app.today),
                style = MaterialTheme.typography.titleSmall,
                color = if (plan.date == app.today) theme.accent else theme.text,
                maxLines = 1,
            )
            Text(
                text.dayDate(plan.date),
                style = MaterialTheme.typography.labelMedium,
                color = theme.textFaint,
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.height(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            LoadBar(plan.load, Modifier.weight(1f))
            if (plan.load.minutes > 0) {
                Text(
                    text.dayLoad(plan.load.minutes, plan.load.rough),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (plan.load.isOver) theme.warning else theme.textMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

/** How full the day is, against eight hours of work: a line that fills, and turns amber past the end. */
@Composable
internal fun LoadBar(load: DayLoad, modifier: Modifier = Modifier) {
    val track = theme.track
    val colour = if (load.isOver) theme.warning else theme.accent
    Box(
        modifier.fillMaxWidth().height(3.dp).drawBehind {
            val round = CornerRadius(size.height / 2f)
            drawRoundRect(track, cornerRadius = round)
            if (load.minutes > 0) {
                val width = (size.width * load.fullness.coerceAtMost(1f)).coerceAtLeast(size.height)
                drawRoundRect(colour, size = Size(width, size.height), cornerRadius = round)
            }
        },
    )
}

/**
 * Where a quest is typed straight onto its day. Closed, a quiet line at the
 * end of the day; open, a field that stays open for the next one, so a day
 * can be planned without leaving the keyboard.
 */
@Composable
internal fun AddLine(app: AppState, slot: PlanSlot, board: PlanBoard, modifier: Modifier = Modifier) {
    val text = strings
    val planner = app.planner
    val open by remember(slot) { derivedStateOf { planner.adding == slot } }
    if (!open) {
        val interaction = remember { MutableInteractionSource() }
        val hovered by interaction.collectIsHoveredAsState()
        val ink = if (hovered) theme.text else theme.textFaint
        Row(
            modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(if (hovered) theme.track else Color.Transparent, RoundedCornerShape(Radii.md))
                .clickableRow(interaction = interaction, focusable = false) { planner.startAdding(slot) }
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            QuestIcon(Glyph.PLUS, size = 11.dp, tint = ink)
            Text(text.actionAddQuest, style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1)
        }
        return
    }

    var line by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        QuestTextField(
            value = line,
            onValueChange = { line = it },
            placeholder = text.messageQuickAddPlaceholder,
            // Clicked away from with nothing typed, it is not wanted any more.
            onFocusChange = { focused -> if (!focused && line.isBlank() && planner.adding == slot) planner.stopAdding() },
            onImeAction = {
                val added = app.store.state.value.quests[app.addToPlan(line, slot)]
                if (added != null) {
                    line = ""
                    // A date in the line can send it to another week, out of sight.
                    if (board.slots.none { it.date == added.dueDate }) app.notify(text.addedOn(added.dueDate, app.today))
                }
            },
            modifier = Modifier.focusRequester(focus),
        )
        if (line.isNotBlank()) QuickAddPreview(line, app.today, Modifier.padding(horizontal = Space.xs))
    }
}

/**
 * Quests with no day yet, beside the week they are planned into. They are
 * dragged onto a day from here, and back here to take them off the calendar.
 */
@Composable
public fun PlanTray(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val text = strings
    val planner = app.planner
    val board = remember(state.quests, planner.firstDay, app.today) { app.planBoard(state) }
    val waiting = board.unscheduled
    val slot = PlanSlot.UNSCHEDULED
    val here by remember { derivedStateOf { planner.slot == slot } }
    val list = rememberLazyListState()
    val selectedLine by remember(waiting) { derivedStateOf { waiting.indexOfFirst { it.id == app.selectedId } } }
    KeepInView(list, if (selectedLine < 0) -1 else selectedLine + 1)

    PlanPlace(
        app = app,
        slot = slot,
        highlighted = here,
        onFocus = { app.planFocus(slot, app.store.state.value) },
        modifier = modifier.fillMaxSize(),
    ) {
        Row(
            Modifier.fillMaxWidth().height(Space.toolbarHeight).padding(start = Space.lg, end = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeading(text.unscheduled, Modifier.weight(1f), count = waiting.size)
            IconAction(Glyph.PANEL, text.actionHideUnscheduled, onClick = { planner.showTray(false) }, shortcut = "U")
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = list,
            contentPadding = PaddingValues(start = Space.md, end = Space.md, bottom = Space.md),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item(key = "add") { AddLine(app, slot, board) }
            items(waiting, key = { it.id }) { quest -> Card(app, state, quest, narrow = false, Modifier.animateItem()) }
        }
        PlanHint(empty = waiting.isEmpty())
    }
}

/** How a quest gets onto a day, at the foot of the ones that have none. */
@Composable
private fun PlanHint(empty: Boolean) {
    val text = strings
    Text(
        if (empty) text.unscheduledEmpty else text.unscheduledHint,
        style = MaterialTheme.typography.bodySmall,
        color = theme.textFaint,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.lg, vertical = Space.md),
    )
}
