package cl.nheox.quests.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.input.pointer.PointerKeyboardModifiers
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import cl.nheox.quests.Os
import cl.nheox.quests.ui.components.MenuEntry

/*
 * Choosing quests, for every place that shows them.
 *
 * Whether a quest is under the cursor is a state of its own for each row.
 * Moving the cursor then redraws the row it leaves and the row it enters, and
 * not the whole list, which is what keeps the arrow keys instant in a long one.
 */

@Composable
internal fun AppState.isSelected(id: String): Boolean {
    val selected by remember(this, id) { derivedStateOf { selectedId == id } }
    return selected
}

@Composable
internal fun AppState.isMarked(id: String): Boolean {
    val chosen by remember(this, id) { derivedStateOf { id in marked } }
    return chosen
}

/** What the keys held down during a click make of it. */
internal fun PointerKeyboardModifiers.click(): Click = when {
    isShiftPressed -> Click.RANGE
    if (Os.isMac) isMetaPressed else isCtrlPressed -> Click.ADD
    else -> Click.PLAIN
}

/** The menu a right-click on a quest opens, given the quest's id. */
public val LocalQuestMenu: ProvidableCompositionLocal<(String) -> List<MenuEntry>> = staticCompositionLocalOf { { emptyList() } }
