package cl.nheox.quests

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.MenuScope
import cl.nheox.quests.domain.Energy
import cl.nheox.quests.domain.Quest
import cl.nheox.quests.domain.QuestView
import cl.nheox.quests.domain.Standing
import cl.nheox.quests.domain.Views
import cl.nheox.quests.i18n.Strings
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppState

/**
 * The menu behind the mark in the menu bar, or in the tray: a small dashboard
 * rather than a way to reopen the window (§7.4).
 *
 * From the top: how today is going, what to do next for the energy left, by
 * the same suggestions as What now?, so the menu and the app never disagree;
 * anything late; then the ways in. Each quest opens a submenu to finish it or
 * open it, so the usual thing takes two clicks and no window.
 *
 * It is the system's own menu, drawn by the system, so it looks at home
 * beside every other app's. Its lines of information are disabled items, the
 * way the system's own menus show what is not a command.
 */
@Composable
internal fun MenuScope.TrayMenu(app: AppState, state: QuestsState, text: Strings, shell: Shell) {
    val today = Standing.todayProgress(state, app.clock)
    val energy = app.energy(state)
    val overdue = Views.filter(QuestView.OVERDUE, state.quests.values, app.clock).sortedBy { it.dueDate }
    val open = { quest: Quest ->
        app.open(quest)
        shell.showMain()
    }

    Information(text.trayToday(today.done, today.total))
    Information(text.trayEnergy(energy, text.energyBand(Energy.band(energy)), state.profile.rewardPointBalance))
    Separator()

    val picks = app.suggestions(state)
    Information(if (picks.isEmpty()) text.trayNothingToSuggest else text.trayNextUp)
    picks.forEach { QuestMenu(it.quest, text, app, open) }

    if (overdue.isNotEmpty()) {
        Separator()
        Menu(text.trayOverdue(overdue.size)) {
            overdue.take(MaxListed).forEach { QuestMenu(it, text, app, open) }
            if (overdue.size > MaxListed) {
                Separator()
                Item(text.moreCount(overdue.size - MaxListed), onClick = {
                    app.goToView(QuestView.OVERDUE)
                    shell.showMain()
                })
            }
        }
    }

    Separator()
    Item(text.trayNewQuest, onClick = shell::showCapture)
    Item(text.actionWhatNow, onClick = {
        app.openSuggester()
        shell.showMain()
    })
    Item(text.trayOpen, onClick = shell::showMain)
    Separator()
    Item(text.actionQuit, onClick = shell::quit)
}

@Composable
private fun MenuScope.Information(said: String): Unit = Item(said, enabled = false, onClick = {})

/** One quest as a submenu: finish it here, or open it in the app. */
@Composable
private fun MenuScope.QuestMenu(quest: Quest, text: Strings, app: AppState, onOpen: (Quest) -> Unit) {
    Menu(shortened(quest.title)) {
        Item(text.actionComplete, onClick = { app.complete(listOf(quest.id)) })
        Item(text.actionMarkWorked, onClick = { app.store.markWorked(listOf(quest.id)) })
        Separator()
        Item(text.trayOpenQuest, onClick = { onOpen(quest) })
    }
}

/** Menu rows have no ellipsis of their own; a long title would stretch the whole menu. */
private fun shortened(title: String): String = if (title.length <= MaxTitle) title else title.take(MaxTitle - 1).trimEnd() + "…"

private const val MaxTitle = 44
private const val MaxListed = 8
