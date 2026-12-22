package cl.nheox.quests.ui.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.DayPlan
import cl.nheox.quests.domain.Planner
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.components.clickableRow
import cl.nheox.quests.ui.components.focusRing
import cl.nheox.quests.ui.components.overhang
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * How full each of the next seven days is, a line to a day: the planner in
 * miniature, for where the planner itself is not on screen. A click on a day
 * goes to it.
 */
@Composable
internal fun WeekAhead(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val days = remember(state.quests, app.today) { Planner.week(state.quests.values, app.today, app.clock) }
    Column(modifier) {
        days.forEach { Day(app, it, Modifier.overhang(Space.sm)) }
    }
}

@Composable
private fun Day(app: AppState, plan: DayPlan, modifier: Modifier) {
    val text = strings
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.md)
    Row(
        modifier
            .fillMaxWidth()
            .height(28.dp)
            .background(if (hovered) theme.track else Color.Transparent, shape)
            .focusRing(shape)
            .clickableRow(interaction = interaction) { app.planDay(plan.date) }
            .padding(horizontal = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        Text(
            text.dayName(plan.date, app.today),
            style = MaterialTheme.typography.labelMedium,
            color = if (plan.date == app.today) theme.accent else theme.text,
            maxLines = 1,
            modifier = Modifier.width(76.dp),
        )
        LoadBar(plan.load, Modifier.weight(1f))
        Text(
            if (plan.load.minutes > 0) text.dayLoad(plan.load.minutes, plan.load.rough) else text.dayFree,
            style = MaterialTheme.typography.labelMedium,
            color = if (plan.load.isOver) theme.warning else if (plan.load.minutes > 0) theme.textMuted else theme.textFaint,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(64.dp),
        )
    }
}
