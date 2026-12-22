package cl.nheox.quests.projection

import cl.nheox.quests.domain.Quest
import java.time.LocalDate
import java.time.LocalTime

/** The last thing done, with what the message says about it and what it takes to take it back. */
public sealed interface Undoable {
    /** [nextIds] are the next occurrences that finishing the repeating ones created, which undo takes away again. */
    public data class Completed(val questIds: List<String>, val title: String, val nextIds: List<String> = emptyList()) : Undoable

    public data class Failed(val questIds: List<String>, val title: String) : Undoable

    public data class Deleted(val questIds: List<String>, val title: String) : Undoable

    /** Quests moved under [parentTitle] (null: to the top level), each with where it came from. */
    public data class Moved(val moves: List<Move>, val parentTitle: String?) : Undoable

    /** Quests put on [to] (null: on no day), each with the day it came from. */
    public data class Rescheduled(val moves: List<DayMove>, val to: LocalDate?, val title: String) : Undoable

    /** Repeating quests moved on to their next repetition, each with the day it came from. */
    public data class Skipped(val moves: List<DayMove>, val title: String) : Undoable

    public data class Claimed(val rewardId: String, val name: String, val costPaid: Int) : Undoable
}

/** One quest's move, with the parent it had before, so undo can put it back. */
public data class Move(val questId: String, val from: String?)

/** One quest's change of day, with the day and time it had before. */
public data class DayMove(val questId: String, val date: LocalDate?, val time: LocalTime?) {
    public constructor(quest: Quest) : this(quest.id, quest.dueDate, quest.dueTime)
}
