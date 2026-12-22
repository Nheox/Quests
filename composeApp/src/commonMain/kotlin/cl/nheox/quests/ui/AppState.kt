package cl.nheox.quests.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import cl.nheox.quests.domain.Clock
import cl.nheox.quests.domain.Energy
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.QuestSection
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Sections
import cl.nheox.quests.domain.Shop
import cl.nheox.quests.domain.SortOrder
import cl.nheox.quests.domain.Sorting
import cl.nheox.quests.domain.SuggestContext
import cl.nheox.quests.domain.Suggester
import cl.nheox.quests.domain.Suggestion
import cl.nheox.quests.domain.Views
import cl.nheox.quests.projection.QuestDraft
import cl.nheox.quests.projection.QuestStore
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.components.TypingFocus
import cl.nheox.quests.ui.planner.PlanBoard
import cl.nheox.quests.ui.planner.PlanSlot
import cl.nheox.quests.ui.planner.PlannerState
import cl.nheox.quests.ui.planner.planMove
import cl.nheox.quests.ui.planner.planSelect
import cl.nheox.quests.ui.screens.flatten
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** What was held down during a click on a quest, which decides how it is chosen. */
public enum class Click { PLAIN, ADD, RANGE }

/**
 * All of the UI's own state — what is selected, what is being searched, which
 * overlay is up.
 *
 * Kept entirely separate from [QuestsState], which is derived from the log. The
 * split is worth having: nothing here is ever written to disk, so a stray UI
 * flag can never corrupt the user's history, and the projection can be rebuilt
 * from scratch at any moment without disturbing where the cursor is.
 */
