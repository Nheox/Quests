package cl.nheox.quests.export

import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.projection.QuestsState

/** A quest as plain text, to paste into a message (§7.1): its title, then a line for whatever is set. */
public object QuestText {
    public fun render(quest: Quest, state: QuestsState, text: Strings): String = buildString {
        fun line(field: String, value: String) {
            append('\n').append(field).append(": ").append(value)
        }
        append(quest.title)
        // Written out, because "tomorrow" means another day by the time somebody reads it.
        quest.dueDate?.let { date -> line(text.fieldDueDate, text.longDate(date) + quest.dueTime?.let { ", $it" }.orEmpty()) }
        quest.estimatedMinutes?.let { line(text.fieldEstimate, text.durationShort(it)) }
        line(text.fieldDifficulty, text.difficulty(quest.difficulty))
        if (quest.fear != Fear.NONE) line(text.fieldFear, text.fear(quest.fear))
        state.skillsOf(quest).takeIf { it.isNotEmpty() }?.let { skills -> line(text.fieldSkills, skills.joinToString { it.name }) }
        if (quest.notes.isNotBlank()) append("\n\n").append(quest.notes.trim())
    }
}
