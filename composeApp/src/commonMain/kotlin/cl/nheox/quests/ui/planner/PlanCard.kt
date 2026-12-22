package cl.nheox.quests.ui.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.LocalQuestMenu
import cl.nheox.quests.ui.click
import cl.nheox.quests.ui.components.CompleteBox
import cl.nheox.quests.ui.components.Pill
import cl.nheox.quests.ui.components.XpLabel
import cl.nheox.quests.ui.components.clickableRow
import cl.nheox.quests.ui.components.contextMenu
import cl.nheox.quests.ui.components.floating
import cl.nheox.quests.ui.isMarked
import cl.nheox.quests.ui.isSelected
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * A quest on its day.
 *
 * The title gets the room; under it, when it happens, how long it takes and
 * what it is part of. The edge carries the colour of the skill it trains, so
 * a week that is all one colour says so from across the room.
 */
@Composable
internal fun PlanCard(
    app: AppState,
    quest: Quest,
    parentTitle: String?,
    skill: Color?,
    narrow: Boolean,
    modifier: Modifier = Modifier,
) {
    val drag = app.planner.drag
    val chosen = app.isSelected(quest.id) || app.isMarked(quest.id)
    val lifted by remember(drag, quest.id) { derivedStateOf { drag.quests.any { it.id == quest.id } } }
    val menu = LocalQuestMenu.current
    val window = LocalWindowInfo.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(Radii.md)
    val bar = skill ?: theme.borderStrong.copy(alpha = 0.5f)
    val edge = when {
        chosen -> theme.accent
        hovered -> theme.borderStrong
        theme.isDark -> Color.Transparent
        else -> theme.border
    }
    Box(
        modifier
            .fillMaxWidth()
            .alpha(if (lifted) 0.35f else 1f)
            .clip(shape)
            .background(theme.card)
            .background(if (chosen) theme.selection else Color.Transparent)
            .drawBehind { drawRect(bar, size = Size(3.dp.toPx(), size.height)) }
            .border(1.dp, edge, shape)
            .clickableRow(interaction = interaction, focusable = false) {
                app.planSelect(quest.id, app.store.state.value, window.keyboardModifiers.click())
            }
            .contextMenu { menu(quest.id) }
            .draggableQuest(
                drag = drag,
                quests = { app.targets(quest.id).mapNotNull { app.store.state.value.quests[it] } },
                onDrop = { quests, slot -> app.planMove(quests.map { it.id }, slot) },
            )
            .padding(start = 11.dp, end = Space.sm, top = 7.dp, bottom = 7.dp),
    ) {
        CardLayout(
            box = { CompleteBox(quest.state, onClick = { app.toggleDone(quest) }, modifier = Modifier.padding(top = 1.dp), size = 16.dp) },
            title = {
                Text(
                    quest.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            meta = {
                val meta = cardMeta(app, quest, parentTitle)
                if (meta.isNotEmpty()) {
                    Text(
                        meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            marks = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) { CardMarks(quest) }
            },
            narrow = narrow,
        )
    }
}

/**
 * Where the parts of a card go: the box, the title beside it, and under the
 * title a line with [meta] at the left and [marks] at the right.
 *
 * With no meta and room beside the title, the marks go there, so that a card
 * with little to say is one line tall. In a [narrow] day the second line
 * takes the whole card and not just what is under the title.
 */
@Composable
private fun CardLayout(
    box: @Composable () -> Unit,
    title: @Composable () -> Unit,
    meta: @Composable () -> Unit,
    marks: @Composable () -> Unit,
    narrow: Boolean,
) {
    Layout(contents = listOf(box, title, meta, marks), modifier = Modifier.fillMaxWidth()) { (boxes, titles, metas, marked), constraints ->
        val width = constraints.maxWidth
        val gap = Space.xs.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val tick = boxes.first().measure(loose)
        val mark = marked.first().measure(loose)
        val left = tick.width + Space.sm.roundToPx()
        val words = titles.first()
        val beside = metas.isEmpty() && left + words.maxIntrinsicWidth(Constraints.Infinity) + gap + mark.width <= width
        val top = words.measure(loose.copy(maxWidth = (width - left).coerceAtLeast(0)))
        if (beside) {
            layout(width, maxOf(top.height, tick.height)) {
                tick.place(0, 0)
                top.place(left, 0)
                mark.place(width - mark.width, (top.height - mark.height) / 2)
            }
        } else {
            val start = if (narrow) 0 else left
            val line = metas.firstOrNull()?.measure(loose.copy(maxWidth = (width - start - mark.width - gap).coerceAtLeast(0)))
            val under = top.height + Space.xxs.roundToPx()
            val height = maxOf(line?.height ?: 0, mark.height)
            layout(width, under + height) {
                tick.place(0, 0)
                top.place(left, 0)
                line?.place(start, under + (height - line.height) / 2)
                mark.place(width - mark.width, under + (height - mark.height) / 2)
            }
        }
    }
}

/** When it happens, how long it takes, and what it is part of. */
@Composable
private fun cardMeta(app: AppState, quest: Quest, parentTitle: String?): AnnotatedString {
    val text = strings
    val strong = theme.text
    val alarm = theme.danger
    val due = quest.dueDate
    return buildAnnotatedString {
        fun part(words: String, colour: Color? = null) {
            if (length > 0) append(" · ")
            if (colour == null) append(words) else withStyle(SpanStyle(color = colour)) { append(words) }
        }
        if (due != null && due.isBefore(app.today)) part(text.daysLate(due, app.today), alarm)
        quest.dueTime?.let { part(text.clockTime(it), strong) }
        quest.estimatedMinutes?.let { part(text.durationShort(it)) }
        parentTitle?.let { part(it) }
    }
}

/** What stands out about it, and what it pays. Only what stands out: a card with every rating on it says nothing. */
@Composable
private fun CardMarks(quest: Quest) {
    val text = strings
    if (quest.isRepeating) QuestIcon(Glyph.REPEAT, size = 10.dp, tint = theme.textFaint, description = text.fieldRepetition)
    if (quest.fear.index >= Fear.STRONG.index) {
        QuestIcon(Glyph.FLAME, size = 11.dp, tint = theme.of(quest.fear), description = text.fear(quest.fear))
    }
    if (quest.urgency.index >= Urgency.HIGH.index) {
        QuestIcon(Glyph.BOLT, size = 11.dp, tint = theme.of(quest.urgency), description = text.urgencyMeta(quest.urgency))
    }
    XpLabel(quest.projectedXp(), style = MaterialTheme.typography.labelSmall)
}

/** A quest finished on the day: small and struck through, there to be seen and not to be read. */
@Composable
internal fun DoneLine(app: AppState, quest: Quest, modifier: Modifier = Modifier) {
    val menu = LocalQuestMenu.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val selected = app.isSelected(quest.id)
    Row(
        modifier
            .fillMaxWidth()
            .height(24.dp)
            .background(if (selected) theme.selection else if (hovered) theme.track else Color.Transparent, RoundedCornerShape(Radii.sm))
            .clickableRow(interaction = interaction, focusable = false) { app.planSelect(quest.id, app.store.state.value) }
            .contextMenu { menu(quest.id) }
            .padding(start = 11.dp, end = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        CompleteBox(quest.state, onClick = { app.toggleDone(quest) }, size = 14.dp)
        Text(
            quest.title,
            style = MaterialTheme.typography.bodySmall,
            color = theme.textFaint,
            textDecoration = TextDecoration.LineThrough,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * What is being dragged, under the pointer. Drawn over the whole window, once,
 * so it can cross from one day to another and out of any list that scrolls.
 */
@Composable
public fun PlanDragGhost(drag: PlanDrag) {
    val quests = drag.quests
    if (quests.isEmpty()) return
    Box(
        Modifier.graphicsLayer {
            translationX = drag.pointer.x + 10.dp.toPx()
            translationY = drag.pointer.y + 6.dp.toPx()
        },
    ) {
        Row(
            Modifier.widthIn(max = 240.dp).shadow(10.dp, RoundedCornerShape(Radii.md)).floating(RoundedCornerShape(Radii.md))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            Text(
                quests.first().title,
                style = MaterialTheme.typography.bodyMedium,
                color = theme.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (quests.size > 1) Pill(strings.moreCount(quests.size - 1), color = theme.accent)
        }
    }
}
