package cl.nheox.quests.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Pin
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.LocalQuestMenu
import cl.nheox.quests.ui.click
import cl.nheox.quests.ui.isMarked
import cl.nheox.quests.ui.isSelected
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/** Where a row is among the ones it shares a card with, which decides its corners. */
@Immutable
public data class RowEnds(val first: Boolean, val last: Boolean) {
    public companion object {
        public fun of(index: Int, size: Int): RowEnds = RowEnds(first = index == 0, last = index == size - 1)
    }
}

/** A branch in the tree: how deep it is, and whether what is under it is shown. */
@Immutable
public data class TreePlace(val depth: Int, val folded: Boolean?, val onToggle: () -> Unit)

/**
 * One quest in a list.
 *
 * The title is readable first; under it, one line on when and how long; at the
 * right, always in the same columns, how frightening, how hard, and what it
 * pays. Every row is the same height whatever it holds, so the list never
 * jumps as quests change.
 */
@Composable
public fun QuestRow(
    app: AppState,
    quest: Quest,
    meta: AnnotatedString,
    skills: List<Color>,
    ends: RowEnds,
    modifier: Modifier = Modifier,
    tree: TreePlace? = null,
) {
    val menu = LocalQuestMenu.current
    val window = LocalWindowInfo.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val chosen = app.isSelected(quest.id) || app.isMarked(quest.id)
    Row(
        modifier
            .fillMaxWidth()
            .height(RowHeight)
            .groupedRow(ends, tint = if (chosen) theme.selection else if (hovered) theme.track.copy(alpha = 0.04f) else Color.Transparent)
            .clickableRow(interaction = interaction, focusable = false) {
                app.click(quest.id, app.visibleQuests(app.store.state.value), window.keyboardModifiers.click())
            }
            .contextMenu { menu(quest.id) }
            .padding(start = Space.md, end = Space.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tree != null) TreeHandle(tree)
        CompleteBox(quest.state, onClick = { app.toggleDone(quest) })
        Column(Modifier.weight(1f).padding(start = Space.md, end = Space.lg)) {
            Text(
                quest.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (quest.isOpen) theme.text else theme.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotEmpty()) {
                Text(
                    meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        RowMarks(quest, skills)
    }
}

/** Every row is this tall, with one line or two. */
private val RowHeight = 50.dp

/** The columns at the right. Each keeps its width when it is empty, so the ones beside it line up. */
@Composable
private fun RowMarks(quest: Quest, skills: List<Color>) {
    val text = strings
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        if (quest.isOpen) {
            if (quest.pin != Pin.NONE) {
                QuestIcon(Glyph.PIN, size = 12.dp, tint = theme.textFaint, description = if (quest.pin == Pin.TOP) text.pinnedToTop else text.pinnedToBottom)
            }
            if (quest.isRepeating) QuestIcon(Glyph.REPEAT, size = 12.dp, tint = theme.textFaint, description = text.fieldRepetition)
            if (quest.reminders.isNotEmpty()) QuestIcon(Glyph.BELL, size = 12.dp, tint = theme.textFaint, description = text.fieldReminders)
        }
        Row(Modifier.width(22.dp), horizontalArrangement = Arrangement.spacedBy(Space.xxs, Alignment.End)) {
            skills.take(2).forEach { Box(Modifier.size(8.dp).background(it, CircleShape)) }
        }
        Box(Modifier.width(34.dp), contentAlignment = Alignment.CenterEnd) { FearMark(quest.fear) }
        DifficultyMeter(quest.difficulty)
        Box(Modifier.width(56.dp), contentAlignment = Alignment.CenterEnd) {
            // What it will pay or did pay. One that was given up on paid nothing, and says nothing.
            if (!quest.isFailed) XpLabel(if (quest.isDone) quest.xpAwarded else quest.projectedXp())
        }
    }
}

/** The indent of a row in the tree, and the arrow that folds what is under it. */
@Composable
private fun TreeHandle(tree: TreePlace) {
    val text = strings
    Spacer(Modifier.width(TreeIndent * tree.depth))
    Box(Modifier.width(22.dp)) {
        if (tree.folded != null) {
            IconAction(
                if (tree.folded) Glyph.CHEVRON_RIGHT else Glyph.CHEVRON_DOWN,
                if (tree.folded) text.actionUnfold else text.actionFold,
                onClick = tree.onToggle,
                size = 18.dp,
            )
        }
    }
}

private val TreeIndent: Dp = 22.dp

/**
 * A row of a card shared by several: rounded where the card ends, with a
 * hairline to the next row where it does not. Drawn row by row, because in a
 * list that only builds the rows in sight there is no card to draw.
 */
@Composable
public fun Modifier.groupedRow(ends: RowEnds, tint: Color = Color.Transparent): Modifier {
    val fill = theme.card
    val line = theme.border
    val outlined = !theme.isDark
    return clipToBounds().drawBehind {
        val radius = Radii.lg.toPx()
        val hair = 1.dp.toPx()
        // Past the ends of the row where the card goes on, so that only the
        // card's own corners are ever seen.
        val top = if (ends.first) 0f else -2 * radius
        val height = size.height - top + if (ends.last) 0f else 2 * radius
        val corner = CornerRadius(radius)
        drawRoundRect(fill, Offset(0f, top), Size(size.width, height), corner)
        if (tint != Color.Transparent) drawRoundRect(tint, Offset(0f, top), Size(size.width, height), corner)
        if (outlined) {
            drawRoundRect(line, Offset(hair / 2, top + hair / 2), Size(size.width - hair, height - hair), corner, style = Stroke(hair))
        }
        if (!ends.last) {
            drawLine(line, Offset(Space.md.toPx(), size.height - hair / 2), Offset(size.width, size.height - hair / 2), strokeWidth = hair)
        }
    }
}
