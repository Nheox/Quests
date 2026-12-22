package cl.nheox.quests.ui.charts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.theme

/** One column of a [ColumnChart]. [note] is what it says when it is pointed at. */
public data class ChartColumn(
    val label: String,
    val value: Int,
    val note: String,
    /** The week or the day it is now, which the others are there to be compared with. */
    val current: Boolean = false,
)

/**
 * An amount for each week or day, on one scale from nought.
 *
 * The current one stands out and the ones before it stand back. One with
 * nothing in it keeps its place: to leave it out would turn a fortnight off
 * into an unbroken run.
 *
 * With [figures] it has a scale at its left, and its best and its current
 * column say how much they are. Without, it is small enough to sit beside the
 * number it is about.
 */
@Composable
public fun ColumnChart(
    columns: List<ChartColumn>,
    description: String,
    modifier: Modifier = Modifier,
    height: Dp = 168.dp,
    color: Color = theme.progression,
    figures: Boolean = true,
    figure: (Int) -> String = { it.toString() },
) {
    val scale = remember(columns) { scaleFor(columns.maxOfOrNull { it.value } ?: 0) }
    val top = if (figures) scale.last() else (columns.maxOfOrNull { it.value } ?: 0).coerceAtLeast(1)
    // Today's grows as quests are finished; the past does not change.
    val current = animateFloatAsState((columns.lastOrNull { it.current }?.value ?: 0).toFloat(), Motion.tween(Motion.MEDIUM))
    val past = color.copy(alpha = 0.42f)
    val rule = theme.border
    val empty = theme.track

    val measurer = rememberTextMeasurer()
    val quiet = MaterialTheme.typography.labelSmall.copy(color = theme.textFaint)
    val strong = MaterialTheme.typography.labelSmall.copy(color = theme.text)
    val dates = remember(columns, quiet, strong) { columns.map { measurer.measure(it.label, if (it.current) strong else quiet, maxLines = 1) } }
    val steps = remember(scale, quiet) { if (figures) scale.map { measurer.measure(figure(it), quiet) } else emptyList() }
    val best = columns.maxOfOrNull { it.value } ?: 0
    val amounts = remember(columns, strong) {
        columns.map { if (figures && it.value > 0 && (it.current || it.value == best)) measurer.measure(figure(it.value), strong) else null }
    }

    val pointed = remember(columns) { Pointed<ChartColumn>() }
    val note = rememberNote(pointed) { it.note }
    fun plot(size: Size, dp: Float) = PlotArea(
        left = if (figures) (steps.maxOfOrNull { it.size.width } ?: 0) + 10 * dp else 0f,
        top = if (figures) 18 * dp else 0f,
        right = size.width,
        bottom = size.height - (dates.maxOfOrNull { it.size.height } ?: 0) - 5 * dp,
        count = columns.size,
    )

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = description }
            .follow(pointed, columns) { at -> columns.getOrNull(plot(Size(size.width.toFloat(), size.height.toFloat()), density).indexAt(at.x)) },
    ) {
        val plot = plot(size, density)
        steps.forEachIndexed { index, figure ->
            val y = plot.height(scale[index].toFloat() / top)
            drawLine(rule, Offset(plot.left, y), Offset(plot.right, y), strokeWidth = 1.dp.toPx())
            drawText(figure, topLeft = Offset(plot.left - 8.dp.toPx() - figure.size.width, y - figure.size.height / 2f))
        }
        val width = minOf(plot.slot * 0.62f, 24.dp.toPx())
        columns.forEachIndexed { index, column ->
            val value = if (column.current) current.value else column.value.toFloat()
            val left = plot.centre(index) - width / 2f
            if (value > 0f) {
                val y = minOf(plot.height(value / top), plot.bottom - 2.dp.toPx())
                drawPath(columnShape(left, y, width, plot.bottom), if (column.current || column == pointed.now) color else past)
                amounts[index]?.let { drawText(it, topLeft = Offset(plot.centre(index) - it.size.width / 2f, y - it.size.height - 2.dp.toPx())) }
            } else if (!figures) {
                // Without lines across it, an empty day needs a mark of its own to be seen to be there.
                drawRect(empty, Offset(left, plot.bottom - 2.dp.toPx()), Size(width, 2.dp.toPx()))
            }
        }
        drawDates(dates, plot, every = if (figures) null else 1)
        pointed.last?.let {
            val index = columns.indexOf(it)
            if (index >= 0) {
                val y = plot.height(it.value.toFloat() / top)
                drawNote(note, x = plot.centre(index), top = y - if (amounts[index] != null) 14.dp.toPx() else 0f, bottom = plot.bottom)
            }
        }
    }
}

/** Rounded where it ends, and square where it stands. */
private fun columnShape(left: Float, top: Float, width: Float, bottom: Float): Path {
    val radius = CornerRadius(minOf(width / 2.5f, bottom - top))
    return Path().apply { addRoundRect(RoundRect(Rect(left, top, left + width, bottom), topLeft = radius, topRight = radius)) }
}

/** The dates under a chart. As many as there is room for, counted back from the last, which is now. */
internal fun DrawScope.drawDates(dates: List<TextLayoutResult>, plot: PlotArea, every: Int? = null) {
    val widest = (dates.maxOfOrNull { it.size.width } ?: 0).toFloat()
    val step = every ?: labelEvery(widest, 8.dp.toPx(), plot.slot)
    dates.forEachIndexed { index, date ->
        if ((dates.lastIndex - index) % step == 0) {
            val x = (plot.centre(index) - date.size.width / 2f).coerceAtMost(size.width - date.size.width)
            drawText(date, topLeft = Offset(x, plot.bottom + 5.dp.toPx()))
        }
    }
}
