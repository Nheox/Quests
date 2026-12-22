package cl.nheox.quests.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.theme

/**
 * A rating on a scale: steps that fill up to the chosen one, and its name.
 *
 * Used for difficulty, fear and urgency. A dropdown would hide the scale, and
 * a row of seven words turns three ratings into twenty-one things to read; the
 * steps show where a quest sits, and only the one word that applies. Pointing
 * at a step previews it, name and all, before anything is clicked.
 *
 * One stop for the Tab key, with ← and → along the scale, rather than seven.
 */
@Composable
public fun <T> StepSelector(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    tint: (T) -> Color,
    modifier: Modifier = Modifier,
) {
    val chosen = options.indexOf(selected).coerceAtLeast(0)
    var preview by remember { mutableIntStateOf(-1) }
    val shown = if (preview >= 0) preview else chosen
    val colour = tint(options[shown])
    Row(
        modifier
            .fillMaxWidth()
            .focusRing()
            .onPreviewKeyEvent { event ->
                val step = when (event.key) {
                    Key.DirectionLeft -> -1
                    Key.DirectionRight -> 1
                    else -> 0
                }
                if (step == 0 || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                options.getOrNull(chosen + step)?.let(onSelect)
                true
            }
            .focusable(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            options.forEachIndexed { index, option ->
                val interaction = remember { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                LaunchedEffect(hovered) {
                    if (hovered) preview = index else if (preview == index) preview = -1
                }
                // Taller than it looks, so the target is a comfortable one.
                Box(
                    Modifier.weight(1f).height(24.dp).clickableRow(interaction = interaction, focusable = false) { onSelect(option) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(if (index <= shown) colour else theme.track, RoundedCornerShape(Radii.sm - 1.dp)),
                    )
                }
            }
        }
        Text(
            label(options[shown]),
            style = MaterialTheme.typography.labelLarge,
            color = colour,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.width(74.dp + Space.xs),
        )
    }
}
