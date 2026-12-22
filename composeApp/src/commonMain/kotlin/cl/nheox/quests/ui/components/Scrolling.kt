package cl.nheox.quests.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.v2.ScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.ui.theme.Motion
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.theme

/**
 * The scrollbar a desktop list has: thin and quiet until it is pointed at,
 * there to be dragged, and there to say how much more there is. Goes in the
 * same box as the list, over its edge.
 */
@Composable
public fun BoxScope.EdgeScrollbar(state: LazyListState): Unit = EdgeScrollbar(rememberScrollbarAdapter(state))

@Composable
public fun BoxScope.EdgeScrollbar(state: ScrollState): Unit = EdgeScrollbar(rememberScrollbarAdapter(state))

@Composable
private fun BoxScope.EdgeScrollbar(adapter: ScrollbarAdapter) {
    VerticalScrollbar(
        adapter = adapter,
        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(horizontal = Space.xxs, vertical = Space.xs),
        style = ScrollbarStyle(
            minimalHeight = 36.dp,
            thickness = 7.dp,
            shape = RoundedCornerShape(4.dp),
            hoverDurationMillis = Motion.MEDIUM,
            unhoverColor = theme.text.copy(alpha = 0.13f),
            hoverColor = theme.text.copy(alpha = 0.34f),
        ),
    )
}

/**
 * A page that scrolls as one: a column in the middle of the window, no wider
 * than can be read across, with the same margins on every screen.
 */
@Composable
public fun ScrollingPage(
    modifier: Modifier = Modifier,
    width: Dp = Space.pageWidth,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = Space.xl).padding(top = Space.sm, bottom = Space.xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = width).fillMaxWidth(), content = content)
        }
        EdgeScrollbar(scroll)
    }
}
