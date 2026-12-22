package cl.nheox.quests.projection

import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.QuickAddResult
import cl.nheox.quests.domain.Reminder
import cl.nheox.quests.domain.Repetition
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.events.FieldPatch
import cl.nheox.quests.events.QuestFields
import java.time.LocalDate
import java.time.LocalTime

/**
 * Everything the user can set about a quest, in one value.
 *
 * What a new quest is created from, and what the form shows and hands back
 * for one that exists, so both are edited by the same controls.
 */
public data class QuestDraft(
    val title: String,
    val notes: String = "",
    val difficulty: Difficulty = Difficulty.DEFAULT,
    val fear: Fear = Fear.DEFAULT,
    val urgency: Urgency = Urgency.DEFAULT,
    val estimatedMinutes: Int? = null,
    val dueDate: LocalDate? = null,
    val dueTime: LocalTime? = null,
    val repetition: Repetition? = null,
    val reminders: List<Reminder> = emptyList(),
    val parentId: String? = null,
    val skillIds: Set<String> = emptySet(),
    val rewardBonus: Int? = null,
) {
    /** This draft with whatever a quick-add line said about its fields. What the line says wins. */
    public fun with(line: QuickAddResult): QuestDraft = copy(
        difficulty = line.difficulty ?: difficulty,
        fear = line.fear ?: fear,
        urgency = line.urgency ?: urgency,
        estimatedMinutes = line.estimatedMinutes ?: estimatedMinutes,
        dueDate = line.dueDate ?: dueDate,
        dueTime = line.dueTime ?: dueTime,
        repetition = line.repetition ?: repetition,
    )

    /**
     * This draft with only what changed between [before] and [after].
     *
     * For a form that shows more than the draft holds: choosing a day in it
     * should set the day, and not also copy in the fear the title line spelled out.
     */
    public fun withChange(before: QuestDraft, after: QuestDraft): QuestDraft {
        fun <T> pick(field: (QuestDraft) -> T): T = if (field(before) == field(after)) field(this) else field(after)
        return QuestDraft(
            title = pick { it.title },
            notes = pick { it.notes },
            difficulty = pick { it.difficulty },
            fear = pick { it.fear },
            urgency = pick { it.urgency },
            estimatedMinutes = pick { it.estimatedMinutes },
            dueDate = pick { it.dueDate },
            dueTime = pick { it.dueTime },
            repetition = pick { it.repetition },
            reminders = pick { it.reminders },
            parentId = pick { it.parentId },
            skillIds = pick { it.skillIds },
            rewardBonus = pick { it.rewardBonus },
        )
    }

    /**
     * What it takes to turn [quest] into this: the fields that differ and no
     * others, so that two computers changing different fields of one quest
     * both keep their change.
     */
    public fun patchFor(quest: Quest): FieldPatch {
        val was = quest.toDraft()
        val patch = FieldPatch()
        if (title != was.title) patch.set(QuestFields.TITLE, title)
        if (notes != was.notes) patch.set(QuestFields.NOTES, notes)
        if (difficulty != was.difficulty) patch.setEnum(QuestFields.DIFFICULTY, difficulty)
        if (fear != was.fear) patch.setEnum(QuestFields.FEAR, fear)
        if (urgency != was.urgency) patch.setEnum(QuestFields.URGENCY, urgency)
        if (estimatedMinutes != was.estimatedMinutes) patch.setIntOrNull(QuestFields.ESTIMATED_MINUTES, estimatedMinutes)
        if (dueDate != was.dueDate) patch.setDate(QuestFields.DUE_DATE, dueDate)
        if (dueTime != was.dueTime) patch.setTime(QuestFields.DUE_TIME, dueTime)
        if (repetition != was.repetition) patch.setRepetition(QuestFields.REPETITION, repetition)
        if (reminders != was.reminders) patch.setReminders(QuestFields.REMINDERS, reminders)
        if (parentId != was.parentId) patch.setStringOrNull(QuestFields.PARENT_ID, parentId)
        if (skillIds != was.skillIds) patch.setStrings(QuestFields.SKILL_IDS, skillIds)
        if (rewardBonus != was.rewardBonus) patch.setIntOrNull(QuestFields.REWARD_BONUS, rewardBonus)
        return patch
    }
}

/** The quest as a form edits it. */
public fun Quest.toDraft(): QuestDraft = QuestDraft(
    title = title,
    notes = notes,
    difficulty = difficulty,
    fear = fear,
    urgency = urgency,
    estimatedMinutes = estimatedMinutes,
    dueDate = dueDate,
    dueTime = dueTime,
    repetition = repetition,
    reminders = reminders,
    parentId = parentId,
    skillIds = skillIds,
    rewardBonus = rewardBonus,
)
