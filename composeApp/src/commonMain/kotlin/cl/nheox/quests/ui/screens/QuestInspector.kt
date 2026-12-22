package cl.nheox.quests.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Pin
import cl.nheox.quests.domain.Priority
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.SortKey
import cl.nheox.quests.events.FieldPatch
import cl.nheox.quests.events.QuestFields
import cl.nheox.quests.projection.QuestDraft
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.projection.toDraft
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.LocalQuestMenu
import cl.nheox.quests.ui.LocalWindowChrome
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.CommitField
import cl.nheox.quests.ui.components.CompleteBox
import cl.nheox.quests.ui.components.FieldLook
import cl.nheox.quests.ui.components.HLine
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.MenuButton
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.SectionHeading
import cl.nheox.quests.ui.components.XpLabel
import cl.nheox.quests.ui.components.clickableRow
import cl.nheox.quests.ui.components.contextMenu
import cl.nheox.quests.ui.components.focusRing
import cl.nheox.quests.ui.components.outdent
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * The selected quest, beside its list.
 *
 * There is no Save button. Every change is written as it is made, as the one
 * field that changed; the title and the notes are written when they are left,
 * so the log holds sentences rather than keystrokes.
 */
@Composable
public fun QuestInspector(app: AppState, state: QuestsState, quest: Quest, modifier: Modifier = Modifier) {
    val text = strings
    Column(modifier.fillMaxSize()) {
        InspectorBar(app, state, quest)
        // One scroll position and one set of half-typed fields per quest.
        key(quest.id) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Space.lg)) {
                Box(Modifier.offset(x = -Space.sm)) {
                    CommitField(
                        saved = quest.title,
                        placeholder = text.fieldTitle,
                        look = FieldLook.QUIET,
                        textStyle = MaterialTheme.typography.headlineSmall,
                        onCommit = { if (it.isNotBlank()) app.store.changeQuest(quest.id, FieldPatch().set(QuestFields.TITLE, it.trim())) },
                    )
                }
                Text(
                    outcome(app, quest),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (quest.isFailed) theme.danger else theme.progression,
                    modifier = Modifier.padding(bottom = Space.sm),
                )
                Box(Modifier.offset(x = -Space.sm)) {
                    CommitField(
                        saved = quest.notes,
                        placeholder = text.notesPlaceholder,
                        newLines = true,
                        look = FieldLook.QUIET,
                        onCommit = { app.store.changeQuest(quest.id, FieldPatch().set(QuestFields.NOTES, it)) },
                    )
                }
                SubQuests(app, state, quest)
                QuestForm(
                    value = quest.toDraft(),
                    onChange = { changed -> app.edit(quest, changed) },
                    state = state,
                    today = app.today,
                    onNewSkill = app.store::findOrCreateSkill,
                    questId = quest.id,
                )
                if (quest.isOpen) PlaceInList(app, quest)
                Text(
                    listOfNotNull(
                        text.addedOnDay(quest.createdAt.atZone(app.clock.zone()).toLocalDate(), app.today),
                        quest.lastWorkedAt?.let { text.lastWorkedOn(it.atZone(app.clock.zone()).toLocalDate(), app.today) },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textFaint,
                    modifier = Modifier.padding(vertical = Space.lg),
                )
            }
        }
        HLine()
        InspectorFooter(app, quest)
    }
}

/** Writes what the form changed. A new parent goes through the move, which can be undone in one go. */
private fun AppState.edit(quest: Quest, changed: QuestDraft) {
    if (changed.parentId != quest.parentId) store.moveUnder(listOf(quest.id), changed.parentId)
    store.changeQuest(quest.id, changed.copy(parentId = quest.parentId).patchFor(quest))
}

/** What finishing it pays, or what became of it. */
@Composable
private fun outcome(app: AppState, quest: Quest): String {
    val text = strings
    val ended = (quest.completedAt ?: quest.updatedAt).atZone(app.clock.zone()).toLocalDateTime()
    return when {
        quest.isDone -> text.finishedFor(ended, quest.xpAwarded, quest.rewardPoints)
        quest.isFailed -> text.failedOn(ended)
        else -> text.pays(quest.projectedXp(), quest.projectedPoints())
    }
}

/** What the quest is part of, and what can be done with it that is not a field. */
@Composable
private fun InspectorBar(app: AppState, state: QuestsState, quest: Quest) {
    val text = strings
    val menu = LocalQuestMenu.current
    PaneBar {
        val parent = state.quest(quest.parentId)
        Box(Modifier.weight(1f)) {
            if (parent != null) {
                QuestButton(
                    parent.title,
                    glyph = Glyph.CHEVRON_LEFT,
                    style = ButtonStyle.QUIET,
                    compact = true,
                    onClick = { app.selectedId = parent.id },
                )
            }
        }
        if (quest.isOpen) {
            IconAction(Glyph.CLOCK, text.actionMarkWorked, shortcut = "G", onClick = {
                app.store.markWorked(listOf(quest.id))
                app.confirm(text.messageMarkedWorked)
            })
        }
        MenuButton(Glyph.DOTS, text.actionMore) { menu(quest.id) }
        IconAction(Glyph.CROSS, text.actionClose, shortcut = "Esc", onClick = { app.closeInspector() })
    }
}

