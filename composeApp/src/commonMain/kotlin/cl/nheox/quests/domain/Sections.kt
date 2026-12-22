package cl.nheox.quests.domain

import java.time.LocalDate

/** What the quests under one heading have in common, which is what the heading says. */
public sealed interface SectionHeading {
    /** When they are due, in broad strokes: Overdue, Today, This week. */
    public data class Due(val bucket: DueBucket) : SectionHeading

    /** One day: the one they are planned for or, in the logbook, the one they ended on. */
    public data class Day(val date: LocalDate) : SectionHeading
}

/** A run of a list under one heading, or without one where a heading would say nothing. */
public data class QuestSection(val heading: SectionHeading?, val quests: List<Quest>)

/**
 * How a sorted list is cut into headings.
 *
 * Today holds what is late and what is due, All holds everything, so both
 * split by when things are due. A list of the days ahead, or of the days
 * behind, splits day by day. Inside a heading a list keeps the order it was
 * sorted in.
 */
public object Sections {
    public fun of(view: QuestView, sorted: List<Quest>, sort: SortOrder, clock: Clock): List<QuestSection> = when {
        sorted.isEmpty() -> emptyList()
        // Random is the one order headings would fight, since it promises none.
        sort.key == SortKey.RANDOM -> plain(sorted)
        view in BY_DUE -> Sorting.groupByDue(sorted, clock).map { (bucket, quests) -> QuestSection(SectionHeading.Due(bucket), quests) }
        view in AHEAD -> byDay(sorted.groupBy { it.dueDate }.toSortedMap(nullsLast()))
        // The logbook's days only follow one another while it is in date order.
        view in BEHIND && sort.key in ENDED -> byDay(sorted.groupBy { endedOn(it, clock) })
        else -> plain(sorted)
    }

    private fun plain(quests: List<Quest>) = listOf(QuestSection(null, quests))

    private fun byDay(days: Map<LocalDate?, List<Quest>>) =
        days.map { (day, quests) -> QuestSection(day?.let { SectionHeading.Day(it) }, quests) }

    /** The day a quest was finished or given up on; for one that is still open, the day it was last changed. */
    private fun endedOn(quest: Quest, clock: Clock): LocalDate =
        (quest.completedAt ?: quest.updatedAt).atZone(clock.zone()).toLocalDate()

    private val BY_DUE = setOf(QuestView.TODAY, QuestView.OVERDUE, QuestView.ALL)
    private val AHEAD = setOf(QuestView.UPCOMING, QuestView.NEXT, QuestView.WEEK)
    private val BEHIND = setOf(QuestView.COMPLETED, QuestView.FAILED, QuestView.LAST_SEVEN_DAYS)
    private val ENDED = setOf(SortKey.COMPLETED, SortKey.UPDATED)
}
