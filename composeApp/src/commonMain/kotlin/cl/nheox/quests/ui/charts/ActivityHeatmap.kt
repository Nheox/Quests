package cl.nheox.quests.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Dates
import cl.nheox.quests.domain.DayActivity
import cl.nheox.quests.domain.Standing
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.ChronoUnit

/** Where one day sits in the grid: columns are ISO weeks, rows Monday to Sunday. */
internal data class HeatmapCell(
    val day: DayActivity,
    val column: Int,
    val row: Int,
)

/** A month name over the column holding that month's first day. */
internal data class MonthLabel(
    val column: Int,
    val month: Month,
)

internal data class HeatmapLayout(
    val columns: Int,
    val cells: List<HeatmapCell>,
    val months: List<MonthLabel>,
)

/** Columns a month label needs to itself, so "Sep" and "Oct" never touch. */
internal const val MONTH_LABEL_COLUMNS: Int = 3

/**
 * Lays consecutive days out as a calendar grid.
 *
 * A column is an ISO week, Monday at the top, so 84 days ending on a Thursday
 * fill thirteen columns: the first holds the oldest Friday to Sunday, the last
 * Monday to today, and between them they make up the one week the eleven full
 * columns leave over. Nothing is drawn for the days after today.
 *
 * Each month is named over the column its first day falls in, plus the month
 * the grid opens in — unless the next name would crowd it.
 */
internal fun heatmapLayout(days: List<DayActivity>): HeatmapLayout {
    if (days.isEmpty()) return HeatmapLayout(columns = 0, cells = emptyList(), months = emptyList())
    val firstWeek = Dates.startOfWeek(days.first().date)
    val cells = days.map { day ->
        HeatmapCell(
            day = day,
            column = ChronoUnit.WEEKS.between(firstWeek, Dates.startOfWeek(day.date)).toInt(),
            row = day.date.dayOfWeek.value - 1,
        )
    }
    val starts = cells.filter { it.day.date.dayOfMonth == 1 }.map { MonthLabel(it.column, it.day.date.month) }
    val opening = MonthLabel(0, days.first().date.month)
    val months = when {
        starts.firstOrNull()?.let { it.column < MONTH_LABEL_COLUMNS } == true -> starts
        else -> listOf(opening) + starts
    }
    return HeatmapLayout(columns = cells.last().column + 1, cells = cells, months = months)
}

private val DayGutter = 32.dp
private val MonthRow = 18.dp

/** Cell plus gap, at its smallest and largest: legible at one end, not bloated at the other. */
private val MinPitch = 12.dp
private val MaxPitch = 26.dp

/** The share of a pitch the gap takes, so cells and gaps scale together. */
private const val GAP_SHARE = 0.17f

/** The room for one day, gap included, that fits [columns] weeks beside the names of the days in [available]. */
internal fun heatmapPitch(available: Dp, columns: Int): Dp =
    ((available - DayGutter) / columns.coerceAtLeast(1)).coerceIn(MinPitch, MaxPitch)

/** How far from the card's own colour to the full accent each shade is, after the one for a day with nothing in it. */
private val HeatStops = listOf(0.35f, 0.58f, 0.8f, 1f)

/** The [Standing.HEAT_LEVELS] shades. An empty day has one too, so the grid reads as a calendar before there is anything in it. */
@Composable
private fun heatShades(): List<Color> {
    val card = theme.card
    val full = theme.accent
    return listOf(theme.track) + HeatStops.map { lerp(card, full, it) }
}

/** The days named beside the grid. Seven names on rows this small would sit on top of one another. */
private val NamedDays = listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY)

/**
 * The last twelve weeks (§7.4): a square a day, darker or brighter by the XP
 * earned in it, with today outlined.
 *
 * It grows with the room there is, up to a size past which it would only be
 * bigger. Pointing at a day says what it held. To a screen reader it is
 * [description], the totals it adds up to, instead of eighty-four squares.
 */
