package cl.nheox.quests.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Balance
import cl.nheox.quests.domain.Dates
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Skill
import cl.nheox.quests.domain.Standing
import cl.nheox.quests.domain.StandingSummary
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.LocalQuestMenu
import cl.nheox.quests.ui.Overlay
import cl.nheox.quests.ui.Route
import cl.nheox.quests.ui.WhatNow
import cl.nheox.quests.ui.charts.ActivityHeatmap
import cl.nheox.quests.ui.charts.ChartColumn
import cl.nheox.quests.ui.charts.ColumnChart
import cl.nheox.quests.ui.charts.HeatmapKey
import cl.nheox.quests.ui.charts.LevelRing
import cl.nheox.quests.ui.charts.ProgressRing
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.CompleteBox
import cl.nheox.quests.ui.components.EmptyState
import cl.nheox.quests.ui.components.Figure
import cl.nheox.quests.ui.components.FigureTile
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.Panel
import cl.nheox.quests.ui.components.PanelRow
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.ScreenHeader
import cl.nheox.quests.ui.components.ScrollingPage
import cl.nheox.quests.ui.components.Split
import cl.nheox.quests.ui.components.XpLabel
import cl.nheox.quests.ui.components.contextMenu
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/** From this width on, the cards stand side by side. */
private val SideBySide = 720.dp

private val PageWidth = 1040.dp

/** At most this many of today's quests are listed. The rest are one click away, in Today. */
private const val TODAY_ROWS = 8

/**
 * Standing (§7.5): one page that answers "where do I stand?", in place of a
 * notification that says so at a set hour and is gone.
 *
 * The three figures of the day come first: how much of today is done, what
 * the week has earned so far, and how far the next level is. Under them, what
 * is late and what today holds, next to what to take up now. Last, what was
 * done over twelve weeks, and the skills about to level.
 *
 * A late quest is listed under Overdue and not again under Today, so nothing
 * is here twice except where it is also a suggestion.
 */
@Composable
public fun StandingScreen(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val text = strings
    val summary = remember(state, app.now) { Standing.summarise(state, app.clock) }
    val late = remember(state, app.now) { state.openQuests.filter { Dates.isOverdue(it.dueDate, it.dueTime, app.clock) }.map { it.id }.toSet() }

    Column(modifier.fillMaxSize()) {
        ScreenHeader(text.navStanding, subtitle = text.longDate(app.today)) {
            QuestButton(text.actionPlanTheWeek, onClick = { app.go(Route.Planner) }, glyph = Glyph.WEEK, shortcut = "Ctrl+1")
            QuestButton(text.actionNewQuest, onClick = { app.openQuickAdd() }, glyph = Glyph.PLUS, style = ButtonStyle.PRIMARY, shortcut = "N")
        }
        ScrollingPage(width = PageWidth) {
            Split(SideBySide) { place ->
                TodayTile(summary, place(1f))
                WeekTile(app, summary, place(1f))
                LevelTile(state, place(1f))
            }
            Split(SideBySide, Modifier.padding(vertical = Space.md), level = false) { place ->
                Column(place(1.2f), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                    if (summary.overdueCount > 0) OverduePanel(app, state, summary)
                    TodayPanel(app, state, summary.todayQuests.filter { it.id !in late })
                }
                Panel(text.actionWhatNow, place(1f)) {
                    // The sidebar says how much energy there is, while it is open.
                    WhatNow(app, state, showEnergy = !app.sidebarBeside)
                }
            }
            Split(SideBySide) { place ->
                ActivityPanel(app, summary, place(1.2f))
                ClosestSkillsPanel(app, summary.closestSkills, place(1f))
            }
        }
    }
}

@Composable
private fun TodayTile(summary: StandingSummary, modifier: Modifier) {
    val text = strings
    val today = summary.today
    val late = summary.overdueCount
    FigureTile(
        label = text.navToday,
        value = text.todayProgress(today.done, today.total),
        modifier = modifier,
        detail = if (late > 0) text.overdueCount(late) else text.messageNoOverdue,
        detailColour = if (late > 0) theme.danger else theme.textMuted,
    ) {
        ProgressRing(today.fraction, diameter = RingSize, stroke = 5.dp, color = theme.accent) {
            if (today.total > 0 && today.open == 0) QuestIcon(Glyph.CHECK, size = 20.dp, tint = theme.accent)
        }
    }
}

/** What the week has earned, against the last, and day by day beside it. */
@Composable
private fun WeekTile(app: AppState, summary: StandingSummary, modifier: Modifier) {
    val text = strings
    val days = remember(summary.weekDays, app.today, text) {
        summary.weekDays.map { day ->
            ChartColumn(
                label = text.weekdayInitial(day.date.dayOfWeek),
                value = day.xp,
                note = text.heatmapDay(day.date, day.xp, day.completed),
                current = day.date == app.today,
            )
        }
    }
    FigureTile(
        label = text.standingXpThisWeek,
        value = text.xpAmount(summary.week.thisWeek),
        modifier = modifier,
        // A quieter week is told in the same grey as a better one. It is information, and a tracker that scolds gets closed.
        detail = text.weekVsLast(summary.week.thisWeek, summary.week.lastWeek),
        after = true,
    ) {
        ColumnChart(
            columns = days,
            description = days.joinToString { it.note },
            modifier = Modifier.width(128.dp),
            height = RingSize + 8.dp,
            figures = false,
        )
    }
}

