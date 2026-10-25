package cl.nheox.quests.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.QuickAdd
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.components.ChoiceChip
import cl.nheox.quests.ui.components.HLine
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.QuestTextField
import cl.nheox.quests.ui.components.SegmentedSelector
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Palette
import cl.nheox.quests.ui.theme.QuestIcon
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import java.time.LocalDate

/**
 * A new quest, set up in full before it exists.
 *
 * Every setting is here from the first moment — difficulty, fear, urgency,
 * skills, the day, the estimate — so a quest is written once, finished,
 * rather than created half-made and then edited. Nothing is written until
 * Create (or Enter in the title): a pane closed with Escape, or by clicking
 * the "+" again, leaves nothing behind in the log.
 *
 * The same pane starts a sub-quest, with its parent named at the top, so
 * "Add sub-quest" can never leave an empty child under a quest.
 *
 * The title still understands the quick-add syntax, and anything it sets
 * overrides the controls below — the controls are the defaults, the title
 * is what was actually said.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
public fun NewQuestPane(
    app: AppState,
    state: QuestsState,
    modifier: Modifier = Modifier,
) {
    val text = strings
    val today = app.clock.today()
    val focus = remember { FocusRequester() }
    var showSyntax by remember { mutableStateOf(false) }
    val line = app.quickAddText
    val parsed = remember(line, today) { QuickAdd.parse(line, today) }
    val ready = parsed.title.isNotBlank()
    val draft = app.draft
    val parent = state.quest(draft.parentId)

    Column(
        modifier
            .width(Space.detailWidth)
            .fillMaxHeight()
            .background(theme.surface),
    ) {
        Row(
            Modifier.fillMaxWidth().height(Space.toolbarHeight).padding(horizontal = Space.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            Text(
                if (parent == null) text.actionNewQuest else text.newSubQuest,
                style = MaterialTheme.typography.titleMedium,
                color = theme.text,
            )
            Spacer(Modifier.weight(1f))
            IconAction(Glyph.CROSS, text.actionCancel, shortcut = "Esc", onClick = { app.closeQuickAdd() })
        }
        HLine()

        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.md),
        ) {
            if (parent != null) {
                Spacer(Modifier.height(Space.md))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(theme.card, RoundedCornerShape(Radii.md))
                        .padding(horizontal = Space.sm, vertical = Space.xs + 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                ) {
                    QuestIcon(Glyph.TREE, size = 13.dp, tint = theme.textFaint)
                    Text(
                        text.underParent(parent.title),
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Section(text.fieldTitle)
            QuestTextField(
                value = line,
                onValueChange = { app.quickAddText = it },
                placeholder = if (parent == null) text.messageQuickAddPlaceholder else text.subQuestPlaceholder,
                onFocusChange = { app.typing = it },
                onImeAction = { app.submitDraft() },
                textStyle = MaterialTheme.typography.titleMedium,
                modifier = Modifier.focusRequester(focus),
            )
            if (line.isNotBlank()) {
                Spacer(Modifier.height(Space.sm))
                QuickAddPreview(line, today)
            }

            Section(text.fieldNotes)
            QuestTextField(
                value = draft.notes,
                onValueChange = { app.draft = app.draft.copy(notes = it) },
                singleLine = false,
                minLines = 2,
                placeholder = text.fieldOptional,
                onFocusChange = { app.typing = it },
            )

            Section(text.fieldDifficulty)
            SegmentedSelector(
                options = Difficulty.entries,
                selected = parsed.difficulty ?: draft.difficulty,
                onSelect = { app.draft = app.draft.copy(difficulty = it) },
                label = { it.index.plus(1).toString() },
                tint = { Palette.of(it) },
                compact = true,
            )
            Text(
                text.difficulty(parsed.difficulty ?: draft.difficulty),
                style = MaterialTheme.typography.bodySmall,
                color = Palette.of(parsed.difficulty ?: draft.difficulty),
                modifier = Modifier.padding(top = Space.xs),
            )

            Section(text.fieldFear)
            SegmentedSelector(
                options = Fear.entries,
                selected = parsed.fear ?: draft.fear,
                onSelect = { app.draft = app.draft.copy(fear = it) },
                label = { text.fear(it) },
                tint = { Palette.of(it) },
                compact = true,
            )

            Section(text.fieldUrgency)
            SegmentedSelector(
                options = Urgency.entries,
                selected = parsed.urgency ?: draft.urgency,
                onSelect = { app.draft = app.draft.copy(urgency = it) },
                label = { text.urgency(it) },
                tint = { Palette.of(it) },
                compact = true,
            )

            Section(text.fieldDueDate)
            val due = parsed.dueDate ?: draft.dueDate
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                val days: List<Pair<String, LocalDate?>> = listOf(
                    text.fieldNone to null,
                    text.navToday to today,
                    text.navTomorrow to today.plusDays(1),
                    text.inAWeek to today.plusWeeks(1),
                )
                days.forEach { (label, date) ->
                    ChoiceChip(label, selected = due == date, onClick = { app.draft = app.draft.copy(dueDate = date) })
                }
                if (due != null && days.none { it.second == due }) {
                    ChoiceChip(text.fieldDate(due, today), selected = true, onClick = {})
                }
            }

            Section(text.fieldEstimate)
            val minutes = parsed.estimatedMinutes ?: draft.estimatedMinutes
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                val choices = listOf<Int?>(null, 15, 30, 60, 120)
                choices.forEach { value ->
                    ChoiceChip(
                        value?.let { text.durationShort(it) } ?: text.fieldNone,
                        selected = minutes == value,
                        onClick = { app.draft = app.draft.copy(estimatedMinutes = value) },
                    )
                }
                if (minutes != null && minutes !in choices) {
                    ChoiceChip(text.durationShort(minutes), selected = true, onClick = {})
                }
            }

            val skills = state.skills.values.sortedBy { it.name.lowercase() }
            if (skills.isNotEmpty()) {
                Section(text.fieldSkills)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.xs), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    skills.forEach { skill ->
                        val on = skill.id in draft.skillIds
                        ChoiceChip(
                            skill.name,
                            selected = on,
                            tint = theme.progression,
                            onClick = {
                                val ids = app.draft.skillIds
                                app.draft = app.draft.copy(skillIds = if (on) ids - skill.id else ids + skill.id)
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(Space.xl))
            QuestButton(
                if (showSyntax) text.newQuestHideSyntax else text.newQuestShowSyntax,
                compact = true,
                glyph = if (showSyntax) Glyph.CHEVRON_DOWN else Glyph.CHEVRON_RIGHT,
                onClick = { showSyntax = !showSyntax },
            )
            if (showSyntax) {
                Spacer(Modifier.height(Space.sm))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(theme.card, RoundedCornerShape(Radii.md))
                        .padding(Space.md),
                    verticalArrangement = Arrangement.spacedBy(Space.sm),
                ) {
                    Text(
                        "write methods tomorrow 3pm #thesis !! ~2h",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = theme.progression,
                    )
                    QUICK_ADD_SYNTAX.forEach { (token, meaning) ->
                        Column {
                            Text(
                                token,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = theme.text,
                            )
                            Text(meaning, style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(Space.xl))
        }

        // The decision stays in reach however far the settings scroll.
        HLine()
        Row(
            Modifier.fillMaxWidth().padding(Space.md),
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuestButton(
                if (parent == null) text.actionCreateQuest else text.actionCreateSubQuest,
                primary = true,
                enabled = ready,
                glyph = Glyph.PLUS,
                shortcut = "Enter",
                onClick = { app.submitDraft() },
            )
            QuestButton(text.actionCancel, shortcut = "Esc", onClick = { app.closeQuickAdd() })
        }
    }

    LaunchedEffect(draft.parentId) { focus.requestFocus() }
}

@Composable
private fun Section(title: String) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = theme.textFaint,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = Space.lg, bottom = Space.xs),
    )
}

/**
 * The quick-add grammar, documented where it is used.
 *
 * Kept as data rather than prose so the new-quest pane and docs/SPEC.md cannot
 * drift apart without somebody noticing.
 */
internal val QUICK_ADD_SYNTAX: List<Pair<String, String>> = listOf(
    "#thesis  #\"lab work\"" to "link a skill, creating it if it is new",
    "* to *******" to "difficulty, one star (trivial) to seven (extreme)",
    "^ to ^^^^" to "fear, mild to severe",
    "!  !!" to "urgency: high, critical",
    "d:high  f:strong  u:low" to "the same three, spelled out",
    "~2h  ~90m  ~1h30m  ~45" to "estimated duration",
    "today  tomorrow  mon…sun" to "due date",
    "next week  +3d  +2w" to "relative due date",
    "2026-10-20  20/10" to "absolute due date, day first",
    "3pm  15:00  at 9:30am" to "due time; implies today if no date given",
    "every day  every 2 weeks" to "repetition",
    "daily  weekly  monthly" to "repetition, shorthand",
)
