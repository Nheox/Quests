package cl.nheox.quests

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.ui.theme.Palette
import cl.nheox.quests.ui.theme.QuestColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The Q of the app's icon, on the grid of `packaging/icon/quests.svg` and in
 * its colours: a ring that starts just past twelve and runs round the left, as
 * a hand writes it, and then the tail. [burst] is what a finished one throws
 * off: it goes from 0 to 1, where nothing is left of it.
 */
internal fun DrawScope.drawMark(colors: QuestColors, ring: Float, tail: Float, burst: Float = 1f) {
    val unit = size.minDimension / GRID
    val radius = RADIUS * unit
    val width = WIDTH * unit
    val box = Rect(center, radius)

    drawCircle(colors.track, radius, center, style = Stroke(width))
    if (ring > 0f) {
        val sweep = -227f * ring
        drawGlow(box, FROM, sweep, reach = width / 2 + 100 * unit, Palette.gold.copy(alpha = if (colors.isDark) 0.42f else 0.3f))
        val gold = Brush.verticalGradient(listOf(GOLD_LIT, Palette.gold, GOLD_DEEP), box.top, box.bottom)
        drawArc(gold, FROM, sweep, useCenter = false, box.topLeft, box.size, style = Stroke(width, cap = StrokeCap.Round))
    }
    if (tail > 0f) {
        val out = towards(45f)
        val teal = Brush.linearGradient(listOf(TEAL_LIT, TEAL_DEEP), center + out * (196 * unit), center + out * (404 * unit))
        drawLine(teal, center + out * (196 * unit), center + out * ((196 + 208 * tail) * unit), 84 * unit, StrokeCap.Round)
    }
    if (burst < 1f) {
        val left = 1 - burst
        val edge = radius + width / 2
        drawCircle(Palette.gold.copy(alpha = 0.55f * left), edge + 170 * unit * burst, center, style = Stroke((3 + 14 * left) * unit))
        repeat(SPARKS) { spark ->
            val reach = edge + (40 + 50 * (spark * 7 % 5)) * unit * burst
            val at = center + towards(GOLDEN_ANGLE * spark) * reach
            val colour = if (spark % 3 == 0) Palette.teal else Palette.gold
            drawCircle(colour.copy(alpha = (left * 2).coerceAtMost(1f)), (11 + 5 * (spark % 3)) * unit * sqrt(left), at)
        }
    }
}

/** Which way [degrees] is, clockwise from three o'clock. */
private fun towards(degrees: Float): Offset = (degrees * PI.toFloat() / 180).let { Offset(cos(it), sin(it)) }

/**
 * The light a stroke round [box] throws, [reach] to either side of its middle:
 * a ring of it, and half a disc at each end so that it goes round the ends.
 */
private fun DrawScope.drawGlow(box: Rect, from: Float, sweep: Float, reach: Float, colour: Color) {
    val radius = box.width / 2
    val fading = listOf(0f to 1f, 0.2f to 0.66f, 0.4f to 0.38f, 0.6f to 0.17f, 0.8f to 0.045f, 1f to 0f)
        .map { (away, light) -> away to colour.copy(alpha = colour.alpha * light) }
    val across = (fading.reversed().map { (away, light) -> -away to light } + fading.drop(1))
        .map { (away, light) -> (radius + reach * away) / (radius + reach) to light }
    val ring = Brush.radialGradient(*across.toTypedArray(), center = box.center, radius = radius + reach)
    drawArc(ring, from, sweep, useCenter = false, box.topLeft, box.size, style = Stroke(2 * reach))

    listOf(from to from, from + sweep to from + sweep - 180).forEach { (end, outwards) ->
        val at = box.center + towards(end) * radius
        val disc = Rect(at, reach)
        val light = Brush.radialGradient(*fading.toTypedArray(), center = at, radius = reach)
        drawArc(light, outwards, 180f, useCenter = true, disc.topLeft, disc.size)
    }
}

/**
 * The planner, faint, as the room the window is in: seven days with their
 * quests, fading out towards the middle and the bottom, where the words are.
 * The bars over the days fill up one after the other with [filled].
 */
