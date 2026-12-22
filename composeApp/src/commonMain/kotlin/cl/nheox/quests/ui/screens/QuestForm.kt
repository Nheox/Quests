package cl.nheox.quests.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.QuickAdd
import cl.nheox.quests.domain.Reminder
import cl.nheox.quests.domain.RepeatUnit
import cl.nheox.quests.domain.Repetition
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.projection.QuestDraft
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.components.DayPicker
import cl.nheox.quests.ui.components.IconAction
import cl.nheox.quests.ui.components.MenuButton
import cl.nheox.quests.ui.components.MenuItem
import cl.nheox.quests.ui.components.NumberField
import cl.nheox.quests.ui.components.PickerOption
import cl.nheox.quests.ui.components.PickerPanel
import cl.nheox.quests.ui.components.PickerPopup
import cl.nheox.quests.ui.components.Pill
import cl.nheox.quests.ui.components.StepSelector
import cl.nheox.quests.ui.components.TimeField
import cl.nheox.quests.ui.components.clickableRow
import cl.nheox.quests.ui.components.floating
import cl.nheox.quests.ui.components.focusRing
import cl.nheox.quests.ui.theme.Glyph
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme
import java.time.LocalDate

/**
 * Everything about a quest but its title and its notes, as one line each: what
 * it is called at the left, what it is at the right, and a click to change it.
 *
 * The same form for a quest that exists and one that does not yet, so a field
 * is set the same way in both, and is only written here once. It holds
 * nothing itself: it shows [value] and hands back a changed copy.
 */
@Composable
public fun QuestForm(
    value: QuestDraft,
    onChange: (QuestDraft) -> Unit,
    state: QuestsState,
    today: LocalDate,
    onNewSkill: (String) -> String,
    modifier: Modifier = Modifier,
    /** The quest being edited, which cannot be part of itself; null for a new one. */
    questId: String? = null,
    /** Skills the title line names that do not exist yet. */
    newSkills: List<String> = emptyList(),
) {
    val text = strings
    val colours = theme
    Column(modifier.fillMaxWidth()) {
        FormSection(text.formSchedule)
        Property(text.fieldDueDate) {
            PickerValue(
                shown = value.dueDate?.let { text.fieldDate(it, today) },
                placeholder = text.unscheduled,
                // A time without a day means nothing, so it goes with it.
                onClear = { onChange(value.copy(dueDate = null, dueTime = null)) },
            ) { close ->
                Box(Modifier.shadow(12.dp, RoundedCornerShape(Radii.lg)).floating()) {
                    DayPicker(value.dueDate, today, onPick = { day ->
                        onChange(value.copy(dueDate = day, dueTime = value.dueTime.takeIf { day != null }))
                        close()
                    })
                }
            }
        }
        if (value.dueDate != null) {
            Property(text.fieldDueTime) {
                TimeField(value.dueTime, onValueChange = { onChange(value.copy(dueTime = it)) }, modifier = Modifier.padding(start = Space.xs))
            }
        }
        Property(text.fieldRepetition) { RepeatValue(value.repetition) { onChange(value.copy(repetition = it)) } }
        Property(text.fieldReminders) {
            Reminders(value.reminders, dated = value.dueDate != null) { onChange(value.copy(reminders = it)) }
        }

        FormSection(text.formEffort)
        Property(text.fieldEstimate) { DurationValue(value.estimatedMinutes) { onChange(value.copy(estimatedMinutes = it)) } }
        Property(text.fieldDifficulty) {
            StepSelector(
                options = Difficulty.entries,
                selected = value.difficulty,
                onSelect = { onChange(value.copy(difficulty = it)) },
                label = text::difficulty,
                tint = { colours.of(it) },
                modifier = Modifier.padding(horizontal = Space.sm),
            )
        }
        Property(text.fieldFear) {
            StepSelector(
                options = Fear.entries,
                selected = value.fear,
                onSelect = { onChange(value.copy(fear = it)) },
                label = text::fear,
                tint = { colours.of(it) },
                modifier = Modifier.padding(horizontal = Space.sm),
            )
        }
        Property(text.fieldUrgency) {
            StepSelector(
                options = Urgency.entries,
                selected = value.urgency,
                onSelect = { onChange(value.copy(urgency = it)) },
                label = text::urgency,
                tint = { colours.of(it) },
                modifier = Modifier.padding(horizontal = Space.sm),
            )
        }
        Property(text.fieldRewardBonus) {
            NumberField(
                value = value.rewardBonus,
                // Zero and empty mean the same thing, so only one of them is ever written.
                onValueChange = { typed -> onChange(value.copy(rewardBonus = typed?.takeIf { it > 0 })) },
                placeholder = "0",
                suffix = text.fieldPoints,
                step = 1,
                modifier = Modifier.padding(start = Space.xs),
            )
        }

        FormSection(text.formOrganise)
        Property(text.fieldSkills) { SkillsValue(value.skillIds, newSkills, state, onNewSkill) { onChange(value.copy(skillIds = it)) } }
        Property(text.fieldParent) { ParentValue(value.parentId, questId, state) { onChange(value.copy(parentId = it)) } }
    }
}

