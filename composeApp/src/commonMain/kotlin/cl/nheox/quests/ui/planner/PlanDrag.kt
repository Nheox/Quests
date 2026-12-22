package cl.nheox.quests.ui.planner

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp
import cl.nheox.quests.domain.Quest

/**
 * Quests on their way from one day to another, under the pointer.
 *
 * Positions are the window's own pixels throughout, because a drag crosses
 * several scrolling lists and the only thing they share is the window.
 */
@Stable
public class PlanDrag {
    /** What is being dragged: the quest under the pointer, or every marked one. Empty when nothing is. */
    public var quests: List<Quest> by mutableStateOf(emptyList())
        private set

    /**
     * Where the pointer is. Changes with every move of the mouse, so it is
     * only read while drawing: the week behind it is never composed again.
     */
    internal var pointer: Offset by mutableStateOf(Offset.Zero)
        private set

    /** Where letting go now would put them. */
    public var over: PlanSlot? by mutableStateOf(null)
        private set

    public val active: Boolean get() = quests.isNotEmpty()

    private val places = HashMap<PlanSlot, Rect>()

    internal fun place(slot: PlanSlot, bounds: Rect) {
        places[slot] = bounds
    }

    internal fun forget(slot: PlanSlot) {
        places.remove(slot)
    }

    internal fun start(quests: List<Quest>, at: Offset) {
        this.quests = quests
        moveTo(at)
    }

    internal fun moveTo(at: Offset) {
        pointer = at
        val under = places.entries.firstOrNull { it.value.contains(at) }?.key
        if (under != over) over = under
    }

    /** Ends the drag and says where it ended, if that was anywhere. */
    internal fun drop(): PlanSlot? = over.also { cancel() }

    public fun cancel() {
        quests = emptyList()
        over = null
    }
}

/** Marks a part of the planner that quests can be dropped on. */
internal fun Modifier.dropSlot(drag: PlanDrag, slot: PlanSlot): Modifier =
    onGloballyPositioned { drag.place(slot, it.boundsInWindow()) }

/**
 * Lets a quest be picked up and dropped on another day.
 *
 * Its own gesture rather than Compose's: for a mouse that one starts at an
 * eighth of a point, so every click with the slightest wobble would be a drag
 * and the quest under it could not be selected. Placed after `clickable` in a
 * chain, so that once it has started it takes the pointer and the click is off.
 */
internal fun Modifier.draggableQuest(
    drag: PlanDrag,
    quests: () -> List<Quest>,
    onDrop: (List<Quest>, PlanSlot) -> Unit,
): Modifier = composed {
    val currentQuests by rememberUpdatedState(quests)
    val currentDrop by rememberUpdatedState(onDrop)
    val coordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
    onGloballyPositioned { coordinates[0] = it }.pointerInput(drag) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
            fun inWindow(local: Offset): Offset = (coordinates[0]?.takeIf { it.isAttached }?.positionInWindow() ?: Offset.Zero) + local

            var dragging = false
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (dragging) {
                            change.consume()
                            val moved = drag.quests
                            // Cancelled with Esc while the button was still down.
                            if (moved.isNotEmpty()) drag.drop()?.let { currentDrop(moved, it) }
                            dragging = false
                        }
                        break
                    }
                    if (!dragging && (change.position - down.position).getDistance() > DragThreshold.toPx()) {
                        dragging = true
                        drag.start(currentQuests(), inWindow(change.position))
                    }
                    if (dragging) {
                        if (change.positionChange() != Offset.Zero && drag.active) drag.moveTo(inWindow(change.position))
                        change.consume()
                    }
                }
            } finally {
                // The card left the screen, or the window lost the pointer.
                if (dragging) drag.cancel()
            }
        }
    }
}

private val DragThreshold = 6.dp
