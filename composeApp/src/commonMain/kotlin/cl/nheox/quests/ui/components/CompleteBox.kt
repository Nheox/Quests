package cl.nheox.quests.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.QuestState
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * The box a quest is finished in. In a quest tracker, ticking a box and
 * finishing a quest are the same gesture, so they are the same control
 * everywhere rather than a box plus a button that mean the same thing.
 * Unticking it opens the quest again.
 */
@Composable
public fun CompleteBox(
    state: QuestState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    /** Whether Tab stops at it. In a list of quests Space finishes the one the cursor is on, so it does not have to. */
    focusable: Boolean = false,
) {
    val text = strings
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val open = state == QuestState.OPEN
    val colour = if (state == QuestState.FAILED) theme.danger else theme.success
    val shape = RoundedCornerShape(size * 0.3f)
    Box(
        modifier
            .size(size)
            .background(
                when {
                    !open -> colour.copy(alpha = 0.2f)
                    hovered -> colour.copy(alpha = 0.14f)
                    else -> Color.Transparent
                },
                shape,
            )
            .border(1.5.dp, if (open && !hovered) theme.borderStrong else colour, shape)
            .focusRing(shape)
            .clickableRow(interaction = interaction, focusable = focusable, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (!open || hovered) {
            QuestIcon(
                if (state == QuestState.FAILED) Glyph.CROSS else Glyph.CHECK,
                size = size * 0.68f,
                tint = colour,
                description = if (open) text.actionComplete else text.actionReopen,
            )
        }
    }
}
