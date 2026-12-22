package cl.nheox.quests.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/** How a list is cut into headings. */
class SectionsTest {

    private val clock = Clock.fixed(Instant.parse("2026-10-22T12:00:00Z"), ZoneId.of("UTC"))
    private val today: LocalDate = LocalDate.of(2026, 10, 22)
    private val created = Instant.parse("2026-10-01T09:00:00Z")

    private fun due(title: String, inDays: Long?) =
        Quest(id = title, title = title, dueDate = inDays?.let(today::plusDays), createdAt = created, updatedAt = created)

    private fun done(title: String, daysAgo: Long) = due(title, null)
        .copy(state = QuestState.DONE, completedAt = clock.now().minusSeconds(daysAgo * 86_400))

    private fun cut(view: QuestView, vararg quests: Quest, by: SortKey = SortKey.PRIORITY) =
        Sections.of(view, quests.toList(), SortOrder(by), clock).map { section -> section.heading to section.quests.map { it.id } }

    private fun day(inDays: Long) = SectionHeading.Day(today.plusDays(inDays))

    @Test
    fun `everything is cut by when it is due, soonest first and undated last`() {
        assertEquals(
            listOf(
                SectionHeading.Due(DueBucket.OVERDUE) to listOf("late"),
                SectionHeading.Due(DueBucket.TODAY) to listOf("b", "a"),
                SectionHeading.Due(DueBucket.TOMORROW) to listOf("tomorrow"),
                SectionHeading.Due(DueBucket.LATER) to listOf("far"),
                SectionHeading.Due(DueBucket.SOMEDAY) to listOf("undated"),
            ),
            cut(QuestView.ALL, due("undated", null), due("b", 0), due("far", 30), due("late", -1), due("a", 0), due("tomorrow", 1)),
        )
    }

    @Test
    fun `the days ahead follow one another, each in the order it was sorted in`() {
        assertEquals(
            listOf(day(1) to listOf("z", "a"), day(3) to listOf("m")),
            cut(QuestView.UPCOMING, due("m", 3), due("z", 1), due("a", 1)),
        )
    }

    @Test
    fun `the logbook goes by the day things ended, unless it is sorted by something else`() {
        val ended = arrayOf(done("now", 0), done("earlier today", 0), done("yesterday", 1))
        assertEquals(
            listOf(day(0) to listOf("now", "earlier today"), day(-1) to listOf("yesterday")),
            cut(QuestView.COMPLETED, *ended, by = SortKey.COMPLETED),
        )
        assertEquals(listOf(null to ended.map { it.id }), cut(QuestView.COMPLETED, *ended, by = SortKey.NAME))
    }

    @Test
    fun `a random order and an empty list have no headings`() {
        assertEquals(listOf(null to listOf("late", "now")), cut(QuestView.TODAY, due("late", -1), due("now", 0), by = SortKey.RANDOM))
        assertEquals(emptyList(), cut(QuestView.TODAY))
    }
}
