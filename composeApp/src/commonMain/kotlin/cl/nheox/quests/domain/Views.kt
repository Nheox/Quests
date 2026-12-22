package cl.nheox.quests.domain

/** The saved lists down the left-hand side. */
public enum class QuestView {
    TODAY,
    TOMORROW,
    OVERDUE,
    NEXT,
    PLAN,
    ALL,
    COMPLETED,
    LAST_SEVEN_DAYS,
    FAILED,
    NO_DUE_DATE,

    /** Open quests with a reminder still to come, soonest first (§7.2). */
    REMINDERS,

    /**
     * Everything dated after today, under day headings: Tomorrow and Next
     * in one list, so a quest due tomorrow is not shown in two places.
     */
    UPCOMING,

    /**
     * The planner: the coming week a day at a time, late quests on today's
     * page. Which days it shows is the screen's to say, since it can be paged;
     * as a filter this is the week it opens on.
     */
    WEEK,
}

/**
 * What a list can be sorted by (§7.1).
 *
 * Never persisted — the sort is per-session UI state — so the declaration
 * order is free to be the menu's order, and [PRIORITY], the default, leads.
 * Should a sort ever be saved, save it by name.
 */
public enum class SortKey {
    PRIORITY,
    MANUAL,
    NAME,
    CREATED,
    UPDATED,
    DUE_DATE,

    /** The next reminder still to come; quests with none sort last. */
    REMINDER,
    DIFFICULTY,
    FEAR,
    URGENCY,
    DURATION,
    XP,
    XP_TO_NEXT_LEVEL,
    LAST_WORKED,
    COMPLETED,
    RANDOM,
}

public enum class SortDirection {
    ASCENDING,
    DESCENDING,
    ;

    public fun flipped(): SortDirection = if (this == ASCENDING) DESCENDING else ASCENDING
}

public data class SortOrder(
    val key: SortKey = SortKey.MANUAL,
    val direction: SortDirection = SortDirection.ASCENDING,
)

public object Views {
    /**
     * Which quests belong in a view.
     *
     * [QuestView.NEXT] is everything open and dated beyond tomorrow — the
     * horizon list, so Today stays a list of what is actually due today rather
     * than a list of everything.
     */
    public fun filter(view: QuestView, quests: Collection<Quest>, clock: Clock): List<Quest> {
        val today = clock.today()
        val tomorrow = today.plusDays(1)
        return when (view) {
            QuestView.TODAY -> quests.filter {
                it.isOpen && it.dueDate != null && !it.dueDate.isAfter(today)
            }

            QuestView.TOMORROW -> quests.filter { it.isOpen && it.dueDate == tomorrow }

            QuestView.OVERDUE -> quests.filter {
                it.isOpen && Dates.isOverdue(it.dueDate, it.dueTime, clock)
            }

            QuestView.NEXT -> quests.filter {
                it.isOpen && it.dueDate != null && it.dueDate.isAfter(tomorrow)
            }

            QuestView.PLAN, QuestView.ALL -> quests.filter { it.isOpen }

            QuestView.COMPLETED -> quests.filter { it.isDone }

            QuestView.FAILED -> quests.filter { it.isFailed }

            QuestView.LAST_SEVEN_DAYS -> {
                val cutoff = today.minusDays(7)
                quests.filter { quest ->
                    val completed = quest.completedAt ?: return@filter false
                    !completed.atZone(clock.zone()).toLocalDate().isBefore(cutoff)
                }
            }

            QuestView.NO_DUE_DATE -> quests.filter { it.isOpen && it.dueDate == null }

            QuestView.UPCOMING -> quests.filter { it.isOpen && it.dueDate != null && it.dueDate.isAfter(today) }

            QuestView.WEEK -> {
                val end = today.plusDays(Planner.DAYS.toLong())
                quests.filter { it.isOpen && it.dueDate != null && it.dueDate.isBefore(end) }
            }

            QuestView.REMINDERS -> {
                val now = clock.now()
                quests.filter { Reminders.next(it, now, clock.zone()) != null }
            }
        }
    }

    /**
     * The list a quest is opened in when it is asked for from outside one —
     * from the Standing screen, say.
     *
     * Today and Upcoming hold every dated open quest exactly once, so a
     * dated quest lands in the one that holds it, among the quests it is due
     * alongside; an undated one in All; a finished one in Completed or Failed.
     */
    public fun home(quest: Quest, clock: Clock): QuestView {
        val due = quest.dueDate
        val today = clock.today()
        return when {
            quest.isDone -> QuestView.COMPLETED
            quest.isFailed -> QuestView.FAILED
            due == null -> QuestView.ALL
            !due.isAfter(today) -> QuestView.TODAY
            else -> QuestView.UPCOMING
        }
    }

    /**
     * The order a view opens in.
     *
     * Every list of open quests orders itself by priority (§3, §5.6): the user
     * rates a quest once and the app decides what rises. The history views
     * answer a different question — what happened, most recent first — so
     * they keep a date order. Reminders answers "what will interrupt me
     * next?", so it runs soonest first.
     */
    public fun defaultSort(view: QuestView): SortOrder = when (view) {
        QuestView.TODAY,
        QuestView.TOMORROW,
        QuestView.OVERDUE,
        QuestView.NEXT,
        QuestView.PLAN,
        QuestView.ALL,
        QuestView.NO_DUE_DATE,
        QuestView.UPCOMING,
        QuestView.WEEK,
        -> SortOrder(SortKey.PRIORITY, SortDirection.DESCENDING)

        QuestView.COMPLETED, QuestView.LAST_SEVEN_DAYS -> SortOrder(SortKey.COMPLETED, SortDirection.DESCENDING)
        QuestView.FAILED -> SortOrder(SortKey.UPDATED, SortDirection.DESCENDING)
        QuestView.REMINDERS -> SortOrder(SortKey.REMINDER, SortDirection.ASCENDING)
    }
}
