package cl.nheox.quests.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import cl.nheox.quests.domain.QuickAdd
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import java.time.LocalDate

/**
 * What a quick-add line will become, read back as it is typed: the title it
 * leaves, then a pill for each field the line set. Nobody reads a syntax
 * reference, but everybody notices "#thesis" turning into a skill.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun QuickAddPreview(line: String, today: LocalDate, modifier: Modifier = Modifier) {
    val text = strings
    val parsed = remember(line, today) { QuickAdd.parse(line, today) }
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(parsed.title.ifBlank { "…" }, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
        parsed.dueDate?.let { Pill(text.dueMeta(it, parsed.dueTime, today), color = theme.accent, leading = Glyph.CALENDAR) }
        parsed.repetition?.let { Pill(text.repetitionLabel(it), leading = Glyph.REPEAT) }
        parsed.estimatedMinutes?.let { Pill(text.durationShort(it), leading = Glyph.CLOCK) }
        parsed.difficulty?.let { Pill(text.difficulty(it), color = theme.of(it), leading = Glyph.WEIGHT) }
        parsed.fear?.let { Pill(text.fear(it), color = theme.of(it), leading = Glyph.FLAME) }
        parsed.urgency?.let { Pill(text.urgency(it), color = theme.of(it), leading = Glyph.BOLT) }
        parsed.skillNames.forEach { Pill(it, color = theme.progression, leading = Glyph.SPARK) }
    }
}