/** The bar across the top of the right-hand column, as tall as the one over the list beside it. */
@Composable
internal fun PaneBar(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = LocalWindowChrome.current.titleBar)
            .height(Space.toolbarHeight)
            .padding(start = Space.lg, end = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        content = content,
    )
}

/** The parts of a quest, to be ticked off here without leaving it. */
@Composable
private fun ColumnScope.SubQuests(app: AppState, state: QuestsState, quest: Quest) {
    val text = strings
    val children = state.children(quest.id)
    if (children.isEmpty() && !quest.isOpen) return
    Spacer(Modifier.height(Space.sm))
    if (children.isEmpty()) {
        QuestButton(
            text.actionAddSubQuest,
            glyph = Glyph.PLUS,
            style = ButtonStyle.QUIET,
            compact = true,
            modifier = Modifier.offset(x = -Space.sm),
            onClick = { app.openSubQuest(quest) },
        )
        return
    }
    Column(Modifier.outdent(Space.xs)) {
        SectionHeading(text.subQuestsHeading, count = children.size) {
            if (quest.isOpen) IconAction(Glyph.PLUS, text.actionAddSubQuest, onClick = { app.openSubQuest(quest) }, size = 24.dp)
        }
        (children.filter { it.isOpen } + children.filterNot { it.isOpen }).forEach { SubQuestLine(app, it) }
    }
}

@Composable
private fun SubQuestLine(app: AppState, quest: Quest) {
    val menu = LocalQuestMenu.current
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .background(if (hovered) theme.track else Color.Transparent, RoundedCornerShape(Radii.md))
            .focusRing()
            .clickableRow(interaction = interaction) { app.selectedId = quest.id }
            .contextMenu { menu(quest.id) }
            .padding(horizontal = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        CompleteBox(quest.state, onClick = { app.toggleDone(quest) }, size = 16.dp)
        Text(
            quest.title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (quest.isOpen) theme.text else theme.textFaint,
            textDecoration = if (quest.isDone) TextDecoration.LineThrough else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (quest.isOpen) XpLabel(quest.projectedXp(), style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * Why this quest sits where it does in its list, and the override for it. The
 * score is itemised because an order that cannot explain itself gets
 * hand-sorted instead (§3).
 */
@Composable
private fun ColumnScope.PlaceInList(app: AppState, quest: Quest) {
    val text = strings
    val breakdown = Priority.breakdown(quest, app.clock)
    FormSection(text.formOrder)
    Property(text.sortKey(SortKey.PRIORITY)) {
        Text(
            when (quest.pin) {
                Pin.TOP -> text.pinnedToTop
                Pin.BOTTOM -> text.pinnedToBottom
                Pin.NONE -> text.priorityScore(breakdown)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = theme.text,
            modifier = Modifier.weight(1f).padding(start = Space.sm),
        )
        val pin = quest.pin
        IconAction(
            Glyph.ARROW_UP,
            if (pin == Pin.TOP) text.actionClearPin else text.actionPinToTop,
            onClick = { if (pin == Pin.TOP) app.store.clearPin(quest.id) else app.store.pinToTop(quest.id) },
            active = pin == Pin.TOP,
            shortcut = if (pin == Pin.TOP) "\\" else "[",
        )
        IconAction(
            Glyph.ARROW_DOWN,
            if (pin == Pin.BOTTOM) text.actionClearPin else text.actionPinToBottom,
            onClick = { if (pin == Pin.BOTTOM) app.store.clearPin(quest.id) else app.store.pinToBottom(quest.id) },
            active = pin == Pin.BOTTOM,
            shortcut = if (pin == Pin.BOTTOM) "\\" else "]",
        )
    }
    if (quest.pin == Pin.NONE) {
        Text(text.priorityParts(breakdown), style = MaterialTheme.typography.bodySmall, color = theme.textFaint)
    }
}

/** The two verdicts, and nothing else: the end of a quest is the one decision the column exists for. */
@Composable
private fun InspectorFooter(app: AppState, quest: Quest) {
    val text = strings
    Row(Modifier.fillMaxWidth().padding(Space.md), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        if (quest.isOpen) {
            QuestButton(
                text.actionComplete,
                onClick = { app.complete(listOf(quest.id)) },
                modifier = Modifier.weight(1f),
                glyph = Glyph.CHECK,
                style = ButtonStyle.PRIMARY,
                shortcut = "Space",
            )
            QuestButton(text.actionFail, onClick = { app.fail(listOf(quest.id)) }, glyph = Glyph.CROSS, shortcut = "X")
        } else {
            QuestButton(
                text.actionReopen,
                onClick = { app.store.reopenAll(listOf(quest.id)) },
                modifier = Modifier.weight(1f),
                glyph = Glyph.UNDO,
                shortcut = "O",
            )
        }
    }
}
