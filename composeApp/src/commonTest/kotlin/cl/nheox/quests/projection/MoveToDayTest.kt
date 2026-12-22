package cl.nheox.quests.projection

import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

/** Planning a quest onto a day, by drag or by key, and taking it back. */
class MoveToDayTest : WithStore() {

    private fun day(id: String) = quest(id).let { it.dueDate to it.dueTime }

    @Test
    fun `a time of day survives a move to another day, and undo puts the day back`() {
        val meeting = add("Meeting", today, LocalTime.of(15, 0))

        store.moveToDay(listOf(meeting), today.plusDays(2))
        assertEquals(today.plusDays(2) to LocalTime.of(15, 0), day(meeting))

        store.undo()
        assertEquals(today to LocalTime.of(15, 0), day(meeting))
        assertNull(store.undoable.value)
    }

    @Test
    fun `taking a quest off the calendar takes its time too, and undo brings back both`() {
        val meeting = add("Meeting", today, LocalTime.of(15, 0))

        store.moveToDay(listOf(meeting), null)
        assertEquals(null to null, day(meeting))

        store.undo()
        assertEquals(today to LocalTime.of(15, 0), day(meeting))
    }

    @Test
    fun `a selection moves as one, and each quest goes back to its own day`() {
        val late = add("Late", today.minusDays(3))
        val undated = add("Undated")
        val there = add("Already there", today)

        store.moveToDay(listOf(late, undated, there), today)
        assertEquals(listOf(today, today, today), listOf(late, undated, there).map { day(it).first })
        val action = assertIs<Undoable.Rescheduled>(store.undoable.value)
        assertEquals(listOf(late, undated), action.moves.map { it.questId }, "a quest already on the day is not moved")

        store.undo()
        assertEquals(listOf(today.minusDays(3), null, today), listOf(late, undated, there).map { day(it).first })
    }

    @Test
    fun `the time is not written again, so one set elsewhere meanwhile is not lost`() {
        val meeting = add("Meeting", today, LocalTime.of(15, 0))
        store.moveToDay(listOf(meeting), today.plusDays(1))
        assertFalse("dueTime" in log.last())
    }

    @Test
    fun `moving a quest to the day it is on does nothing`() {
        val id = add("Here", today)
        store.moveToDay(listOf(id), today)
        assertNull(store.undoable.value)
    }
}
