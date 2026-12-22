package cl.nheox.quests.ui.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.theme

/** A share of something in one week, or null where there was nothing to take a share of. */
public data class RatePoint(val label: String, val rate: Float?, val note: String)

/**
 * A share, week by week, on a scale from none to all.
 *
 * A week with no answer breaks the line. A line drawn straight across it would
 * be an answer made up.
 */
@Composable
public fun RateChart(
    points: List<RatePoint>,
    description: String,
    percent: (Float) -> String,
    modifier: Modifier = Modifier,
    height: Dp = 168.dp,
    color: Color = theme.accent,
) {
    val rule = theme.border
    val aim = theme.borderStrong
    val surface = theme.card
    val measurer = rememberTextMeasurer()
    val quiet = MaterialTheme.typography.labelSmall.copy(color = theme.textFaint)
    val strong = MaterialTheme.typography.labelSmall.copy(color = theme.text)
    val dates = remember(points, quiet, strong) {
        points.mapIndexed { index, point -> measurer.measure(point.label, if (index == points.lastIndex) strong else quiet, maxLines = 1) }
    }
    val steps = remember(quiet) { Scale.map { it to measurer.measure(percent(it), quiet) } }
    val last = points.indexOfLast { it.rate != null }
    val amount = remember(points, strong) { points.getOrNull(last)?.rate?.let { measurer.measure(percent(it), strong) } }

    val pointed = remember(points) { Pointed<RatePoint>() }
    val note = rememberNote(pointed) { it.note }
    fun plot(size: Size, dp: Float) = PlotArea(
        left = steps.maxOf { it.second.size.width } + 10 * dp,
        top = 18 * dp,
        right = size.width,
        bottom = size.height - (dates.maxOfOrNull { it.size.height } ?: 0) - 5 * dp,
        count = points.size,
    )

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = description }
            .follow(pointed, points) { at -> points.getOrNull(plot(Size(size.width.toFloat(), size.height.toFloat()), density).indexAt(at.x)) },
    ) {
        val plot = plot(size, density)
        steps.forEach { (share, figure) ->
            val y = plot.height(share)
            drawLine(rule, Offset(plot.left, y), Offset(plot.right, y), strokeWidth = 1.dp.toPx())
            drawText(figure, topLeft = Offset(plot.left - 8.dp.toPx() - figure.size.width, y - figure.size.height / 2f))
        }
        val hovered = pointed.now?.let(points::indexOf) ?: -1
        if (hovered >= 0) drawLine(aim, Offset(plot.centre(hovered), plot.top), Offset(plot.centre(hovered), plot.bottom), strokeWidth = 1.dp.toPx())

        runs(points).forEach { run ->
            val line = Path()
            run.forEachIndexed { step, index ->
                val at = Offset(plot.centre(index), plot.height(points[index].rate ?: 0f))
                if (step == 0) line.moveTo(at.x, at.y) else line.lineTo(at.x, at.y)
            }
            drawPath(line, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            // A week between two without an answer has no line to be seen by.
            if (run.size == 1) dot(plot, run.first(), points, color, surface)
        }
        if (last >= 0) dot(plot, last, points, color, surface)
        if (hovered >= 0) dot(plot, hovered, points, color, surface)
        if (amount != null && hovered < 0) {
            val x = (plot.centre(last) - amount.size.width / 2f).coerceAtMost(size.width - amount.size.width)
            drawText(amount, topLeft = Offset(x, plot.height(points[last].rate ?: 0f) - amount.size.height - 7.dp.toPx()))
        }
        drawDates(dates, plot)
        pointed.last?.let {
            val index = points.indexOf(it)
            val y = plot.height(it.rate ?: 0f)
            if (index >= 0) drawNote(note, x = plot.centre(index), top = y - 4.dp.toPx(), bottom = y + 4.dp.toPx())
        }
    }
}

private val Scale = listOf(0f, 0.5f, 1f)

private fun DrawScope.dot(plot: PlotArea, index: Int, points: List<RatePoint>, color: Color, surface: Color) {
    val at = Offset(plot.centre(index), plot.height(points[index].rate ?: return))
    drawCircle(surface, radius = 6.dp.toPx(), center = at)
    drawCircle(color, radius = 4.dp.toPx(), center = at)
}

/** The places in [points] that follow on from one another, each run by itself. */
internal fun runs(points: List<RatePoint>): List<List<Int>> {
    val out = mutableListOf<MutableList<Int>>()
    points.forEachIndexed { index, point ->
        if (point.rate == null) return@forEachIndexed
        if (out.lastOrNull()?.last() == index - 1) out.last() += index else out += mutableListOf(index)
    }
    return out
}