@Composable
private fun LevelTile(state: QuestsState, modifier: Modifier) {
    val text = strings
    val level = Balance.levelForXp(state.totalXp)
    FigureTile(
        label = text.level,
        value = text.xpAmount(state.totalXp.toInt()),
        modifier = modifier,
        detail = text.xpUntilLevel(Balance.xpForLevel(level + 1) - state.totalXp, level + 1),
    ) {
        LevelRing(level, Balance.progressToNextLevel(state.totalXp), diameter = RingSize)
    }
}

private val RingSize = 52.dp

/** What is late, worst first, each with the way to take it up today. */
@Composable
private fun OverduePanel(app: AppState, state: QuestsState, summary: StandingSummary) {
    val text = strings
    Panel(text.overdue, titleColour = theme.danger, count = summary.overdueCount) {
        summary.worstOverdue.forEach { quest ->
            QuestLine(app, state, quest) {
                if (quest.dueDate != app.today) {
                    IconAction(Glyph.SUN, text.actionMoveToToday, onClick = { app.moveToDay(listOf(quest.id), app.today) })
                }
            }
        }
        val more = summary.overdueCount - summary.worstOverdue.size
        if (more > 0) MoreLine(text.moreCount(more)) { app.goToView(QuestView.TODAY) }
    }
}

/** Today's quests that are not late: what is left to do, then what has been done. */
@Composable
private fun TodayPanel(app: AppState, state: QuestsState, quests: List<Quest>) {
    val text = strings
    val listed = remember(quests) { quests.sortedByDescending { it.isOpen } }
    Panel(text.navToday, count = quests.count { it.isOpen }.takeIf { it > 0 }) {
        if (listed.isEmpty()) {
            EmptyState(text.messageNothingDueToday, glyph = Glyph.SUN, hint = text.todayEmptyHint, compact = true)
            return@Panel
        }
        listed.take(TODAY_ROWS).forEach { QuestLine(app, state, it) }
        if (listed.size > TODAY_ROWS) MoreLine(text.moreCount(listed.size - TODAY_ROWS)) { app.goToView(QuestView.TODAY) }
    }
}

/**
 * A quest on this page. Its box finishes it here, and a click anywhere else
 * on it goes to it in the list it belongs to.
 */
@Composable
private fun QuestLine(app: AppState, state: QuestsState, quest: Quest, action: @Composable RowScope.() -> Unit = {}) {
    val menu = LocalQuestMenu.current
    PanelRow(onClick = { app.open(quest) }, modifier = Modifier.contextMenu { menu(quest.id) }, height = if (quest.isOpen) 44.dp else 34.dp) {
        CompleteBox(quest.state, onClick = { app.toggleDone(quest) })
        Column(Modifier.weight(1f).padding(start = Space.xs)) {
            Text(
                quest.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (quest.isOpen) theme.text else theme.textMuted,
                textDecoration = if (quest.isOpen) null else TextDecoration.LineThrough,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = rowMeta(app, state, quest)
            if (quest.isOpen && meta.isNotEmpty()) {
                Text(meta, style = MaterialTheme.typography.bodySmall, color = theme.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        action()
        if (quest.isOpen) XpLabel(quest.projectedXp())
    }
}

@Composable
private fun MoreLine(words: String, onClick: () -> Unit) {
    PanelRow(onClick, height = 28.dp) {
        Text(words, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
    }
}

/** Twelve weeks of days, and what they add up to. */
@Composable
private fun ActivityPanel(app: AppState, summary: StandingSummary, modifier: Modifier) {
    val text = strings
    Panel(text.standingLastTwelveWeeks, modifier, trailing = { HeatmapKey() }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
            ActivityHeatmap(
                days = summary.activity,
                today = app.today,
                description = text.heatmapDescription(summary.activityXp, summary.activeDays, summary.activity.lastOrNull()?.xp ?: 0),
                // No wider than it has to be, so the figures stay beside it.
                modifier = Modifier.weight(1f, fill = false),
            )
            Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                Figure(text.xp, text.xpAmount(summary.activityXp))
                Figure(text.statActiveDays, text.outOf(summary.activeDays, summary.activity.size))
                Figure(text.statsStreak, text.daysCount(summary.streakDays))
            }
        }
    }
}

/** The skills a quest or two would take up a level, nearest first. A click shows what there is to do in one. */
@Composable
private fun ClosestSkillsPanel(app: AppState, skills: List<Skill>, modifier: Modifier) {
    val text = strings
    Panel(text.standingClosestSkill, modifier) {
        if (skills.isEmpty()) {
            EmptyState(text.skillsEmpty, glyph = Glyph.SPARK, compact = true) {
                QuestButton(text.actionNewSkill, glyph = Glyph.PLUS, onClick = {
                    app.go(Route.Skills)
                    app.overlay = Overlay.SkillForm()
                })
            }
            return@Panel
        }
        skills.forEach { skill ->
            PanelRow(onClick = { app.showSkill(skill.id) }) {
                LevelRing(skill.level, skill.progressToNextLevel, diameter = 32.dp, color = theme.skill(skill.id))
                Column(Modifier.weight(1f).padding(start = Space.xs)) {
                    Text(skill.name, style = MaterialTheme.typography.bodyLarge, color = theme.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text.xpUntilLevel(skill.xpToNextLevel, skill.level + 1),
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textMuted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
