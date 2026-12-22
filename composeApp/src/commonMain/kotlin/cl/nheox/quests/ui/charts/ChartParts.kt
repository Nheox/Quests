package cl.nheox.quests.ui.charts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.theme
import kotlin.math.ceil

/*
 * What the charts share.
 *
 * They are drawn by hand, with no chart library: a handful of short files
 * against a dependency that would bring its own look, its own animations and
 * its own release cadence. §8.1 asks a chart library to earn its place, and
 * this few charts do not let it.
 */

/** The part of a chart the pointer is on, and the last it was on, so that a note about it can fade instead of vanishing. */
@Stable
internal class Pointed<T : Any> {
    var now: T? by mutableStateOf(null)
        private set
    var last: T? by mutableStateOf(null)
        private set

    fun on(part: T?) {
        now = part
        if (part != null) last = part
    }
}

/**
 * Keeps [pointed] true as the pointer moves over a chart. [find] says which
 * part is at a point, and is generous: a gap belongs to one of the parts
 * beside it, so the note does not blink on the way from one to the next.
 */
internal fun <T : Any> Modifier.follow(pointed: Pointed<T>, key: Any?, find: PointerInputScope.(Offset) -> T?): Modifier =
    pointerInput(pointed, key) {
        val chart = this
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                val at = event.changes.firstOrNull()?.position
                pointed.on(if (event.type == PointerEventType.Exit || at == null) null else chart.find(at))
            }
        }
    }

/** A few words about the part of a chart that is pointed at. */
internal class ChartNote(val words: TextLayoutResult?, val alpha: State<Float>, val fill: Color, val edge: Color)

@Composable
internal fun <T : Any> rememberNote(pointed: Pointed<T>, words: (T) -> String): ChartNote {
    val style = MaterialTheme.typography.labelMedium.copy(color = theme.text)
    val measurer = rememberTextMeasurer()
    val last = pointed.last
    val laidOut = remember(last, style) { last?.let { measurer.measure(words(it), style, maxLines = 1) } }
    val alpha = animateFloatAsState(if (pointed.now != null) 1f else 0f, Motion.tween(Motion.SHORT))
    return ChartNote(laidOut, alpha, theme.floating, theme.borderStrong)
}

/**
 * Draws [note] centred on [x] and over [top], or under [bottom] where there is
 * no room over it, and never past the chart's sides.
 *
 * It is part of the chart's own picture. As an element laid over the chart it
 * would catch the pointer it follows, and flicker.
 */
internal fun DrawScope.drawNote(note: ChartNote, x: Float, top: Float, bottom: Float) {
    val words = note.words ?: return
    val alpha = note.alpha.value
    if (alpha == 0f) return
    val besides = Space.sm.toPx()
    val over = Space.xs.toPx()
    val gap = 6.dp.toPx()
    val box = Size(words.size.width + besides * 2, words.size.height + over * 2)
    val left = (x - box.width / 2f).coerceIn(0f, (size.width - box.width).coerceAtLeast(0f))
    val corner = Offset(left, if (top - gap - box.height >= 0f) top - gap - box.height else bottom + gap)
    val radius = CornerRadius(Radii.sm.toPx())
    drawRoundRect(note.fill, corner, box, radius, alpha = alpha)
    drawRoundRect(note.edge, corner, box, radius, style = Stroke(1.dp.toPx()), alpha = alpha)
    drawText(words, topLeft = corner + Offset(besides, over), alpha = alpha)
}

/** Where things go in a chart with its scale at the left and dates under it, [count] of them side by side. */
internal class PlotArea(val left: Float, val top: Float, val right: Float, val bottom: Float, private val count: Int) {
    val slot: Float = (right - left) / count.coerceAtLeast(1)

    fun centre(index: Int): Float = left + slot * (index + 0.5f)

    /** How far down something [share] of the way up the scale is. */
    fun height(share: Float): Float = bottom - (bottom - top) * share.coerceIn(0f, 1f)

    /** Which of them [x] is on, or -1 beside the plot. */
    fun indexAt(x: Float): Int = if (count == 0 || x < left || x > right) -1 else ((x - left) / slot).toInt().coerceAtMost(count - 1)
}

/**
 * What the lines across a chart stand for: round figures from nought to at
 * least [highest], few enough to read past.
 */
internal fun scaleFor(highest: Int): List<Int> {
    if (highest <= 0) return listOf(0, 10)
    val step = generateSequence(1) { it * 10 }.flatMap { sequenceOf(it, it * 2, it * 5) }.first { highest <= it.toLong() * 3 }
    return (0..ceil(highest.toDouble() / step).toInt()).map { it * step }
}

/** Writes one date in how many, so that none touches the next. */
internal fun labelEvery(widest: Float, gap: Float, slot: Float): Int = ceil((widest + gap) / slot).toInt().coerceAtLeast(1)
