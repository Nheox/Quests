package cl.nheox.quests.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import cl.nheox.quests.domain.DueBucket
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.QuestSection
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Reminders
import cl.nheox.quests.domain.SectionHeading
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.domain.Workload
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.components.EdgeScrollbar
import cl.nheox.quests.ui.components.KeepInView
import cl.nheox.quests.ui.components.QuestRow
import cl.nheox.quests.ui.components.RowEnds
import cl.nheox.quests.ui.components.SectionHeading
import cl.nheox.quests.ui.components.StayAtTop
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import java.time.LocalDate

/** A flat list of quests: each heading, and under it its quests on one card. */
@Composable
internal fun QuestList(app: AppState, state: QuestsState, sections: List<QuestSection>, modifier: Modifier = Modifier) {
    val workload = remember(state.quests) { Workload(state.quests.values) }
    val headed = sections.any { it.heading != null }
    QuestListFrame(lineOf(app.selectedId, sections), modifier) {
        sections.forEachIndexed { index, section ->
            if (headed) {
                item(key = "heading-$index") {
                    Heading(section, workload, app.today, Modifier.animateItem().padding(top = if (index == 0) Space.xs else Space.lg, bottom = Space.xs))
                }
            }
            itemsIndexed(section.quests, key = { _, quest -> quest.id }) { row, quest ->
                QuestRow(
                    app = app,
                    quest = quest,
                    meta = rowMeta(app, state, quest, section.heading),
                    skills = skillColours(state, quest),
                    ends = RowEnds.of(row, section.quests.size),
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

/** The line a quest is on, counting headings, or -1. */
private fun lineOf(questId: String?, sections: List<QuestSection>): Int {
    val headed = sections.any { it.heading != null }
    var line = 0
    for (section in sections) {
        if (headed) line++
        val row = section.quests.indexOfFirst { it.id == questId }
        if (row >= 0) return line + row
        line += section.quests.size
    }
    return -1
}

@Composable
private fun Heading(section: QuestSection, workload: Workload, today: LocalDate, modifier: Modifier) {
    val text = strings
    val heading = section.heading
    val late = heading == SectionHeading.Due(DueBucket.OVERDUE)
    SectionHeading(
        when (heading) {
            is SectionHeading.Due -> text.bucket(heading.bucket)
            is SectionHeading.Day -> text.dayName(heading.date, today) + "  " + text.dayDate(heading.date)
            null -> text.unscheduled
        },
        modifier,
        count = section.quests.size,
        color = if (late) theme.danger else theme.text,
    ) {
        val load = workload.of(section.quests.filter { it.isOpen })
        if (load.minutes > 0) {
            Text(text.dayLoad(load.minutes, load.rough), style = MaterialTheme.typography.labelMedium, color = theme.textFaint)
        }
    }
}

/**
 * The frame every list of quests is in: centred and no wider than reads well,
 * with a scrollbar at the window's edge, following the cursor.
 */
@Composable
internal fun QuestListFrame(
    selected: Int,
    modifier: Modifier = Modifier,
    rows: LazyListScope.() -> Unit,
) {
    val list = rememberLazyListState()
    StayAtTop(list)
    KeepInView(list, selected)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val side = ((maxWidth - Space.pageWidth) / 2).coerceAtLeast(Space.xl)
        LazyColumn(
            Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(start = side, end = side, top = Space.xs, bottom = Space.xxxl),
            content = rows,
        )
        Box(Modifier.fillMaxSize()) { EdgeScrollbar(list) }
    }
}

/** The colours of the skills a quest trains, in the order they are listed everywhere. */
@Composable
internal fun skillColours(state: QuestsState, quest: Quest): List<Color> {
    val colours = theme
    return remember(state.skills, quest.skillIds, colours) { state.skillsOf(quest).map { colours.skill(it.id) } }
}

/**
 * What a row says under its title: when, how long, what it is part of. It
 * leaves out what the heading over it already says, and says the unusual —
 * late, critical — in colour.
 */
@Composable
internal fun rowMeta(
    app: AppState,
    state: QuestsState,
    quest: Quest,
    heading: SectionHeading? = null,
    parent: Boolean = true,
): AnnotatedString {
    val text = strings
    val colours = theme
    val today = app.today
    val due = quest.dueDate
    return buildAnnotatedString {
        fun part(words: String?, colour: Color? = null) {
            if (words == null) return
            if (length > 0) append(" · ")
            if (colour == null) append(words) else withStyle(SpanStyle(color = colour)) { append(words) }
        }
        val ended = quest.completedAt ?: quest.updatedAt
        when {
            !quest.isOpen -> part(text.clockTime(ended.atZone(app.clock.zone()).toLocalTime()))
            app.currentView == QuestView.REMINDERS && !app.searching -> {
                val zone = app.clock.zone()
                part(Reminders.next(quest, app.clock.now(), zone)?.let { text.reminderAt(it.atZone(zone).toLocalDateTime(), today) }, colours.accent)
            }

            due == null -> Unit
            due.isBefore(today) -> part(text.daysLate(due, today), colours.danger)
            heading.names(due, today) -> part(quest.dueTime?.let(text::clockTime))
            else -> part(text.dayAndTime(due, quest.dueTime, today))
        }
        part(quest.estimatedMinutes?.let(text::durationShort))
        if (quest.isOpen && quest.urgency.index >= Urgency.HIGH.index) part(text.urgencyMeta(quest.urgency), colours.of(quest.urgency))
        part(state.children(quest.id).size.takeIf { it > 0 }?.let(text::countSubQuests))
        if (parent) part(state.quest(quest.parentId)?.title)
    }
}

/** Whether a heading already says which day this is. */
private fun SectionHeading?.names(day: LocalDate, today: LocalDate): Boolean = when (this) {
    is SectionHeading.Day -> date == day
    is SectionHeading.Due -> (bucket == DueBucket.TODAY && day == today) || (bucket == DueBucket.TOMORROW && day == today.plusDays(1))
    null -> false
}
