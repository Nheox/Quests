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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.theme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** One corner of a [RadarChart]. [value] runs from 0 to 1: the caller says what all of it is. */
public data class RadarAxis(val label: String, val value: Float, val color: Color, val note: String = label)

/** Fewer corners than this make a line, which says nothing about balance. */
public const val RADAR_MIN: Int = 3

/**
 * The shape several skills make together, each a corner of it: which way the
 * work leans, at a glance.
 *
 * The names go round the outside, and the shape is as large as they leave it
 * room to be, so none of them is ever cut off at the edge.
 */
@Composable
public fun RadarChart(
    axes: List<RadarAxis>,
    description: String,
    modifier: Modifier = Modifier,
    height: Dp = 232.dp,
    surface: Color = theme.surface,
) {
    val grid = theme.border
    val rim = theme.borderStrong
    val shape = theme.accent
    val measurer = rememberTextMeasurer()
    val names = MaterialTheme.typography.labelSmall.copy(color = theme.textMuted, textAlign = TextAlign.Center)
    val pointed = remember(axes) { Pointed<RadarAxis>() }
    val note = rememberNote(pointed) { it.note }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = description }
            .follow(pointed, axes) { at ->
                // A turn of the pointer round the middle is enough: a dot is too small to have to be on.
                val from = at - Offset(size.width / 2f, size.height / 2f)
                axes.indices.maxByOrNull { direction(it, axes.size).let { d -> d.x * from.x + d.y * from.y } }?.let(axes::get)
            },
    ) {
        val room = Constraints(maxWidth = (size.width * 0.3f).toInt())
        val labels = axes.map { measurer.measure(it.label, names, overflow = TextOverflow.Ellipsis, maxLines = 2, constraints = room) }
        val gap = 9.dp.toPx()
        val radius = radarRadius(size, labels.map { it.size }, gap)
        val middle = Offset(size.width / 2f, size.height / 2f)
        fun corner(index: Int, share: Float) = middle + direction(index, axes.size) * (radius * share)
        fun outline(share: (Int) -> Float) = Path().apply {
            axes.indices.forEach { index ->
                val at = corner(index, share(index))
                if (index == 0) moveTo(at.x, at.y) else lineTo(at.x, at.y)
            }
            close()
        }

        for (ring in 1..RINGS) drawPath(outline { ring.toFloat() / RINGS }, if (ring == RINGS) rim else grid, style = Stroke(1.dp.toPx()))
        axes.indices.forEach { drawLine(grid, middle, corner(it, 1f), strokeWidth = 1.dp.toPx()) }

        // Nothing at all is still drawn a little way out, or the shape would fall in on itself.
        val reach = { index: Int -> 0.06f + 0.94f * axes[index].value.coerceIn(0f, 1f) }
        val filled = outline(reach)
        drawPath(filled, shape.copy(alpha = 0.18f))
        drawPath(filled, shape, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
        axes.forEachIndexed { index, axis ->
            val at = corner(index, reach(index))
            drawCircle(surface, radius = 6.dp.toPx(), center = at)
            drawCircle(axis.color, radius = if (axis == pointed.now) 5.dp.toPx() else 4.dp.toPx(), center = at)
        }
        labels.forEachIndexed { index, label ->
            val way = direction(index, axes.size)
            val at = corner(index, 1f) + way * gap
            drawText(label, topLeft = Offset(at.x + (way.x - 1f) * label.size.width / 2f, at.y + (way.y - 1f) * label.size.height / 2f))
        }
        pointed.last?.let {
            val index = axes.indexOf(it)
            if (index >= 0) corner(index, reach(index)).let { at -> drawNote(note, at.x, at.y - 5.dp.toPx(), at.y + 5.dp.toPx()) }
        }
    }
}

private const val RINGS = 4

/**
 * Which way corner [index] of [count] is, as a step of one.
 *
 * The first is at the top, except where that would put two of them level with
 * the middle, with the least room there is for a name: then they all go half
 * a turn on.
 */
internal fun direction(index: Int, count: Int): Offset {
    val turn = 2 * PI / count
    val angle = -PI / 2 + turn * index + if (count % 4 == 0) turn / 2 else 0.0
    return Offset(cos(angle).toFloat(), sin(angle).toFloat())
}

/** The largest radius that leaves room for every label outside its corner. */
internal fun radarRadius(size: Size, labels: List<IntSize>, gap: Float): Float = labels.mapIndexed { index, label ->
    val way = direction(index, labels.size)
    // A label sits past its corner by as much of itself as its direction points that way.
    fun reach(half: Float, along: Float, extent: Int): Float =
        if (abs(along) < 0.05f) Float.MAX_VALUE else (half - extent * (1f + abs(along)) / 2f) / abs(along) - gap
    minOf(reach(size.width / 2f, way.x, label.width), reach(size.height / 2f, way.y, label.height))
}.minOrNull()?.coerceAtLeast(0f) ?: 0f