internal fun DrawScope.drawWeekBehind(colors: QuestColors, filled: Float) {
    fun Dp.px() = toPx()
    val soft = CornerRadius(2.dp.px())
    fun bar(colour: Color, at: Offset, width: Float, height: Dp) = drawRoundRect(colour, at, Size(width, height.px()), soft)

    drawRect(Brush.verticalGradient(listOf(colors.surface, colors.background)))
    val margin = 14.dp.px()
    val gap = 8.dp.px()
    val top = 40.dp.px()
    val width = (size.width - 2 * margin - 6 * gap) / WEEK.size
    WEEK.forEachIndexed { day, quests ->
        val x = margin + day * (width + gap)
        drawRoundRect(colors.text.copy(alpha = 0.035f), Offset(x, top), Size(width, size.height - top), CornerRadius(8.dp.px()))
        bar(colors.text.copy(alpha = 0.3f), Offset(x + gap, top + 10.dp.px()), width * 0.42f, 4.dp)
        val load = (quests.sumOf { it.height } / 240f).coerceAtMost(1f) * (filled * WEEK.size - day).coerceIn(0f, 1f)
        bar(colors.track, Offset(x + gap, top + 22.dp.px()), width - 2 * gap, 3.dp)
        if (load > 0f) bar(colors.accent, Offset(x + gap, top + 22.dp.px()), (width - 2 * gap) * load, 3.dp)
        var y = top + 34.dp.px()
        quests.forEach { quest ->
            drawQuest(colors, quest, Offset(x + 5.dp.px(), y), Size(width - 10.dp.px(), quest.height.dp.px()))
            y += (quest.height + 6).dp.px()
        }
    }

    // What is said in the window stands on a plain ground, with a little warmth where the mark is.
    val ground = colors.background
    val words = Offset(size.width / 2, size.height * 0.44f)
    drawRect(Brush.radialGradient(0f to ground, 0.52f to ground.copy(alpha = 0.96f), 1f to ground.copy(alpha = 0.2f), center = words, radius = size.width * 0.62f))
    drawRect(Brush.verticalGradient(0.62f to ground.copy(alpha = 0f), 0.88f to ground))
    val warmth = Palette.gold.copy(alpha = if (colors.isDark) 0.13f else 0.1f)
    drawRect(Brush.radialGradient(listOf(warmth, warmth.copy(alpha = 0f)), Offset(size.width / 2, size.height * 0.3f), size.width * 0.34f))
}

private fun DrawScope.drawQuest(colors: QuestColors, quest: Faint, at: Offset, card: Size) {
    val dot = 1.dp.toPx()
    drawRoundRect(if (colors.isDark) colors.floating else colors.card, at, card, CornerRadius(5 * dot))
    drawRoundRect(colors.stripe(quest.stripe), at, Size(2.5f * dot, card.height), CornerRadius(1.5f * dot))
    drawRoundRect(colors.borderStrong, at + Offset(8 * dot, 8 * dot), Size(8 * dot, 8 * dot), CornerRadius(2.5f * dot), Stroke(dot))
    repeat(quest.height / 14) { line ->
        val width = card.width * if (line % 2 == 0) 0.52f else 0.34f
        drawRoundRect(colors.text.copy(alpha = 0.22f), at + Offset(21 * dot, (10 + 11 * line) * dot), Size(width, 3.5f * dot), CornerRadius(2 * dot))
    }
}

/** A quest too far away to read: how tall it is, and which colour is down its side. */
private class Faint(val height: Int, val stripe: Int)

private val WEEK = listOf(
    listOf(Faint(44, 0), Faint(30, 1), Faint(44, 3), Faint(30, 0), Faint(44, 2), Faint(30, 3), Faint(44, 1)),
    listOf(Faint(30, 2), Faint(44, 1), Faint(30, 0), Faint(44, 0), Faint(44, 3)),
    listOf(Faint(44, 1), Faint(30, 3), Faint(44, 2), Faint(30, 1)),
    listOf(Faint(30, 0), Faint(44, 2), Faint(30, 1)),
    listOf(Faint(44, 3), Faint(30, 0), Faint(44, 1), Faint(30, 2)),
    listOf(Faint(30, 1), Faint(44, 0), Faint(44, 2), Faint(30, 3), Faint(44, 1), Faint(30, 0)),
    listOf(Faint(44, 2), Faint(30, 3), Faint(30, 1), Faint(44, 0), Faint(30, 2)),
)

private fun QuestColors.stripe(which: Int): Color = when (which) {
    0 -> accent
    1 -> progression
    2 -> of(Difficulty.entries[4])
    else -> of(Difficulty.entries[2])
}

private const val GRID = 1024f
private const val RADIUS = 296f
private const val WIDTH = 78f
private const val FROM = 272f
private const val SPARKS = 18

/** What a sunflower puts between its seeds: however many there are, no two share a direction. */
private const val GOLDEN_ANGLE = 137.5f

// The icon's two colours, a step to either side.
private val GOLD_LIT = Color(0xFFF0CB82)
private val GOLD_DEEP = Color(0xFFD0903A)
private val TEAL_LIT = Color(0xFF5CD3CA)
private val TEAL_DEEP = Color(0xFF35A89E)
