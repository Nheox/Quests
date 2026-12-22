package cl.nheox.quests.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.components.FieldLook
import cl.nheox.quests.ui.components.HLine
import cl.nheox.quests.ui.components.KeepInView
import cl.nheox.quests.ui.components.KeyCap
import cl.nheox.quests.ui.components.QuestTextField
import cl.nheox.quests.ui.components.clickableRow
import cl.nheox.quests.ui.components.pointedLine
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * Subsequence matching, not substring: "nqs" finds "New quest".
 *
 * Deliberately simple and deliberately *stable* — the score only ranks by where
 * the match starts and how tight it is, so the list does not reorder
 * surprisingly as a fourth character is typed. Only the whole name goes before
 * all else: "select" is Select, not Select all.
 */
internal fun fuzzyScore(candidate: String, query: String): Int? {
    if (query.isEmpty()) return 0
    val haystack = candidate.lowercase()
    val needle = query.lowercase()
    if (haystack == needle) return 1100
    if (haystack.startsWith(needle)) return 1000
    if (haystack.contains(needle)) return 500 - haystack.indexOf(needle)

    var index = 0
    var score = 0
    var lastHit = -1
    for (character in needle) {
        val hit = haystack.indexOf(character, index)
        if (hit < 0) return null
        score += if (lastHit >= 0 && hit == lastHit + 1) 3 else 1
        lastHit = hit
        index = hit + 1
    }
    return score
}

/**
 * The commands a typed query finds, best first, out of those that mean
 * something right now. A name counts before the menu it is in, so "today"
 * goes to Today first, and "plan today" still finds the other one.
 */
internal fun matching(commands: List<Command>, query: String): List<Command> {
    val typed = query.trim()
    return commands
        .filter { it.item.enabled }
        .mapNotNull { command ->
            val score = fuzzyScore(command.item.label, typed)?.plus(1)
                ?: fuzzyScore((command.path + command.item.label).joinToString(" "), typed)?.minus(500)
            score?.let { command to it }
        }
        .sortedByDescending { (_, score) -> score }
        .map { (command, _) -> command }
}

/** One line of the palette: something to do, or a quest to go to. */
private class PaletteLine(val label: String, val where: String, val glyph: Glyph?, val shortcut: String?, val run: () -> Unit)

/**
 * Everything the app can do and every open quest, in one list, reached by
 * typing part of the name.
 *
 * It answers the problem "keyboard first" creates, which is that a shortcut
 * nobody can find is not a feature: each line shows where the command lives
 * and the key that does the same.
 */
@Composable
internal fun CommandPalette(app: AppState, state: QuestsState, commands: Commands) {
    val text = strings
    var query by remember { mutableStateOf("") }
    var at by remember { mutableIntStateOf(0) }
    val all = remember(commands) { commands.all }
    val lines = remember(all, query) {
        val found = matching(all, query).map { (path, item) -> PaletteLine(item.label, path.joinToString(" › "), item.glyph, item.shortcut, item.run) }
        val quests = app.search(state, query).filter { it.isOpen }.take(QuestsShown).map { quest ->
            PaletteLine(quest.title, quest.dueDate?.let { text.dayAndTime(it, quest.dueTime, app.today) } ?: text.unscheduled, Glyph.TARGET, null) { app.open(quest) }
        }
        // What was typed names a quest more often than it spells a command by accident.
        val (named, loose) = found.partition { it.label.contains(query.trim(), ignoreCase = true) }
        named + quests + loose
    }
    val list = rememberLazyListState()
    KeepInView(list, if (lines.isEmpty()) -1 else at)

    fun run(line: PaletteLine) {
        app.overlay = null
        line.run()
    }

    DialogCard(560.dp) {
        Box(
            Modifier.padding(Space.sm).onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionDown -> at = (at + 1).coerceAtMost(lines.lastIndex.coerceAtLeast(0))
                    Key.DirectionUp -> at = (at - 1).coerceAtLeast(0)
                    Key.Enter, Key.NumPadEnter -> lines.getOrNull(at)?.let(::run)
                    else -> return@onPreviewKeyEvent false
                }
                true
            },
        ) {
            QuestTextField(
                value = query,
                onValueChange = {
                    query = it
                    at = 0
                },
                placeholder = text.messageCommandPlaceholder,
                leading = Glyph.SEARCH,
                look = FieldLook.OPEN,
                textStyle = MaterialTheme.typography.titleMedium,
            )
        }
        HLine()
        if (lines.isEmpty()) {
            Text(
                text.messageNoResults,
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textFaint,
                modifier = Modifier.padding(Space.lg),
            )
            return@DialogCard
        }
        LazyColumn(Modifier.heightIn(max = 420.dp).padding(6.dp).pointedLine(list) { at = it }, state = list) {
            itemsIndexed(lines) { index, line -> Line(line, highlighted = index == at, onClick = { run(line) }) }
        }
    }
}

private const val QuestsShown = 6

@Composable
private fun Line(line: PaletteLine, highlighted: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(if (highlighted) theme.selection else Color.Transparent, RoundedCornerShape(Radii.md))
            .clickableRow(focusable = false, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(15.dp)) {
            if (line.glyph != null) QuestIcon(line.glyph, size = 15.dp, tint = if (highlighted) theme.accent else theme.textMuted)
        }
        Text(
            line.label,
            style = MaterialTheme.typography.bodyLarge,
            color = theme.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(line.where, style = MaterialTheme.typography.labelMedium, color = theme.textFaint, maxLines = 1)
        if (line.shortcut != null) KeyCap(line.shortcut)
    }
}