@Composable
internal fun FormSection(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelMedium,
        color = theme.textFaint,
        modifier = Modifier.padding(top = Space.lg, bottom = Space.xs),
    )
}

/** One field of a form: its name at the left, level with [content] or, with [alignment], with the top of it. */
@Composable
internal fun Property(label: String, alignment: Alignment.Vertical = Alignment.CenterVertically, content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = alignment) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textMuted,
            maxLines = 1,
            modifier = Modifier.width(LabelWidth).padding(top = if (alignment == Alignment.Top) 7.dp else 0.dp),
        )
        content()
    }
}

private val LabelWidth = 88.dp

/**
 * A value that opens a picker under itself. It looks like text until it is
 * pointed at: a form of a dozen boxes is a form nobody wants to fill in.
 */
@Composable
private fun RowScope.PickerValue(
    onClear: (() -> Unit)? = null,
    picker: @Composable (close: () -> Unit) -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(Modifier.weight(1f)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 28.dp)
                .background(if (hovered || open) theme.track else Color.Transparent, RoundedCornerShape(Radii.md))
                .focusRing()
                .clickableRow(interaction = interaction) { open = true }
                .padding(start = Space.sm, end = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, content = content)
            if (onClear != null && hovered) {
                IconAction(Glyph.CROSS, strings.actionClear, onClick = onClear, size = 20.dp)
            }
        }
        PickerPopup(open, onDismiss = { open = false }) { picker { open = false } }
    }
}