@Composable
public fun ActivityHeatmap(days: List<DayActivity>, today: LocalDate, description: String, modifier: Modifier = Modifier) {
    val text = strings
    val grid = remember(days) { heatmapLayout(days) }
    val byPlace = remember(grid) { grid.cells.associateBy { it.column to it.row } }
    val scale = remember(days) { Standing.heatScale(days) }
    val shades = heatShades()
    val todayEdge = theme.text
    val pointedEdge = theme.textMuted

    val measurer = rememberTextMeasurer()
    val names = MaterialTheme.typography.labelSmall.copy(color = theme.textFaint)
    val weekdays = remember(names, text) { NamedDays.map { it.value - 1 to measurer.measure(text.weekdayShort(it), names) } }
    val months = remember(grid, names, text) { grid.months.map { it.column to measurer.measure(text.monthShort(it.month), names) } }

    val pointed = remember(grid) { Pointed<HeatmapCell>() }
    val note = rememberNote(pointed) { text.heatmapDay(it.day.date, it.day.xp, it.day.completed) }

    Canvas(
        modifier
            .semantics { contentDescription = description }
            .sizedFor(grid.columns)
            .follow(pointed, grid) { at ->
                val pitch = (size.width - DayGutter.toPx()) / grid.columns.coerceAtLeast(1)
                val column = kotlin.math.floor((at.x - DayGutter.toPx()) / pitch).toInt()
                val row = kotlin.math.floor((at.y - MonthRow.toPx()) / pitch).toInt()
                byPlace[column to row]
            },
    ) {
        val left = DayGutter.toPx()
        val top = MonthRow.toPx()
        val pitch = (size.width - left) / grid.columns.coerceAtLeast(1)
        val square = pitch * (1f - GAP_SHARE)
        val radius = CornerRadius(square * 0.2f)

        months.forEach { (column, name) -> drawText(name, topLeft = Offset(left + column * pitch, 0f)) }
        weekdays.forEach { (row, name) -> drawText(name, topLeft = Offset(0f, top + row * pitch + (square - name.size.height) / 2f)) }
        grid.cells.forEach { cell ->
            val corner = Offset(left + cell.column * pitch, top + cell.row * pitch)
            drawRoundRect(shades[Standing.heatLevel(cell.day, scale)], corner, Size(square, square), radius)
            if (cell.day.date == today) outline(corner, square, radius, todayEdge)
        }
        pointed.now?.let { outline(Offset(left + it.column * pitch, top + it.row * pitch), square, radius, pointedEdge) }
        pointed.last?.let {
            val above = top + it.row * pitch
            drawNote(note, x = left + it.column * pitch + square / 2f, top = above, bottom = above + square)
        }
    }
}

private fun DrawScope.outline(corner: Offset, square: Float, radius: CornerRadius, colour: Color) {
    val width = 1.5.dp.toPx()
    drawRoundRect(colour, corner + Offset(width / 2f, width / 2f), Size(square - width, square - width), radius, style = Stroke(width))
}

/** As wide as there is room for, within reason, and as tall as that makes seven days. */
private fun Modifier.sizedFor(columns: Int): Modifier = layout { grid, constraints ->
    val pitch = heatmapPitch(constraints.maxWidth.toDp(), columns)
    val width = (DayGutter + pitch * columns).roundToPx()
    val height = (MonthRow + pitch * 7).roundToPx()
    val placed = grid.measure(Constraints.fixed(width, height))
    layout(width, height) { placed.place(0, 0) }
}

/** What the shades mean, from none to most. */
@Composable
public fun HeatmapKey(modifier: Modifier = Modifier) {
    val text = strings
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(text.heatmapLess, style = MaterialTheme.typography.labelSmall, color = theme.textFaint, modifier = Modifier.padding(end = Space.xxs))
        heatShades().forEach { Box(Modifier.size(9.dp).background(it, RoundedCornerShape(2.dp))) }
        Text(text.heatmapMore, style = MaterialTheme.typography.labelSmall, color = theme.textFaint, modifier = Modifier.padding(start = Space.xxs))
    }
}
