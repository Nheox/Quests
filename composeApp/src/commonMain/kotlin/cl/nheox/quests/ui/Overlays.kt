package cl.nheox.quests.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.components.ButtonStyle
import cl.nheox.quests.ui.components.DayPicker
import cl.nheox.quests.ui.components.HLine
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.PickerOption
import cl.nheox.quests.ui.components.PickerPanel
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.floating
import cl.nheox.quests.ui.screens.parentOptions
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import java.time.LocalDate

/** Draws whichever dialog is open over the window. */
@Composable
internal fun Overlays(app: AppState, state: QuestsState, commands: Commands) {
    val close = { app.overlay = null }
    when (val overlay = app.overlay) {
        null -> Unit
        Overlay.CommandPalette -> Scrim(close, Alignment.TopCenter) { CommandPalette(app, state, commands) }
        Overlay.Suggester -> Scrim(close) { Suggester(app, state) }
        is Overlay.Reschedule -> Scrim(close) { Reschedule(app, state, overlay.questIds) }
        is Overlay.SkillPicker -> Scrim(close, Alignment.TopCenter) { SkillPicker(app, state, overlay.questIds) }
        is Overlay.MoveUnder -> Scrim(close, Alignment.TopCenter) { MoveUnder(app, state, overlay.questIds) }
        is Overlay.SkillForm -> Scrim(close) { SkillForm(app, state, state.skills[overlay.id]) }
        is Overlay.RewardForm -> Scrim(close) { RewardForm(app, state.rewards[overlay.id]) }
        is Overlay.ItemForm -> Scrim(close) { ItemForm(app, state.items[overlay.id]) }
        is Overlay.Delete -> Scrim(close) { DeleteRecord(app, state, overlay.id) }
    }
}

/**
 * The window behind a dialog, dimmed; a click on it closes the dialog. What is
 * searched in opens near the top, so its list grows downwards, and the rest in
 * the middle.
 */
@Composable
private fun Scrim(onDismiss: () -> Unit, alignment: Alignment = Alignment.Center, content: @Composable () -> Unit) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, Motion.tween(Motion.SHORT)) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = shown.value }
            .background(Color.Black.copy(alpha = if (theme.isDark) 0.5f else 0.26f))
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .padding(vertical = if (alignment == Alignment.TopCenter) 88.dp else Space.xxl),
        contentAlignment = alignment,
    ) {
        Box(
            Modifier
                // Its own clicks stay its own: one on its padding must not close it.
                .pointerInput(Unit) { detectTapGestures { } }
                .focusRequester(focus)
                // Tab goes round inside the dialog, and not on to what is behind it.
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
        ) {
            content()
        }
    }
}

/** The surface of a dialog. */
@Composable
internal fun DialogCard(width: Dp, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(DialogRadius)
    Column(Modifier.width(width).shadow(28.dp, shape).floating(shape), content = content)
}

private val DialogRadius = 14.dp

@Composable
internal fun DialogTitle(title: String, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = Space.lg, end = Space.md, top = Space.md, bottom = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = theme.text, modifier = Modifier.weight(1f), maxLines = 1)
        IconAction(Glyph.CROSS, strings.actionClose, onClick = onClose)
    }
}

/** "What now?" wherever it is asked, over whatever is showing. */
@Composable
private fun Suggester(app: AppState, state: QuestsState) {
    DialogCard(480.dp) {
        DialogTitle(strings.actionWhatNow) { app.overlay = null }
        WhatNow(
            app,
            state,
            Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(start = Space.lg, end = Space.lg, bottom = Space.lg),
        )
    }
}

/**
 * Another day for one quest or many. What is about to move is listed, since a
 * change to a dozen quests at once is not one to take on trust.
 */
@Composable
private fun Reschedule(app: AppState, state: QuestsState, ids: List<String>) {
    val text = strings
    val quests = ids.mapNotNull { state.quests[it] }
    fun move(day: LocalDate?) {
        app.overlay = null
        app.moveToDay(ids, day)
        app.clearMarks()
    }
    DialogCard(272.dp) {
        DialogTitle(text.menuPlanFor) { app.overlay = null }
        Column(Modifier.padding(horizontal = Space.lg).padding(bottom = Space.xs), verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
            quests.take(QuestsListed).forEach { MovingQuest(it, app.today) }
            if (quests.size > QuestsListed) {
                Text(text.moreCount(quests.size - QuestsListed), style = MaterialTheme.typography.bodySmall, color = theme.textFaint)
            }
        }
        DayPicker(
            selected = quests.map { it.dueDate }.distinct().singleOrNull(),
            today = app.today,
            onPick = ::move,
            modifier = Modifier.padding(horizontal = Space.sm),
        )
        if (quests.any { it.isOpen && it.isRepeating }) {
            HLine()
            QuestButton(
                text.rescheduleNextRepetition,
                onClick = {
                    app.store.skipToNextRepetition(ids)
                    app.overlay = null
                    app.clearMarks()
                },
                modifier = Modifier.padding(Space.sm),
                glyph = Glyph.REPEAT,
                style = ButtonStyle.QUIET,
            )
        }
    }
}

/** How many of the quests being moved are named before the rest are only counted. */
private const val QuestsListed = 5

@Composable
private fun MovingQuest(quest: Quest, today: LocalDate) {
    val due = quest.dueDate
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
        Text(
            quest.title,
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (due != null) {
            Text(
                strings.dayDate(due),
                style = MaterialTheme.typography.labelMedium,
                color = if (due.isBefore(today)) theme.danger else theme.textFaint,
            )
        }
    }
}

/**
 * "Move under…" for one quest or several: the picker the details open beside
 * Part of, offering only the parents that are possible. One action, undone
 * in one go.
 */
@Composable
private fun MoveUnder(app: AppState, state: QuestsState, ids: List<String>) {
    val text = strings
    val parents = ids.mapNotNull { state.quests[it] }.map { it.parentId }.toSet()
    PickerPanel(
        options = parentOptions(state, ids, text.topLevel),
        // Ticked only when every one of them already has that parent.
        selected = if (parents.size == 1) parents else emptySet(),
        onPick = { parent -> app.store.moveUnder(ids, parent) },
        onDismiss = { app.overlay = null },
        searchPlaceholder = text.pickerSearchQuests,
    )
}

/** The skills of one quest or several. Ticked are the ones they all have; a click gives the skill to all, or takes it from all. */
@Composable
private fun SkillPicker(app: AppState, state: QuestsState, ids: List<String>) {
    val text = strings
    val quests = ids.mapNotNull { state.quests[it] }
    val shared = quests.map { it.skillIds }.reduceOrNull(Set<String>::intersect).orEmpty()
    PickerPanel(
        options = state.skills.values.sortedBy { it.name.lowercase() }.map { PickerOption(it.id, it.name, ring = theme.skill(it.id)) },
        selected = shared,
        onPick = { id -> if (id in shared) app.store.removeSkillFromAll(ids, id) else app.store.addSkillToAll(ids, id) },
        onDismiss = { app.overlay = null },
        searchPlaceholder = text.pickerSearchSkills,
        create = { name -> if (name.isNotBlank()) app.store.addSkillToAll(ids, app.store.findOrCreateSkill(name)) },
        createLabel = { text.newSkill(it) },
        closeOnPick = false,
    )
}
