package cl.nheox.quests.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.projection.FolderProblem
import cl.nheox.quests.projection.QuestStore
import cl.nheox.quests.projection.Undoable
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.floating
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import kotlinx.coroutines.delay
import java.nio.file.Path

/**
 * What just happened, at the foot of the page, for a few seconds.
 *
 * Instead of confirmation dialogs (§7.6). "Are you sure?" before every
 * deletion taxes the common case to protect the rare one. Here the action
 * happens at once and Undo is offered after it, which costs nothing, because
 * an event log already says how to go back.
 */
@Composable
internal fun Toasts(app: AppState, modifier: Modifier = Modifier) {
    val text = strings
    val problem by app.store.problem.collectAsState()
    val undoable by app.store.undoable.collectAsState()
    val levelUps by app.store.levelUps.collectAsState()
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Toast(levelUps.takeIf { it.isNotEmpty() }, millis = 6_000, onDone = { app.store.clearLevelUps() }) { reached ->
            // The last few, if finishing one quest moved a whole row of skills.
            Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                reached.takeLast(3).forEach { ToastLine(Glyph.SPARK, theme.progression, text.levelUpMessage(it.skillName, it.toLevel)) }
            }
        }
        Toast(problem, millis = 10_000, onDone = app.store::clearProblem) {
            ToastLine(Glyph.CROSS, theme.danger, text.describe(it, app.store.vaultRoot))
        }
        Toast(app.message, millis = 4_000, onDone = app::dismissMessage) { ToastLine(null, theme.textMuted, it) }
        Toast(undoable, millis = 7_000, onDone = app.store::clearUndo) { action ->
            val (glyph, said, about) = describe(action, app, text)
            ToastLine(glyph, if (action is Undoable.Completed) theme.success else theme.textMuted, said, about)
            QuestButton(text.actionUndo, onClick = { app.store.undo() }, glyph = Glyph.UNDO, compact = true, shortcut = "Ctrl+Z")
        }
    }
}

/** The same, in a window that has no such place: a dialog keeps what was typed, and says under it why. */
@Composable
public fun FolderTrouble(store: QuestStore, modifier: Modifier = Modifier) {
    val problem by store.problem.collectAsState()
    problem?.let { Text(strings.describe(it, store.vaultRoot), modifier, theme.danger, style = MaterialTheme.typography.bodySmall) }
}

private fun Strings.describe(problem: FolderProblem, folder: Path): String = when (problem) {
    is FolderProblem.NotSaved -> notSaved(folder.toString(), problem.reason)
    is FolderProblem.NotFound -> folderNotFound(folder.toString())
}

private fun describe(action: Undoable, app: AppState, text: Strings): Triple<Glyph, String, String> = when (action) {
    is Undoable.Completed -> Triple(Glyph.CHECK, text.questsCompleted(action.questIds.size), text.andMore(action.title, action.questIds.size))
    is Undoable.Failed -> Triple(Glyph.CROSS, text.questsFailed(action.questIds.size), text.andMore(action.title, action.questIds.size))
    is Undoable.Deleted -> Triple(Glyph.TRASH, text.questsDeleted(action.questIds.size), text.andMore(action.title, action.questIds.size))
    is Undoable.Claimed -> Triple(Glyph.GIFT, text.messageRewardClaimed, action.name)
    is Undoable.Moved -> Triple(Glyph.TREE, text.questsMoved(action.moves.size), text.movedDetail(action.parentTitle))
    is Undoable.Rescheduled -> Triple(Glyph.CALENDAR, text.rescheduledTo(action.to, app.today), text.andMore(action.title, action.moves.size))
    is Undoable.Skipped -> Triple(Glyph.REPEAT, text.messageSkipped, text.andMore(action.title, action.moves.size))
}

/**
 * Shows [value] for a while and then says it is [onDone]. The clock stops
 * while the pointer rests on it, since reaching for Undo takes as long as it
 * takes, and it goes on saying what it said while it fades.
 */
@Composable
private fun <T : Any> Toast(value: T?, millis: Long, onDone: () -> Unit, content: @Composable (T) -> Unit) {
    var last by remember { mutableStateOf(value) }
    if (value != null) last = value
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    LaunchedEffect(value, hovered) {
        if (value != null && !hovered) {
            delay(millis)
            onDone()
        }
    }
    AnimatedVisibility(
        visible = value != null,
        enter = slideInVertically(Motion.tween(Motion.MEDIUM)) { it / 2 } + fadeIn(Motion.tween(Motion.MEDIUM)),
        exit = slideOutVertically(Motion.tween(Motion.SHORT)) { it / 2 } + fadeOut(Motion.tween(Motion.SHORT)),
    ) {
        val shape = RoundedCornerShape(Radii.lg)
        Row(
            Modifier
                .hoverable(interaction)
                .padding(Space.xs)
                .shadow(14.dp, shape)
                .floating(shape)
                .widthIn(max = 520.dp)
                .heightIn(min = 40.dp)
                .padding(start = 14.dp, end = Space.sm, top = Space.sm, bottom = Space.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            last?.let { content(it) }
        }
    }
}

@Composable
private fun ToastLine(glyph: Glyph?, tint: Color, said: String, about: String = "") {
    Row(
        Modifier.padding(end = Space.xs).widthIn(max = 380.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        if (glyph != null) QuestIcon(glyph, size = 14.dp, tint = tint)
        Text(said, style = MaterialTheme.typography.labelLarge, color = theme.text)
        if (about.isNotBlank()) {
            Text(about, style = MaterialTheme.typography.bodyMedium, color = theme.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
