package cl.nheox.quests

import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.Overlay
import cl.nheox.quests.ui.Route
import kotlinx.coroutines.delay

/**
 * A walk through the whole app, done once while it is being packaged for a
 * Mac (packaging/macos/README.md).
 *
 * Java notes every class it loads on the way, and the package ships with
 * those already loaded and checked. So what is opened here opens faster for
 * whoever installs it, and what is not still works, at the usual speed.
 */
internal object Rehearsal {
    /** Named as the Compose plugin names it, which from 1.13 on can do the packaging side of this itself. */
    val isOn: Boolean = System.getProperty("compose.aot.training-run") == "true"

    /** In the folder the packaging made for it: everything here is really written. */
    suspend fun run(app: AppState, shell: Shell) {
        val store = app.store
        val lines = listOf("Draft the introduction today 9am 45m #Writing !!", "Order primers tomorrow #Lab", "Morning run every day 7am #Fitness")
        val ids = lines.mapNotNull { store.createFromLine(it) }
        val skill = store.state.value.skills.keys.first()
        val reward = store.createReward("An evening off", cost = 40)
        val item = store.createItem("Coffee vouchers", quantity = 2)
        store.addNote("Ask about the sequencing run")
        look()

        store.completeAll(ids.take(1))
        app.selectedId = ids[1]
        app.planner.inspecting = true
        look()
        store.undo()
        app.openQuickAdd()
        app.quickAddText = lines.first()
        look()
        app.closeQuickAdd()
        app.openSearch()
        app.searchQuery = "run"
        look()
        for (view in QuestView.entries) {
            app.goToView(view)
            app.selectedId = ids[1]
            look()
        }
        for (route in listOf(Route.Standing, Route.Skills, Route.Insight, Route.Scratchpad, Route.Rewards, Route.Shop, Route.Inventory, Route.Profile, Route.Settings)) {
            app.go(route)
            look()
        }
        app.toggleManual()
        look()
        app.toggleManual()
        app.go(Route.Planner)
        val overlays = listOf(
            Overlay.CommandPalette, Overlay.Suggester, Overlay.Reschedule(ids), Overlay.SkillPicker(ids), Overlay.MoveUnder(ids),
            Overlay.SkillForm(skill), Overlay.RewardForm(reward), Overlay.ItemForm(item), Overlay.Delete(item),
        )
        for (overlay in overlays) {
            app.overlay = overlay
            look()
        }
        app.overlay = null
        shell.showCapture()
        look()
        shell.hideCapture()
        look()
        shell.quit()
    }

    /** Long enough to be drawn, with what slides in all the way in. */
    private suspend fun look() = delay(350)
}
