package cl.nheox.quests.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.QuickAdd
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.HLine
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.QuestTextField
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * A new quest, in the column where the details of one that exists are.
 *
 * Nothing is written until Create, or Return in the title: a column closed
 * with Esc leaves nothing behind in the log. The same column starts a
 * sub-quest, so "Add sub-quest" can never leave an empty one under a quest.
 *
 * The title understands the quick-add syntax, and the form underneath shows
 * what it understood while it is being typed. What the title says wins over
 * what the form was set to.
 */
@Composable
public fun NewQuestPane(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    val text = strings
    val focus = remember { FocusRequester() }
    val line = app.quickAddText
    val parsed = remember(line, app.today) { QuickAdd.parse(line, app.today) }
    val draft = app.draft
    val shown = draft.with(parsed)
    val parent = state.quest(draft.parentId)

    Column(modifier.fillMaxSize().onFocusChanged { app.writing = it.hasFocus }) {
        PaneBar {
            Text(
                if (parent == null) text.actionNewQuest else text.newSubQuest,
                style = MaterialTheme.typography.titleMedium,
                color = theme.text,
                modifier = Modifier.weight(1f),
            )
            IconAction(Glyph.CROSS, text.actionCancel, shortcut = "Esc", onClick = { app.closeQuickAdd() })
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = Space.lg)) {
            QuestTextField(
                value = line,
                onValueChange = { app.quickAddText = it },
                placeholder = if (parent == null) text.messageQuickAddPlaceholder else text.subQuestPlaceholder,
                onImeAction = { app.submitDraft() },
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.focusRequester(focus),
            )
            SyntaxHelp()
            QuestTextField(
                value = draft.notes,
                onValueChange = { app.draft = app.draft.copy(notes = it) },
                singleLine = false,
                minLines = 2,
                placeholder = text.notesPlaceholder,
            )
            val linked = parsed.skillNames.mapNotNull { state.skillByName(it)?.id }
            QuestForm(
                value = shown.copy(skillIds = shown.skillIds + linked),
                onChange = { changed -> app.draft = app.draft.withChange(before = shown.copy(skillIds = shown.skillIds + linked), after = changed) },
                state = state,
                today = app.today,
                onNewSkill = app.store::findOrCreateSkill,
                newSkills = parsed.skillNames.filter { state.skillByName(it) == null },
            )
            Spacer(Modifier.height(Space.xl))
        }

        // The decision stays in reach however far the form scrolls.
        HLine()
        Row(Modifier.fillMaxWidth().padding(Space.md), horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
            QuestButton(
                if (parent == null) text.actionCreateQuest else text.actionAddSubQuest,
                onClick = { app.submitDraft() },
                modifier = Modifier.weight(1f),
                style = ButtonStyle.PRIMARY,
                enabled = parsed.title.isNotBlank(),
                shortcut = "Enter",
            )
            QuestButton(text.actionCancel, onClick = { app.closeQuickAdd() })
        }
    }

    LaunchedEffect(draft.parentId) { focus.requestFocus() }
}

/** The quick-add grammar, one click away from where it is used. */
@Composable
private fun SyntaxHelp() {
    val text = strings
    var open by remember { mutableStateOf(false) }
    QuestButton(
        if (open) text.newQuestHideSyntax else text.newQuestShowSyntax,
        onClick = { open = !open },
        modifier = Modifier.padding(vertical = Space.xs).offset(x = -Space.sm),
        glyph = if (open) Glyph.CHEVRON_DOWN else Glyph.CHEVRON_RIGHT,
        style = ButtonStyle.QUIET,
        compact = true,
    )
    if (!open) return
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = Space.md)
            .background(theme.card, RoundedCornerShape(Radii.md))
            .padding(Space.md),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text.quickAddExample, style = MaterialTheme.typography.labelMedium, color = theme.progression)
        text.quickAddSyntax.forEach { (token, meaning) ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                Text(token, style = MaterialTheme.typography.labelSmall, color = theme.text, modifier = Modifier.width(132.dp))
                Text(meaning, style = MaterialTheme.typography.bodySmall, color = theme.textMuted, modifier = Modifier.weight(1f))
            }
        }
    }
}
