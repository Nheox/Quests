package cl.nheox.quests.ui.planner

import cl.nheox.quests.projection.WithStore
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Click
import cl.nheox.quests.ui.Route
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The week under the arrow keys and the mouse. */
class PlannerStateTest : WithStore() {

    private val app by lazy { AppState(store, clock).also { it.go(Route.Planner) } }
    private val planner get() = app.planner

    private fun cursor() = planner.slot.date to app.selectedId?.let { quest(it).title }

    private fun walk(vararg steps: () -> Unit): List<Pair<LocalDate?, String?>> = steps.map { it(); cursor() }

    private val down = { app.planStep(state, 1) }
    private val up = { app.planStep(state, -1) }
    private val right = { app.planAcross(state, 1) }
    private val left = { app.planAcross(state, -1) }

    @Test
    fun `up and down stay within a day, and sideways keeps to the same row`() {
        listOf("A", "B", "C").forEach { add(it, today) }
        listOf("D", "E").forEach { add(it, today.plusDays(2)) }

        assertEquals(listOf(today to "A", today to "B", today to "C", today to "C"), walk(down, down, down, down))
        // Tomorrow is empty, and is a stop too: that is where something is about to be added.
        assertEquals(today.plusDays(1) to null, walk(right).single())
        assertEquals(today.plusDays(2) to "E", walk(right).single(), "the last row there is")
        assertEquals(today.plusDays(2) to "D", walk(up).single())
        assertEquals(today to "A", walk(left, left).last())
        assertEquals(today to "A", walk(left).single(), "and no further")
    }

    @Test
    fun `past the last day are the quests with no day`() {
        add("Someday")
        repeat(7) { right() }
        assertEquals(null to "Someday", cursor())
        assertEquals(PlanSlot.UNSCHEDULED, planner.slot)
        assertTrue(planner.trayOpen)
    }

    @Test
    fun `after a quest is finished the cursor carries on from its place`() {
        val (first, second) = listOf("A", "B", "C").map { add(it, today) }
        down()
        down()
        assertEquals(second, app.selectedId)
        store.completeAll(listOf(second))

        assertEquals(today to "C", walk(down).single())
        app.planSelect(first, state)
        store.completeAll(listOf(first))
        assertEquals(today to "C", walk(up).single(), "above the first there is nothing, so the one that took its place")
    }

    @Test
    fun `the page turns seven days at a time and finds the way to any day`() {
        planner.turnPage(1)
        assertEquals(today.plusDays(7), planner.firstDay)
        assertEquals(PlanSlot(today.plusDays(7)), planner.slot)
        assertFalse(planner.isThisWeek)

        planner.reveal(today.plusDays(7 * 3 + 2))
        assertEquals(today.plusDays(21), planner.firstDay)
        planner.reveal(today.plusDays(23))
        assertEquals(today.plusDays(21), planner.firstDay, "already on the page")
        planner.reveal(today.minusDays(1))
        assertEquals(today.minusDays(7), planner.firstDay)

        planner.showThisWeek()
        assertTrue(planner.isThisWeek)
        assertEquals(PlanSlot(today), planner.slot)
    }

    @Test
    fun `putting the unscheduled quests away does not leave the keyboard behind with them`() {
        app.planFocus(PlanSlot.UNSCHEDULED, state)
        planner.showTray(false)
        assertEquals(PlanSlot(today), planner.slot)
    }

    @Test
    fun `a quest moved with the keys takes the cursor along, onto the next page if need be`() {
        val id = add("Report", today.plusDays(6))
        app.planSelect(id, state)
        app.planShift(1)

        assertEquals(today.plusDays(7), quest(id).dueDate)
        assertEquals(today.plusDays(7), planner.firstDay)
        assertEquals(today.plusDays(7) to "Report", cursor())
    }

    @Test
    fun `an overdue quest moves from today, and nothing moves into the past`() {
        val late = add("Late", today.minusDays(4))
        app.planSelect(late, state)
        app.planShift(-1)
        assertEquals(today.minusDays(4), quest(late).dueDate)
        app.planShift(1)
        assertEquals(today.plusDays(1), quest(late).dueDate)
    }

    @Test
    fun `an unscheduled quest moves back onto the last day in sight, and no further on`() {
        val id = add("Someday")
        app.planSelect(id, state)
        app.planShift(1)
        assertNull(quest(id).dueDate)
        app.planShift(-1)
        assertEquals(today.plusDays(6), quest(id).dueDate)
    }

    @Test
    fun `a click chooses one, and with Shift everything up to it, across the days`() {
        val ids = listOf(add("A", today), add("B", today.plusDays(1)), add("C", today.plusDays(1)), add("D", today.plusDays(3)))
        app.planSelect(ids[0], state)
        assertTrue(planner.inspecting)

        app.planSelect(ids[2], state, Click.RANGE)
        assertEquals(ids.take(3).toSet(), app.marked)
        assertEquals(ids[0], app.selectedId, "the next one is measured from the same end")
        assertFalse(planner.inspecting)

        app.planMove(app.targets(), PlanSlot(today.plusDays(5)))
        assertEquals(List(3) { today.plusDays(5) }, ids.take(3).map { quest(it).dueDate })
        store.undo()
        assertEquals(listOf(today, today.plusDays(1), today.plusDays(1)), ids.take(3).map { quest(it).dueDate })
    }

    @Test
    fun `a day chosen elsewhere opens the week that has it`() {
        app.go(Route.Standing)
        app.planDay(today.plusDays(10))
        assertEquals(Route.Planner, app.route)
        assertEquals(today.plusDays(7), planner.firstDay)
        assertEquals(PlanSlot(today.plusDays(10)), planner.slot)
    }
}
