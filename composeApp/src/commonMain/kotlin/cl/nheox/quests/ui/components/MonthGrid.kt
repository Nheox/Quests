package cl.nheox.quests.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * A month to pick a day from, written here rather than taken from Material.
 *
 * Material3's `DatePicker` is experimental across Compose Multiplatform
 * versions, is tuned for a touch target, and is several hundred dp tall. This
 * one fits a popover, and will not change shape under a dependency bump.
 */
@Composable
public fun MonthGrid(
    month: LocalDate,
    selected: LocalDate?,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onMonthChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Names from the strings, not the system locale: the app is in English
    // (§1.1), and a Spanish month over English buttons reads as a bug.
    val text = strings
    Column(modifier.padding(Space.sm)) {
        Row(Modifier.width(DayCell * 7), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text.monthYear(YearMonth.from(month)),
                style = MaterialTheme.typography.titleSmall,
                color = theme.text,
                modifier = Modifier.weight(1f).padding(horizontal = Space.sm),
            )
            IconAction(Glyph.CHEVRON_LEFT, text.previousMonth, size = 24.dp, onClick = { onMonthChange(month.minusMonths(1)) })
            IconAction(Glyph.CHEVRON_RIGHT, text.nextMonth, size = 24.dp, onClick = { onMonthChange(month.plusMonths(1)) })
        }
        Row(Modifier.padding(vertical = Space.xs)) {
            // Monday-based, which is both the ISO week and the Chilean one.
            DayOfWeek.entries.forEach { day ->
                Text(
                    text.weekdayInitial(day),
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textFaint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(DayCell),
                )
            }
        }
        // Six weeks whatever the month, so the grid never changes height
        // under the pointer while paging through the year.
        val monday = month.withDayOfMonth(1).let { it.minusDays(it.dayOfWeek.value - 1L) }
        repeat(6) { week ->
            Row {
                repeat(7) { weekday ->
                    val date = monday.plusDays(week * 7L + weekday)
                    Day(date, inMonth = date.month == month.month, chosen = date == selected, today = date == today, onSelect)
                }
            }
        }
    }
}

private val DayCell = 32.dp

@Composable
private fun Day(date: LocalDate, inMonth: Boolean, chosen: Boolean, today: Boolean, onSelect: (LocalDate) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.md - 1.dp)
    Box(
        Modifier
            .size(DayCell)
            .padding(1.dp)
            .background(if (chosen) theme.accent else if (hovered) theme.track else Color.Transparent, shape)
            .then(if (today && !chosen) Modifier.border(1.dp, theme.accent, shape) else Modifier)
            .focusRing(shape)
            .clickableRow(interaction = interaction) { onSelect(date) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            date.dayOfMonth.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = when {
                chosen -> theme.onAccent
                today -> theme.accent
                inMonth -> theme.text
                else -> theme.textFaint.copy(alpha = 0.6f)
            },
        )
    }
}
