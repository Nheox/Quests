package cl.nheox.quests.projection

import cl.nheox.quests.events.Event
import cl.nheox.quests.events.Hlc

/**
 * Replays logs into state.
 *
 * Two properties matter here, and both are tested:
 *
 *  1. **Determinism.** Events are sorted by their hybrid logical clock before
 *     folding, and that clock is a *total* order (it includes the node id), so
 *     the result does not depend on which log happened to be read first.
 *
 *  2. **Last-write-wins, per field, for free.** Because the fold runs in clock
 *     order, a later edit to a field simply overwrites an earlier one as it
 *     goes. There is no separate per-field clock table to keep, and no way for
 *     it to disagree with the log.
 *
 * What each event does to the state is in [Fold].
 */
public object Projector {
    public fun replay(events: Collection<Event>): QuestsState = apply(QuestsState(), events)

    /**
     * Folds new events into existing state.
     *
     * Only sound for events that sort after everything already applied, which
     * is exactly the case for events this device has just generated. Anything
     * read from disk goes through [replay].
     */
    public fun apply(state: QuestsState, events: Collection<Event>): QuestsState {
        val fold = Fold(state)
        sortByClock(events).forEach(fold::add)
        return fold.result()
    }

    public fun sortByClock(events: Collection<Event>): List<Event> = Hlc.sort(events) { it.hlc }
}
