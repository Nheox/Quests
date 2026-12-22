package cl.nheox.quests.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlannerTest {

    // A Thursday, at noon.
    private val clock = Clock.fixed(Instant.parse("2026-10-15T12:00:00Z"), ZoneId.of("UTC"))
    private val today: LocalDate = LocalDate.of(2026, 10, 15)
    private val created = Instant.parse("2026-10-01T09:00:00Z")

    private fun quest(
        id: String,
        due: LocalDate? = null,
        at: LocalTime? = null,
        minutes: Int? = null,
        urgency: Urgency = Urgency.DEFAULT,
        parent: String? = null,
        completedAt: Instant? = null,
        state: QuestState = if (completedAt == null) QuestState.OPEN else QuestState.DONE,
    ) = Quest(
        id = id,
        title = id,
        dueDate = due,
        dueTime = at,
        estimatedMinutes = minutes,
        urgency = urgency,
        parentId = parent,
        state = state,
        completedAt = completedAt,
        createdAt = created,
        updatedAt = created,
    )

    private fun week(vararg quests: Quest, start: LocalDate = today) = Planner.week(quests.toList(), start, clock)

    private fun List<Quest>.ids() = map { it.id }

    @Test
    fun `a page is the seven days from its first, whatever weekday that is`() {
        val days = week()
        assertEquals((0L..6L).map { today.plusDays(it) }, days.map { it.date })
        assertTrue(days.all { it.open.isEmpty() && it.done.isEmpty() && it.load == DayLoad(0, rough = false) })
    }

    @Test
    fun `each quest is on its own day, and those beyond the page are not on it`() {
        val days = week(
            quest("today", due = today),
            quest("sunday", due = today.plusDays(3)),
            quest("last day", due = today.plusDays(6)),
            quest("next page", due = today.plusDays(7)),
            quest("undated"),
        )
        assertEquals(
            mapOf(today to listOf("today"), today.plusDays(3) to listOf("sunday"), today.plusDays(6) to listOf("last day")),
            days.filter { it.open.isNotEmpty() }.associate { it.date to it.open.ids() },
        )
    }

    @Test
    fun `late quests wait at the top of today, not on the day they were missed`() {
        val late = quest("late", due = today.minusDays(3))
        val now = quest("now", due = today)

        val first = week(late, now).first()
        assertEquals(listOf("late"), first.late.ids())
        assertEquals(listOf("late", "now"), first.open.ids())

        val lastWeek = week(late, now, start = today.minusDays(7))
        assertTrue(lastWeek.all { it.open.isEmpty() }, "a day gone by has nothing left to plan")
        val nextWeek = week(late, now, start = today.plusDays(7))
        assertTrue(nextWeek.all { it.late.isEmpty() })
    }

    @Test
    fun `timed quests lead in the order of the clock, then the rest by priority`() {
        val day = today.plusDays(1)
        val days = week(
            quest("whenever", due = day, urgency = Urgency.WHENEVER),
            quest("critical", due = day, urgency = Urgency.CRITICAL),
            quest("at four", due = day, at = LocalTime.of(16, 0)),
            quest("at nine", due = day, at = LocalTime.of(9, 0), urgency = Urgency.WHENEVER),
        )
        assertEquals(listOf("at nine", "at four", "critical", "whenever"), days[1].planned.ids())
    }

    @Test
    fun `a day adds up its estimates, and half an hour for a quest without one`() {
        assertEquals(DayLoad(135, rough = false), week(quest("a", today, minutes = 90), quest("b", today, minutes = 45)).first().load)
        assertEquals(DayLoad(120, rough = true), week(quest("a", today, minutes = 90), quest("b", today)).first().load)
    }

    @Test
    fun `late quests count towards today, since today is when they will be done`() {
        assertEquals(60, week(quest("late", today.minusDays(1), minutes = 45), quest("now", today, minutes = 15)).first().load.minutes)
    }

    @Test
    fun `no work is counted twice between a quest and its parts`() {
        // No estimate of its own: the parts say how long it takes.
        assertEquals(
            DayLoad(50, rough = false),
            week(quest("whole", today), quest("part", today, minutes = 50, parent = "whole")).first().load,
        )
        // An estimate for the whole covers a part that has none.
        assertEquals(
            DayLoad(90, rough = false),
            week(quest("whole", today, minutes = 90), quest("part", today, parent = "whole")).first().load,
        )
        // Finished parts no longer stand in for the whole.
        val finished = quest("part", today, minutes = 50, parent = "whole", completedAt = clock.now())
        assertEquals(DayLoad(30, rough = true), week(quest("whole", today), finished).first().load)
    }

    @Test
    fun `a day is over once it holds more than eight hours`() {
        assertFalse(DayLoad(480, rough = false).isOver)
        assertTrue(DayLoad(481, rough = false).isOver)
        assertEquals(0.5f, DayLoad(240, rough = false).fullness)
    }

    @Test
    fun `finished quests show on the day they were finished, in order, and failed ones do not`() {
        val noon = clock.now()
        val days = week(
            quest("second", due = today, completedAt = noon),
            quest("first", due = today.minusDays(4), completedAt = noon.minusSeconds(3_600)),
            quest("ahead of time", due = today.plusDays(2), completedAt = noon.minusSeconds(60)),
            quest("failed", due = today, completedAt = noon, state = QuestState.FAILED),
        )
        assertEquals(listOf("first", "ahead of time", "second"), days.first().done.ids())
        assertTrue(days.drop(1).all { it.done.isEmpty() })
        assertEquals(0, days.first().load.minutes, "done is not work left")
    }

    @Test
    fun `unscheduled holds every open quest without a day, most pressing first`() {
        val quests = listOf(
            quest("low", urgency = Urgency.LOW),
            quest("critical", urgency = Urgency.CRITICAL),
            quest("dated", due = today),
            quest("done", completedAt = clock.now()),
        )
        assertEquals(listOf("critical", "low"), Planner.unscheduled(quests, clock).ids())
    }
}