/** The same, for a value that is a few words, or [placeholder] when there is none. */
@Composable
private fun RowScope.PickerValue(
    shown: String?,
    placeholder: String,
    onClear: (() -> Unit)? = null,
    picker: @Composable (close: () -> Unit) -> Unit,
) {
    PickerValue(onClear.takeIf { shown != null }, picker) {
        Text(
            shown ?: placeholder,
            style = MaterialTheme.typography.bodyMedium,
            color = if (shown == null) theme.textFaint else theme.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Estimates people actually give, in minutes. Anything else can be typed. */
private val DURATIONS = listOf(5, 10, 15, 20, 25, 30, 45, 60, 90, 120, 180, 240)

@Composable
private fun RowScope.DurationValue(minutes: Int?, onChange: (Int?) -> Unit) {
    val text = strings
    PickerValue(minutes?.let(text::durationShort), text.noEstimate, onClear = { onChange(null) }) { close ->
        PickerPanel(
            options = listOf(PickerOption<Int?>(null, text.noEstimate)) + DURATIONS.map { PickerOption<Int?>(it, text.durationShort(it)) },
            selected = setOf(minutes),
            onPick = onChange,
            onDismiss = close,
            searchPlaceholder = text.pickerDurationHint,
            create = { typed -> QuickAdd.parseMinutes(typed)?.let(onChange) },
            createLabel = { text.useMinutes(QuickAdd.parseMinutes(it)) },
        )
    }
}

/** Repeats people actually use. Anything else ("every 3 days") can be typed. */
private val REPEATS = listOf(
    Repetition(RepeatUnit.DAY),
    Repetition(RepeatUnit.WEEK),
    Repetition(RepeatUnit.WEEK, 2),
    Repetition(RepeatUnit.MONTH),
    Repetition(RepeatUnit.YEAR),
    Repetition(RepeatUnit.HOUR),
)

@Composable
private fun RowScope.RepeatValue(repetition: Repetition?, onChange: (Repetition?) -> Unit) {
    val text = strings
    PickerValue(repetition?.let(text::repetitionLabel), text.repeatNever, onClear = { onChange(null) }) { close ->
        PickerPanel(
            options = listOf(PickerOption<Repetition?>(null, text.repeatNever)) +
                REPEATS.map { PickerOption<Repetition?>(it, text.repetitionLabel(it)) },
            selected = setOf(repetition),
            onPick = onChange,
            onDismiss = close,
            searchPlaceholder = text.pickerRepeatHint,
            create = { typed -> QuickAdd.parseRepetition(typed)?.let(onChange) },
            createLabel = { text.useRepetition(QuickAdd.parseRepetition(it)) },
        )
    }
}

/** How long before it is due a quest can remind: the ones people use, and every calendar app understands. */
private val REMINDERS = listOf(0, 10, 30, 60, 24 * 60)

/**
 * Reminders as presets rather than a free-form duration. Nobody wants one 37
 * minutes before, and presets keep the `VALARM` triggers of the calendar file
 * to values every calendar client handles identically.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RowScope.Reminders(reminders: List<Reminder>, dated: Boolean, onChange: (List<Reminder>) -> Unit) {
    val text = strings
    if (!dated && reminders.isEmpty()) {
        Text(
            text.remindersNeedDay,
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textFaint,
            modifier = Modifier.padding(start = Space.sm),
        )
        return
    }
    FlowRow(
        Modifier.weight(1f).padding(start = Space.sm, top = Space.xxs, bottom = Space.xxs),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
        verticalArrangement = Arrangement.spacedBy(Space.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        reminders.forEach { reminder ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(text.reminder(reminder), color = theme.accent, leading = Glyph.BELL)
                IconAction(Glyph.CROSS, text.actionRemove, onClick = { onChange(reminders - reminder) }, size = 20.dp)
            }
        }
        MenuButton(Glyph.PLUS, text.actionAddReminder, size = 24.dp) {
            REMINDERS.map { minutes ->
                val preset = Reminder.BeforeDue(minutes)
                MenuItem(text.reminder(preset), Glyph.BELL, checked = preset in reminders, enabled = dated) {
                    onChange(if (preset in reminders) reminders - preset else reminders + preset)
                }
            }
        }
    }
}

/** The quest's skills in their colours; the picker ticks them, or makes a new one from what is typed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RowScope.SkillsValue(
    chosen: Set<String>,
    newSkills: List<String>,
    state: QuestsState,
    onNewSkill: (String) -> String,
    onChange: (Set<String>) -> Unit,
) {
    val text = strings
    PickerValue(
        picker = { close ->
            PickerPanel(
                options = state.skills.values.sortedBy { it.name.lowercase() }.map { PickerOption(it.id, it.name, ring = theme.skill(it.id)) },
                selected = chosen,
                onPick = { id -> onChange(if (id in chosen) chosen - id else chosen + id) },
                onDismiss = close,
                searchPlaceholder = text.pickerSearchSkills,
                create = { name -> if (name.isNotBlank()) onChange(chosen + onNewSkill(name)) },
                createLabel = { text.newSkill(it) },
                closeOnPick = false,
            )
        },
    ) {
        val linked = chosen.mapNotNull { state.skills[it] }
        if (linked.isEmpty() && newSkills.isEmpty()) {
            Text(text.fieldNone, style = MaterialTheme.typography.bodyMedium, color = theme.textFaint)
        } else {
            FlowRow(
                Modifier.padding(vertical = Space.xs),
                horizontalArrangement = Arrangement.spacedBy(Space.xs),
                verticalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                linked.forEach { Pill(it.name, color = theme.skill(it.id)) }
                newSkills.forEach { Pill(it, color = theme.progression, leading = Glyph.PLUS) }
            }
        }
    }
}

/**
 * What the quest is part of. The picker offers only what is possible — never
 * the quest itself or anything under it — each with its own path, so two
 * quests with one title can be told apart.
 */
@Composable
private fun RowScope.ParentValue(parentId: String?, questId: String?, state: QuestsState, onChange: (String?) -> Unit) {
    val text = strings
    val parent = state.quest(parentId)
    val path = parent?.let { state.ancestors(it.id) + it }.orEmpty().joinToString(" › ") { it.title }
    PickerValue(path.ifEmpty { null }, text.topLevel, onClear = { onChange(null) }) { close ->
        PickerPanel(
            options = parentOptions(state, listOfNotNull(questId), text.topLevel),
            selected = setOf(parentId),
            onPick = onChange,
            onDismiss = close,
            searchPlaceholder = text.pickerSearchQuests,
        )
    }
}

/**
 * The parents [ids] could move under: "Top level" first, then every open
 * quest that is not one of them or under one of them, with its path.
 */
internal fun parentOptions(state: QuestsState, ids: List<String>, topLevel: String): List<PickerOption<String?>> =
    listOf(PickerOption<String?>(null, topLevel)) +
        state.moveTargets(ids)
            .sortedWith(compareBy({ it.title.lowercase() }, { it.id }))
            .map { target ->
                PickerOption<String?>(
                    value = target.id,
                    label = target.title,
                    detail = state.ancestors(target.id).takeIf { it.isNotEmpty() }?.joinToString(" › ") { it.title },
                )
            }
