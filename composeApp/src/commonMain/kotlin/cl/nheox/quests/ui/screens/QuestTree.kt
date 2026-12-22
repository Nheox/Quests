package cl.nheox.quests.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.Priority
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.components.QuestRow
import cl.nheox.quests.ui.components.RowEnds
import cl.nheox.quests.ui.components.TreePlace

/**
 * Every open quest where it belongs, under the one it is part of.
 *
 * Flattened into a single list with an indent rather than built from nested
 * composables, so it only draws the rows in sight and stays fast with a deep
 * tree — and so the arrow keys move through it as one sequence, which is what
 * they mean to someone looking at a tree.
 */
@Composable
internal fun QuestTree(app: AppState, state: QuestsState, modifier: Modifier = Modifier) {
    // Keyed on the day as well, because the order depends on it: at midnight
    // tomorrow's quests become today's and should rise by themselves.
    val rows = remember(state.quests, app.treeCollapsed, app.today) { flatten(state, app.treeCollapsed, app.clock) }
    QuestListFrame(selected = rows.indexOfFirst { it.quest.id == app.selectedId }, modifier) {
        rows.forEachIndexed { index, row ->
            item(key = row.quest.id) {
                val folded = row.quest.id in app.treeCollapsed
                QuestRow(
                    app = app,
                    quest = row.quest,
                    meta = rowMeta(app, state, row.quest, parent = row.depth == 0),
                    skills = skillColours(state, row.quest),
                    ends = RowEnds.of(index, rows.size),
                    tree = TreePlace(row.depth, folded.takeIf { row.childCount > 0 }) { app.setCollapsed(row.quest.id, !folded) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

internal data class PlanRow(val quest: Quest, val depth: Int, val childCount: Int)

/**
 * Depth-first flatten of the hierarchy.
 *
 * Each sibling group is in the automatic order, pins included, exactly as a
 * flat list would be (§5.6): pins are per sibling group, which is what makes
 * them mean something in a tree.
 *
 * An open quest under a finished one is a root of its own: the tree shows
 * open quests only, and one whose parent is done would otherwise vanish from
 * it while still being there to do.
 *
 * Carries a visited set because the tree comes from a file the user is invited
 * to edit by hand: a parent cycle introduced in an editor must produce a
 * truncated tree, not an infinite loop that hangs the window.
 */
internal fun flatten(
    state: QuestsState,
    collapsed: Set<String>,
    clock: Clock,
): List<PlanRow> {
    val out = mutableListOf<PlanRow>()
    val visited = HashSet<String>()

    fun walk(quest: Quest, depth: Int) {
        if (!visited.add(quest.id)) return
        val children = Priority.order(state.children(quest.id).filter { it.isOpen }, clock)
        out += PlanRow(quest, depth, children.size)
        if (quest.id in collapsed) return
        children.forEach { walk(it, depth + 1) }
    }

    val roots = state.openQuests.filter { quest -> quest.parentId?.let { state.quests[it] }?.isOpen != true }
    Priority.order(roots, clock).forEach { walk(it, 0) }
    return out
}