public class AppState(
    public val store: QuestStore,
    public val clock: Clock,
) {
    /** Starts where Settings says to: the store has been loaded by the time this exists. */
    public var route: Route by mutableStateOf(launchRoute(store.state.value.settings.launchView))
        private set

    public var sort: SortOrder by mutableStateOf(Views.defaultSort((route as? Route.Quests)?.view ?: QuestView.TODAY))

    /**
     * The minute it is, for everything on screen that depends on the time.
     * [tick] keeps it true, so a window left open overnight shows the right
     * day in the morning rather than when something next happens to redraw it.
     */
    public var now: LocalDateTime by mutableStateOf(currentMinute())
        private set

    public val today: LocalDate get() = now.toLocalDate()

    public fun tick() {
        now = currentMinute()
    }

    private fun currentMinute(): LocalDateTime = clock.localNow().truncatedTo(ChronoUnit.MINUTES)

    public val planner: PlannerState = PlannerState(clock)

    public var selectedId: String? by mutableStateOf(null)

    /** The multi-selection for bulk operations. Empty means "just the cursor". */
    public var marked: Set<String> by mutableStateOf(emptySet())
        private set

    public var searchOpen: Boolean by mutableStateOf(false)
        private set

    public var searchQuery: String by mutableStateOf("")

    /** The manual, open beside whatever is showing (F1). */
    public var manualOpen: Boolean by mutableStateOf(false)
        private set

    public fun toggleManual() {
        putSidebarAway()
        manualOpen = !manualOpen
    }

    /** The sidebar, which gives its room to the week on a small screen. */
    public var sidebarOpen: Boolean by mutableStateOf(true)
        private set

    /** Whether the window is too narrow to give it a column. Opened there, it lies over the page. */
    public var sidebarFloats: Boolean by mutableStateOf(false)
        private set

    /** Whether it is beside the page, rather than over it or away. */
    public val sidebarBeside: Boolean get() = sidebarOpen && !sidebarFloats

    public fun toggleSidebar() {
        sidebarOpen = !sidebarOpen
    }

    /** It opens and closes by itself when the window becomes wide enough for it or stops being so. */
    public fun fitSidebar(fits: Boolean) {
        sidebarOpen = fits
        sidebarFloats = !fits
    }

    /** One that lies over the page has done its work once something was chosen in it. */
    private fun putSidebarAway() {
        if (sidebarFloats) sidebarOpen = false
    }

    public var overlay: Overlay? by mutableStateOf(null)

    /** The new-quest column, open in place of the details. */
    public var quickAddOpen: Boolean by mutableStateOf(false)
        private set

    public var quickAddText: String by mutableStateOf("")

    /** Whether the keyboard is in that column. Its keys are then about the quest being written, and not the chosen one. */
    public var writing: Boolean by mutableStateOf(false)

    /** "New" on the scratchpad: the keyboard goes to its line, which takes it and clears this. */
    public var adding: Boolean by mutableStateOf(false)

    /**
     * Everything but the title of the quest being added: the settings the
     * new-quest pane shows before anything is written. The title line can
     * still set any of them with the quick-add syntax, and what it sets wins.
     */
    public var draft: QuestDraft by mutableStateOf(QuestDraft(title = ""))

    /** Which text field has the keyboard: single-letter shortcuts wait while one does. */
    public val typingFocus: TypingFocus = TypingFocus()

    public val typing: Boolean get() = typingFocus.active

    public var message: String? by mutableStateOf(null)

    /** Re-seeded by hand so a random sort holds still while it is being read. */
    public var randomSeed: Long by mutableStateOf(1L)

    public var suggesterMinutes: Int by mutableStateOf(30)

    /** Quests a Fresh draw set aside, so the suggester offers others. */
    public var suggesterSkip: Set<String> by mutableStateOf(emptySet())
        private set

    /** "What now?": the best few open quests for the energy and time there are. */
    public fun suggestions(state: QuestsState, count: Int = 3): List<Suggestion> = Suggester.suggest(
        quests = state.openQuests.filter { it.id !in suggesterSkip },
        context = SuggestContext(
            energy = energy(state),
            minutesAvailable = suggesterMinutes,
            today = today,
            skills = state.skills,
        ),
        count = count,
    )

    public fun openSuggester() {
        suggesterSkip = emptySet()
        overlay = Overlay.Suggester
    }

    /** The current picks step aside for the next ones, which is what a Fresh draw from the shop is for. */
    public fun freshDraw(state: QuestsState) {
        suggesterSkip = suggesterSkip + suggestions(state).map { it.quest.id }
    }

    /**
     * The tree's branches folded away. Here rather than in its screen so the
     * arrow keys walk the same rows the tree shows, and so a branch stays
     * folded while the user is off in another view.
     */
    public var treeCollapsed: Set<String> by mutableStateOf(emptySet())
        private set

    /** The skills the Balance radar shows; null means the strongest few. Kept for the session. */
    public var radarSkills: Set<String>? by mutableStateOf(null)

    /**
     * The data folder chosen in Settings, as shown to the user, until the next
     * launch switches to it. Null when no switch is waiting.
     */
    public var pendingFolder: String? by mutableStateOf(null)

    /**
     * The skill a list is narrowed to, from a skill in the sidebar; null
     * shows every quest. Cleared by going anywhere else, so a list is never
     * quietly filtered by a choice made in another place.
     */
    public var skillFilter: String? by mutableStateOf(null)
        private set

    public val currentView: QuestView? get() = (route as? Route.Quests)?.view

    /** Showing the week itself, rather than what a search found over it. */
    public val planning: Boolean get() = currentView == QuestView.WEEK && !searching

    public val searching: Boolean get() = searchOpen && searchQuery.isNotBlank()

    /** All, narrowed to one skill's open quests; again to clear it. */
    public fun showSkill(id: String) {
        val clearing = skillFilter == id && currentView == QuestView.ALL
        go(Route.Quests(QuestView.ALL))
        skillFilter = if (clearing) null else id
    }

    public fun clearSkillFilter() {
        skillFilter = null
    }

    public fun go(route: Route) {
        putSidebarAway()
        skillFilter = null
        adding = false
        closeSearch()
        planner.stopAdding()
        planner.inspecting = false
        this.route = route
        (route as? Route.Quests)?.let { sort = Views.defaultSort(it.view) }
        // The cursor belongs to the page that was left. Carried along, it could
        // be on a quest the new page does not show, and Space would complete
        // that one unseen.
        selectedId = null
        clearMarks()
    }

    public fun goToView(view: QuestView): Unit = go(Route.Quests(view))

    /**
     * Shows a quest where it belongs, with its details open: on its day while
     * the week is showing, and otherwise in the list it is in.
     */
    public fun open(quest: Quest) {
        if (currentView == QuestView.WEEK && quest.isOpen) {
            putSidebarAway()
            closeSearch()
            quest.dueDate?.let { planner.reveal(maxOf(it, today)) }
            planSelect(quest.id, store.state.value)
        } else {
            goToView(Views.home(quest, clock))
            selectedId = quest.id
        }
    }

    public fun openSearch() {
        searchOpen = true
    }

    public fun closeSearch() {
        searchOpen = false
        searchQuery = ""
    }

    /**
     * Starts a new quest in the column at the right. Where there is no list
     * for it to show up in, it opens over the planner, which has a place for
     * every quest, dated or not.
     */
    public fun openQuickAdd() {
        if (route !is Route.Quests) go(Route.Planner)
        if (!quickAddOpen) draft = QuestDraft(title = "", dueDate = defaultDueDate())
        planner.stopAdding()
        quickAddOpen = true
    }

    /**
     * Starts a sub-quest of [parent] in the same pane as a new quest. It
     * inherits what a part of the parent most likely shares — its skills,
     * its difficulty and its day — and, like any new quest, is only written
     * once it has a title. So pressing the button again and again opens the
     * same empty draft, never a pile of empty sub-quests.
     */
    public fun openSubQuest(parent: Quest) {
        draft = QuestDraft(
            title = "",
            parentId = parent.id,
            difficulty = parent.difficulty,
            skillIds = parent.skillIds,
            dueDate = parent.dueDate,
        )
        quickAddText = ""
        quickAddOpen = true
    }

    /**
     * Writes the draft as a quest, if the title line leaves a title, and opens
     * it in the editor. Returns its id, or null when there was nothing to add.
     */
    public fun submitDraft(): String? {
        val id = store.createFromLine(quickAddText, draft) ?: return null
        closeQuickAdd()
        selectedId = id
        if (currentView == QuestView.WEEK) {
            store.state.value.quests[id]?.dueDate?.let { planner.reveal(it) }
            planner.inspecting = true
        }
        return id
    }

    /** Adds a line typed into one of the planner's days, and leaves the line open for the next. */
    public fun addToPlan(line: String, slot: PlanSlot): String? {
        val id = store.createFromLine(line, QuestDraft(title = "", dueDate = slot.date)) ?: return null
        selectedId = id
        return id
    }

    /**
     * The due date a quest added here takes when its title gives none: the
     * day a dated list is about, so the new quest shows up in the list it was
     * added from. Other lists add undated quests.
     */
    public fun defaultDueDate(): LocalDate? = when (currentView) {
        QuestView.WEEK -> planner.slot.date
        QuestView.TODAY -> clock.today()
        QuestView.TOMORROW, QuestView.UPCOMING -> clock.today().plusDays(1)
        else -> null
    }

    public fun closeQuickAdd() {
        quickAddOpen = false
        writing = false
        quickAddText = ""
        draft = QuestDraft(title = "")
    }

    public fun toggleMark(id: String) {
        marked = if (id in marked) marked - id else marked + id
    }

    public fun markAll(ids: Collection<String>) {
        marked = ids.toSet()
    }

    public fun clearMarks() {
        marked = emptySet()
    }

    /**
     * A click on a quest in [list], the way clicks choose files everywhere:
     * alone it goes to that quest, with Cmd or Ctrl it adds it to the ones
     * already chosen, and with Shift it takes everything up to it.
     */
    public fun click(id: String, list: List<Quest>, how: Click = Click.PLAIN) {
        when (how) {
            Click.PLAIN -> clearMarks()
            Click.ADD -> marked = if (marked.isEmpty()) setOfNotNull(selectedId, id) else if (id in marked) marked - id else marked + id
            Click.RANGE -> {
                val from = list.indexOfFirst { it.id == selectedId }
                val to = list.indexOfFirst { it.id == id }
                if (from >= 0 && to >= 0) {
                    markAll(list.subList(minOf(from, to), maxOf(from, to) + 1).map { it.id })
                    // The cursor stays, so the next one is measured from the same end.
                    return
                }
            }
        }
        select(id, list)
    }

    /** The ids a command should act on: the marked set, or else the cursor. */
    public fun targets(): List<String> = marked.ifEmpty { listOfNotNull(selectedId) }.toList()

    /**
     * What a command given on one quest acts on — a right-click on it, or
     * picking it up: the whole marked set when it is part of it, and only
     * that quest when it is not.
     */
    public fun targets(on: String): List<String> = if (on in marked) marked.toList() else listOf(on)

    /** A click on a quest's box: finishes it, or opens it again. */
    public fun toggleDone(quest: Quest) {
        val one = listOf(quest.id)
        if (quest.isOpen) store.completeAll(one) else store.reopenAll(one)
    }

    /** Finishes quests, or gives up on them. They leave the list, so the marks on them go too. */
    public fun complete(ids: Collection<String>) {
        store.completeAll(ids)
        clearMarks()
    }

    public fun fail(ids: Collection<String>) {
        store.failAll(ids)
        clearMarks()
    }

    /**
     * Deletes at once, with Undo in the snackbar rather than a dialog first
     * (§7.6): deleting is reversible here, so asking "are you sure?" would
     * only slow down the person who is.
     */
    public fun delete(ids: Collection<String>) {
        if (ids.isEmpty()) return
        store.deleteAll(ids)
        if (selectedId != null && store.state.value.quests[selectedId] == null) selectedId = null
        clearMarks()
    }

    public fun notify(text: String) {
        message = text
    }

    /** Says that a change was made — unless it was not, in which case it is being said why. */
    public fun confirm(text: String) {
        if (store.saved) notify(text)
    }

    public fun dismissMessage() {
        message = null
    }

    /**
     * The quests the current view shows, in the order it shows them — which
     * is the order the arrow keys walk, so the cursor never jumps somewhere
     * the eye did not expect: the week day by day, the tree branch by branch,
     * a list heading by heading.
     */
    public fun visibleQuests(state: QuestsState): List<Quest> = when {
        planning -> planBoard(state).quests
        currentView == QuestView.PLAN && !searching -> flatten(state, treeCollapsed, clock).map { it.quest }
        else -> sections(state).flatMap { it.quests }
    }

    /**
     * The current list, cut into its headings.
     *
     * Search deliberately escapes the current view: looking for something you
     * half-remember is not a question about today, and having to guess which
     * list it is in before searching would make the search useless. What it
     * finds can be finished as well as open, so it comes without headings,
     * the open ones first.
     */
    public fun sections(state: QuestsState): List<QuestSection> {
        val view = currentView ?: return emptyList()
        if (searching) {
            val found = sorted(search(state, searchQuery), state)
            return if (found.isEmpty()) emptyList() else listOf(QuestSection(null, found.sortedByDescending { it.isOpen }))
        }
        val skill = skillFilter
        val pool = Views.filter(view, state.quests.values, clock).filter { skill == null || skill in it.skillIds }
        return Sections.of(view, sorted(pool, state), sort, clock)
    }

    private fun sorted(quests: List<Quest>, state: QuestsState): List<Quest> =
        Sorting.sort(quests, sort, state.skills, randomSeed, clock)

    public fun planBoard(state: QuestsState): PlanBoard = planner.board(state.quests.values)

    /** Folds or unfolds a branch of the tree. */
    public fun setCollapsed(id: String, collapsed: Boolean) {
        treeCollapsed = if (collapsed) treeCollapsed + id else treeCollapsed - id
    }

    public fun expandAll() {
        treeCollapsed = emptySet()
    }

    /** Folds every branch that has open sub-quests, leaving the top level. */
    public fun collapseAll(state: QuestsState) {
        treeCollapsed = state.openQuests.mapNotNull { it.parentId }.toSet()
    }

    /**
     * Shows a quest where it sits in the hierarchy: the tree, with every
     * branch above it unfolded and the cursor on it.
     */
    public fun showInTree(id: String, state: QuestsState) {
        val quest = state.quests[id] ?: return
        treeCollapsed = treeCollapsed - state.ancestors(quest.id).map { it.id }.toSet()
        go(Route.Quests(QuestView.PLAN))
        selectedId = id
    }

    /** All terms must match somewhere, which is what people expect of a search box. */
    public fun search(state: QuestsState, query: String): List<Quest> {
        val terms = query.lowercase().split(' ').filter { it.isNotBlank() }
        if (terms.isEmpty()) return emptyList()
        return state.quests.values.filter { quest ->
            val haystack = buildString {
                append(quest.title.lowercase())
                append(' ')
                append(quest.notes.lowercase())
                quest.skillIds.forEach { id ->
                    state.skills[id]?.let { append(' ').append(it.name.lowercase()) }
                }
            }
            terms.all { haystack.contains(it) }
        }
    }

    /** Energy as the schedule or the manual setting has it, plus any coffee still working. */
    public fun energy(state: QuestsState): Int =
        (Energy.current(state.profile, now.toLocalTime()) + Shop.energyBonus(state.items.values, clock.now())).coerceIn(0, 100)

    /** The row the cursor was last on, for when the quest there has gone. */
    private var row = 0

    /**
     * Moves the cursor, keeping it inside the list. When the quest it was on
     * has left the list — finished, usually — it carries on from that place
     * instead of starting again at the top.
     */
    public fun moveCursor(list: List<Quest>, delta: Int) {
        if (list.isEmpty()) {
            selectedId = null
            return
        }
        val index = list.indexOfFirst { it.id == selectedId }
        val next = when {
            index >= 0 -> index + delta
            selectedId == null -> if (delta > 0) 0 else list.lastIndex
            else -> if (delta > 0) row else row - 1
        }.coerceIn(0, list.lastIndex)
        row = next
        selectedId = list[next].id
    }

    /** Puts the cursor on [id], as a click does, and remembers where in [list] that is. */
    public fun select(id: String, list: List<Quest>) {
        selectedId = id
        row = list.indexOfFirst { it.id == id }.coerceAtLeast(0)
    }

    /** Reschedules from anywhere; in the planner the cursor goes along to the new day. */
    public fun moveToDay(ids: Collection<String>, date: LocalDate?) {
        if (ids.isEmpty()) return
        if (planning) planMove(ids, PlanSlot(date)) else store.moveToDay(ids, date)
    }

    /** Closes the details beside a list or the week. In the week the quest stays under the cursor. */
    public fun closeInspector() {
        if (planning) planner.inspecting = false else selectedId = null
    }

    public fun selectRandom(list: List<Quest>, state: QuestsState) {
        val open = list.filter { it.isOpen }
        if (open.isEmpty()) return
        randomSeed = clock.nowMillis()
        val pick = open.random(Random(randomSeed)).id
        if (planning) planSelect(pick, state) else select(pick, list)
    }

    /** The way out of whatever is currently in the way, one layer at a time. */
    public fun escape() {
        when {
            overlay != null -> overlay = null
            planner.drag.active -> planner.drag.cancel()
            sidebarOpen && sidebarFloats -> sidebarOpen = false
            manualOpen -> manualOpen = false
            adding -> adding = false
            planner.adding != null -> planner.stopAdding()
            quickAddOpen -> closeQuickAdd()
            searchOpen -> closeSearch()
            marked.isNotEmpty() -> clearMarks()
            planning && planner.inspecting -> planner.inspecting = false
            else -> selectedId = null
        }
    }
}
