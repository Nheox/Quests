package cl.nheox.quests.ui.components

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Leaves a list that shows its top showing its top. By itself it holds on to
 * the row it shows first, so that one added above it would be out of sight.
 */
@Composable
public fun StayAtTop(state: LazyListState) {
    // Between the rows having changed and being laid out again.
    SideEffect {
        val atTop = state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset == 0
        if (atTop && !state.isScrollInProgress) state.requestScrollToItem(0)
    }
}

/**
 * Scrolls a list just far enough to show the item at [index], whenever the
 * index changes; -1 means nothing to show.
 *
 * Just far enough, so that walking down a list with the arrow keys moves the
 * list one row at a time at its edge, the way every list on the desktop does,
 * instead of jumping each new row to the top. An item not laid out at all is
 * far away, and is brought to the top.
 */
@Composable
public fun KeepInView(state: LazyListState, index: Int) {
    LaunchedEffect(index) {
        if (index < 0) return@LaunchedEffect
        val layout = state.layoutInfo
        val item = layout.visibleItemsInfo.firstOrNull { it.index == index }
        if (item == null) {
            state.scrollToItem(index)
            return@LaunchedEffect
        }
        val start = layout.viewportStartOffset + layout.beforeContentPadding
        val end = layout.viewportEndOffset - layout.afterContentPadding
        when {
            item.offset < start -> state.scrollBy((item.offset - start).toFloat())
            item.offset + item.size > end -> state.scrollBy((item.offset + item.size - end).toFloat())
        }
    }
}

/**
 * Tells [onLine] which line of a list the pointer was moved over.
 *
 * Moved, and not merely over it. The keys scroll a list and typing shortens
 * it, and each line that comes under a pointer at rest that way would take the
 * highlight from them.
 */
@Composable
public fun Modifier.pointedLine(state: LazyListState, onLine: (Int) -> Unit): Modifier {
    val moved by rememberUpdatedState(onLine)
    return pointerInput(state) {
        awaitPointerEventScope {
            var last: Offset? = null
            while (true) {
                val at = awaitPointerEvent().changes.first().position
                if (last != null && at != last) {
                    val line = state.layoutInfo.visibleItemsInfo.firstOrNull { at.y.toInt() in it.offset until it.offset + it.size }
                    if (line != null) moved(line.index)
                }
                last = at
            }
        }
    }
}
