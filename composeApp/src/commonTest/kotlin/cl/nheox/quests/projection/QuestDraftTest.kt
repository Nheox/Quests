package cl.nheox.quests.projection

import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.Fear
import cl.nheox.quests.domain.QuickAdd
import cl.nheox.quests.domain.RepeatUnit
import cl.nheox.quests.domain.Repetition
import cl.nheox.quests.domain.Urgency
import cl.nheox.quests.events.QuestFields
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The one value behind a new quest, the form that fills it in and the form that changes one. */
class QuestDraftTest : WithStore() {

    @Test
    fun `a patch says what changed and nothing else`() {
        val report = quest(add("Report", today))
        assertTrue(report.toDraft().patchFor(report).isEmpty)

        val changed = report.toDraft().copy(title = "Annual report", dueDate = today.plusDays(1))
        assertEquals(setOf(QuestFields.TITLE, QuestFields.DUE_DATE), changed.patchFor(report).build().keys)
    }

    @Test
    fun `everything a draft holds can be changed, and survives a restart`() {
        val id = add("Plain")
        val full = QuestDraft(
            title = "Everything",
            notes = "With **notes**",
            difficulty = Difficulty.entries.last(),
            fear = Fear.entries.last(),
            urgency = Urgency.entries.last(),
            estimatedMinutes = 45,
            dueDate = today,
            dueTime = LocalTime.of(9, 30),
            repetition = Repetition(RepeatUnit.WEEK, 2),
            parentId = add("Parent"),
            skillIds = setOf(store.createSkill("Writing")),
            rewardBonus = 12,
        )
        store.changeQuest(id, full.patchFor(quest(id)))
        store.load()
        assertEquals(full, quest(id).toDraft())

        val plain = QuestDraft(title = "Plain")
        store.changeQuest(id, plain.patchFor(quest(id)))
        store.load()
        assertEquals(plain, quest(id).toDraft())
    }

    @Test
    fun `what a line says wins, and the rest stays as it was set`() {
        val set = QuestDraft(title = "", difficulty = Difficulty.HIGH, dueDate = today, estimatedMinutes = 30)
        val line = QuickAdd.parse("Call the lab tomorrow 10:00", today)

        val both = set.with(line)
        assertEquals(today.plusDays(1), both.dueDate)
        assertEquals(LocalTime.of(10, 0), both.dueTime)
        assertEquals(Difficulty.HIGH, both.difficulty)
        assertEquals(30, both.estimatedMinutes)
    }

    @Test
    fun `choosing one thing in the form does not copy in what the line said`() {
        val set = QuestDraft(title = "", estimatedMinutes = 30)
        // The form shows the draft together with the line, which gave it a day.
        val shown = set.copy(dueDate = today)

        val after = set.withChange(shown, shown.copy(difficulty = Difficulty.HIGH))
        assertEquals(set.copy(difficulty = Difficulty.HIGH), after)
    }
}
