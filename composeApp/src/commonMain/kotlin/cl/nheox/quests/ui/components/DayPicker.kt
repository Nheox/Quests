package cl.nheox.quests.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import java.time.LocalDate

/**
 * A day, chosen from the ones people mean most — today, tomorrow, a week from
 * now — or from the month. Choosing none takes the quest off the calendar.
 */
@Composable
public fun DayPicker(selected: LocalDate?, today: LocalDate, onPick: (LocalDate?) -> Unit, modifier: Modifier = Modifier) {
    val text = strings
    var month by remember { mutableStateOf(selected ?: today) }
    Column(modifier) {
        Row(Modifier.padding(start = Space.sm, end = Space.sm, top = Space.sm), horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            listOf(
                text.rescheduleToday to today,
                text.rescheduleTomorrow to today.plusDays(1),
                text.reschedulePlusWeek to today.plusWeeks(1),
            ).forEach { (label, day) -> ChoiceChip(label, selected = day == selected, onClick = { onPick(day) }) }
        }
        MonthGrid(month, selected, today, onSelect = { onPick(it) }, onMonthChange = { month = it })
        if (selected != null) {
            QuestButton(
                text.unscheduled,
                onClick = { onPick(null) },
                modifier = Modifier.padding(start = Space.sm, end = Space.sm, bottom = Space.sm),
                style = ButtonStyle.QUIET,
                compact = true,
            )
        }
    }
}
