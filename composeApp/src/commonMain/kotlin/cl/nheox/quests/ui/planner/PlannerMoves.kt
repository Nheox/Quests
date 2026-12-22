package cl.nheox.quests.ui.planner

import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Click
import cl.nheox.quests.ui.Route
import java.time.LocalDate

// What the keys and the mouse do in the week: where the cursor goes, and which day a quest is put on.

/** Up or down within the day the cursor is on. */
public fun AppState.planStep(state: QuestsState, delta: Int) {
    val board = planBoard(state)
    placeCursor(board.step(PlanCursor(planner.slot, selectedId), delta, planner.row), board)
}

/** To the day before or after. */
public fun AppState.planAcross(state: QuestsState, delta: Int) {
    val board = planBoard(state)
    placeCursor(board.across(PlanCursor(planner.slot, selectedId), delta, planner.row), board)
}

private fun AppState.placeCursor(cursor: PlanCursor, board: PlanBoard) {
    planner.moveTo(cursor, board)
    selectedId = cursor.questId
}

/** A click on a quest: [AppState.click], and its details open beside the week. */
public fun AppState.planSelect(id: String, state: QuestsState, how: Click = Click.PLAIN) {
    val board = planBoard(state)
    click(id, board.quests, how)
    // The cursor may have stayed where it was, if this chose a range.
    planner.moveTo(PlanCursor(board.slotOf(selectedId) ?: planner.slot, selectedId), board)
    planner.inspecting = how == Click.PLAIN
}

/** A click on an empty part of a day: the keyboard goes there, and so does whatever is added next. */
public fun AppState.planFocus(slot: PlanSlot, state: QuestsState) {
    clearMarks()
    placeCursor(PlanCursor(slot, null), planBoard(state))
    planner.inspecting = false
}

/** The planner, on the page with [day] and with the keyboard on that day. */
public fun AppState.planDay(day: LocalDate) {
    go(Route.Planner)
    planner.reveal(day)
    planFocus(PlanSlot(day), store.state.value)
}

/**
 * Moves the marked quests, or the one under the cursor, [days] along. From
 * the unscheduled quests, "back" is onto the last day in sight, which is
 * the one beside them. The page follows a quest that leaves it.
 */
public fun AppState.planShift(days: Long) {
    val ids = targets()
    if (ids.isEmpty()) return
    val from = planner.slot.date
    val to = when {
        from != null -> maxOf(from, today).plusDays(days)
        days < 0 -> planner.firstDay.plusDays(6)
        else -> return
    }
    if (to < today) return
    planMove(ids, PlanSlot(to))
}

/** Puts quests on a day, or off the calendar, and keeps the cursor with them. */
public fun AppState.planMove(ids: Collection<String>, to: PlanSlot) {
    store.moveToDay(ids, to.date)
    to.date?.let(planner::reveal)
    val cursor = selectedId?.takeIf { it in ids } ?: ids.firstOrNull()
    placeCursor(PlanCursor(to, cursor), planBoard(store.state.value))
}
