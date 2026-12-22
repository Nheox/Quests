package cl.nheox.quests.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * The step meter used for difficulty and fear.
 *
 * Bars, not chips with words in them: a seven-step bar for difficulty and a
 * four-step bar for fear are distinguishable at a glance by *length* before
 * colour is even considered, which is what makes a dense list scannable — and
 * what keeps it readable for someone who cannot tell the two ramps apart by
 * hue.
 */
@Composable
public fun StepMeter(
    filled: Int,
    total: Int,
    color: Color,
    modifier: Modifier = Modifier,
    stepWidth: Dp = 3.dp,
    stepHeight: Dp = 12.dp,
    gap: Dp = 2.dp,
) {
    val empty = theme.text.copy(alpha = 0.16f)
    Canvas(
        modifier = modifier
            .width(stepWidth * total + gap * (total - 1))
            .height(stepHeight),
    ) {
        val stepPx = stepWidth.toPx()
        val gapPx = gap.toPx()
        for (index in 0 until total) {
            // Each step grows a little taller than the last, so "how far along
            // this scale" is legible without counting.
            val barHeight = size.height * (0.5f + 0.5f * ((index + 1).toFloat() / total))
            drawRoundRect(
                color = if (index < filled) color else empty,
                topLeft = Offset(index * (stepPx + gapPx), size.height - barHeight),
                size = Size(stepPx, barHeight),
                cornerRadius = CornerRadius(1.dp.toPx()),
            )
        }
    }
}

@Composable
public fun DifficultyMeter(difficulty: Difficulty, modifier: Modifier = Modifier) {
    val text = strings
    StepMeter(
        filled = difficulty.index + 1,
        total = Difficulty.entries.size,
        color = theme.of(difficulty),
        modifier = modifier.semantics { contentDescription = text.difficulty(difficulty) },
    )
}

/**
 * Fear, as a flame and its steps. No fear is the default and the common case;
 * drawing nothing for it keeps a list quiet and makes any fear at all stand out.
 */
@Composable
public fun FearMark(fear: Fear, modifier: Modifier = Modifier) {
    if (fear == Fear.NONE) return
    val text = strings
    val colour = theme.of(fear)
    Row(
        modifier.semantics { contentDescription = text.fear(fear) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xxs),
    ) {
        QuestIcon(Glyph.FLAME, size = 12.dp, tint = colour)
        StepMeter(filled = fear.index, total = Fear.entries.size - 1, color = colour, stepHeight = 10.dp)
    }
}

/** What a quest pays, in the colour of progress: plain figures, so that a column of them reads as one. */
@Composable
public fun XpLabel(xp: Int, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.labelMedium) {
    Text(strings.xpAmount(xp), style = style, color = theme.progression, textAlign = TextAlign.End, maxLines = 1, modifier = modifier)
}
