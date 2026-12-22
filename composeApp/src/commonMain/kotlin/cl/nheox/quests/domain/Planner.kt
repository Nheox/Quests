package cl.nheox.quests.domain

import java.time.LocalDate

/**
 * How much work a day holds.
 *
 * A quest without an estimate still takes time, so it counts for
 * [Balance.REFERENCE_MINUTES], the length its payout already assumes. [rough]
 * says that some did, so the total is shown as "about" rather than as a fact.
 */
public data class DayLoad(val minutes: Int, val rough: Boolean) {
    /** How full the day is: 1 is [FULL_DAY], and more than 1 is over it. */
    public val fullness: Float get() = minutes.toFloat() / FULL_DAY

    public val isOver: Boolean get() = minutes > FULL_DAY

    public companion object {
        /** A working day, which is what the bar over each day is measured against. */
        public const val FULL_DAY: Int = 8 * 60
    }
}

/** One day of the planner: what is on it, and how much that comes to. */
public data class DayPlan(
    val date: LocalDate,
    /** Quests from earlier days, on today's page only: today is when they get dealt with. */
    val late: List<Quest>,
    /** What is planned for the day itself. */
    val planned: List<Quest>,
    /** What was finished on the day, in the order it was finished. */
    val done: List<Quest>,
    val load: DayLoad,
    /** What finishing everything still open on the page would pay. */
    val xp: Int,
) {
    /** Every open quest on the page, in the order it is shown and the arrow keys walk it. */
    public val open: List<Quest> get() = late + planned
}

/**
 * The week ahead, day by day (§7.2): the question the planner answers is not
 * "what is late?" but "what goes on which day, and does it fit?".
 *
 * A week here is [DAYS] rolling days rather than Monday to Sunday, so the
 * page always looks forward: on a Friday, a calendar week has two days left
 * in it to plan.
 */
public object Planner {
    public const val DAYS: Int = 7

    /** The [DAYS] days from [start], each with its quests. */
    public fun week(quests: Collection<Quest>, start: LocalDate, clock: Clock): List<DayPlan> {
        val today = clock.today()
        val end = start.plusDays(DAYS.toLong())
        val zone = clock.zone()
        val late = mutableListOf<Quest>()
        val planned = HashMap<LocalDate, MutableList<Quest>>()
        val done = HashMap<LocalDate, MutableList<Quest>>()
        for (quest in quests) {
            if (quest.isOpen) {
                val due = quest.dueDate ?: continue
                when {
                    due.isBefore(today) -> late += quest
                    !due.isBefore(start) && due.isBefore(end) -> planned.getOrPut(due) { mutableListOf() } += quest
                }
            } else if (quest.isDone) {
                val day = quest.completedAt?.atZone(zone)?.toLocalDate() ?: continue
                if (!day.isBefore(start) && day.isBefore(end)) done.getOrPut(day) { mutableListOf() } += quest
            }
        }

        val workload = Workload(quests)
        return List(DAYS) { offset ->
            val date = start.plusDays(offset.toLong())
            val lateHere = if (date == today) Priority.order(late, clock) else emptyList()
            val plannedHere = dayOrder(planned[date].orEmpty(), clock)
            val open = lateHere + plannedHere
            DayPlan(
                date = date,
                late = lateHere,
                planned = plannedHere,
                done = done[date].orEmpty().sortedWith(compareBy({ it.completedAt }, { it.id })),
                load = workload.of(open),
                xp = open.sumOf { it.projectedXp() },
            )
        }
    }

    /** Open quests with no day yet, most pressing first: what there is to plan. */
    public fun unscheduled(quests: Collection<Quest>, clock: Clock): List<Quest> =
        Priority.order(quests.filter { it.isOpen && it.dueDate == null }, clock)

    /**
     * Timed quests first, in the order of the clock, since they happen when
     * they happen; then the rest by priority, as in every other list.
     */
    private fun dayOrder(quests: List<Quest>, clock: Clock): List<Quest> {
        val (timed, untimed) = quests.partition { it.dueTime != null }
        return timed.sortedWith(compareBy({ it.dueTime }, { it.title.lowercase() }, { it.id })) + Priority.order(untimed, clock)
    }
}

/**
 * Adds up how long quests take without counting any work twice. A quest that
 * has sub-quests and no estimate of its own is the sum of its parts, and a
 * sub-quest with no estimate is part of its parent's, if that has one.
 *
 * Made from every quest there is, since what a quest is part of may well be
 * on another day.
 */
public class Workload(quests: Collection<Quest>) {
    private val open = quests.filter { it.isOpen }
    private val parents = open.mapNotNullTo(HashSet()) { it.parentId }
    private val estimated = open.filter { it.estimatedMinutes != null }.mapTo(HashSet()) { it.id }

    public fun of(quests: List<Quest>): DayLoad {
        var minutes = 0
        var rough = false
        for (quest in quests) {
            val estimate = quest.estimatedMinutes
            if (estimate != null) {
                minutes += estimate
            } else if (quest.id !in parents && quest.parentId !in estimated) {
                minutes += Balance.REFERENCE_MINUTES.toInt()
                rough = true
            }
        }
        return DayLoad(minutes, rough)
    }
}
