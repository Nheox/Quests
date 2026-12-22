package cl.nheox.quests.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.QuestState
import cl.nheox.quests.domain.ScratchpadEntry
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.components.CardColumn
import cl.nheox.quests.ui.components.CardRow
import cl.nheox.quests.ui.components.CompleteBox
import cl.nheox.quests.ui.components.EmptyState
import cl.nheox.quests.ui.components.MenuButton
import cl.nheox.quests.ui.components.MenuDivider
import cl.nheox.quests.ui.components.MenuEntry
import cl.nheox.quests.ui.components.MenuItem
import cl.nheox.quests.ui.components.Pill
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.QuestTextField
import cl.nheox.quests.ui.components.ScreenHeader
import cl.nheox.quests.ui.components.ScrollingPage
import cl.nheox.quests.ui.components.contextMenu
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/** Ticked off, or taken up as a quest: either way there is nothing left to do with it here. */
private val ScratchpadEntry.finished: Boolean get() = done || promotedToQuestId != null

/**
 * The scratchpad: a place to put a thought before deciding what it is.
 *
 * Making a quest of it later is the point. Asking for a difficulty and a day
 * while the thought is still warm is how a place for thoughts stops being
 * used.
 */
@Composable
public fun ScratchpadScreen(app: AppState, state: QuestsState, onCopy: (String) -> Boolean, modifier: Modifier = Modifier) {
    val text = strings
    val entries = remember(state.notes) { state.globalNotes() }
    Column(modifier.fillMaxSize()) {
        ScreenHeader(text.navScratchpad, subtitle = text.scratchpadSubtitle) {
            QuestButton(text.actionCopyAll, glyph = Glyph.COPY, enabled = entries.isNotEmpty(), onClick = {
                if (onCopy(checklist(entries))) app.notify(text.messageCopied)
            })
            QuestButton(text.actionClearFinished, glyph = Glyph.ARCHIVE, enabled = entries.any { it.finished }, onClick = {
                app.confirm(text.scratchpadCleared(app.store.clearFinishedNotes()))
            })
        }
        ScrollingPage(width = 720.dp) {
            NewLine(app)
            if (entries.isEmpty()) {
                EmptyState(text.scratchpadEmpty, glyph = Glyph.LIST, hint = text.scratchpadEmptyHint)
            } else {
                CardColumn { entries.forEachIndexed { index, entry -> Line(app, state, entry, first = index == 0) } }
            }
        }
    }
}

/** As a Markdown checklist, which most apps for notes take as one when it is pasted. */
internal fun checklist(entries: List<ScratchpadEntry>): String =
    entries.joinToString("\n") { (if (it.finished) "- [x] " else "- [ ] ") + it.text }

/** The line a thought is typed into. It stays, empty, for the next. */
@Composable
private fun NewLine(app: AppState) {
    val text = strings
    var line by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(app.adding) {
        if (app.adding) {
            focus.requestFocus()
            app.adding = false
        }
    }
    fun add() {
        if (line.isBlank()) return
        app.store.addNote(line)
        if (app.store.saved) line = ""
    }
    Row(
        Modifier.fillMaxWidth().padding(bottom = Space.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        QuestTextField(
            value = line,
            onValueChange = { line = it },
            placeholder = text.scratchpadPlaceholder,
            leading = Glyph.PLUS,
            onImeAction = ::add,
            modifier = Modifier.weight(1f).focusRequester(focus),
        )
        QuestButton(text.actionAdd, onClick = ::add, enabled = line.isNotBlank())
    }
}

/** One thought: ticked off when it is dealt with, or made into a quest, which it then leads to. */
@Composable
private fun Line(app: AppState, state: QuestsState, entry: ScratchpadEntry, first: Boolean) {
    val text = strings
    val promoted = entry.promotedToQuestId != null
    val quest = state.quest(entry.promotedToQuestId)
    val menu: () -> List<MenuEntry> = {
        listOfNotNull(
            if (promoted) null else MenuItem(text.actionPromoteNote, Glyph.TARGET) { app.store.promoteNote(entry.id) },
            quest?.let { MenuItem(text.actionOpenQuest, Glyph.TARGET) { app.open(it) } },
            MenuDivider,
            MenuItem(text.actionDelete, Glyph.TRASH, danger = true) { app.store.deleteNote(entry.id) },
        )
    }
    CardRow(first, Modifier.contextMenu(menu), inset = 46.dp, height = 42.dp, onClick = quest?.let { { app.open(it) } }) {
        if (promoted) {
            QuestIcon(Glyph.TARGET, size = 18.dp, tint = theme.accent)
        } else {
            CompleteBox(if (entry.done) QuestState.DONE else QuestState.OPEN, onClick = { app.store.toggleNote(entry.id) }, focusable = true)
        }
        Text(
            entry.text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (entry.finished) theme.textMuted else theme.text,
            textDecoration = if (entry.done && !promoted) TextDecoration.LineThrough else null,
            modifier = Modifier.weight(1f),
        )
        when {
            promoted -> Pill(text.scratchpadPromoted, color = theme.accent)
            !entry.done -> QuestButton(text.actionPromoteNote, onClick = { app.store.promoteNote(entry.id) }, compact = true)
        }
        MenuButton(Glyph.DOTS, text.actionMore, size = 24.dp, entries = menu)
    }
}
