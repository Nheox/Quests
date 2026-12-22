package cl.nheox.quests.ui.charts

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The sums behind the charts. */
class ChartsTest {

    @Test
    fun `a scale has round figures, holds the highest and is short`() {
        assertEquals(listOf(0, 10), scaleFor(0))
        assertEquals(listOf(0, 1), scaleFor(1))
        assertEquals(listOf(0, 50, 100, 150), scaleFor(130))
        assertEquals(listOf(0, 200, 400), scaleFor(400))
        (1..5_000).forEach { highest ->
            val scale = scaleFor(highest)
            assertTrue(scale.last() >= highest, "$highest")
            assertTrue(scale.size in 2..4, "$highest: $scale")
        }
    }

    @Test
    fun `dates are thinned out until none touches the next`() {
        assertEquals(1, labelEvery(widest = 30f, gap = 10f, slot = 40f))
        assertEquals(2, labelEvery(widest = 30f, gap = 10f, slot = 39f))
        assertEquals(4, labelEvery(widest = 30f, gap = 10f, slot = 10f))
    }

    @Test
    fun `the pointer is on a column, or on none beside the plot`() {
        val plot = PlotArea(left = 20f, top = 0f, right = 120f, bottom = 50f, count = 4)
        assertEquals(listOf(-1, 0, 1, 3, 3, -1), listOf(19f, 20f, 50f, 119f, 120f, 121f).map(plot::indexAt))
        assertEquals(32.5f, plot.centre(0))
        assertEquals(listOf(50f, 25f, 0f, 0f), listOf(0f, 0.5f, 1f, 2f).map(plot::height))
    }

    @Test
    fun `the corners of the radar are spread evenly and never level with the middle`() {
        (3..12).forEach { count ->
            val ways = List(count) { direction(it, count) }
            assertTrue(abs(ways.sumOf { it.x.toDouble() }) < 1e-3 && abs(ways.sumOf { it.y.toDouble() }) < 1e-3, "$count")
            // There a name would have only the width beside the chart, which is the least room there is.
            assertTrue(ways.none { abs(it.y) < 0.05f }, "$count")
        }
    }

    @Test
    fun `the radar leaves room for every name`() {
        val size = Size(400f, 300f)
        val labels = List(6) { IntSize(80, 20) }
        val radius = radarRadius(size, labels, gap = 8f)
        assertTrue(radius > 0f)
        labels.forEachIndexed { index, label ->
            val way = direction(index, labels.size)
            fun outer(along: Float, extent: Int) = abs(along) * (radius + 8f) + extent * (1f + abs(along)) / 2f
            assertTrue(outer(way.x, label.width) <= size.width / 2f + 0.01f || abs(way.x) < 0.05f)
            assertTrue(outer(way.y, label.height) <= size.height / 2f + 0.01f || abs(way.y) < 0.05f)
        }
        assertEquals(0f, radarRadius(Size(50f, 50f), labels, gap = 8f), "with no room there is no chart, and no crash")
    }
}
