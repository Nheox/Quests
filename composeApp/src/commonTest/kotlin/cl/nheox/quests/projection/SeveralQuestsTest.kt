package cl.nheox.quests.projection

import cl.nheox.quests.domain.Difficulty
import cl.nheox.quests.domain.RepeatUnit
import cl.nheox.quests.domain.Repetition
import cl.nheox.quests.domain.Shop
import cl.nheox.quests.domain.Urgency
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A command given on several quests is one thing done: written together, and taken back together. */
class SeveralQuestsTest : WithStore() {

    @Test
    fun `finishing several pays for each, and one undo takes all of it back`() {
        val writing = store.createSkill("Writing")
        val ids = listOf("Outline", "Draft", "References").map { add(it) }
        store.addSkillToAll(ids, writing)

        store.completeAll(ids)
        assertTrue(ids.all { quest(it).isDone })
        assertEquals(ids.sumOf { quest(it).xpAwarded }.toLong(), state.skills.getValue(writing).totalXp)
        assertEquals(ids, assertIs<Undoable.Completed>(store.undoable.value).questIds)

        store.undo()
        assertTrue(ids.all { quest(it).isOpen })
        assertEquals(0, state.profile.rewardPointBalance)
        assertEquals(0L, state.skills.getValue(writing).totalXp)
        assertNull(store.undoable.value)
    }

    @Test
    fun `giving up on several is undone in one step, and those already finished are left alone`() {
        val done = add("Done")
        val open = listOf(add("One"), add("Two"))
        store.completeAll(listOf(done))

        store.failAll(open + done)
        assertTrue(open.all { quest(it).isFailed })
        assertTrue(quest(done).isDone)

        store.undo()
        assertTrue(open.all { quest(it).isOpen })
        assertTrue(quest(done).isDone)
    }

    @Test
    fun `undoing a repeating quest takes its next occurrence away again`() {
        val plants = store.createQuest(QuestDraft("Water the plants", dueDate = today, repetition = Repetition(RepeatUnit.DAY)))

        store.completeAll(listOf(plants))
        assertEquals(today.plusDays(1), state.openQuests.single().dueDate)

        store.undo()
        assertEquals(listOf(plants), state.openQuests.map { it.id }, "otherwise the chore would be there twice")
        assertEquals(today, quest(plants).dueDate)
    }

    @Test
    fun `the next occurrence is the same quest on another day`() {
        val draft = QuestDraft(
            title = "Lab meeting",
            notes = "Bring the plots",
            difficulty = Difficulty.HIGH,
            urgency = Urgency.HIGH,
            estimatedMinutes = 60,
            dueDate = today,
            dueTime = LocalTime.of(10, 0),
            repetition = Repetition(RepeatUnit.WEEK),
            skillIds = setOf(store.createSkill("Lab work")),
            rewardBonus = 5,
        )
        store.completeAll(listOf(store.createQuest(draft)))
        assertEquals(draft.copy(dueDate = today.plusWeeks(1)), state.openQuests.single().toDraft())
    }

    @Test
    fun `several repeating quests move on together, and each goes back to its own day and time`() {
        val daily = store.createQuest(QuestDraft("Daily", dueDate = today, repetition = Repetition(RepeatUnit.DAY)))
        val hourly = store.createQuest(
            QuestDraft("Every six hours", dueDate = today, dueTime = LocalTime.of(20, 0), repetition = Repetition(RepeatUnit.HOUR, 6)),
        )
        val once = add("Once", today)

        store.skipToNextRepetition(listOf(daily, hourly, once))
        assertEquals(today.plusDays(1), quest(daily).dueDate)
        assertEquals(today.plusDays(1) to LocalTime.of(2, 0), quest(hourly).let { it.dueDate to it.dueTime })
        assertEquals(today, quest(once).dueDate)
        assertEquals(2, assertIs<Undoable.Skipped>(store.undoable.value).moves.size)

        store.undo()
        assertEquals(today, quest(daily).dueDate)
        assertEquals(today to LocalTime.of(20, 0), quest(hourly).let { it.dueDate to it.dueTime })
    }

    @Test
    fun `a skill is added to what each quest has, and taken from all of them`() {
        val (writing, lab) = listOf("Writing", "Lab work").map { store.createSkill(it) }
        val report = store.createQuest(QuestDraft("Report", skillIds = setOf(writing)))
        val gel = add("Gel")

        store.addSkillToAll(listOf(report, gel), lab)
        assertEquals(listOf(setOf(writing, lab), setOf(lab)), listOf(report, gel).map { quest(it).skillIds })

        store.removeSkillFromAll(listOf(report, gel), lab)
        assertEquals(listOf(setOf(writing), emptySet()), listOf(report, gel).map { quest(it).skillIds })
    }

    @Test
    fun `a change to several is a line for each that is still there`() {
        val ids = listOf(add("One"), add("Two"))
        val before = log.size

        store.setUrgencyForAll(ids + "q_gone", Urgency.HIGH)
        assertEquals(before + 2, log.size)
        assertTrue(ids.all { quest(it).urgency == Urgency.HIGH })
    }

    @Test
    fun `opening a finished quest again gives back exactly what it paid`() {
        val skill = store.createSkill("Statistics")
        val id = store.createQuest(QuestDraft("Fit the model", estimatedMinutes = 90, skillIds = setOf(skill), rewardBonus = 7))
        store.completeAll(listOf(id))
        assertTrue(state.profile.rewardPointBalance > 0)

        store.reopenAll(listOf(id))
        assertEquals(0, state.profile.rewardPointBalance)
        assertEquals(0L, state.skills.getValue(skill).totalXp)
        assertTrue(quest(id).isOpen)
    }

    @Test
    fun `what is bought and what it cost are written together`() {
        store.adjustPoints(10_000)
        val item = Shop.COFFEE

        repeat(2) {
            val before = log.size
            assertTrue(store.buy(item))
            assertEquals(before + 2, log.size)
        }
        assertEquals(2, state.items.values.single().quantity, "the second goes with the first")
        assertEquals(10_000 - 2 * item.cost, state.profile.rewardPointBalance)
    }
}
