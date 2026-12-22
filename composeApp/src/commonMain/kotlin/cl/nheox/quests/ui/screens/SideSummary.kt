package cl.nheox.quests.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import cl.nheox.quests.domain.Standing
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.WhatNow
import cl.nheox.quests.ui.planner.WeekAhead
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * What is beside a list while no quest is chosen from it: what to do next, and
 * how full the days ahead are. Beside the logbook, how the week has gone.
 *
 * The column is there on any window with the room, so that choosing a quest
 * changes what is in it and never moves the list.
 */
@Composable
internal fun SideSummary(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val text = strings
    val history = app.currentView?.isHistory == true
    Column(modifier.fillMaxSize()) {
        PaneBar {
            Text(
                if (history) text.statsThisWeek else text.actionWhatNow,
                style = MaterialTheme.typography.titleMedium,
                color = theme.text,
                modifier = Modifier.weight(1f),
            )
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Space.lg).padding(bottom = Space.lg)) {
            if (history) {
                WeekBehind(app, state)
            } else {
                // The sidebar beside it says how much energy there is.
                WhatNow(app, state, showEnergy = !app.sidebarBeside)
                Text(
                    text.weekAhead,
                    style = MaterialTheme.typography.titleSmall,
                    color = theme.text,
                    modifier = Modifier.padding(top = Space.xl, bottom = Space.sm),
                )
                WeekAhead(app, state)
            }
        }
    }
}

/** What was finished this week, given up on, and earned. */
@Composable
private fun WeekBehind(app: AppState, state: QuestsState) {
    val text = strings
    val week = remember(state, app.today) { Standing.weekOverWeek(state, app.clock) }
    val days = remember(state, app.today) { Standing.currentWeek(state, app.clock) }
    val failed = remember(state, app.today) {
        val monday = days.first().date
        state.failures.count { !it.at.atZone(app.clock.zone()).toLocalDate().isBefore(monday) }
    }
    listOf(
        text.statsCompleted to text.countQuests(days.sumOf { it.completed }),
        text.statsFailed to text.countQuests(failed),
        text.xp to text.xpAmount(week.thisWeek),
    ).forEach { (label, value) ->
        Row(Modifier.fillMaxWidth().padding(vertical = Space.xs)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = theme.textMuted, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelLarge, color = theme.text)
        }
    }
    Text(
        text.weekVsLast(week.thisWeek, week.lastWeek),
        style = MaterialTheme.typography.bodySmall,
        color = theme.textFaint,
        modifier = Modifier.padding(top = Space.xs),
    )
}
