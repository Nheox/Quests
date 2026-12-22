package cl.nheox.quests.ui.planner

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.DayPlan
import cl.nheox.quests.domain.Planner
import cl.nheox.quests.domain.Quest
import java.time.LocalDate

/** A place in the planner a quest can be: a day, or [UNSCHEDULED], among the quests with no day yet. */
public data class PlanSlot(val date: LocalDate?) {
    public companion object {
        public val UNSCHEDULED: PlanSlot = PlanSlot(null)
    }
}

/** Where the keyboard is in the planner: a place, and the quest under the cursor if that place has any. */
public data class PlanCursor(val slot: PlanSlot, val questId: String?)

/**
 * The planner's page: its days in order, then the quests with no day.
 *
 * What the screen draws and what the arrow keys walk are both this, so the
 * cursor can never go somewhere the eye does not find it.
 */
public class PlanBoard(public val days: List<DayPlan>, public val unscheduled: List<Quest>) {
    public val slots: List<PlanSlot> = days.map { PlanSlot(it.date) } + PlanSlot.UNSCHEDULED

    /** Every open quest on the page, day by day and the unscheduled last. */
    public val quests: List<Quest> = days.flatMap { it.open } + unscheduled

    public fun questsIn(slot: PlanSlot): List<Quest> =
        if (slot == PlanSlot.UNSCHEDULED) unscheduled else days.firstOrNull { it.date == slot.date }?.open.orEmpty()

    public fun slotOf(questId: String?): PlanSlot? = slots.firstOrNull { slot -> questsIn(slot).any { it.id == questId } }

    /**
     * Up or down within a place. [row] is where the cursor last was: when the
     * quest that was there is gone, finished or moved, the cursor carries on
     * from its place in the list and not from the top.
     */
    public fun step(from: PlanCursor, delta: Int, row: Int): PlanCursor {
        val quests = questsIn(from.slot)
        if (quests.isEmpty()) return from.copy(questId = null)
        val at = quests.indexOfFirst { it.id == from.questId }
        val next = when {
            at >= 0 -> at + delta
            from.questId == null -> if (delta > 0) 0 else quests.lastIndex
            else -> if (delta > 0) row else row - 1
        }
        return from.copy(questId = quests[next.coerceIn(0, quests.lastIndex)].id)
    }

    /**
     * To the place [delta] along, landing on the same row where there is one.
     * An empty day is a stop too: that is where something is about to be added.
     */
    public fun across(from: PlanCursor, delta: Int, row: Int): PlanCursor {
        val slot = slots[(slots.indexOf(from.slot) + delta).coerceIn(0, slots.lastIndex)]
        if (slot == from.slot) return from
        val quests = questsIn(slot)
        return PlanCursor(slot, quests.getOrNull(row.coerceIn(0, quests.lastIndex.coerceAtLeast(0)))?.id)
    }
}

/**
 * Which week the planner shows and what is going on in it.
 *
 * Like the rest of the UI's own state, never written to disk: opening the app
 * always opens on the week ahead.
 */
@Stable
public class PlannerState(private val clock: Clock) {
    /** The first day shown, or null for today, which then stays true past midnight. */
    private var page: LocalDate? by mutableStateOf(null)

    /** The day the keyboard is on, which is also the day "New quest" adds to. */
    public var slot: PlanSlot by mutableStateOf(PlanSlot(clock.today()))
        private set

    /** The row the cursor was last on, kept for when the quest there goes away. */
    internal var row: Int = 0
        private set

    /** The place with its "add" line open, if any. */
    public var adding: PlanSlot? by mutableStateOf(null)
        private set

    /**
     * Whether the selected quest's details are open. Separate from selecting
     * it: walking the week with the arrow keys should not keep replacing the
     * unscheduled quests with the details of whatever is passed on the way.
     */
    public var inspecting: Boolean by mutableStateOf(false)

    /** Whether the quests with no day are shown beside the week. */
    public var trayOpen: Boolean by mutableStateOf(true)
        private set

    /** Shows or hides them. They share their column with a quest's details, which make way. */
    public fun showTray(open: Boolean) {
        trayOpen = open
        inspecting = false
        if (!open && slot == PlanSlot.UNSCHEDULED) slot = PlanSlot(firstDay)
    }

    /** The quests being dragged, while they are. */
    public val drag: PlanDrag = PlanDrag()

    public val firstDay: LocalDate get() = page ?: clock.today()

    public val isThisWeek: Boolean get() = page == null

    /** [quests] laid out on the days now shown. */
    public fun board(quests: Collection<Quest>): PlanBoard =
        PlanBoard(Planner.week(quests, firstDay, clock), Planner.unscheduled(quests, clock))

    public fun turnPage(weeks: Int) {
        show(firstDay.plusDays(weeks * Planner.DAYS.toLong()))
        slot = PlanSlot(firstDay)
        adding = null
    }

    public fun showThisWeek() {
        show(clock.today())
        slot = PlanSlot(clock.today())
        adding = null
    }

    /** Turns to the page [day] is on, if it is not on this one. */
    public fun reveal(day: LocalDate) {
        val offset = day.toEpochDay() - firstDay.toEpochDay()
        if (offset in 0 until Planner.DAYS) return
        show(firstDay.plusDays(Math.floorDiv(offset, Planner.DAYS.toLong()) * Planner.DAYS))
    }

    private fun show(day: LocalDate) {
        page = day.takeIf { it != clock.today() }
    }

    /** Puts the keyboard on [cursor]; [board] is where its row is looked up. */
    public fun moveTo(cursor: PlanCursor, board: PlanBoard) {
        slot = cursor.slot
        val at = board.questsIn(cursor.slot).indexOfFirst { it.id == cursor.questId }
        if (at >= 0) row = at
        if (cursor.slot == PlanSlot.UNSCHEDULED) {
            // The unscheduled quests share their column with the details.
            showTray(true)
        }
    }

    /** Opens the "add" line of a place, ready to type into. */
    public fun startAdding(where: PlanSlot) {
        slot = where
        adding = where
        if (where == PlanSlot.UNSCHEDULED) showTray(true)
    }

    public fun stopAdding() {
        adding = null
    }
}
